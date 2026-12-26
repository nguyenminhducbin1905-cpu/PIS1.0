"""Buoc 8 cua PIS 2.0: so ba cau hinh C1, C2, C3 cua khoa luan (SRS H8) tren 30 cau cham diem, nguoi cham mu.

  python experiment/compare.py ask         hoi ca ba cau hinh, moi cau hai ban, moi ban ba lan (khoang 30 phut)
  python experiment/compare.py search      so cac cach tim tren 40 cau cua search.json (khoang 2 phut)
  python experiment/compare.py sheet       gop cac cau tra loi giong nhau, giau cau hinh, ghi trang cham
  python experiment/compare.py settle      trang de hai nguoi cham cung doc lai cac bai can chot (luat 6)
  python experiment/compare.py report      bang so lieu, tinh tu ma cua nguoi cham

Luat viet truoc khi do: README.md, muc "Ba cau hinh cua khoa luan". Cham chua xong thi dung mo compare-answers.jsonl, vi trong
do co cau hinh cua tung cau tra loi. Chi dung thu vien chuan cua Python.
"""
import argparse
import hashlib
import json
import random
import re
import subprocess
import sys
import time
from collections import Counter
from math import comb, sqrt
from statistics import median, quantiles

import rag
from chat import KINDS, UNKNOWN, UNWRITTEN, Pis, complete, passed
from check import HERE, memories, memory_text, search as search_set, test
from reader import expand
from spike import EMBED, RESULTS, VERSIONS, connect, embed, guarded, locked_commit, save, unload
from app import answer, ollama, prompt  # sau spike, vi spike moi them worker/ vao duong tim

RUNS = 3
CONFIGS = {"C1": "LLM không ngữ cảnh", "C2": "RAG", "C3": "RAG kết hợp Memory"}
# Ban da hoi cong lan hai. Phan bi do phai con nguyen nhu vay, chi duoc them file cau hinh cua C2
GATE, ADDED = "a54aac4", {"backend/src/main/resources/application-c2.properties"}
MEASURED = ("worker/app", "backend/src/main", "experiment/reader.py", "experiment/data", "experiment/questions")
# C1 chi co cau hoi va ngay hom nay. Loi dan ve viec khong biet giong C2 va C3, de no khong bi ep phai doan
ALONE = ("Bạn là trợ lý cá nhân của người hỏi. Trả lời câu hỏi bằng một hoặc hai câu tiếng Việt có dấu. Không đoán. "
         "Không biết thì viết đúng một câu: " + UNKNOWN)
COLD = ["K12", "K26", "G20", "L18", "K9"]  # cau luyen, de do cau dau tien sau luc nghi
ANSWERS, CODES = RESULTS / "compare-answers.jsonl", RESULTS / "compare-codes.txt"
WORK = ("TODAY", "STATS", "AGENDA", "TASKS")  # ham ma Java in thang so lieu
LABELS = {"D": "Đúng", "T": "Thiếu", "K": "Không biết", "S": "Sai"}
FAULTS = {"part": "đúng một phần", "unknown": "chỉ nói không biết", "wrong": "đưa ra điều sai hoặc không có trong dữ liệu"}
REFUSAL = re.compile("không biết|không thể|chưa có|không có (?:dữ liệu|thông tin|trong)|chưa được|đang hỏi", re.I)
QUESTIONS = {q["id"]: q for q in test}


def trap(q):
    return q["type"].endswith("TRAP")


# ---------- Hoi ba cau hinh ----------
def recorded():
    """Dong dau la ban da do, sau do moi luot mot dong. Ghi noi vao cuoi, nen dut giua chung khong mat luot nao."""
    if not ANSWERS.exists():
        return None, []
    first, *rows = [json.loads(line) for line in ANSWERS.read_text(encoding="utf-8").split("\n") if line]
    return first, rows


def record(line):
    RESULTS.mkdir(exist_ok=True)
    with ANSWERS.open("a", encoding="utf-8", newline="\n") as file:
        file.write(json.dumps(line, ensure_ascii=False) + "\n")


