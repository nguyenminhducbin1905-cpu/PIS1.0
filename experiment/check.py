"""Kiem bo du lieu va cau hoi truoc khi khoa. Chi dung thu vien chuan cua Python.

Chay:  python experiment/check.py
"""
import json
import sys
from collections import Counter
from datetime import date
from difflib import SequenceMatcher
from pathlib import Path

from reader import failures, month, one_day, strip_marks, week

HERE = Path(__file__).parent
FUNCTIONS = {"TODAY", "STATS", "AGENDA", "TASKS", "SEARCH", "NONE"}
TYPES = {"WORK": 7, "MEMORY": 7, "BOTH": 6, "FAR_TRAP": 5, "NEAR_TRAP": 5}
WAITING = "chờ người khác viết lại"
errors = []


def load(name):
    return json.loads((HERE / name).read_text(encoding="utf-8"))


def expect(condition, message):
    if not condition:
        errors.append(message)


work, memories = load("data/work.json"), load("data/memories.json")["memories"]
test, search = load("questions/test.json")["questions"], load("questions/search.json")["queries"]
tuning, hard = load("questions/tuning.json"), load("questions/hard.json")["tasks"]
practice = load("asks/practice.json")  # cau luyen hai y, soan sau khi khoa nen de ngoai questions/
reworded = load("asks/answers.json")["questions"]  # cau luyen kho cho phan tra loi: hoi bang chu khac voi Memory
confirm = load("asks/confirm.json")["questions"]  # 24 tin de kiem lai mot lan cach tra loi da chon
mixed = load("asks/mixed.json")["questions"]  # cau luyen tron cua vong luyen cuoi, du loai nhu bo cham
final = load("asks/confirm2.json")["questions"]  # 24 tin de kiem lai mot lan sau vong luyen cuoi; chua nhan tin thi chua co text
fresh = load("asks/test.json")["questions"] if (HERE / "asks/test.json").exists() else []  # cau moi de cham cach da chon, nguoi khac viet
training = tuning["threshold"] + tuning["slipQuestions"] + practice["questions"]
rehearsal = reworded + confirm + mixed + final  # soan sau cong buoc 7 lan mot
memory_text = {"memory:%d" % m["id"]: m["text"] for m in memories}
known = {"stats"} | set(memory_text) | {"task:%d" % t["id"] for t in work["tasks"]} | {"event:%d" % e["id"] for e in work["events"]}
projects = {None} | {p["name"] for p in work["projects"]}
NOW = date.fromisoformat(work["now"][:10])
PERIODS = {None: None, "YESTERDAY": one_day(NOW, -1), "TODAY": one_day(NOW, 0), "TOMORROW": one_day(NOW, 1),
           "LAST_WEEK": week(NOW, -1), "THIS_WEEK": week(NOW), "NEXT_WEEK": week(NOW, 1),
           "LAST_MONTH": month(NOW, -1), "THIS_MONTH": month(NOW), "NEXT_MONTH": month(NOW, 1),
           "LAST_7_DAYS": (one_day(NOW, -6)[0], NOW), "NEXT_7_DAYS": (one_day(NOW, 1)[0], one_day(NOW, 7)[0])}


def spans(call):
    """Cac khoang ngay duoc chap nhan cua mot loi goi trong phieu dung, dang chu nhu trong JSON."""
    if "from" in call:
        return [[call["from"], call["to"]]]
    if "date" in call:
        return [[call["date"], call["date"]]]
    return [span and [day.isoformat() for day in span] for span in (PERIODS[name] for name in call.get("period", [None]))]


def sources():
    """Moi nguon ma SEARCH duoc tim (SRS H5): Memory, task va su kien."""
    found = dict(memory_text)
    for kind in ("task", "event"):
        found.update({"%s:%d" % (kind, x["id"]): ". ".join(filter(None, [x["title"], x.get("description")])) for x in work[kind + "s"]})
    return found


# Bo doc thoi gian (reader.py) qua het bai kiem
errors += ["Bo doc thoi gian: " + line for line in failures()]

# So luong va id
expect(len(memories) == 150 and len(set(memory_text.values())) == 150, "Phai co 150 Memory khac nhau")
expect(Counter(q["type"] for q in test) == TYPES, "Sai so cau moi loai: %s" % Counter(q["type"] for q in test))
expect(len(search) == 40 and len(hard) == 10, "Phai co 40 cau tim kiem va 10 viec kho")
expect(Counter(bool(q["relevant"]) for q in tuning["threshold"]) == {True: 20, False: 20}, "Bo chon nguong phai co 20 cau co va 20 cau khong co dap an")
expect(not fresh or Counter(len(q["slips"][0]) for q in fresh) == {2: 15, 1: 5}, "Phai co 15 cau hai y va 5 cau nhieu ve moi")
expect(Counter(bool(q["relevant"]) for q in reworded) == {True: 30, False: 14}, "Bo luyen kho phai co 30 cau co va 14 cau khong co dap an")
expect(Counter(bool(q["relevant"]) for q in confirm) == {True: 16, False: 8}, "24 tin phai co 16 tin co va 8 tin khong co dap an")
expect(Counter(q["type"] for q in mixed) == {"WORK": 14, "MEMORY": 14, "BOTH": 14, "NEAR_TRAP": 18}, "Sai so cau moi loai cua bo luyen tron")
expect(Counter(q["type"] for q in final) == {"WORK": 6, "MEMORY": 7, "BOTH": 6, "NEAR_TRAP": 5}, "Sai so cau moi loai cua 24 tin dot 2")
expect(len({"text" in q for q in final}) == 1, "24 tin dot 2 phai co du text, hoac chua co tin nao")
everything = test + search + fresh + training + rehearsal + hard
expect(len({q["id"] for q in everything}) == len(everything), "Trung id cau hoi")

