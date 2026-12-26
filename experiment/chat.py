"""Hoi thang tro ly cua PIS dang chay 30 cau cham diem: cong cua buoc 6 va buoc 7.

  python experiment/chat.py

Can san: pis_exp da nap du lieu, backend chay profile exp va worker dang bat (README.md, muc "Nap vao PIS"). Truoc khi hoi
cong, script dien tap bang vai cau luyen, de chac chan PIS dang chay dung ban moi. May cham bang facts nen day chi la cong de
di tiep; diem trong khoa luan la diem cham tay o buoc 8. Chi dem theo loai cau, khong ghi cau nao sai, vi day la cau cham diem.
"""
import json
import re
import sys
import time
import urllib.error
import urllib.request
from statistics import median

import rag
from check import memories, test, work
from spike import EMBED, PAUSE, VERSIONS, connect, locked_commit, opener, save, slip_ok
from app import ollama  # sau spike, vi spike moi them worker/ vao duong tim

ACCOUNT = {"username": "exp", "password": "exp"}  # application-exp.properties
NO_DATE = "(câu hỏi không nói ngày)"  # tro ly ghi vay khi tu lay khoang ngay mac dinh
UNKNOWN = "Không biết: PIS chưa có dữ liệu này"
UNWRITTEN = "AI chưa kịp viết câu trả lời"  # PIS tim xong roi ma 4B khong viet duoc
KINDS = {"WORK": "Cần dữ liệu công việc", "MEMORY": "Cần Memory", "BOTH": "Cần cả hai", "FAR_TRAP": "Bẫy xa", "NEAR_TRAP": "Bẫy gần"}
PATIENCE = 600  # giay cho PIS doi du lieu vua nap thanh vector, bang CPU may ban
# Luot luyen chi tra loi duoc khi phan do cua PIS la ban moi. Cong chi hoi mot lan, nen hoi nham ban cu la mat luon lan do.
REHEARSAL = {"worker": [("K10", "text"), ("K17", "text"), ("K26", "text"), ("L28", "text")],
             "backend": [("D16", "text"), ("D30", "text"), ("L31", "text"), ("L31", "plain")]}
RESTART = {"worker": "Chạy: docker compose up -d --build worker", "backend": "Tắt cửa sổ backend bằng Ctrl+C, mở lại với profile exp"}


class Pis:
    """Mot ban PIS dang chay o may nay. label: ten moi truong phai co (exp, hay exp-c2), de khong hoi nham ban khac."""

    def __init__(self, label="exp", port=8080):
        self.url, self.label, self.token = "http://127.0.0.1:%d" % port, label, None

    def call(self, path, body=None):
        headers = {"Content-Type": "application/json", **({"Authorization": "Bearer " + self.token} if self.token else {})}
        request = urllib.request.Request(self.url + path, None if body is None else json.dumps(body).encode(), headers)
        with opener.open(request, timeout=60) as response:
            return json.load(response)

    def log_in(self):
        """Chi hoi ban thuc nghiem: tai khoan exp khong co o ban nao khac, va dong ho phai dung o moc cua bo cau hoi."""
        try:
            self.token = self.call("/api/auth/login", ACCOUNT)["accessToken"]
            label, today = self.call("/api/instance")["label"], self.call("/api/today")["today"]
            saved = len(self.call("/api/ai/memories"))
        except urllib.error.HTTPError as error:
            sys.exit("PIS ở %s không phải bản thực nghiệm mới nhất (lỗi %d). Chạy lại backend với profile exp." % (self.url, error.code))
        except urllib.error.URLError:
            sys.exit("Không gọi được bản %s của PIS ở %s. Chạy backend trước, xem README.md." % (self.label, self.url))
        if label != self.label:
            sys.exit("PIS ở %s đang là bản %s, phải là %s. Xem lại profile lúc chạy backend." % (self.url, label, self.label))
        if today != work["now"][:10]:
            sys.exit("Đồng hồ của PIS đang ở %s, phải là %s." % (today, work["now"][:10]))
        if saved != len(memories):
            sys.exit("PIS đang có %d Memory, bộ dữ liệu có %d. Nạp cho đủ (python experiment/seed.py), và xóa Memory thêm tay nếu có." % (saved, len(memories)))

    def wait_for_vectors(self):
        """Hoi khi chua du vector thi so do chi la cua phan tim theo chu."""
        start = time.perf_counter()
        while True:
            progress = self.call("/api/ai/embeddings")
            if progress["ready"] == progress["total"]:
                return
            if time.perf_counter() - start > PATIENCE:
                sys.exit("PIS mới đổi được %(ready)d trên %(total)d mục thành vector. Xem worker và Ollama còn chạy không." % progress)
            print("\rChờ PIS đổi dữ liệu thành vector: %(ready)d trên %(total)d " % progress, end="", flush=True)
            time.sleep(2)

    def ask(self, question):
        """Mat ket noi hay qua gio khong phai la tra loi sai, nen cho roi hoi lai dung cau do. 4B tu viet hong thi hoi lai cung
        hong nhu vay, vi nhiet do 0."""
        for tries in (2, 1, 0):
            try:
                answers = self.call("/api/ai/chat", {"question": question})["answers"]
                if not tries or not any(answer["text"].startswith(UNWRITTEN) for answer in answers):
                    return answers
            except urllib.error.HTTPError as error:
                if not tries:
                    sys.exit("\nTrợ lý không trả lời được: %s. Xem worker và Ollama còn chạy không." % json.load(error).get("code", error.code))
            time.sleep(PAUSE)

    def rehearse(self):
        """Sai mot luot thi bo qua: cung mot cau hoi hai lan, 4B thinh thoang van viet khac di."""
        for part, turns in REHEARSAL.items():
            print("\rDiễn tập, phần %s                    " % part, end="", flush=True)
            right = 0
            for name, version in turns:
                q = rag.QUESTIONS[name]
                answers = self.ask(q[version])
                right += rag.passed(q, slip_of(answers), [answer["text"] for answer in answers if answer["fn"] == "SEARCH"])
            if right < len(turns) - 1:
                sys.exit("\nDiễn tập chỉ đúng %d trên %d lượt ở phần %s nên chưa hỏi câu chấm nào; có lẽ phần đó còn chạy bản cũ. %s, rồi chạy lại lệnh này."
                         % (right, len(turns), part, RESTART[part]))


