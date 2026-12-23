"""Do mo hinh trong nha qua Ollama (buoc 3 cua PIS 2.0). Chi dung thu vien chuan cua Python.

  python experiment/spike.py slip               ty le phieu dung, tren bo cau chinh prompt
  python experiment/spike.py slip --official    ty le phieu dung, tren 30 cau cham diem (chi khi da khoa)
  python experiment/spike.py search             tim bang cau goc hay bang tu khoa 4B viet lai thi dung hon
  python experiment/spike.py speed              toc do, VRAM, chay chung voi bge-m3, ngu canh qua dai

So voi Claude: blind.py. Cach dung va cach doc ket qua: README.md, muc "Do thu".
"""
import argparse
import atexit
import json
import re
import subprocess
import sys
import time
import urllib.error
import urllib.request
from datetime import date, datetime, timedelta
from itertools import permutations
from statistics import median

from check import HERE, PERIODS, WAITING, errors, memories, strip_marks, test, tuning, work

OLLAMA = "http://127.0.0.1:11434"
MODELS = ["qwen3:4b-instruct", "qwen3.5:4b"]  # khong dung qwen3:4b: do la ban chi chay o che do suy nghi
EMBED = "bge-m3:latest"
# Khoa phien ban: khac mot cho la so do khong so duoc voi nhau nua (SRS H7)
EXPECTED = {"ollama": "0.40.24", "qwen3:4b-instruct": "0edcdef34593", "qwen3.5:4b": "d8b0f5e9760c", EMBED: "790764642607"}
NUM_CTX = 4096  # moi loi goi cua mot mo hinh phai cung num_ctx, khac di thi Ollama nap lai mo hinh
NOW = date.fromisoformat(work["now"][:10])
PROJECTS = [p["name"] for p in work["projects"]]
VERSIONS = {"text": "có dấu", "plain": "không dấu"}
RESULTS = HERE / "results"
ANSWER_PROMPT = ("Trả lời câu hỏi chỉ bằng các đoạn được cho, một hoặc hai câu. "
                 "Các đoạn thiếu điều được hỏi thì trả lời đúng câu: Không biết: PIS chưa có dữ liệu này")
opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))


# ---------- Ollama ----------
def call(path, body=None, timeout=900):
    data = None if body is None else json.dumps(body).encode()
    return opener.open(urllib.request.Request(OLLAMA + path, data, {"Content-Type": "application/json"}), timeout=timeout)


def ask_json(path, body=None, timeout=900):
    with call(path, body, timeout) as response:
        return json.load(response)


def connect(names):
    """Mo duong ham neu chua co, roi kiem dung phien ban Ollama va dung mo hinh."""
    def version():
        try:
            return ask_json("/api/version", timeout=3)["version"]
        except (OSError, ValueError):
            return None

    found = version()
    if not found:
        print("Đang mở đường hầm tới máy ảo (ssh pis)...", flush=True)
        tunnel = subprocess.Popen(["ssh", "-N", "-L", "11434:10.0.0.1:11434", "pis"])
        atexit.register(tunnel.terminate)
        for _ in range(60):
            time.sleep(1)
            found = version()
            if found or tunnel.poll() is not None:
                break
    if not found:
        sys.exit("Không gọi được Ollama. Kiểm tra: máy bàn đang bật và đã đăng nhập Windows, Ollama đang chạy (bấm Bat AI), lệnh ssh pis vào được.")
    actual = {"ollama": found, **{m["name"]: m["digest"][:12] for m in ask_json("/api/tags")["models"]}}
    for name in ["ollama", *names]:
        if name not in actual:
            sys.exit("Chưa có mô hình %s. Chạy trên máy bàn: ollama pull %s" % (name, name))
        if actual[name] != EXPECTED[name]:
            sys.exit("%s đã đổi bản: đang là %s, bản đã chốt là %s. Số đo sẽ không so được với nhau." % (name, actual[name], EXPECTED[name]))
    return {name: actual[name] for name in ["ollama", *names]}