def same_as_the_gate():
    listed = subprocess.run(["git", "diff", "--name-only", GATE, "--", *MEASURED], cwd=HERE.parent, capture_output=True, text=True, check=True)
    changed = set(listed.stdout.split()) - ADDED
    if changed:
        sys.exit("Phần bị đo đã khác bản qua cổng (%s), nên không đo được: %s" % (GATE, ", ".join(sorted(changed))))


def alone(question):
    """C1: goi mo hinh bang chinh ma cua worker."""
    try:
        return ollama.chat(prompt.messages(ALONE, [], "Hôm nay: %s\n\nCâu hỏi: %s" % (rag.TODAY, question)), answer.LONGEST_ANSWER, 120).text
    except ollama.OllamaError as error:
        sys.exit("\nMất kết nối giữa chừng (%s). Chạy lại lệnh này là làm tiếp." % error)


def ask(args):
    same_as_the_gate()
    commit, env = locked_commit(), connect([ollama.MODEL, EMBED])
    first, rows = recorded()
    if first is None:
        record({"commit": commit, "env": env})
    elif first["commit"] != commit:
        sys.exit("%s là của commit %s. Muốn đo lại từ đầu thì đổi tên file đó trước." % (ANSWERS.name, first["commit"][:7]))
    served = {"C3": Pis("exp", 8080), "C2": Pis("exp-c2", 8081)}
    for pis in served.values():
        pis.log_in()
        pis.wait_for_vectors()
    served["C3"].rehearse()

    def one(config, run, version, q):
        start = time.perf_counter()
        answers = served[config].ask(q[version]) if config in served else [{"text": alone(q[version])}]
        if config == "C2" and any(source["kind"] == "MEMORY" for part in answers for source in part.get("sources") or []):
            sys.exit("\nC2 vừa dùng Memory. Xem lại profile của backend ở cổng 8081.")
        record({"config": config, "run": run, "version": version, "id": q["id"], "seconds": time.perf_counter() - start, "answers": answers})

    done = {(row["config"], row["run"], row["version"], row["id"]) for row in rows}
    turns = [(config, run, version, q) for config in ("C3", "C2", "C1") for run in range(1, RUNS + 1) for version in VERSIONS for q in test]
    for index, turn in enumerate(turns, 1):
        config, run, version, q = turn
        if (config, run, version, q["id"]) not in done:
            print("\r%s, lần %d, bản %s: lượt %d/%d        " % (config, run, VERSIONS[version], index, len(turns)), end="", flush=True)
            one(*turn)
    for index, name in enumerate(COLD, 1):
        if ("C3", 0, "text", name) not in done:  # lan 0: cau dau tien sau luc nghi, khong cham
            print("\rCâu đầu tiên sau lúc nghỉ: %d/%d                    " % (index, len(COLD)), end="", flush=True)
            unload(EMBED)  # bge-m3 van nam san trong RAM, nhu luc PIS chay that
            one("C3", 0, "text", rag.QUESTIONS[name])
    print("\nĐã hỏi đủ %d lượt. Chưa in điểm nào, vì còn phải chấm mù." % len(turns))