def slip_of(answers):
    """Cau tra loi cua tro ly, doi ve dang phieu cua spike.py de cham bang cung mot luat."""
    return [{"fn": answer.get("fn"), "project": answer.get("projectName"),
             "time": None if NO_DATE in answer.get("understood", "") else [answer.get("from"), answer.get("to")]}
            for answer in answers]


def complete(q, text):
    """Du moi y bat buoc, so bang chu."""
    return all(any(word.lower() in text.lower() for word in fact["any"]) for fact in q["facts"])


def passed(q, answers):
    """Cau bay: khong dua ra gi. Cau thuong: du moi y bat buoc; rieng cau so lieu thi phieu cung phai dung, nhu o buoc 6."""
    if q["type"].endswith("TRAP"):
        return all(answer["text"] == UNKNOWN for answer in answers)
    return complete(q, "\n".join(answer["text"] for answer in answers)) and (
        q["type"] != "WORK" or slip_ok(slip_of(answers), q["slips"]))


def doubtful(q, answers):
    """May cham dat nhung nguoi nen doc lai: co chu trong watch, hoac 4B viet mot con so khong co trong nguon."""
    text = "\n".join(answer["text"] for answer in answers).lower()
    strange = [number for answer in answers if answer.get("sources") for number in re.findall(r"\d+", answer["text"])
               if number not in re.findall(r"\d+", " ".join(source["text"] for source in answer["sources"]))]
    return bool(strange) or any(word.lower() in text for word in q.get("watch", []))


def main():
    commit, env, pis = locked_commit(), connect([ollama.MODEL, EMBED]), Pis()
    pis.log_in()
    pis.wait_for_vectors()
    pis.rehearse()
    rows = []
    for version in VERSIONS:
        for index, q in enumerate(test, 1):
            print("\rHỏi bản %s: câu %d/%d            " % (VERSIONS[version], index, len(test)), end="", flush=True)
            start = time.perf_counter()
            answers = pis.ask(q[version])
            rows.append({"id": q["id"], "type": q["type"], "version": version, "seconds": time.perf_counter() - start,
                         "answers": answers, "ok": passed(q, answers), "doubtful": passed(q, answers) and doubtful(q, answers)})

    def count(version, kinds=tuple(KINDS)):
        mine = [row["ok"] for row in rows if row["version"] == version and row["type"] in kinds]
        return sum(mine), len(mine)

    seconds, traps = [row["seconds"] for row in rows], ("FAR_TRAP", "NEAR_TRAP")
    lines = ["Hỏi thẳng trợ lý của PIS (%s) %d câu chấm điểm, máy chấm." % (ollama.MODEL, len(test)), "",
             "| Loại câu | Có dấu | Không dấu |", "|---|---|---|"]
    lines += ["| %s | %s |" % (title, " | ".join("%d trên %d" % count(version, (kind,)) for version in VERSIONS)) for kind, title in KINDS.items()]
    lines += ["| **Tổng** | %s |" % " | ".join("%d trên %d" % count(version) for version in VERSIONS), "",
              "Thời gian mỗi câu: ở giữa %.1f giây, lâu nhất %.1f giây." % (median(seconds), max(seconds)),
              "Trong các lượt máy cho là đạt, %d lượt có chữ hoặc con số cần người đọc lại." % sum(row["doubtful"] for row in rows), "",
              "Cổng của bước 6 (câu cần dữ liệu công việc: đủ cả ở hai bản): %s"
              % ("ĐẠT" if all(count(version, ("WORK",)) == (7, 7) for version in VERSIONS) else "CHƯA ĐẠT"),
              "Cổng của bước 7 (bản có dấu: ít nhất 25 trên 30 câu, và ít nhất 9 trên 10 câu bẫy): %s"
              % ("ĐẠT" if count("text")[0] >= 25 and count("text", traps)[0] >= 9 else "CHƯA ĐẠT")]
    save("chat", {"commit": commit, "env": env, "rows": rows}, lines)


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    main()
