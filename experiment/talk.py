"""Thu phan tro chuyen (SRS QG6): 4B xep dung loai tin khong, va dap ra sao.

  python experiment/talk.py

Chay lai moi khi doi loi nhac talk.txt hoac doi mo hinh (khoang 6 phut). May chi dem duoc loai, loi dap thi phai doc, nen
ket qua ghi ca loi dap. Khong thuoc so do cua khoa luan, vi ban thuc nghiem tat phan nay. Luat Java soat loi dap
(TalkRules) khong chay o day: loi bia ma no chan duoc van hien trong ket qua. Chi dung thu vien chuan cua Python.
"""
import json
import sys
from statistics import median

from check import HERE
from spike import chat, connect, guarded, save
from app import ollama, talk  # sau spike, vi spike moi them worker/ vao duong tim

LINES = json.loads((HERE / "asks/talk.json").read_text(encoding="utf-8"))


def ask(line):
    turns = [talk.Turn(**turn) for turn in line.get("turns", [])]
    messages = talk.messages(line["message"], turns, LINES["now"], line.get("accented"))
    return chat(ollama.MODEL, messages, talk.LONGEST_TALK, options={"temperature": 0})


def main(_):
    env, table, read, rows = connect([ollama.MODEL]), [], [], []
    for group in LINES["groups"]:
        right = 0
        read += ["", "## " + group["name"], ""]
        for done, line in enumerate(group["messages"], 1):
            print("\r%-60s" % ("%s: %d trên %d" % (group["name"], done, len(group["messages"]))), end="", flush=True)
            reply = ask(line)
            said = talk.read(reply["text"], reply["cut"])
            ok = said.kind in group["kinds"]
            right += ok
            rows.append({"group": group["name"], **line, "kind": said.kind, "ok": ok, **reply})
            read.append("* %s%s → %s" % ("" if ok else "**(%s)** " % said.kind, line["message"], " ".join(said.reply.split()) or "(sai khuôn)"))
        table.append("| %s | %d trên %d |" % (group["name"], right, len(group["messages"])))
    lines = ["%s, %s. Mỗi tin: %.1f giây." % (ollama.MODEL, env[ollama.MODEL], median(row["seconds"] for row in rows)), "",
             "| Loại tin | 4B xếp đúng loại |", "|---|---|", *table, *read]
    save("talk", {"env": env, "prompt": talk.SYSTEM, "examples": talk.EXAMPLES, "rows": rows}, lines)


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    guarded(main, None)