def chat(model, messages, limit, ctx=NUM_CTX, think=False, schema=None, options=None):
    """Mot loi goi 4B theo luat H7. Tra ve chu, thoi gian toi chu dau tien va so token."""
    body = {"model": model, "messages": messages, "think": think, "truncate": False, "keep_alive": "1m",
            "options": {"num_ctx": ctx, "num_predict": limit, **(options or {})}}
    if schema:
        body["format"] = schema
    start, first, text, part = time.perf_counter(), None, "", {}
    with call("/api/chat", body) as response:
        for line in response:
            part = json.loads(line)
            if "error" in part:
                raise RuntimeError(part["error"])
            piece = part["message"].get("content") or ""
            if piece and first is None:
                first = time.perf_counter() - start
            text += piece
    speed = part["eval_count"] / (part["eval_duration"] / 1e9) if part.get("eval_duration") else 0
    return {"text": text, "first": first, "seconds": time.perf_counter() - start, "tokens_in": part.get("prompt_eval_count", 0),
            "tokens_out": part.get("eval_count", 0), "tokens_per_second": speed, "cut": part.get("done_reason") == "length"}


def embed(texts, on_cpu=False):
    """Tren CPU thi nam san trong RAM (30 phut la du cho mot lan do): khong ton VRAM nen khong phai nhuong cho game."""
    options, vectors = {"num_ctx": 1024, **({"num_gpu": 0} if on_cpu else {})}, []
    for i in range(0, len(texts), 30):
        body = {"model": EMBED, "input": texts[i:i + 30], "truncate": False, "keep_alive": "30m" if on_cpu else "1m", "options": options}
        vectors += ask_json("/api/embed", body)["embeddings"]
    return vectors


def loaded():
    return {m["name"]: m for m in ask_json("/api/ps")["models"]}


def unload(keep=None):
    """Go moi mo hinh, tru mo hinh keep."""
    for name in loaded():
        if name != keep:
            ask_json("/api/generate", {"model": name, "keep_alive": 0})
    for _ in range(60):
        if not set(loaded()) - {keep}:
            return
        time.sleep(0.5)
    sys.exit("Ollama không chịu gỡ mô hình khỏi card.")


# ---------- Phieu (SRS H1 den H3) ----------
def slip_schema():
    names = [p for p in PERIODS if p]
    period, project, words = {"enum": sorted(names) + [None]}, {"enum": PROJECTS + [None]}, {"type": "string"}

    def shape(fn, **fields):
        return {"type": "object", "properties": {"fn": {"const": fn}, **fields}, "required": ["fn", *fields], "additionalProperties": False}

    shapes = [shape("TODAY"), shape("STATS", period=period), shape("STATS", date=words), shape("AGENDA", period=period, project=project),
              shape("AGENDA", date=words, project=project), shape("TASKS", project=project), shape("SEARCH", keyword=words), shape("NONE")]
    return {"type": "object", "properties": {"calls": {"type": "array", "items": {"anyOf": shapes}, "minItems": 1, "maxItems": 2}},
            "required": ["calls"], "additionalProperties": False}


def slip_messages(question):
    def full(example):  # vi du trong prompt phai dung khuon, ke ca truong de trong
        fields = {"STATS": ["period"], "AGENDA": ["period", "project"], "TASKS": ["project"], "SEARCH": ["keyword"]}.get(example["fn"], [])
        if "date" in example:
            fields = ["date", *fields[1:]]
        return {"fn": example["fn"], **{f: example.get(f) for f in fields}}

    messages = [{"role": "system", "content": (HERE / "prompts/slip.txt").read_text(encoding="utf-8").replace("{projects}", ", ".join(PROJECTS))}]
    for example in tuning["slipExamples"]:
        slip = json.dumps({"calls": [full(c) for c in example["calls"]]}, ensure_ascii=False)
        messages += [{"role": "user", "content": example["question"]}, {"role": "assistant", "content": slip}]
    return messages + [{"role": "user", "content": question}]


def fill(model, question, seed=1):
    """Nho 4B dien mot phieu."""
    reply = chat(model, slip_messages(question), 200, schema=slip_schema(), options={"temperature": 0, "seed": seed})
    try:
        reply["calls"] = json.loads(reply["text"])["calls"]
    except ValueError:
        reply["calls"] = []  # sai khuon thi Java coi nhu NONE (H1)
    return reply


