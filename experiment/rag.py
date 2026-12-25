"""Buoc 7 cua PIS 2.0: do cach tim va cach tra loi cua ham SEARCH tren cac bo cau luyen va cac tin kiem lai.

  python experiment/rag.py vectors     phieu va vector cua moi cau, ghi ra vectors.json (khoang 20 phut)
  python experiment/rag.py search      so cac cach tim, xem nguong chan duoc gi. Dung vectors.json, khong can Ollama
  python experiment/rag.py answers     4B tra loi bang cac doan tim duoc, dung nhu PIS dang lam (khoang 15 phut)

Do mo hinh PIS dang dung; muon do mo hinh kia thi dat bien AI_MODEL cho ca ba lenh. Ghi nhieu lenh lien nhau thi chay lan
luot. vectors.json tao lai luc nao cung duoc nen khong commit. Luat chon viet truoc khi do: README.md, tu muc "Chon cach
tim va cach tra loi" toi "Vong luyen cuoi". Lan so cac cach viet mot doan (tieu de, dia diem, Project) chay lai duoc tu
commit d17acf3. Chi dung thu vien chuan cua Python.
"""
import argparse
import base64
import json
import math
import re
import struct
import sys
import time
from collections import Counter
from operator import mul
from statistics import median

from check import HERE, confirm, final, mixed, practice, reworded, sources, tuning, work
from reader import expand, strip_marks
from spike import EMBED, PAUSE, VERSIONS, connect, embed, fill, guarded, keywords, one_by_one, same_call, save, slip_ok, unload
from app import answer, ollama  # sau spike, vi spike moi them worker/ vao duong tim

SAVED = HERE / "vectors.json"
received = [q for q in final if "text" in q and "skip" not in q]  # 24 tin dot 2; skip: ly do bo cau do, quyet dinh truoc khi do
SETS = {"Câu luyện cũ": tuning["threshold"] + practice["questions"] + tuning["slipQuestions"], "Câu luyện khó": reworded,
        "24 tin kiểm lại": confirm, "Câu luyện trộn": mixed, **({"24 tin đợt 2": received} if received else {})}
QUESTIONS = {q["id"]: q for group in SETS.values() for q in group}
IDS = {name: {q["id"] for q in group} for name, group in SETS.items()}


# ---------- Cach tim (SRS H5). Lop Java PassageRanking phai cho cung ket qua tren ranking.json ----------
KEPT = 8  # so doan dua cho 4B. PIS con chan tong so ky tu; doan trong bo du lieu nay ngan nen khong bao gio cham toi
WORD_SHARE = 0.1  # doan trung chu nhat duoc cong bay nhieu vao do giong


def words(text):
    return re.findall("[a-z0-9]+", strip_marks(text))


def by_words(keyword, texts, k1=1.2, b=0.75):
    """Diem BM25 cua tung doan, khong phan biet dau; None khi khong co chu nao trung."""
    counts = [Counter(words(text)) for text in texts]
    average = sum(sum(count.values()) for count in counts) / len(texts)
    scores = [None] * len(texts)
    for word in words(keyword):
        containing = [i for i, count in enumerate(counts) if word in count]
        rarity = math.log(1 + (len(texts) - len(containing) + 0.5) / (len(containing) + 0.5))
        for i in containing:
            times, longer = counts[i][word], 1 - b + b * sum(counts[i].values()) / average
            scores[i] = (scores[i] or 0) + rarity * times * (k1 + 1) / (times + k1 * longer)
    return scores


def ranked(scores):
    """Vi tri cua cac doan co diem, diem cao truoc; bang diem thi giu thu tu cu."""
    return sorted((i for i, score in enumerate(scores) if score is not None), key=lambda i: -scores[i])


def fused(*rankings, k=60):
    """RRF: ghep nhieu thu hang thanh mot diem cho moi doan. PIS da bo cach nay, giu lai de so."""
    points = {}
    for ranking in rankings:
        for rank, i in enumerate(ranking, 1):
            points[i] = points.get(i, 0) + 1 / (k + rank)
    return sorted(sorted(points), key=lambda i: -points[i])