# Phieu dung cua bo cham diem va bo chinh prompt deu hop le
for q in test + fresh + tuning["slipQuestions"] + practice["questions"] + mixed + final:
    for call in (call for slip in q.get("slips", []) for call in slip):
        expect(set(call["fn"]) <= FUNCTIONS and set(call.get("period", [])) <= set(PERIODS) and set(call.get("project", [])) <= projects,
               "%s: phieu ghi ham, khoang hoac Project khong co that" % q["id"])

# 30 cau: moi y can co deu nam trong dap an mau va trong nguon
for q in test:
    expect(bool(q.get("facts")) != q["type"].endswith("TRAP"), "%s: cau bay khong co facts, cau khac phai co" % q["id"])
    for fact in q.get("facts", []):
        expect(fact["from"] in known, "%s: nguon %s khong ton tai" % (q["id"], fact["from"]))
        for text in (q["answer"], memory_text.get(fact["from"], q["answer"])):
            expect(any(way.lower() in text.lower() for way in fact["any"]), "%s: khong thay %s trong: %s" % (q["id"], fact["any"], text))

# Moi Memory chi lam dap an cho mot bo; cau cua cac bo khong giong nhau
used = [{f["from"] for q in test for f in q.get("facts", []) if f["from"] in memory_text},
        {r for q in search for r in q["relevant"]}, {r for q in tuning["threshold"] for r in q["relevant"]},
        {r for q in practice["questions"] for r in q.get("relevant", [])}, {r for q in fresh for r in q.get("relevant", [])}]
expect(all(r in known for group in used for r in group), "Co nguon khong ton tai")
expect(sum(map(len, used)) == len(set.union(*used)), "Mot Memory lam dap an cho hai bo")
scoring, rehearsed = set.union(used[0], used[1], used[4]), {r for q in rehearsal for r in q.get("relevant", [])}
expect(rehearsed <= known and not rehearsed & scoring, "Cau luyen soan sau dung Memory khong co that hoac cua bo cham diem")
expect(not {r for q in reworded + confirm + mixed for r in q.get("relevant", [])} & {r for q in final for r in q.get("relevant", [])},
       "24 tin dot 2 dung lai Memory da luyen")
scored = [(q["id"], strip_marks(q["text"])) for q in test + search + fresh]
shown = json.loads((HERE.parent / "worker" / "app" / "prompts" / "answer_examples.json").read_text(encoding="utf-8"))
others = [(q["id"], strip_marks(q["text"])) for q in training + rehearsal if "text" in q] + [("vi du prompt", strip_marks(e["question"])) for e in tuning["slipExamples"] + shown]
for index, (name, text) in enumerate(scored):
    for other, other_text in scored[index + 1:] + others:
        expect(SequenceMatcher(None, text, other_text).ratio() < 0.85, "%s gan trung voi %s: %s" % (name, other, other_text))
for q in test + search + fresh + training + rehearsal:
    expect(q.get("plain", "").isascii(), "%s: ban khong dau con dau" % q["id"])
answerable = {q["id"]: q["relevant"] for q in training + rehearsal if q.get("relevant")}
practice["facts"].update((q["id"], q["facts"]) for q in rehearsal if "facts" in q)
expect(set(practice["facts"]) == set(answerable), "facts cua cau luyen khong khop cac cau co dap an")
for name, facts in practice["facts"].items():
    for ways in facts:
        expect(any(way.lower() in sources()[r].lower() for way in ways for r in answerable.get(name, [])), "%s: khong thay %s trong nguon" % (name, ways))
expect([len(asked) for asked in practice["exampleAsks"]] == [len(e["calls"]) for e in tuning["slipExamples"]], "exampleAsks khong khop slipExamples")

# Viec kho: ngu canh khong duoc chua truong khong gui cho Claude (SRS H9)
private = [m["text"] for m in memories] + [t["description"] for t in work["tasks"] if "description" in t]
private += [r["reason"] for r in work["reschedules"] if "reason" in r] + [e[key] for e in work["events"] for key in ("location", "description") if key in e]
for h in hard:
    context = "\n".join(h["context"])
    expect(not [text for text in private if text in context], "%s: ngu canh co du lieu khong duoc gui" % h["id"])
    expect(len(h["checks"]) >= 5, "%s: can it nhat 5 dong kiem" % h["id"])

if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    print("%d task, %d sự kiện, %d lần đổi hạn, %d Memory; %d câu hỏi, %d câu tìm kiếm, %d câu chọn ngưỡng, %d câu chỉnh prompt, %d câu luyện hai ý, %d câu luyện khó, %d câu luyện trộn, %d tin kiểm lại, %d câu mới, %d việc khó" % (
        len(work["tasks"]), len(work["events"]), len(work["reschedules"]), len(memories), len(test), len(search), len(tuning["threshold"]),
        len(tuning["slipQuestions"]), len(practice["questions"]), len(reworded), len(mixed), len(confirm + final), len(fresh), len(hard)))
    for error in errors:
        print("LỖI:", error)
    waiting = [q["id"] for q in test if q["writer"] == WAITING]
    if errors:
        print("CHƯA KHÓA ĐƯỢC: %d lỗi" % len(errors))
    elif waiting:
        print("CHƯA KHÓA ĐƯỢC: không có lỗi, còn %d câu chờ người khác viết lại: %s" % (len(waiting), ", ".join(waiting)))
    else:
        print("SẴN SÀNG KHÓA" if fresh else "Không có lỗi. Còn thiếu 20 câu mới trong asks/test.json nên chưa chạy lại lệnh 4 được")
    sys.exit(1 if errors or waiting else 0)