def read_date(words):
    """Doi chu chi ngay ra ngay that, nhu Java se lam (SRS H3). Khong hieu thi tra None."""
    text = " " + strip_marks(words or "") + " "
    found = re.search(r"(\d{1,2})\s*(?:[/.-]|thang)\s*(\d{1,2})(?:\s*(?:[/.-]|nam)\s*(\d{4}))?", text)
    if found:
        day, month, year = int(found[1]), int(found[2]), found[3]
        options = []
        for y in [int(year)] if year else [NOW.year - 1, NOW.year, NOW.year + 1]:
            try:
                options.append(date(y, month, day))
            except ValueError:
                pass
        return min(options, key=lambda d: abs(d - NOW), default=None)
    found = re.search(r"\b(?:thu|t)\s*(hai|ba|tu|nam|sau|bay|[2-7])\b|\b(chu nhat|cn)\b", text)
    if found:
        weekday = 6 if found[2] else {"hai": 0, "ba": 1, "tu": 2, "nam": 3, "sau": 4, "bay": 5}.get(found[1], int(found[1]) - 2 if found[1].isdigit() else 0)
        monday, rest = NOW - timedelta(NOW.weekday()), text[found.end():]
        if re.search(r"tuan (sau|toi)", rest):
            return monday + timedelta(7 + weekday)
        if re.search(r"tuan (truoc|trc|roi)", rest):
            return monday + timedelta(weekday - 7)
        if "tuan nay" in rest:
            return monday + timedelta(weekday)
        if re.search(r"vua|truoc|trc|roi|qua", rest):
            return NOW - timedelta((NOW.weekday() - weekday - 1) % 7 + 1)
        return NOW + timedelta((weekday - NOW.weekday()) % 7)
    for pattern, days in ((r"hom kia", -2), (r"hom qua|hqua|toi qua|dem qua", -1), (r"ngay kia|ngay mot", 2), (r"\bmai\b", 1), (r"\b(hom|bua|sang|trua|chieu|toi|dem) nay\b|\bhnay\b", 0)):
        if re.search(pattern, text):
            return NOW + timedelta(days)
    return None


def when(period, words=None):
    """Hai phieu ra cung mot ngay thi la mot: TOMORROW va 'mai' nhu nhau."""
    if words:
        return read_date(words) or "không hiểu"
    return {"YESTERDAY": NOW - timedelta(1), "TODAY": NOW, "TOMORROW": NOW + timedelta(1)}.get(period, period)


def same_call(got, wanted):
    fn = got.get("fn")
    if fn not in wanted["fn"]:
        return False
    if fn in ("STATS", "AGENDA"):
        allowed = [date.fromisoformat(wanted["date"])] if "date" in wanted else [when(p) for p in wanted.get("period", [None])]
        if when(got.get("period"), got.get("date")) not in allowed:
            return False
    return fn not in ("AGENDA", "TASKS") or got.get("project") in wanted.get("project", [None])


def slip_ok(calls, slips):
    return any(len(calls) == len(slip) and any(all(map(same_call, order, slip)) for order in permutations(calls)) for slip in slips)


def show(calls):
    return " + ".join(" ".join([c.get("fn", "?")] + ["%s=%s" % (k, v) for k, v in c.items() if k not in ("fn", "keyword") and v]) for c in calls) or "(sai khuôn)"


