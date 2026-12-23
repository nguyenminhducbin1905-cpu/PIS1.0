"""Cham mu 10 viec kho: Claude so voi mo hinh trong nha (buoc 3 cua PIS 2.0). Can: python -m pip install anthropic

  python experiment/blind.py run      hoi ca hai mo hinh, roi tron thu tu vao results/hard/cham-mu.md
  python experiment/blind.py grade    nhap diem; xong ca 10 viec moi hien bai nao cua ai
"""
import argparse
import getpass
import json
import random
import re
import sys
import time
from collections import Counter
from statistics import median

from check import hard
from spike import RESULTS, ask_json, chat, connect, guarded, locked_commit, save

CLAUDE, PRICE_IN, PRICE_OUT = "claude-sonnet-5-6", 2, 10  # USD moi trieu token, xem ngay 23/12/2026
CTX, LIMIT = 12288, 8000  # ca hai duoc viet toi da 8.000 token, ke ca phan suy nghi (SRS H9)
FOLDER = RESULTS / "hard"
ANSWERS, KEY, GRADES, SHEET = FOLDER / "answers.json", FOLDER / "key.json", FOLDER / "grades.json", FOLDER / "cham-mu.md"


def read(path, default=None):
    return json.loads(path.read_text(encoding="utf-8")) if path.exists() else default


def write(path, data):
    path.write_text(json.dumps(data, ensure_ascii=False, indent=1), encoding="utf-8")


def ask_local(model, text):
    messages = [{"role": "user", "content": text}]
    thinks = "thinking" in ask_json("/api/show", {"model": model})["capabilities"]
    reply = chat(model, messages, LIMIT, CTX, think=thinks)
    if thinks and not reply["text"].strip():  # nghi het so token cho phep ma chua viet gi: lam lai, khong nghi
        reply = {**chat(model, messages, LIMIT, CTX), "without_thinking": True}
    return reply


def ask_claude(client, text):
    start, first, parts = time.perf_counter(), None, []
    with client.messages.stream(model=CLAUDE, max_tokens=LIMIT, messages=[{"role": "user", "content": text}]) as stream:
        for piece in stream.text_stream:
            first = first or time.perf_counter() - start
            parts.append(piece)
        final = stream.get_final_message()
    tokens_in, tokens_out = final.usage.input_tokens, final.usage.output_tokens
    return {"text": "".join(parts), "first": first, "seconds": time.perf_counter() - start, "tokens_in": tokens_in, "tokens_out": tokens_out,
            "usd": (tokens_in * PRICE_IN + tokens_out * PRICE_OUT) / 1e6, "cut": final.stop_reason == "max_tokens"}


def run(args):
    if KEY.exists():
        sys.exit("Đã có bài trộn sẵn: %s. Chấm bằng: python experiment/blind.py grade" % SHEET)
    commit = locked_commit()
    FOLDER.mkdir(parents=True, exist_ok=True)
    data = read(ANSWERS, {"commit": commit, "local": args.model, "claude": CLAUDE, "tasks": {t["id"]: {} for t in hard}})

    def missing(side):
        return [t for t in hard if side not in data["tasks"][t["id"]]]

    def ask_all(side, ask):  # luu sau tung viec: chay lai thi lam tiep, khong goi va khong tra tien hai lan
        for task in missing(side):
            print("%s: %s %s..." % (data[side], task["id"], task["title"]), end=" ", flush=True)
            data["tasks"][task["id"]][side] = ask("\n".join(task["context"]) + "\n\n" + task["prompt"])
            write(ANSWERS, data)
            print("%.0f giây" % data["tasks"][task["id"]][side]["seconds"], flush=True)

    if missing("local"):
        data["env"] = connect([data["local"]])
        ask_all("local", lambda text: ask_local(data["local"], text))
    if missing("claude"):
        try:
            import anthropic
        except ImportError:
            sys.exit("Phần của mô hình trong nhà đã xong. Cài thư viện để gọi Claude: python -m pip install anthropic, rồi chạy lại lệnh này.")
        print("Sắp gửi %d việc cho Claude, tốn khoảng %.2f USD. Dữ liệu gửi đi là dữ liệu tự bịa." % (len(missing("claude")), 0.03 * len(missing("claude"))))
        key = getpass.getpass("Dán khóa API Claude rồi Enter (chữ không hiện ra và không được lưu; để trống là dừng): ").strip()
        if not key:
            sys.exit("Đã dừng. Phần của mô hình trong nhà vẫn được giữ.")
        client = anthropic.Anthropic(api_key=key, max_retries=0, timeout=300)
        try:
            ask_all("claude", lambda text: ask_claude(client, text))
        except anthropic.APIError as error:
            sys.exit("\nClaude báo lỗi: %s\nChạy lại lệnh này để làm tiếp phần còn thiếu." % error)
    mix(data)


