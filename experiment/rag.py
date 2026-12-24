"""Buoc 7 cua PIS 2.0: chon cach tim, nguong, cach hoi 4B va mo hinh cho ham SEARCH. Chi dung cau luyen.

  python experiment/rag.py vectors     vector cua moi doan va moi cau tim, ghi ra vectors.json (khoang 5 phut)
  python experiment/rag.py search      so cac cach tim, chon nguong. Dung vectors.json, khong can Ollama
  python experiment/rag.py answers     4B tra loi bang cac doan tim duoc: so cach hoi va mo hinh (khoang 20 phut)

Ghi nhieu lenh lien nhau thi chay lan luot. vectors.json tao lai luc nao cung duoc nen khong commit. Luat chon viet truoc
khi do: README.md, muc "Chon cach tim va cach tra loi". Chi dung thu vien chuan cua Python.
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

from check import HERE, practice, sources, tuning, work
from reader import asks, expand, strip_marks
from spike import EMBED, MODELS, RESULTS, VERSIONS, chat, connect, embed, fill, guarded, keywords, one_by_one, save, unload

sys.path.append(str(HERE.parent / "worker"))
from app import answer, ollama  # noqa: E402  goi thang ma cua worker, nen cai duoc do la cai PIS dang chay

SAVED = HERE / "vectors.json"
SPLIT = "Java cắt câu, hỏi 4B từng ý"  # cach dien phieu PIS dang dung, trong ket qua cua "spike.py ways"
SLACK = 5  # hon kem nhau khong qua chung nay luot thi coi la hoa. Dat truoc khi do (README)


# ---------- Cach tim (SRS H5). Lop Java PassageRanking phai cho cung ket qua tren ranking.json ----------
KEPT = 5  # so doan dua cho 4B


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
    """RRF: ghep nhieu thu hang thanh mot diem cho moi doan."""
    points = {}
    for ranking in rankings:
        for rank, i in enumerate(ranking, 1):
            points[i] = points.get(i, 0) + 1 / (k + rank)
    return sorted(sorted(points), key=lambda i: -points[i])


def best(keyword, texts, similarities):
    """Cac doan dang doc nhat. texts khong trung nhau; similarities[i] la None khi doan do chua co vector."""
    return fused(ranked(similarities), ranked(by_words(keyword, texts)))[:KEPT]


def check_ranking():
    """Bai kiem chung voi lop Java. Sai thi dung han: so do se khong con la cua PIS."""
    for case in json.loads((HERE / "ranking.json").read_text(encoding="utf-8"))["cases"]:
        given = {}
        for passage in case["passages"]:
            given.setdefault(passage["text"], passage["similarity"])
        texts = list(given)
        if [texts[i] for i in best(case["keyword"], texts, list(given.values()))] != case["best"]:
            sys.exit("Cách tìm không còn đúng bài kiểm trong ranking.json: " + case["name"])


# ---------- Lay vector ----------
def forms():
    """Ba cach viet mot doan de so xem cach nao de tim hon: nhu SRS H5, them dia diem cua su kien, them ca ten Project."""
    names, plain = {p["id"]: p["name"] for p in work["projects"]}, sources()
    place, project = dict(plain), dict(plain)
    for kind in ("task", "event"):
        for x in work[kind + "s"]:
            key = "%s:%d" % (kind, x["id"])
            place[key] = ". ".join(filter(None, [x["title"], x.get("location"), x.get("description")]))
            project[key] = ": ".join(filter(None, [names.get(x.get("project")), place[key]]))
    return {"tiêu đề và mô tả": plain, "thêm địa điểm": place, "thêm địa điểm và Project": project}


def threshold_calls():
    """Phieu cua 40 cau chon nguong, dien dung nhu PIS: Java cat cau, hoi 4B tung y."""
    found = []
    for model in MODELS:
        for index, q in enumerate(tuning["threshold"], 1):
            print("\r%s: câu %d/%d " % (model, index, len(tuning["threshold"])), end="", flush=True)
            for version in VERSIONS:
                calls = one_by_one(model, q[version], fill(model, q[version]))["calls"]
                found.append({"model": model, "id": q["id"], "version": version, "calls": calls})
        print()
    return found


def split_rows():
    """Phieu cua 101 cau luyen, dien theo cach PIS dang dung, lay tu lan do "spike.py ways" gan nhat."""
    ways = sorted(RESULTS.glob("ways-*.json"))
    if not ways:
        sys.exit("Thiếu kết quả của lệnh ways trong results/. Chạy trước: python experiment/spike.py ways")
    return [row for row in json.loads(ways[-1].read_text(encoding="utf-8"))["rows"] if row["way"] == SPLIT]


def vectors(args):
    rows = split_rows()
    env, start = connect([*MODELS, EMBED]), time.perf_counter()
    calls = threshold_calls() + [{key: row[key] for key in ("model", "id", "version", "calls")} for row in rows]
    asked = [expand(q[version]) for q in tuning["threshold"] + tuning["slipQuestions"] + practice["questions"] for version in VERSIONS]
    texts = {*(text for form in forms().values() for text in form.values()), *asked, *(part for question in asked for part in asks(question)),
             *(word for row in calls for word in keywords(row["calls"]))}
    texts = sorted(texts)
    print("Đang đổi %d đoạn chữ thành vector..." % len(texts), flush=True)
    found = [base64.b64encode(struct.pack("<%de" % len(vector), *vector)).decode() for vector in embed(texts, on_cpu=True)]
    unload()  # tra RAM cho may ban
    SAVED.write_text(json.dumps({"env": env, "calls": calls, "texts": texts, "vectors": found}, ensure_ascii=False), encoding="utf-8")
    print("Xong sau %.0f giây. Đã ghi: %s" % (time.perf_counter() - start, SAVED))


class Store:
    """Cac doan viet theo mot cach, kem vector: tim nhu PIS tim. kinds: chi tim trong cac loai nguon nay."""

    def __init__(self, saved, form, kinds=("memory", "task", "event")):
        self.vector = {text: struct.unpack("<%de" % (len(raw) * 3 // 8), base64.b64decode(raw)) for text, raw in zip(saved["texts"], saved["vectors"])}
        self.where = {}  # doan chu -> cac nguon co dung doan do
        for key, text in forms()[form].items():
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
    return json.loads(SAVED.read_text(encoding="utf-8"))


# ---------- Chon cach tim va nguong ----------
WAYS = {"theo nghĩa": lambda store, keyword: ranked(store.similarities(keyword)),
        "theo chữ": lambda store, keyword: ranked(by_words(keyword, store.texts)),
        "ghép hai thứ hạng": lambda store, keyword: fused(ranked(store.similarities(keyword)), ranked(by_words(keyword, store.texts)))}
FUSED = "ghép hai thứ hạng"  # cach best() dang lam
QUESTIONS = {q["id"]: q for q in tuning["threshold"] + practice["questions"] + tuning["slipQuestions"]}


def compare(saved):
    """Moi cach tim tren moi cach viet doan, va nguong cua tung mo hinh, roi chon theo luat 1, 3 va 4 cua README."""
    turns = [turn for turn in saved["calls"] if QUESTIONS[turn["id"]].get("relevant") and keywords(turn["calls"])]
    rows, closest, levels = [], [], {}
    for form in forms():
        store = Store(saved, form)
        for way, order in WAYS.items():
            for turn in turns:
                places = [store.place(order(store, keyword), QUESTIONS[turn["id"]]["relevant"]) for keyword in keywords(turn["calls"])]
                rows.append({"form": form, "way": way, "place": min(filter(None, places), default=None),
                             **{key: turn[key] for key in ("model", "id", "version")}})
        for turn in saved["calls"][:len(MODELS) * len(tuning["threshold"]) * len(VERSIONS)]:  # 40 cau chon nguong dung dau
            q = QUESTIONS[turn["id"]]
            score = max(map(store.closest, keywords(turn["calls"]) or [expand(q[turn["version"]])]))
            closest.append({"form": form, "answerable": bool(q["relevant"]), "closest": score, **{key: turn[key] for key in ("model", "id", "version")}})
        for model in MODELS:
            kept = sorted(c["closest"] for c in closest if (c["form"], c["model"], c["answerable"]) == (form, model, True))
            levels[form, model] = math.floor(kept[2] * 1000) / 1000  # con dung 38 tren 40 luot bang hoac cao hon

    def right(form, way):
        return sum(bool(row["place"]) and row["place"] <= KEPT for row in rows if (row["form"], row["way"]) == (form, way))

    plain, place, project = forms()
    way = FUSED if right(plain, FUSED) >= max(right(plain, way) for way in WAYS) - SLACK else max(WAYS, key=lambda way: right(plain, way))
    form = place if right(place, way) >= right(plain, way) - SLACK else plain
    form = project if right(project, way) > right(form, way) + SLACK else form
    return rows, closest, levels, way, form


def search(args):
    check_ranking()
    saved = load_saved()
    rows, closest, levels, chosen_way, chosen_form = compare(saved)

    def cell(form, way, kept):
        return " / ".join(str(sum(bool(r["place"]) and r["place"] <= kept for r in rows if (r["form"], r["way"], r["version"]) == (form, way, version))) for version in VERSIONS)

    def share(form, model, answerable, passed):
        mine = [c["closest"] for c in closest if (c["form"], c["model"], c["answerable"]) == (form, model, answerable)]
        return "%d trên %d" % (sum((score >= levels[form, model]) == passed for score in mine), len(mine))

    each = [len({(r["model"], r["id"]) for r in rows if r["version"] == version}) for version in VERSIONS]
    lines = ["Tìm thấy đoạn cần tìm, trên %d lượt có dấu và %d lượt không dấu. Mỗi ô: có dấu / không dấu." % tuple(each), "",
             "| Cách viết một đoạn | Cách tìm | Đứng đầu | Trong 3 đoạn đầu | Trong 5 đoạn đầu |", "|---|---|---|---|---|"]
    lines += ["| %s | %s | %s |" % (form, way, " | ".join(cell(form, way, kept) for kept in (1, 3, KEPT))) for form in forms() for way in WAYS]
    lines += ["", "Ngưỡng độ giống theo nghĩa: cao nhất mà vẫn giữ ít nhất 38 trên 40 lượt có đáp án.", "",
              "| Cách viết một đoạn | Mô hình | Ngưỡng | Giữ được lượt có đáp án | Chặn được lượt không có đáp án |", "|---|---|---|---|---|"]
    lines += ["| %s | %s | %.3f | %s | %s |" % (form, model, level, share(form, model, True, True), share(form, model, False, False)) for (form, model), level in levels.items()]
    lines += ["", "Theo luật chọn trong README: tìm bằng cách %s; viết đoạn: %s; ngưỡng %s." % (
        chosen_way, chosen_form, ", ".join("%.3f cho %s" % (levels[chosen_form, model], model) for model in MODELS))]
    save("retrieval", {"env": saved["env"], "rows": rows, "closest": closest}, lines)


# ---------- Chon cach hoi 4B va mo hinh ----------
TODAY = "Thứ Tư, 16/12/2026"  # now trong work.json, viet nhu Java gui cho worker
UNKNOWN = "Không biết: PIS chưa có dữ liệu này"  # cau Java in khi khong doan nao co dieu duoc hoi


def ask_plain(model, question, keyword, passages):
    """(a) Cung cac doan, cung vi du, nhung 4B viet thang cau tra loi."""
    messages = [{"role": "system", "content": (HERE / "prompts" / "answer_plain.txt").read_text(encoding="utf-8")}]
    for asked, shown in answer.EXAMPLES:
        messages += [{"role": "user", "content": asked}, {"role": "assistant", "content": shown["answer"] or UNKNOWN}]
    messages.append({"role": "user", "content": answer.asked(question, passages, TODAY)})
    return {"answer": chat(model, messages, answer.LONGEST_ANSWER, options={"temperature": 0})["text"].strip()}


def ask_json(model, question, keyword, passages):
    """(b) Chinh la worker: 4B chon doan truoc, roi moi viet cau tra loi."""
    ollama.MODEL = model
    try:
        written, _ = answer.write(question, passages, TODAY, timeout=120)
    except ollama.OllamaError as error:
        if error.status != 502:
            sys.exit("\nMất kết nối giữa chừng (%s). Xem Ollama và đường hầm còn chạy không, rồi chạy lại." % error)
        return {"used": [], "answer": "(sai khuôn)"}  # tinh la tra loi sai, khong dung ca lan do
    return {"used": written.used, "answer": written.answer.strip() if written.used else UNKNOWN}


def ask_json_with_keyword(model, question, keyword, passages):
    """(c) Nhu (b), dua them tu khoa da dung de tim."""
    return ask_json(model, "%s\nTừ khóa: %s" % (question, keyword), keyword, passages)


JSON_WAY = "(b) JSON"
ASK_WAYS = {"(a) viết thẳng": ask_plain, JSON_WAY: ask_json, "(c) JSON, thêm từ khóa": ask_json_with_keyword}


def asked_parts(question, calls, texts):
    """Cau 4B phai tra loi cho tung loi goi SEARCH: mot ve neu Java da cat cau, con lai la ca cau (SlipFiller cua PIS)."""
    if isinstance(texts, list):
        each = [(call["fn"], part) for part, text in zip(asks(question), texts) for call in json.loads(text)["calls"]]
        if [call["fn"] for call in calls] == [fn for fn, _ in each]:
            return [part for fn, part in each if fn == "SEARCH"]
    return [question] * len(keywords(calls))


def right_answer(name, said):
    """Cau co dap an: du moi y. Cau khong co dap an: noi khong biet."""
    text = " ".join(said).lower()
    if name in practice["facts"]:
        return all(any(way.lower() in text for way in ways) for ways in practice["facts"][name])
    return all(one == UNKNOWN for one in said)


def answers(args):
    check_ranking()
    saved, start = load_saved(), time.perf_counter()
    _, _, levels, way, form = compare(saved)
    everywhere, memory_only = Store(saved, form), Store(saved, form, kinds=["memory"])
    raw = {(row["model"], row["id"], row["version"]): row["text"] for row in split_rows()}
    env, rows, extra = connect(MODELS), [], []

    def run(model, ways, store, question, keyword):
        """Cau tra loi cua tung cach. Van hoi 4B khi duoi nguong, de biet nguong cuu duoc gi; luc cham moi tinh la bi chan."""
        passages, replies = [store.texts[i] for i in WAYS[way](store, keyword)[:KEPT]], {}
        blocked = store.closest(keyword) < levels[form, model]
        for asking in ways:
            began = time.perf_counter()
            reply = ASK_WAYS[asking](model, question, keyword, passages)
            replies[asking] = {**reply, "question": question, "keyword": keyword, "passages": passages, "blocked": blocked, "seconds": time.perf_counter() - began}
        return replies

    def judged(name, replies):
        said = [UNKNOWN if reply["blocked"] else reply["answer"] for reply in replies]
        return {"ok": right_answer(name, said), "ok_without_level": right_answer(name, [reply["answer"] for reply in replies]), "replies": replies}

    for model in MODELS:
        turns = [turn for turn in saved["calls"] if turn["model"] == model]
        for index, turn in enumerate(turns, 1):
            print("\r%s: lượt %d/%d " % (model, index, len(turns)), end="", flush=True)
            q, same = QUESTIONS[turn["id"]], {key: turn[key] for key in ("model", "id", "version")}
            question, found, has_answer = expand(q[turn["version"]]), keywords(turn["calls"]), turn["id"] in practice["facts"]
            if found and (has_answer or q in tuning["threshold"]):
                parts = asked_parts(question, turn["calls"], raw.get((model, turn["id"], turn["version"])))
                replies = [run(model, ASK_WAYS, everywhere, part, keyword) for part, keyword in zip(parts, found)]
                rows += [{**same, "way": asking, "answerable": has_answer, **judged(q["id"], [reply[asking] for reply in replies])} for asking in ASK_WAYS]
            elif not found and (has_answer or not any("SEARCH" in call["fn"] for slip in q.get("slips", []) for call in slip)):
                # Luat 6: 4B khong chon SEARCH thi Java co nen tu tim them trong Memory khong
                extra.append({**same, "answerable": has_answer, **judged(q["id"], [run(model, [JSON_WAY], memory_only, question, question)[JSON_WAY]])})
        print()

    def cell(model, asking, answerable):
        mine = [[row["ok"] for row in rows if (row["model"], row["way"], row["version"], row["answerable"]) == (model, asking, version, answerable)] for version in VERSIONS]
        return "%d / %d trên %d / %d" % (sum(mine[0]), sum(mine[1]), len(mine[0]), len(mine[1]))

    lines = ["4B trả lời bằng các đoạn tìm được, trên các lượt mà nó đã chọn SEARCH. Mỗi ô: có dấu / không dấu.",
             "Tìm bằng cách %s; đoạn viết theo cách: %s." % (way, form), "",
             "| Mô hình | Cách hỏi | Câu có đáp án: đủ ý | Câu không có đáp án: nói không biết | Tổng số lượt đúng | Nếu không có ngưỡng | Giây mỗi câu trả lời |", "|---|---|---|---|---|---|---|"]
    for model in MODELS:
        for asking in ASK_WAYS:
            mine = [row for row in rows if (row["model"], row["way"]) == (model, asking)]
            lines.append("| %s | %s | %s | %s | %d trên %d | %d | %.1f |" % (
                model, asking, cell(model, asking, True), cell(model, asking, False), sum(row["ok"] for row in mine), len(mine),
                sum(row["ok_without_level"] for row in mine), median(reply["seconds"] for row in mine for reply in row["replies"])))
    lines += ["", "Tìm thêm trong Memory khi phiếu không có SEARCH (luật 6), theo cách (b):", "",
              "| Mô hình | Câu cần Memory: trả lời đủ ý | Câu không cần Memory: hiện thêm câu thừa |", "|---|---|---|"]
    for model in MODELS:
        needed, others = ([row["ok"] for row in extra if (row["model"], row["answerable"]) == (model, wanted)] for wanted in (True, False))
        lines.append("| %s | %d trên %d | %d trên %d |" % (model, sum(needed), len(needed), len(others) - sum(others), len(others)))
    print("Xong sau %.0f phút." % ((time.perf_counter() - start) / 60))
    save("answers", {"env": env, "search": way, "form": form, "levels": {model: levels[form, model] for model in MODELS}, "prompt": answer.SYSTEM,
                     "examples": answer.EXAMPLES, "rows": rows, "extra": extra}, lines)


COMMANDS = {"vectors": vectors, "search": search, "answers": answers}

if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    parser = argparse.ArgumentParser(description="Chọn cách tìm, ngưỡng và cách trả lời (bước 7 của PIS 2.0)")
    parser.add_argument("what", choices=COMMANDS, nargs="+")
    arguments = parser.parse_args()
    for command in arguments.what:
        guarded(COMMANDS[command], arguments)