def slip(args):
    questions, name, commit = tuning["slipQuestions"], "tuning", None
    if args.official:
        questions, name, commit = test, "official", locked_commit()
    models = [args.model] if args.model else MODELS
    questions, runs = questions[:args.max], args.runs or (3 if args.official else 1)
    env, answers = connect(models), []
    for model in models:
        fill(model, "xin chào")  # nap san mo hinh, khong tinh gio
        for index, q in enumerate(questions, 1):
            print("\r%s: câu %d/%d " % (model, index, len(questions)), end="", flush=True)
            for version in VERSIONS:
                for run in range(1, runs + 1):
                    reply = fill(model, q[version], run)
                    answers.append({"model": model, "version": version, "id": q["id"], "run": run, "ok": slip_ok(reply["calls"], q["slips"]), **reply})
        print()

    def of(model, version, q):
        return [a for a in answers if (a["model"], a["version"], a["id"]) == (model, version, q["id"])]

    def right(model, version, group):  # mot cau la dung khi dung qua nua so lan chay
        return [q for q in group if sum(a["ok"] for a in of(model, version, q)) * 2 > runs]

    lines = ["Phiếu, bộ %s: %d câu, mỗi bản chạy %d lần" % ("chấm điểm" if args.official else "chỉnh prompt", len(questions), runs), "",
             "| Mô hình | Có dấu | Không dấu | Câu đổi ý giữa các lần | Giây mỗi phiếu | Token vào |", "|---|---|---|---|---|---|"]
    for model in models:
        mine = [a for a in answers if a["model"] == model]
        changed = sum(len({show(a["calls"]) for a in of(model, version, q)}) > 1 for q in questions for version in VERSIONS)
        lines.append("| %s | %d/%d | %d/%d | %d | %.1f | %d |" % (
            model, len(right(model, "text", questions)), len(questions), len(right(model, "plain", questions)), len(questions),
            changed, median(a["seconds"] for a in mine), median(a["tokens_in"] for a in mine)))
    if args.official:
        types = list(dict.fromkeys(q["type"] for q in questions))
        lines += ["", "| Mô hình | Bản | %s |" % " | ".join(types), "|---|---|" + "---|" * len(types)]
        for model in models:
            for version, label in VERSIONS.items():
                cells = []
                for kind in types:
                    group = [q for q in questions if q["type"] == kind]
                    cells.append("%d/%d" % (len(right(model, version, group)), len(group)))
                lines.append("| %s | %s | %s |" % (model, label, " | ".join(cells)))
    else:  # chi liet ke cau sai cua bo chinh prompt. Nhin tung cau cua bo cham diem roi sua prompt la lo de
        for model in models:
            lines += ["", "Câu sai của %s:" % model]
            for q in questions:
                for version in VERSIONS:
                    if not right(model, version, [q]):
                        lines.append("- %s \"%s\" → %s" % (q["id"], q[version], show(of(model, version, q)[0]["calls"])))
    save("slip-" + name, {"commit": commit, "env": env, "runs": runs, "prompt": slip_messages(""), "schema": slip_schema(), "answers": answers}, lines)


# ---------- Cach tim ----------
def nearest(queries, vectors, count=5):
    """Nhieu cau tim thi xen ke: moi cau lan luot dua ra doan gan nhat cua minh, de mot cau tim lac de khong chiem het cho."""
    ranked = [sorted(range(len(vectors)), key=lambda i: -sum(a * b for a, b in zip(query, vectors[i]))) for query in queries]
    return list(dict.fromkeys(i for same_rank in zip(*ranked) for i in same_rank))[:count]


def search(args):
    """SEARCH tim bang gi thi dung hon? Lenh slip khong cham tu khoa nen phai do rieng: 20 cau chon nguong co dap an, tim trong moi nguon cua H5."""
    models = [args.model] if args.model else MODELS
    env, keys, chosen = connect([*models, EMBED]), {}, {}
    questions = [q for q in tuning["threshold"] if q["relevant"]][:args.max]
    for model in models:
        for index, q in enumerate(questions, 1):
            print("\r%s: câu %d/%d " % (model, index, len(questions)), end="", flush=True)
            for version in VERSIONS:
                calls = fill(model, q[version])["calls"]
                chosen[model, version, q["id"]] = show(calls)
                keys[model, version, q["id"]] = [c["keyword"] for c in calls if c["fn"] == "SEARCH" and c["keyword"].strip()]
        print()

    sources = {"memory:%d" % m["id"]: m["text"] for m in memories}
    for kind in ("task", "event"):
        sources.update({"%s:%d" % (kind, x["id"]): ". ".join(filter(None, [x["title"], x.get("description")])) for x in work[kind + "s"]})
    ids, vectors = list(sources), embed(list(sources.values()))
    texts = sorted({q[v] for q in questions for v in VERSIONS} | {k for found in keys.values() for k in found})
    vector = dict(zip(texts, embed(texts)))

    ways, rows, missed = ["câu gốc", "từ khóa", "cả hai"], [], []
    lines = ["Tìm đúng đoạn trong 5 đoạn đầu: %d câu có đáp án, tìm trong %d đoạn. Mỗi ô: có dấu / không dấu." % (len(questions), len(ids)), "",
             "| Mô hình | Chọn đúng hàm SEARCH | Tìm bằng câu gốc | Tìm bằng từ khóa 4B viết | Tìm bằng cả hai |", "|---|---|---|---|---|"]
    for model in models:
        missed += ["", "Câu có chỗ hụt của %s:" % model]
        for version in VERSIONS:
            for q in questions:
                words = keys[model, version, q["id"]]
                row = {"model": model, "version": version, "id": q["id"], "calls": chosen[model, version, q["id"]], "keywords": words, "SEARCH": bool(words)}
                for way, tried in zip(ways, ([q[version]], words, [q[version], *words])):  # khong chon SEARCH thi khong co lan tim nao
                    row[way] = bool(words) and any(ids[i] in q["relevant"] for i in nearest([vector[t] for t in tried], vectors))
                rows.append(row)
                if not words:
                    missed.append('- %s "%s" → %s' % (q["id"], q[version], row["calls"]))
                elif not all(row[way] for way in ways):
                    marks = ", ".join("%s %s" % (way, "đúng" if row[way] else "hụt") for way in ways)
                    missed.append('- %s "%s" → "%s": %s' % (q["id"], q[version], "; ".join(words), marks))
        cells = [" / ".join(str(sum(r[key] for r in rows if (r["model"], r["version"]) == (model, version))) for version in VERSIONS) for key in ("SEARCH", *ways)]
        lines.append("| %s | %s |" % (model, " | ".join(cells)))
    save("search", {"env": env, "prompt": slip_messages(""), "rows": rows}, lines + missed)