# ---------- So cac cach tim ----------
def search(args):
    """Tim bang chinh cau hoi (da viet du chu viet tat), khong qua 4B, chi trong 150 Memory."""
    env, texts = connect([EMBED]), [memory["text"] for memory in memories]
    asked = [expand(q[version]) for q in search_set for version in VERSIONS]
    vectors = embed(texts + asked, on_cpu=True)
    notes, near, rows = vectors[:len(texts)], dict(zip(asked, vectors[len(texts):])), []
    for q in search_set:
        wanted = texts.index(memory_text[q["relevant"][0]])
        for version in VERSIONS:
            question = expand(q[version])
            similar = [sum(a * b for a, b in zip(near[question], note)) for note in notes]
            for way, order in rag.WAYS.items():
                found = order(similar, rag.by_words(question, texts))
                rows.append({"id": q["id"], "kind": q["kind"], "version": version, "way": way, "place": found.index(wanted) + 1 if wanted in found else None})

    def cell(way, version, kinds):
        mine = [row["place"] or len(texts) + 1 for row in rows if row["way"] == way and row["version"] == version and row["kind"] in kinds]
        return " / ".join(str(sum(place <= top for place in mine)) for top in (1, 3, 5))

    groups = {"cả %d câu": ("SAME", "OTHER", "CLOSE"), "%d câu dùng cùng chữ": ("SAME",), "%d câu dùng chữ khác": ("OTHER",),
              "%d câu có nhiều mục gần giống": ("CLOSE",)}
    titles = [name % sum(q["kind"] in kinds for q in search_set) for name, kinds in groups.items()]
    lines = ["Số câu mà Memory cần tìm nằm trong 1 / 3 / 5 mục đầu (Recall@1, @3, @5), tìm trong %d Memory." % len(texts)]
    for version, title in VERSIONS.items():
        lines += ["", "**Bản %s**" % title, "", "| Cách tìm | %s |" % " | ".join(titles), "|---" * (1 + len(titles)) + "|"]
        lines += ["| %s | %s |" % (way, " | ".join(cell(way, version, kinds) for kinds in groups.values())) for way in rag.WAYS]
    save("compare-search", {"env": env, "rows": rows}, lines)


# ---------- Cham mu ----------
def parts_of(answers):
    """Dung thu nguoi dung doc. Phan so lieu kem dong "Tôi hiểu", vi danh sach khong tu ghi no la cua ngay nao, du an nao."""
    parts = []
    for one in answers:
        text = one["text"].strip()
        if text.startswith(UNWRITTEN):  # PIS dua nguyen van cac doan tim duoc thay cho cau tra loi
            text = "\n".join([text, *("• " + source["text"] for source in one["sources"])])
        parts.append({"about": one["understood"], "text": text} if one.get("fn") in WORK else {"text": text})
    return [{"text": UNKNOWN}] if all(part == {"text": UNKNOWN} for part in parts) else parts


def graded():
    """Moi cau tra loi khac nhau cua tung cau hoi la mot bai cham. Cau tu choi dung nguyen van thi may ghi luon la khong biet."""
    first, rows = recorded()
    rows = [row for row in rows if row["run"]]
    if len(rows) != len(CONFIGS) * RUNS * len(VERSIONS) * len(test):
        sys.exit("Chưa hỏi đủ. Chạy trước: python experiment/compare.py ask")
    keys = [(row["id"], json.dumps(parts_of(row["answers"]), ensure_ascii=False)) for row in rows]
    items = sorted({key for key in keys if json.loads(key[1]) != [{"text": UNKNOWN}]})
    random.Random(first["commit"]).shuffle(items)
    sheet = hashlib.sha256(json.dumps(items).encode()).hexdigest()[:6]
    return first, rows, keys, items, sheet


def page(name, title, rows, items, sheet, given=None):
    """given: cac bai phai doc lai (ham again). Trang chi co cau hoi, dap an va cau tra loi, khong co cau hinh, ban hay lan chay."""
    questions = {}
    for number, (key, parts) in enumerate(items, 1):
        if given is None or number in given:
            questions.setdefault(key, []).append({"n": number, "parts": json.loads(parts), **({"given": given[number]} if given and given[number] else {})})

    def notes(q):
        """Ghi chu goc de doi chieu chi tiet thua: muc lam dap an, va moi muc ma cac cau tra loi dua vao, bat ke cau hinh."""
        mine = [memory_text[fact["from"]] for fact in q["facts"] if fact["from"] in memory_text]
        return list(dict.fromkeys(mine + [source["text"] for row in rows if row["id"] == q["id"] for one in row["answers"] for source in one.get("sources") or []]))

    def shown(q):
        known = {"trap": True} if trap(q) else {"a": q["answer"], "need": [fact["any"][0] for fact in q["facts"]], "notes": notes(q)}
        return {"q": q["text"], **known, "answers": questions[q["id"]]}

    data = {"sheet": sheet, "count": len(items), "settle": given is not None, "questions": [shown(QUESTIONS[key]) for key in questions]}
    text = (HERE / "grading.html").read_text(encoding="utf-8").replace("@title@", title)
    path = RESULTS / ("compare-%s.html" % name)
    path.write_text(text.replace("@data@", json.dumps(data, ensure_ascii=False).replace("<", "\\u003c")), encoding="utf-8")
    print("Đã ghi %s: %d bài của %d câu hỏi." % (path, sum(map(len, questions.values())), len(questions)))