def added(similarities, word_scores):
    """Do giong theo nghia, cong them mot chut cho doan trung chu. Doan chua co vector (None) ma co chu trung thi coi nhu
    gan nghia nhat; khong chu nao trung thi bo qua."""
    nearest = max((near for near in similarities if near is not None), default=0)
    most = max((score for score in word_scores if score is not None), default=1)
    return [near if score is None else (nearest if near is None else near) + WORD_SHARE * score / most
            for near, score in zip(similarities, word_scores)]


def best(keyword, texts, similarities):
    """Cac doan dang doc nhat. texts khong trung nhau; similarities[i] la None khi doan do chua co vector."""
    return ranked(added(similarities, by_words(keyword, texts)))[:KEPT]


def used_in(answer, question, texts):
    """Cau tra loi dua vao nhung doan nao (BR-23): doan trung chu voi no nhat, roi moi doan them duoc chu ma cac doan truoc
    khong co. Chu da nam trong cau hoi thi khong tinh la them. Khong trung doan nao thi dua ra ca, de chu tu doi chieu."""
    left, chosen = set(words(answer)) - set(words(question)), []
    for i in ranked(by_words(answer, texts)):
        found = left & set(words(texts[i]))
        if found or not chosen:
            chosen.append(i)
            left -= found
    return chosen or list(range(len(texts)))


def check_ranking():
    """Bai kiem chung voi lop Java. Sai thi dung han: so do se khong con la cua PIS."""
    exercises = json.loads((HERE / "ranking.json").read_text(encoding="utf-8"))
    for case in exercises["sources"]:
        if [case["passages"][i] for i in used_in(case["answer"], case["question"], case["passages"])] != case["used"]:
            sys.exit("Cách ghi nguồn không còn đúng bài kiểm trong ranking.json: " + case["name"])
    for case in exercises["cases"]:
        given = {}
        for passage in case["passages"]:
            given.setdefault(passage["text"], passage["similarity"])
        texts = list(given)
        if [texts[i] for i in best(case["keyword"], texts, list(given.values()))] != case["best"]:
            sys.exit("Cách tìm không còn đúng bài kiểm trong ranking.json: " + case["name"])


# ---------- Lay vector ----------
def passages():
    """Moi doan ma PIS tim duoc (SRS H5): Memory, task, va su kien kem dia diem."""
    found = sources()
    found.update(("event:%d" % x["id"], ". ".join(filter(None, [x["title"], x.get("location"), x.get("description")]))) for x in work["events"])
    return found


def asked_parts(question, slip):
    """Dieu 4B phai tra loi cho tung loi goi SEARCH (SlipFiller cua PIS): mot ve neu Java da cat cau, ca cau neu phieu chi co mot
    loi goi, con lai la tu khoa, vi ca cau thi con hoi ca y kia."""
    calls = slip["calls"]
    if "parts" in slip:
        return [part for part, call in zip(slip["parts"], calls) if call["fn"] == "SEARCH"]
    return keywords(calls) if len(calls) > 1 else [question] * len(keywords(calls))


def slips(model):
    """Phieu dien dung nhu PIS: Java cat cau, hoi 4B tung y."""
    found = []
    for index, q in enumerate(QUESTIONS.values(), 1):
        print("\r%s: phiếu của câu %d/%d " % (model, index, len(QUESTIONS)), end="", flush=True)
        for version in VERSIONS:
            slip = one_by_one(model, q[version], fill(model, q[version]))
            found.append({"id": q["id"], "version": version, "calls": slip["calls"], "asked": asked_parts(expand(q[version]), slip)})
    print()
    return found