# ---------- Toc do ----------
def one_question(model, question, vectors, on_cpu):
    """Ca duong di cua mot cau can tim: dien phieu, tim, viet cau tra loi."""
    start = time.perf_counter()
    paper = fill(model, question)
    slip_seconds = time.perf_counter() - start
    passages = [memories[i]["text"] for i in nearest(embed([question], on_cpu), vectors)]
    after_embed = loaded()
    before_answer = time.perf_counter() - start
    messages = [{"role": "system", "content": ANSWER_PROMPT}, {"role": "user", "content": "Các đoạn:\n- %s\n\nCâu hỏi: %s" % ("\n- ".join(passages), question)}]
    answer = chat(model, messages, 200, options={"temperature": 0})
    after_answer = loaded()
    return {"question": question, "slip": slip_seconds, "embed": before_answer - slip_seconds, "first": before_answer + (answer["first"] or answer["seconds"]),
            "done": time.perf_counter() - start, "tokens_per_second": answer["tokens_per_second"] or paper["tokens_per_second"], "answer": answer["text"],
            "kept": model in after_embed and EMBED in after_answer,
            "memory": {n: [m["size"], m["size_vram"]] for n, m in {**after_embed, **after_answer}.items()}}


def speed(args):
    models = [args.model] if args.model else MODELS
    env = connect([*models, EMBED])
    vectors = embed([m["text"] for m in memories])
    questions = [q["text"] for q in tuning["threshold"] if q["relevant"] and q["relevant"][0].startswith("memory")][:9]
    report, slow = {"env": env, "rows": [], "too_long": {}}, []
    lines = ["Tốc độ và VRAM. \"Vừa nghỉ\": mô hình phải nạp lại vào card. \"Đang thức\": mô hình còn nằm trong card.",
             "\"CPU, nằm sẵn\": bge-m3 chạy bằng CPU và luôn ở trong RAM, chỉ 4B phải nạp lại.", "",
             "| Mô hình | bge-m3 chạy trên | Câu số liệu: vừa nghỉ / đang thức | Câu cần tìm, chữ đầu tiên: vừa nghỉ / đang thức | VRAM 4B / bge-m3 | 4B nằm trên card | Ở chung không gỡ nhau | Token mỗi giây |",
             "|---|---|---|---|---|---|---|---|"]
    for model in models:
        for on_cpu, place in ((False, "card"), (True, "CPU, nằm sẵn")):
            unload()
            if on_cpu:
                embed(["nạp sẵn"], on_cpu)
            cold, warm = [], []
            for turn in range(3):
                print("\r%s, bge-m3 trên %s: lượt %d/3 " % (model, place, turn + 1), end="", flush=True)
                unload(EMBED if on_cpu else None)
                cold.append(one_question(model, questions[turn * 3], vectors, on_cpu))
                warm += [one_question(model, questions[turn * 3 + n], vectors, on_cpu) for n in (1, 2)]
            print()
            report["rows"].append({"model": model, "embed_on_cpu": on_cpu, "cold": cold, "warm": warm})
            size, vram = warm[-1]["memory"].get(model, [1, 0])
            embed_vram = warm[-1]["memory"].get(EMBED, [0, 0])[1]
            first = median(r["first"] for r in cold)
            if first > 10:
                slow.append("%s với bge-m3 trên %s" % (model, place))
            lines.append("| %s | %s | %.1f / %.1f giây | %.1f / %.1f giây | %.1f / %.1f GB | %d%% | %s | %.0f |" % (
                model, place, median(r["slip"] for r in cold), median(r["slip"] for r in warm), first, median(r["first"] for r in warm),
                vram / 1e9, embed_vram / 1e9, round(100 * vram / size), "Có" if all(r["kept"] for r in cold + warm) else "KHÔNG", median(r["tokens_per_second"] for r in warm)))
        try:
            chat(model, [{"role": "user", "content": "Đoạn này cố ý dài hơn mức cho phép. " * 1500}], 10)
            report["too_long"][model] = None
        except urllib.error.HTTPError as error:
            report["too_long"][model] = json.loads(error.read())["error"]
    lines += ["", "Bắt đầu trả lời trong 10 giây kể cả khi vừa nghỉ (NFR-02): " + ("KHÔNG đạt ở " + "; ".join(slow) if slow else "đạt ở mọi dòng")]
    lines += ["Ngữ cảnh quá dài, %s: %s" % (m, "đạt, Ollama báo lỗi" if e else "KHÔNG đạt, Ollama vẫn trả lời") for m, e in report["too_long"].items()]
    unload()  # tra RAM va VRAM cho may ban
    save("speed", report, lines)


