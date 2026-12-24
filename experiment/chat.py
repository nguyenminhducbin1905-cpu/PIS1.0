"""Hoi thang tro ly cua PIS dang chay: ban that co dung nhu luc do bang spike.py khong (cong cua buoc 6).

  python experiment/chat.py

Can san: pis_exp da nap du lieu, backend chay profile exp va worker dang bat (README.md, muc "Nap vao PIS"). Chi dem,
khong ghi cau nao sai, vi day la cau cham diem.
"""
import json
import sys
import time
import urllib.error
import urllib.request
from statistics import median

from check import test, work
from spike import MODELS, VERSIONS, connect, locked_commit, opener, save, slip_ok

PIS = "http://127.0.0.1:8080"
ACCOUNT = {"username": "exp", "password": "exp"}  # application-exp.properties
NO_DATE = "(câu hỏi không nói ngày)"  # tro ly ghi vay khi tu lay khoang ngay mac dinh


def api(path, body=None, token=None):
    headers = {"Content-Type": "application/json", **({"Authorization": "Bearer " + token} if token else {})}
    request = urllib.request.Request(PIS + path, None if body is None else json.dumps(body).encode(), headers)
    with opener.open(request, timeout=60) as response:
        return json.load(response)


def log_in():
    """Chi hoi ban thuc nghiem: tai khoan exp khong co o ban nao khac, va dong ho phai dung o moc cua bo cau hoi."""
    try:
        token = api("/api/auth/login", ACCOUNT)["accessToken"]
        today = api("/api/today", token=token)["today"]
    except urllib.error.HTTPError as error:
        sys.exit("PIS đang chạy không phải bản thực nghiệm (lỗi %d). Chạy lại backend với profile exp." % error.code)
    except urllib.error.URLError:
        sys.exit("Không gọi được PIS ở %s. Chạy backend với profile exp trước." % PIS)
    if today != work["now"][:10]:
        sys.exit("Đồng hồ của PIS đang ở %s, phải là %s." % (today, work["now"][:10]))
    return token


def slip_of(answers):
    """Cau tra loi cua tro ly, doi ve dang phieu cua spike.py de cham bang cung mot luat."""
    return [{"fn": answer.get("fn"), "project": answer.get("projectName"),
             "time": None if NO_DATE in answer.get("understood", "") else [answer.get("from"), answer.get("to")]}
            for answer in answers]


def has_facts(answers, facts):
    text = "\n".join(answer["text"] for answer in answers).lower()
    return all(any(word.lower() in text for word in fact["any"]) for fact in facts)


def main():
    commit, env, token = locked_commit(), connect(MODELS[:1]), log_in()
    questions = [q for q in test if q["type"] == "WORK"]
    rows = []
    for version in VERSIONS:
        for q in questions:
            start = time.perf_counter()
            try:
                answers = api("/api/ai/chat", {"question": q[version]}, token)["answers"]
            except urllib.error.HTTPError as error:
                sys.exit("Trợ lý không trả lời được: %s. Xem worker và Ollama còn chạy không."
                         % json.load(error).get("code", error.code))
            rows.append({"id": q["id"], "version": version, "seconds": time.perf_counter() - start, "answers": answers,
                         "ok": slip_ok(slip_of(answers), q["slips"]) and has_facts(answers, q["facts"])})
    right = {version: sum(row["ok"] for row in rows if row["version"] == version) for version in VERSIONS}
    seconds = [row["seconds"] for row in rows]
    save("chat-work", {"commit": commit, "env": env, "rows": rows}, [
        "Hỏi thẳng trợ lý của PIS %d câu cần dữ liệu công việc. Đúng là phiếu đúng và câu trả lời có đủ ý bắt buộc." % len(questions),
        "",
        *("* %s: %d trên %d" % (VERSIONS[version].capitalize(), right[version], len(questions)) for version in VERSIONS),
        "* Thời gian mỗi câu: ở giữa %.1f giây, lâu nhất %.1f giây" % (median(seconds), max(seconds)),
        "",
        "Cổng của bước 6 (không thấp hơn kết quả đo thử, %d trên %d ở cả hai bản): %s"
        % (len(questions), len(questions), "ĐẠT" if min(right.values()) == len(questions) else "CHƯA ĐẠT"),
    ])


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    main()