def mix(data):
    key = {task["id"]: dict(zip("AB", random.SystemRandom().sample(["local", "claude"], 2))) for task in hard}
    sheet = ["# Chấm mù 10 việc khó", "",
             "Với mỗi bài, ghi ra giấy số của những dòng kiểm mà bài đó đạt, rồi nhập bằng `python experiment/blind.py grade`. "
             "**Chưa mở `key.json` và `answers.json`.**"]
    for task in hard:
        sheet += ["", "---", "", "# %s. %s" % (task["id"], task["title"]), "", task["prompt"], "", "## Dữ liệu đã đưa", "", "```", *task["context"], "```",
                  "", "## Dòng kiểm", "", *["%d. %s" % (n, line) for n, line in enumerate(task["checks"], 1)]]
        if "key" in task:
            sheet += ["", "Đáp án tham khảo: " + task["key"]]
        for letter in "AB":
            answer = data["tasks"][task["id"]][key[task["id"]][letter]]["text"].strip()
            sheet += ["", "## Bài %s" % letter, "", re.sub(r"(?m)^(#+ )", r"##\1", answer)]  # ha cap tieu de trong bai
    SHEET.write_text("\n".join(sheet) + "\n", encoding="utf-8")
    write(KEY, key)
    print("Đã trộn xong. Đọc %s, rồi chạy: python experiment/blind.py grade" % SHEET)


def grade(args):
    if not KEY.exists():
        sys.exit("Chưa có bài để chấm. Chạy trước: python experiment/blind.py run")
    grades = read(GRADES, {})

    def passed(letter, total):
        while True:
            typed = input("  Bài %s đạt những dòng nào (ví dụ 1 2 5; không dòng nào thì Enter): " % letter).split()
            if all(t.isdigit() and 1 <= int(t) <= total for t in typed):
                return sorted({int(t) for t in typed})
            print("  Chỉ nhập số từ 1 đến %d." % total)

    for task in hard:
        if task["id"] in grades:
            continue
        print("%s. %s (%d dòng kiểm)" % (task["id"], task["title"], len(task["checks"])))
        a, b = passed("A", len(task["checks"])), passed("B", len(task["checks"]))
        better = "A" if len(a) > len(b) else "B" if len(b) > len(a) else ""
        while better not in ("A", "B", "H"):
            better = input("  Bằng nhau. Muốn dùng bài nào hơn? a, b, hoặc h nếu hòa: ").strip().upper()
        grades[task["id"]] = {"A": a, "B": b, "better": better}
        write(GRADES, grades)
    reveal(grades, read(KEY), read(ANSWERS))


def reveal(grades, key, data):
    wins = Counter(key[t["id"]].get(grades[t["id"]]["better"], "tie") for t in hard)
    lines = ["Chấm mù 10 việc khó", "", "| Việc | %s | %s | Thắng |" % (data["local"], data["claude"]), "|---|---|---|---|"]
    for task in hard:
        given, owner, total = grades[task["id"]], key[task["id"]], len(task["checks"])
        score = {owner[letter]: "%d/%d" % (len(given[letter]), total) for letter in "AB"}
        lines.append("| %s | %s | %s | %s |" % (task["id"], score["local"], score["claude"], data.get(owner.get(given["better"]), "Hòa")))
    lines += ["", "| Mô hình | Giây tới chữ đầu tiên | Giây cả bài | Token vào / ra | Tiền 10 việc | Bài bị cắt |", "|---|---|---|---|---|---|"]
    for side in ("local", "claude"):
        mine = [data["tasks"][t["id"]][side] for t in hard]
        lines.append("| %s | %.0f | %.0f | %d / %d | %.2f USD | %d |" % (
            data[side], median(m["first"] or m["seconds"] for m in mine), median(m["seconds"] for m in mine),
            median(m["tokens_in"] for m in mine), median(m["tokens_out"] for m in mine), sum(m.get("usd", 0) for m in mine), sum(m["cut"] for m in mine)))
    lines += ["", "Claude thắng %d, %s thắng %d, hòa %d. %s" % (wins["claude"], data["local"], wins["local"], wins["tie"],
              "Đủ 8/10: làm nút Hỏi Claude (bước 9)." if wins["claude"] >= 8 else "Chưa đủ 8/10: không làm bước 9.")]
    save("blind", {"wins": wins, "grades": grades, "key": key, "commit": data["commit"]}, lines)


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    parser = argparse.ArgumentParser(description="Chấm mù Claude với mô hình trong nhà (bước 3 của PIS 2.0)")
    parser.add_argument("what", choices=["run", "grade"])
    parser.add_argument("--model", default="qwen3.5:4b", help="mô hình trong nhà; nên dùng bản biết suy nghĩ")
    chosen = parser.parse_args()
    guarded(run if chosen.what == "run" else grade, chosen)