# ---------- Chung ----------
def locked_commit():
    """Bo cau hoi phai khoa bang commit truoc khi do chinh thuc (README, muc Luat khoa)."""
    def git(*command):
        return subprocess.run(["git", *command], cwd=HERE, capture_output=True, text=True, check=True).stdout.strip()

    waiting = [q["id"] for q in test if q["writer"] == WAITING]
    if errors or waiting:
        sys.exit("Chưa khóa bộ câu hỏi, nên chưa đo chính thức được. Xem: python experiment/check.py")
    if git("status", "--porcelain", "--", "data", "questions"):
        sys.exit("data/ hoặc questions/ còn thay đổi chưa commit. Khóa bằng một commit rồi mới đo.")
    return git("rev-parse", "HEAD")


def save(name, report, lines):
    RESULTS.mkdir(exist_ok=True)
    path = RESULTS / ("%s-%s" % (name, datetime.now().strftime("%Y%m%d-%H%M%S")))
    path.with_suffix(".json").write_text(json.dumps(report, ensure_ascii=False, indent=1), encoding="utf-8")
    path.with_suffix(".md").write_text("\n".join(lines) + "\n", encoding="utf-8")
    print("\n" + "\n".join(lines) + "\n\nĐã lưu: %s.md và .json" % path)


def guarded(action, args):
    """Chay mot lenh, doi loi mang thanh cau doc duoc."""
    try:
        action(args)
    except urllib.error.HTTPError as error:
        sys.exit("\nOllama từ chối: %s" % error.read().decode())
    except (urllib.error.URLError, ConnectionError, TimeoutError) as error:
        sys.exit("\nMất kết nối giữa chừng (%s). Xem Ollama và đường hầm còn chạy không, rồi chạy lại." % error)


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    parser = argparse.ArgumentParser(description="Đo mô hình trong nhà (bước 3 của PIS 2.0)")
    parser.add_argument("what", choices=["slip", "search", "speed"])
    parser.add_argument("--official", action="store_true", help="slip: dùng 30 câu chấm điểm")
    parser.add_argument("--model", choices=MODELS, help="chỉ đo một mô hình")
    parser.add_argument("--runs", type=int, help="slip: số lần chạy mỗi câu (mặc định 3 khi chấm điểm, 1 khi chỉnh prompt)")
    parser.add_argument("--max", type=int, help="slip, search: chỉ chạy bấy nhiêu câu đầu (dùng khi thử lúc đang chơi game)")
    chosen = parser.parse_args()
    guarded({"slip": slip, "search": search, "speed": speed}[chosen.what], chosen)
