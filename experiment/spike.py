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
import subprocess
import sys
import time
import urllib.error
import urllib.request
from datetime import datetime
from itertools import permutations
from statistics import median

from check import HERE, NOW, WAITING, errors, fresh, memories, sources, spans, test, tuning, work
from reader import asks, expand, read_times

sys.path.append(str(HERE.parent / "worker"))
from app import slip as worker_slip  # noqa: E402  goi thang ma cua worker, nen cai duoc do la cai PIS dang chay

OLLAMA = "http://127.0.0.1:11434"
MODELS = ["qwen3:4b-instruct", "qwen3.5:4b"]  # khong dung qwen3:4b: do la ban chi chay o che do suy nghi
EMBED = "bge-m3:latest"
# Khoa phien ban: khac mot cho la so do khong so duoc voi nhau nua (SRS H7)
EXPECTED = {"ollama": "0.40.24", "qwen3:4b-instruct": "0edcdef34593", "qwen3.5:4b": "d8b0f5e9760c", EMBED: "790764642607"}
NUM_CTX = 4096  # moi loi goi cua mot mo hinh phai cung num_ctx, khac di thi Ollama nap lai mo hinh
PROJECTS = [p["name"] for p in work["projects"]]
VERSIONS = {"text": "có dấu", "plain": "không dấu"}
RESULTS = HERE / "results"
PAUSE = 20  # giay cho truoc khi hoi lai mot cau vi mat ket noi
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
        # ServerAliveInterval: mang rot thi ssh tu thoat sau 45 giay thay vi treo, luc do moi mo lai duoc duong ham moi
        tunnel = subprocess.Popen(["ssh", "-N", "-o", "ServerAliveInterval=15", "-L", "11434:10.0.0.1:11434", "pis"])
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
def with_time(calls, question):
    """Java dien khoang ngay doc duoc trong cau hoi vao cac loi goi can thoi gian, theo thu tu."""
    if not any(call["fn"] in ("STATS", "AGENDA") for call in calls):
        other_days = [span for span in read_times(question, NOW)[:1] if not span[0] <= NOW <= span[1]]
        for call in calls:
            if call["fn"] == "TODAY" and other_days:  # 'Mai mình học gì' ma 4B chon TODAY
                call.update(fn="AGENDA", project=None)
    timed = 0
    for index, call in enumerate(calls):
        if call["fn"] in ("STATS", "AGENDA"):
            found = read_times(question, NOW, past=call["fn"] == "STATS")
            place = index if len(found) >= len(calls) else min(timed, len(found) - 1)
            call["time"] = [day.isoformat() for day in found[place]] if found else None
            timed += 1
    return calls


def fill(model, question, seed=1):
    """Java viet du chu viet tat, 4B chon ham, Java dien thoi gian."""
    question = expand(question)
    reply = chat(model, worker_slip.messages(question, PROJECTS), worker_slip.LONGEST_SLIP, schema=worker_slip.schema(PROJECTS),
                 options={"temperature": 0, "seed": seed})
    try:
        reply["calls"] = with_time(json.loads(reply["text"])["calls"], question)
    except ValueError:
        reply["calls"] = []  # sai khuon thi Java coi nhu NONE (H1)
    return reply


def same_call(got, wanted):
    fn = got["fn"]
    return (fn in wanted["fn"] and (fn not in ("STATS", "AGENDA") or got["time"] in spans(wanted))
            and (fn not in ("AGENDA", "TASKS") or got["project"] in wanted.get("project", [None])))


def slip_ok(calls, slips):
    return any(len(calls) == len(slip) and any(all(map(same_call, order, slip)) for order in permutations(calls)) for slip in slips)


def show(calls):
    """AGENDA 14/12-20/12 project=Nhà trọ + SEARCH"""
    def one(call):
        time_span = call.get("time") and "-".join(dict.fromkeys("/".join(reversed(day[5:].split("-"))) for day in call["time"]))
        return " ".join(filter(None, [call["fn"], time_span, call.get("project") and "project=" + call["project"]]))
    return " + ".join(map(one, calls)) or "(sai khuôn)"