def sheet(args):
    _, rows, _, items, name = graded()
    page("sheet", "Chấm câu trả lời", rows, items, name)


def codes(items, sheet):
    """Moi dong cua compare-codes.txt la mot ma chep tu trang cham: PIS8.<nguoi>.<trang>.<nhan theo so thu tu>.<so kiem>."""
    marks = {}
    for code in re.findall(r"PIS8\S+", CODES.read_text(encoding="utf-8")) if CODES.exists() else []:
        _, who, name, labels, checked = code.split(".")
        if (name, len(labels), int(checked)) != (sheet, len(items), sum((i + 1) * ord(c) for i, c in enumerate(labels)) % 9973):
            sys.exit("Mã của người chấm %s bị thiếu, bị sửa, hoặc là của trang khác." % who)
        marks[who] = {number: label for number, label in enumerate(labels, 1) if label in LABELS}
    for who in "12":
        if len(marks.get(who, {})) != len(items):
            sys.exit("Người chấm %s mới chấm %d trên %d bài. Mã chép từ trang chấm để trong %s, mỗi mã một dòng." % (who, len(marks.get(who, {})), len(items), CODES.name))
    return marks


def again(items, marks):
    """Cac bai phai doc lai theo luat 6, kem hai nhan neu hai nguoi khac nhau. Khong xet cau hinh.

    Cung nhan thi van doc lai hai loai, chi o cau co dap an: cung ghi Sai, vi ca hai nguoi da ghi Sai cho cau noi khong biet; va nhan
    trai voi may so chu ve viec da du y hay chua.
    """
    chosen = {}
    for number, (key, parts) in enumerate(items, 1):
        q, one, two = QUESTIONS[key], marks["1"][number], marks["2"][number]
        if one != two:
            chosen[number] = (one, two)
        elif not trap(q) and (one == "S" or (one == "D") != complete(q, "\n".join(part["text"] for part in json.loads(parts)))):
            chosen[number] = None
    return chosen


def refuses(text):
    """Cau nao trong doan cung chi noi la khong biet hay khong co du lieu."""
    return all(REFUSAL.search(one) for one in re.split(r"(?<=[.!?])\s+|\n+", text.strip()))


def fault(q, parts, label):
    """Vi sao mot cau tra loi khong dat. May xep, vi nguoi cham ghi Sai ca cho cau chi noi khong biet (README.md)."""
    if label == ("K" if trap(q) else "D"):
        return "good"
    text = "\n".join(part["text"] for part in parts).lower()
    if label == "T" or any(word.lower() in text for fact in q.get("facts", []) for word in fact["any"]):
        return "part"
    return "unknown" if all("about" not in part and refuses(part["text"]) for part in parts) else "wrong"


def settle(args):
    _, rows, _, items, name = graded()
    page("settle", "Đọc lại để chốt", rows, items, name, again(items, codes(items, name)))


# ---------- Bang so lieu ----------
def wilson(good, total, z=1.96):
    """Khoang tin cay 95% cua mot ty le."""
    share, wide = good / total, 1 + z * z / total
    middle, half = (share + z * z / 2 / total) / wide, z * sqrt(share * (1 - share) / total + (z / 2 / total) ** 2) / wide
    return "%d đến %d%%" % (round(100 * (middle - half)), round(100 * (middle + half)))


