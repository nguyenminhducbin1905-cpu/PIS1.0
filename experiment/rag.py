"""Buoc 7 cua PIS 2.0: chon cach tim, nguong, cach hoi 4B va mo hinh cho ham SEARCH. Chi dung cau luyen.

  python experiment/rag.py vectors     vector cua moi doan va moi cau tim, ghi ra vectors.json (khoang 5 phut)
  python experiment/rag.py search      so cac cach tim, chon nguong. Dung vectors.json, khong can Ollama
  python experiment/rag.py answers     4B tra loi bang cac doan tim duoc: so cach hoi va mo hinh

vectors.json tao lai luc nao cung duoc nen khong commit. Luat chon viet truoc khi do: README.md, muc "Chon cach tim va cach
tra loi". Chi dung thu vien chuan cua Python.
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

from check import HERE, practice, sources, tuning, work
from reader import asks, expand, strip_marks
from spike import EMBED, MODELS, RESULTS, VERSIONS, connect, embed, fill, guarded, keywords, one_by_one, save, unload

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


def vectors(args):
    ways = sorted(RESULTS.glob("ways-*.json"))
    if not ways:
        sys.exit("Thiếu kết quả của lệnh ways trong results/. Chạy trước: python experiment/spike.py ways")
    env, start = connect([*MODELS, EMBED]), time.perf_counter()
    rows = [row for row in json.loads(ways[-1].read_text(encoding="utf-8"))["rows"] if row["way"] == SPLIT]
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
    """Cac doan viet theo mot cach, kem vector: tim nhu PIS tim."""

    def __init__(self, saved, form):
        self.vector = {text: struct.unpack("<%de" % (len(raw) * 3 // 8), base64.b64decode(raw)) for text, raw in zip(saved["texts"], saved["vectors"])}
        self.where = {}  # doan chu -> cac nguon co dung doan do
        for key, text in forms()[form].items():
            self.where.setdefault(text, []).append(key)
        self.texts, self.known = list(self.where), {}

    def similarities(self, keyword):
        if keyword not in self.known:
            query = self.vector[keyword]
            self.known[keyword] = [sum(map(mul, query, self.vector[text])) for text in self.texts]
        return self.known[keyword]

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


def search(args):
    check_ranking()
    saved = load_saved()
    questions = {q["id"]: q for q in tuning["threshold"] + practice["questions"] + tuning["slipQuestions"]}
    turns = [row for row in saved["calls"] if questions[row["id"]].get("relevant") and keywords(row["calls"])]
    stores = {form: Store(saved, form) for form in forms()}
    rows = []
    for form, store in stores.items():
        for way, order in WAYS.items():
            for turn in turns:
                places = [store.place(order(store, keyword), questions[turn["id"]]["relevant"]) for keyword in keywords(turn["calls"])]
                place = min((p for p in places if p), default=None)
                rows.append({"form": form, "way": way, "place": place, **{key: turn[key] for key in ("model", "id", "version")}})

    def cell(form, way, kept):
        return " / ".join(str(sum(bool(r["place"]) and r["place"] <= kept for r in rows if (r["form"], r["way"], r["version"]) == (form, way, version))) for version in VERSIONS)

    each = [sum(turn["version"] == version for turn in turns) for version in VERSIONS]
    lines = ["Tìm thấy đoạn cần tìm, trên %d lượt có dấu và %d lượt không dấu. Mỗi ô: có dấu / không dấu." % tuple(each), "",
             "| Cách viết một đoạn | Cách tìm | Đứng đầu | Trong 3 đoạn đầu | Trong 5 đoạn đầu |", "|---|---|---|---|---|"]
    lines += ["| %s | %s | %s |" % (form, way, " | ".join(cell(form, way, kept) for kept in (1, 3, KEPT))) for form in stores for way in WAYS]
    lines += ["", "Ngưỡng độ giống theo nghĩa: cao nhất mà vẫn giữ ít nhất 38 trên 40 lượt có đáp án.", "",
              "| Cách viết một đoạn | Mô hình | Ngưỡng | Giữ được lượt có đáp án | Chặn được lượt không có đáp án |", "|---|---|---|---|---|"]
    closest = []
    for form, store in stores.items():
        for model in MODELS:
            scores = {True: [], False: []}
            for q in tuning["threshold"]:
                for version in VERSIONS:
                    calls = next(row["calls"] for row in saved["calls"] if (row["model"], row["id"], row["version"]) == (model, q["id"], version))
                    score = max(max(store.similarities(text)) for text in keywords(calls) or [expand(q[version])])
                    scores[bool(q["relevant"])].append(score)
                    closest.append({"form": form, "model": model, "id": q["id"], "version": version, "closest": score})
            level = math.floor(sorted(scores[True])[2] * 1000) / 1000  # con dung 38 luot bang hoac cao hon
            lines.append("| %s | %s | %.3f | %d trên 40 | %d trên 40 |" % (
                form, model, level, sum(s >= level for s in scores[True]), sum(s < level for s in scores[False])))
    save("retrieval", {"env": saved["env"], "rows": rows, "closest": closest}, lines)


COMMANDS = {"vectors": vectors, "search": search}

if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    parser = argparse.ArgumentParser(description="Chọn cách tìm, ngưỡng và cách trả lời (bước 7 của PIS 2.0)")
    parser.add_argument("what", choices=COMMANDS)
    arguments = parser.parse_args()
    guarded(COMMANDS[arguments.what], arguments)