def one_by_one(model, question, usual, seed=1):
    """Cach da chon cho cau hai y (README, muc Cau hoi hai y): Java cat cau, hoi 4B tung y. usual la phieu khi hoi ca cau.
    parts, chi co khi ghep: ve cau hoi cua tung loi goi."""
    asked = asks(expand(question))
    if len(asked) == 1:
        return usual
    each = [fill(model, part, seed) for part in asked]
    calls, parts = [call for reply in each for call in reply["calls"]], [part for part, reply in zip(asked, each) for _ in reply["calls"]]
    chosen, texts, seconds = [call["fn"] for call in calls], [reply["text"] for reply in each], sum(reply["seconds"] for reply in each)
    # Chi ghep khi mot y ra SEARCH va y kia ra du lieu cong viec. Con lai, ke ca khi mot y khong dien duoc, dung phieu cua ca cau
    if len(chosen) == 2 and chosen.count("SEARCH") == 1 and "NONE" not in chosen:
        return {**usual, "calls": calls, "parts": parts, "text": texts, "seconds": seconds}
    return {**usual, "text": texts, "seconds": seconds + usual["seconds"]}


def slip(args):
    """Ty le phieu dung cua hai cach: hoi ca cau (cach cu) va cat cau hai y (cach moi)."""
    if args.official:
        commit, name, runs = locked_commit(), "official", args.runs or 3
        double, single = [[q for q in fresh if len(q["slips"][0]) == size] for size in (2, 1)]
        groups = {"%d câu hai ý mới" % len(double): double, "%d câu nhiều vế mới" % len(single): single, "%d câu chính thức" % len(test): test}
    else:
        commit, name, runs, groups = None, "tuning", args.runs or 1, {"câu luyện": tuning["slipQuestions"]}
    groups = {title: group[:args.max] for title, group in groups.items()}
    models, questions = [args.model] if args.model else MODELS, [q for group in groups.values() for q in group]
    env, answers = connect([*models, EMBED] if args.official else models), []
    for model in models:
        fill(model, "xin chào")  # nap san mo hinh, khong tinh gio
        for index, q in enumerate(questions, 1):
            print("\r%s: câu %d/%d " % (model, index, len(questions)), end="", flush=True)
            for version in VERSIONS:
                for run in range(1, runs + 1):
                    usual = fill(model, q[version], run)
                    for way, reply in (("cũ", usual), ("mới", one_by_one(model, q[version], usual, run))):
                        answers.append({"model": model, "version": version, "id": q["id"], "run": run, "way": way, "ok": slip_ok(reply["calls"], q["slips"]), **reply})
        print()
    if args.official:
        mark_found(answers, questions)

    def of(model, way, version, q):
        return [a for a in answers if (a["model"], a["way"], a["version"], a["id"]) == (model, way, version, q["id"])]

    def right(model, way, version, group, column="ok"):  # mot cau la dung khi dung qua nua so lan chay
        return [q for q in group if sum(a[column] for a in of(model, way, version, q)) * 2 > runs]

    def cell(model, way, group, column="ok"):
        return "%s trên %d" % (" / ".join(str(len(right(model, way, version, group, column))) for version in VERSIONS), len(group))

    def table(columns):
        """columns: ten cot -> (nhom cau, cot diem)."""
        rows = ["| Mô hình | Cách | %s |" % " | ".join(columns), "|---|---|" + "---|" * len(columns)]
        return rows + ["| %s | %s | %s |" % (model, way, " | ".join(cell(model, way, *column) for column in columns.values())) for model in models for way in ("cũ", "mới")]

    lines = ["Phiếu đúng, mỗi bản chạy %d lần. Mỗi ô: có dấu / không dấu. Cách cũ hỏi 4B cả câu, cách mới cắt câu hai ý rồi hỏi từng ý." % runs, ""]
    columns = {}
    for title, group in groups.items():
        columns[title] = (group, "ok")
        if any(q.get("relevant") for q in group):
            columns[title + ", tìm thấy cả điều cần tìm"] = (group, "right")
    lines += table(columns)
    for model in models:
        mine = [a for a in answers if a["model"] == model]
        changed = sum(len({show(a["calls"]) for a in of(model, way, version, q)}) > 1 for way in ("cũ", "mới") for q in questions for version in VERSIONS)
        cut = [q for q in questions if len(asks(expand(q["text"]))) > 1]
        seconds = [median(a["seconds"] for q in cut for version in VERSIONS for a in of(model, way, version, q)) if cut else 0 for way in ("cũ", "mới")]
        lines += ["", "%s: %.1f giây mỗi phiếu, %d token vào; câu bị cắt mất %.1f giây theo cách cũ, %.1f giây theo cách mới; %d phiếu đổi ý giữa các lần." % (
            model, median(a["seconds"] for a in mine if a["way"] == "cũ"), median(a["tokens_in"] for a in mine), *seconds, changed)]
    if args.official:
        kinds = {}  # 30 cau chinh thuc theo loai cau, roi theo nguoi viet
        for title in (lambda q: q["type"], lambda q: "do %s viết" % q["writer"]):
            for q in test[:args.max]:
                kinds.setdefault(title(q), ([], "ok"))[0].append(q)
        lines += ["", "%d câu chính thức theo loại và theo người viết:" % len(test), "", *table(kinds)]
    else:  # chi liet ke cau sai cua bo luyen. Nhin tung cau cua bo cham diem roi sua prompt la lo de
        for model in models:
            lines += ["", "Câu sai của %s theo cách mới:" % model]
            for q in questions:
                for version in VERSIONS:
                    if not right(model, "mới", version, [q]):
                        lines.append("- %s \"%s\" → %s" % (q["id"], q[version], show(of(model, "mới", version, q)[0]["calls"])))
    save("slip-" + name, {"commit": commit, "env": env, "runs": runs, "prompt": worker_slip.messages("", PROJECTS), "schema": worker_slip.schema(PROJECTS), "answers": answers}, lines)