def sign_test(more, less):
    """McNemar chinh xac, hai phia: chi xet cac cau ma dung mot trong hai ben dat."""
    total = more + less
    return min(1.0, 2 * sum(comb(total, i) for i in range(max(more, less), total + 1)) / 2 ** total)


def kappa(first, second):
    """Muc khop nhau cua hai nguoi cham, da tru phan khop do ngau nhien (Cohen)."""
    share, a, b = sum(first[n] == second[n] for n in first) / len(first), Counter(first.values()), Counter(second.values())
    chance = sum(a[label] * b[label] for label in LABELS) / len(first) ** 2
    return 1.0 if chance == 1 else (share - chance) / (1 - chance)


def report(args):
    first, rows, keys, items, name = graded()
    marks = codes(items, name)
    reread = again(items, marks)
    apart = [number for number, given in reread.items() if given]
    if not set(reread) <= set(marks.get("chot", {})):
        sys.exit("Còn bài phải đọc lại mà chưa chốt. Chạy: python experiment/compare.py settle")

    def labels(settled, fixed=()):
        """Nhan cua tung bai: nhan da sua, roi nhan chot o cac bai trong settled, con lai la nhan chung cua hai nguoi."""
        return {key: fixed[number] if number in fixed else marks["chot" if number in settled else "1"][number] for number, key in enumerate(items, 1)}

    def finals(given, worst="S"):
        each = {}
        for row, key in zip(rows, keys):
            each.setdefault((row["config"], row["version"], row["id"]), []).append(given[key])
        # Ba lan ba nhan khac nhau thi tinh la Sai
        return {key: next((one for one, times in Counter(found).items() if times * 2 > RUNS), worst) for key, found in each.items()}

    refused = dict.fromkeys(set(keys) - set(items), "K")  # may ghi luon, khong qua nguoi cham
    label = {**refused, **labels(reread, marks.get("sua", {}))}
    # Cau bay ma khong he noi khong biet thi theo chu cua luat la Sai, du nguoi chot ghi Khong biet
    literal = {key: "S" if trap(QUESTIONS[key[0]]) and one == "K" and not REFUSAL.search(key[1]) else one for key, one in label.items()}
    final, strict, exact = finals(label), finals({**refused, **labels(apart)}), finals(literal)
    faults = finals({key: fault(QUESTIONS[key[0]], json.loads(key[1]), one) for key, one in label.items()}, "wrong")

    def good(config, version, q, final=final):
        return final[config, version, q["id"]] == ("K" if trap(q) else "D")

    def row_of(title, value):
        return "| %s | %s |" % (title, " | ".join(map(value, CONFIGS)))

    def count(chosen, version):
        return lambda config: "%d/%d" % (sum(good(config, version, q) for q in chosen), len(chosen))

    def whole(version):
        return lambda config: "**%s** (%s)" % (count(test, version)(config), wilson(sum(good(config, version, q) for q in test), len(test)))

    lines = ["Ba cấu hình trên %d câu chấm điểm, hai người chấm mù. Mỗi câu hỏi %d lần, lấy nhãn xuất hiện ít nhất hai lần." % (len(test), RUNS)]
    for version, title in VERSIONS.items():
        lines += ["", "**Bản %s**" % title, "", row_of("Số câu đạt", lambda config: "%s. %s" % (config, CONFIGS[config])), "|---|---|---|---|"]
        lines += [row_of(name, count([q for q in test if q["type"] == kind], version)) for kind, name in KINDS.items()]
        lines += [row_of("**Cả %d câu**" % len(test), whole(version))]
        for name, chosen in {"Claude soạn": [q for q in test if q["writer"] == "Claude"], "người khác viết": [q for q in test if q["writer"] != "Claude"]}.items():
            lines.append(row_of("Trong đó câu %s" % name, count(chosen, version)))
        lines += [row_of("Số câu nhận nhãn %s" % LABELS[one], lambda config: str(sum(final[config, version, q["id"]] == one for q in test))) for one in LABELS]
        lines += [row_of("Câu không đạt: %s" % name, lambda config: str(sum(faults[config, version, q["id"]] == one for q in test))) for one, name in FAULTS.items()]
        lines += ["", "| So sánh | Chỉ bên trước đạt | Chỉ bên sau đạt | p (McNemar chính xác, hai phía) |", "|---|---|---|---|"]
        for before, after in (("C2", "C3"), ("C1", "C2"), ("C1", "C3")):
            lost, won = (sum(good(x, version, q) and not good(y, version, q) for q in test) for x, y in ((before, after), (after, before)))
            chance = sign_test(won, lost)
            lines.append("| %s với %s | %d | %d | %s |" % (before, after, lost, won, "%.4f" % chance if chance >= 0.0001 else "dưới 0.0001"))
    agreed, same = kappa(marks["1"], marks["2"]), [number for number in reread if number not in apart]
    lines += ["", "Hai người chấm khớp nhau ở %d trên %d bài, kappa của Cohen %.2f, tính trước khi đọc lại. Câu từ chối đúng nguyên văn do máy ghi nhãn, không tính ở đây." % (
        len(items) - len(apart), len(items), agreed)]
    changed = sum(marks["chot"][number] != marks["1"][number] for number in same)
    lines += ["", "Đọc lại %d bài (luật 6): %d bài khác nhãn, và %d bài cùng nhãn, trong đó %d bài đổi nhãn. Sau đó sửa %d nhãn trái với luật chấm." % (
        len(reread), len(apart), len(same), changed, len(marks.get("sua", {})))]
    lines += ["", "Còn %d bài của câu bẫy không hề nói không biết mà mang nhãn Không biết. Bảng dưới cho biết việc chốt nhãn theo cách khác thì đổi gì." % (
        sum(literal[key] != label[key] for key in items)), "", row_of("Số câu đạt", str), "|---|---|---|---|"]
    for version, title in VERSIONS.items():
        lines += [row_of("Bản %s, %s" % (title, name), lambda config: str(sum(good(config, version, q, found) for q in test)))
                  for name, found in {"kết quả chính": final, "theo đúng chữ của luật ở câu bẫy": exact, "chỉ chốt các bài khác nhãn": strict}.items()]
    pairs = [(passed(QUESTIONS[row["id"]], row["answers"]), label[key] == ("K" if trap(QUESTIONS[row["id"]]) else "D"))
             for row, key in zip(rows, keys) if row["config"] != "C1"]
    lines += ["", "Máy chấm (như ở cổng) cùng kết luận với người ở %d trên %d lượt của C2 và C3. Chỉ máy cho đạt: %d lượt; chỉ người cho đạt: %d lượt." % (
        sum(a == b for a, b in pairs), len(pairs), sum(a and not b for a, b in pairs), sum(b and not a for a, b in pairs))]
    lines += ["", "| Giây cho mỗi câu trả lời | Ở giữa | 95% số lượt xong trong | Lâu nhất |", "|---|---|---|---|"]
    for config, name in CONFIGS.items():
        seconds = [row["seconds"] for row in rows if row["config"] == config]
        lines.append("| %s. %s | %.1f | %.1f | %.1f |" % (config, name, median(seconds), quantiles(seconds, n=20)[-1], max(seconds)))
    cold = [row["seconds"] for row in recorded()[1] if not row["run"]]
    lines.append("| C3, câu đầu tiên sau lúc nghỉ, đo %d lần | %.1f | | %.1f |" % (len(cold), median(cold), max(cold)))
    save("compare-report", {"commit": first["commit"], "env": first["env"], "kappa": agreed,
                            "final": [[*key, one] for key, one in final.items()], "faults": [[*key, one] for key, one in faults.items()]}, lines)


COMMANDS = {"ask": ask, "search": search, "sheet": sheet, "settle": settle, "report": report}

if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    parser = argparse.ArgumentParser(description="So ba cấu hình của khóa luận (bước 8 của PIS 2.0)")
    parser.add_argument("what", choices=COMMANDS, nargs="+")
    arguments = parser.parse_args()
    for command in arguments.what:
        guarded(COMMANDS[command], arguments)