def vectors(args):
    model, start = ollama.MODEL, time.perf_counter()
    env, turns = connect([model, EMBED]), slips(model)
    texts = sorted({*passages().values(), *(word for turn in turns for word in keywords(turn["calls"]))})
    print("Đang đổi %d đoạn chữ thành vector..." % len(texts), flush=True)
    found = [base64.b64encode(struct.pack("<%de" % len(vector), *vector)).decode() for vector in embed(texts, on_cpu=True)]
    unload()  # tra RAM cho may ban
    SAVED.write_text(json.dumps({"env": env, "model": model, "turns": turns, "texts": texts, "vectors": found}, ensure_ascii=False), encoding="utf-8")
    print("Xong sau %.0f giây. Đã ghi: %s" % (time.perf_counter() - start, SAVED))


class Store:
    """Cac doan kem vector: tim nhu PIS tim. kinds: chi tim trong cac loai nguon nay."""

    def __init__(self, saved, kinds=("memory", "task", "event")):
        self.vector = {text: struct.unpack("<%de" % (len(raw) * 3 // 8), base64.b64decode(raw)) for text, raw in zip(saved["texts"], saved["vectors"])}
        self.where = {}  # doan chu -> cac nguon co dung doan do
        for key, text in passages().items():
            if key.split(":")[0] in kinds:
                self.where.setdefault(text, []).append(key)
        self.texts, self.known = list(self.where), {}

    def similarities(self, keyword):
        if keyword not in self.known:
            query = self.vector[keyword]
            self.known[keyword] = [sum(map(mul, query, self.vector[text])) for text in self.texts]
        return self.known[keyword]

    def closest(self, keyword):
        return max(self.similarities(keyword))

    def place(self, order, relevant):
        """Hang cua doan can tim (tu 1), None khi khong thay."""
        return next((rank for rank, i in enumerate(order, 1) if set(self.where[self.texts[i]]) & set(relevant)), None)


def load_saved():
    if not SAVED.exists():
        sys.exit("Chưa có vectors.json. Chạy trước: python experiment/rag.py vectors")
    saved = json.loads(SAVED.read_text(encoding="utf-8"))
    if saved.get("model") != ollama.MODEL or {turn["id"] for turn in saved["turns"]} != set(QUESTIONS):
        sys.exit("vectors.json là của mô hình khác hoặc bộ câu cũ. Chạy lại: python experiment/rag.py vectors")
    return saved


# ---------- Cach tim va nguong ----------
CHOSEN = "theo nghĩa, cộng thêm cho đoạn trùng chữ"  # cach best() dang lam
WAYS = {"theo nghĩa": lambda near, by_word: ranked(near),
        "theo chữ": lambda near, by_word: ranked(by_word),
        "ghép hai thứ hạng": lambda near, by_word: fused(ranked(near), ranked(by_word)),
        CHOSEN: lambda near, by_word: ranked(added(near, by_word))}


# Nguong do giong cua PIS (app.ai.min-similarity). Chon truoc cong lan mot, bang luat "cao nhat ma van giu it nhat 38 tren 40
# luot co dap an cua 40 cau chon nguong"; tu do giu nguyen, vi 40 cau do de hon cac bo soan sau (README, muc Vong luyen cuoi)
LEVELS = {"qwen3:4b-instruct": 0.48, "qwen3.5:4b": 0.503}


def search(args):
    check_ranking()
    saved, rows = load_saved(), []
    store = Store(saved)
    for turn in saved["turns"]:
        relevant, found = QUESTIONS[turn["id"]].get("relevant"), keywords(turn["calls"])
        if relevant and found:
            scores = [(store.similarities(keyword), by_words(keyword, store.texts)) for keyword in found]
            for way, order in WAYS.items():
                places = [store.place(order(*pair), relevant) for pair in scores]
                rows.append({"way": way, "place": min(filter(None, places), default=None), "id": turn["id"], "version": turn["version"]})

    def cell(way, ids, kept):
        mine = [[bool(r["place"]) and r["place"] <= kept for r in rows if r["way"] == way and r["id"] in ids and r["version"] == version] for version in VERSIONS]
        return " / ".join("%d" % sum(one) for one in mine)

    def turns_of(ids):
        return " / ".join(str(sum(r["way"] == CHOSEN and r["id"] in ids and r["version"] == version for r in rows)) for version in VERSIONS)

    lines = ["Số lượt thấy đoạn cần tìm, tìm bằng từ khóa của %s. Mỗi ô: có dấu / không dấu." % saved["model"], "",
             "| Cách tìm | %s |" % " | ".join("%s, trong %d đoạn đầu" % (name, kept) for name in SETS for kept in (5, KEPT)), "|---" * (1 + 2 * len(SETS)) + "|"]
    lines += ["| %s | %s |" % (way, " | ".join(cell(way, ids, kept) for ids in IDS.values() for kept in (5, KEPT))) for way in WAYS]
    lowest = LEVELS[saved["model"]]
    lines += ["| *Số lượt* | %s |" % " | ".join(turns_of(ids) for ids in IDS.values() for _ in range(2)), "",
              "Ngưỡng độ giống %.3f, tính trên các lượt mà phiếu có tìm:" % lowest, "",
              "| Bộ câu | Giữ được lượt có đáp án | Chặn được lượt không có đáp án |", "|---|---|---|"]
    for name, ids in IDS.items():
        near = {True: [], False: []}
        for turn in saved["turns"]:
            q = QUESTIONS[turn["id"]]
            if turn["id"] in ids and "relevant" in q and keywords(turn["calls"]):
                near[bool(q["relevant"])].append(max(map(store.closest, keywords(turn["calls"]))) >= lowest)
        lines.append("| %s | %d trên %d | %d trên %d |" % (name, sum(near[True]), len(near[True]), near[False].count(False), len(near[False])))
    save("retrieval", {"env": saved["env"], "model": saved["model"], "level": lowest, "rows": rows}, lines)


# ---------- Tra loi bang cac doan tim duoc ----------
TODAY = "Thứ Tư, 16/12/2026"  # now trong work.json, viet nhu Java gui cho worker
UNKNOWN = "Không biết: PIS chưa có dữ liệu này"


def ask(question, texts):
    """Chinh la worker: cai duoc do la cai PIS dang chay. Hong thi cho roi hoi lai, vi co the chi la rot duong ham."""
    for tries in (2, 1, 0):
        try:
            return answer.write(question, texts, TODAY, timeout=120).text.strip()
        except ollama.OllamaError as error:
            if tries:
                time.sleep(PAUSE)
            elif error.status == 502:  # 4B het cho ma chua viet toi cau tra loi: PIS cung khong co cau tra loi nao de dua
                return ""
            else:
                sys.exit("\nMất kết nối giữa chừng (%s). Xem Ollama và đường hầm còn chạy không, rồi chạy lại." % error)


KINDS = ["chỉ chấm phiếu", "cần Memory", "cần cả hai", "không có đáp án"]


def kind(q):
    if "relevant" not in q:
        return KINDS[0]
    if not q["relevant"]:
        return KINDS[3]
    return KINDS[2] if any(call["fn"] != ["SEARCH"] for slip in q.get("slips", []) for call in slip) else KINDS[1]


def usable(q, calls):
    """Phieu khong tu no lam hong cau tra loi, theo cach cham cua cong (chat.py): cau so lieu thi phieu phai dung han, can
    Memory thi phai co SEARCH, can ca hai thi them dung loi goi lay so lieu, cau bay thi khong duoc in so lieu nao ra."""
    data = [call for call in calls if call["fn"] not in ("SEARCH", "NONE")]
    if "relevant" not in q:
        return slip_ok(calls, q["slips"])
    if not q["relevant"]:
        return not data
    return any(call["fn"] == "SEARCH" for call in calls) and any(
        all(any(same_call(call, wanted) for call in data) for wanted in slip if wanted["fn"] != ["SEARCH"]) for slip in q.get("slips", [[]]))


def passed(q, calls, said):
    """Ca duong di, cham nhu cong. said: cau tra loi cua tung loi goi SEARCH."""
    if not usable(q, calls) or "relevant" not in q:
        return usable(q, calls)
    if not q["relevant"]:
        return all(one.startswith(UNKNOWN) for one in said)
    text = " ".join(said).lower()
    return all(any(way.lower() in text for way in ways) for ways in practice["facts"][q["id"]])


def answers(args):
    check_ranking()
    saved, start = load_saved(), time.perf_counter()
    model, store, turns = saved["model"], Store(saved), saved["turns"]
    env, rows, lowest = connect([model]), [], LEVELS[model]

    def reply(question, keyword):
        texts, began = [store.texts[i] for i in best(keyword, store.texts, store.similarities(keyword))], time.perf_counter()
        blocked = store.closest(keyword) < lowest
        said = UNKNOWN if blocked else ask(question, texts)
        return {"question": question, "keyword": keyword, "passages": texts, "answer": said, "blocked": blocked,
                "used": [] if said.startswith(UNKNOWN) else [texts[i] for i in used_in(said, question, texts)],
                "seconds": time.perf_counter() - began}

    for index, turn in enumerate(turns, 1):
        print("\r%s: lượt %d/%d " % (model, index, len(turns)), end="", flush=True)
        q, calls, replies = QUESTIONS[turn["id"]], turn["calls"], []
        if "relevant" in q:
            replies = [reply(part, keyword) for part, keyword in zip(turn["asked"], keywords(calls))]
        rows.append({"id": turn["id"], "version": turn["version"], "kind": kind(q), "calls": calls, "replies": replies,
                     "ok": passed(q, calls, [one["answer"] for one in replies])})

    def cells(ids, kinds, right=lambda row: row["ok"]):
        mine = [[right(row) for row in rows if row["id"] in ids and row["version"] == version and row["kind"] in kinds] for version in VERSIONS]
        return " | ".join("%d trên %d" % (sum(filter(None, one)), sum(value is not None for value in one)) for one in mine)

    def sourced(row):
        """Trong cac luot dung: nguon Java ghi ra co doan can tim khong."""
        wanted = {passages()[key] for key in QUESTIONS[row["id"]].get("relevant", [])}
        return any(wanted & set(one["used"]) for one in row["replies"]) if row["ok"] and wanted else None

    wrong = sum(bool(QUESTIONS[row["id"]].get("relevant")) and not row["ok"] and any(not one["answer"].startswith(UNKNOWN) for one in row["replies"])
                for row in rows)
    lines = ["%s, tìm %s, đưa %d đoạn, ngưỡng %.3f. Mỗi lượt đi trọn đường (phiếu, tìm, trả lời) và chấm như cổng." % (model, CHOSEN, KEPT, lowest), "",
             "| Lượt | Có dấu | Không dấu |", "|---|---|---|"]
    lines += ["| %s, %s | %s |" % (name, one, cells(ids, [one])) for name, ids in IDS.items() for one in KINDS if any(kind(QUESTIONS[i]) == one for i in ids)]
    lines += ["| **Cộng** | %s |" % cells(set(QUESTIONS), KINDS), "| Trong các lượt trả lời đủ ý: ghi đúng nguồn | %s |" % cells(set(QUESTIONS), KINDS, sourced), "",
              "Đúng %d trên %d lượt. Có đáp án mà trả lời sai hoặc thiếu ý: %d lượt. Mỗi câu trả lời: %.1f giây." % (
                  sum(row["ok"] for row in rows), len(rows), wrong,
                  median(one["seconds"] for row in rows for one in row["replies"] if not one["blocked"]))]
    print("\nXong sau %.0f phút." % ((time.perf_counter() - start) / 60))
    save("answers", {"env": env, "search": CHOSEN, "kept": KEPT, "word_share": WORD_SHARE, "level": lowest, "prompt": answer.SYSTEM,
                     "examples": answer.EXAMPLES, "rows": rows}, lines)


COMMANDS = {"vectors": vectors, "search": search, "answers": answers}

if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    parser = argparse.ArgumentParser(description="Chọn cách tìm, ngưỡng và cách trả lời (bước 7 của PIS 2.0)")
    parser.add_argument("what", choices=COMMANDS, nargs="+")
    arguments = parser.parse_args()
    for command in arguments.what:
        guarded(COMMANDS[command], arguments)