# ---------- Cach tim ----------
def nearest(queries, vectors, count=5):
    """Nhieu cau tim thi xen ke: moi cau lan luot dua ra doan gan nhat cua minh, de mot cau tim lac de khong chiem het cho."""
    ranked = [sorted(range(len(vectors)), key=lambda i: -sum(a * b for a, b in zip(query, vectors[i]))) for query in queries]
    return list(dict.fromkeys(i for same_rank in zip(*ranked) for i in same_rank))[:count]


def keywords(calls):
    return [call["keyword"] for call in calls if call["fn"] == "SEARCH" and call["keyword"].strip()]


def mark_found(rows, questions):
    """found: cau co `relevant` thi doan do phai nam trong 5 doan dau, tim bang tu khoa 4B viet. right: phieu dung va tim thay."""
    ids, vectors = list(sources()), embed(list(sources().values()))
    texts = sorted({word for row in rows for word in keywords(row["calls"])})
    vector, relevant = dict(zip(texts, embed(texts))), {q["id"]: q.get("relevant") for q in questions}
    for row in rows:
        near = nearest([vector[word] for word in keywords(row["calls"])], vectors) if keywords(row["calls"]) else []
        row["found"] = not relevant[row["id"]] or any(ids[i] in relevant[row["id"]] for i in near)
        row["right"] = row["ok"] and row["found"]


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
                keys[model, version, q["id"]] = keywords(calls)
        print()

    ids, vectors = list(sources()), embed(list(sources().values()))
    texts = sorted({expand(q[v]) for q in questions for v in VERSIONS} | {k for found in keys.values() for k in found})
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
                raw = expand(q[version])
                for way, tried in zip(ways, ([raw], words, [raw, *words])):  # khong chon SEARCH thi khong co lan tim nao
                    row[way] = bool(words) and any(ids[i] in q["relevant"] for i in nearest([vector[t] for t in tried], vectors))
                rows.append(row)
                if not words:
                    missed.append('- %s "%s" → %s' % (q["id"], q[version], row["calls"]))
                elif not all(row[way] for way in ways):
                    marks = ", ".join("%s %s" % (way, "đúng" if row[way] else "hụt") for way in ways)
                    missed.append('- %s "%s" → "%s": %s' % (q["id"], q[version], "; ".join(words), marks))
        cells = [" / ".join(str(sum(r[key] for r in rows if (r["model"], r["version"]) == (model, version))) for version in VERSIONS) for key in ("SEARCH", *ways)]
        lines.append("| %s | %s |" % (model, " | ".join(cells)))
    save("search", {"env": env, "prompt": worker_slip.messages("", PROJECTS), "rows": rows}, lines + missed)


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
    if errors or waiting or not fresh:
        sys.exit("Chưa khóa bộ câu hỏi, nên chưa đo chính thức được. Xem: python experiment/check.py")
    if git("status", "--porcelain", "--", ".", ":!results"):
        sys.exit("Thư mục experiment/ còn thay đổi chưa commit. Commit rồi mới đo, để sau này biết số đo ra từ bản nào.")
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
