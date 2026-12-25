"""Phong thu cua buoc 7: de cua so nay mo thi Claude tu thu duoc cac cach hoi mo hinh, ban khong phai chay tung lenh.

  python experiment/lab.py

Script chi lam mot viec: doc lab/job-*.json (cac loi nhac thu, tu bia), hoi Ollama, ghi lab/done-*.json; viec do gio thi go
mo hinh khoi card roi moi hoi. Khong chay lenh nao khac, khong doc du lieu cua PIS. Ctrl+C de dung luc nao cung duoc. Thay
card cham han thi tu nghi, vi co le dang co nguoi choi game; mat ket noi thi noi lai roi goi tiep dung cho dang do. Thu muc
lab/ khong commit: so dua vao khoa luan do rag.py va chat.py do.
"""
import http.client
import json
import sys
import time
import urllib.error
from datetime import datetime
from functools import partial
from statistics import median

import spike
from spike import EMBED, HERE, MODELS, chat, connect, embed, unload

LAB = HERE / "lab"
SLOW = 25  # token moi giay; binh thuong la 48 den 51, co nguoi choi game thi khoang 13
REST = 300  # giay
RETRY = 20  # giay
LONGEST = 180  # giay cho mot loi goi: duong ham treo thi biet som, ma van du cho mo hinh nap lai vao card
opened = spike.call
spike.call = lambda path, body=None, timeout=LONGEST: opened(path, body, min(timeout, LONGEST))


def note(text):
    """Dong trang thai, de ben kia biet dang lam toi dau."""
    print("\r%-70s" % text, end="", flush=True)
    (LAB / "status.txt").write_text("%s %s" % (datetime.now().strftime("%H:%M:%S"), text), encoding="utf-8")


def patiently(name, ask):
    """Mat ket noi giua chung thi noi lai roi goi lai dung loi goi do. Ollama bao loi thi khong goi lai."""
    failed = 0
    while failed < 3:
        try:
            reply = ask()
            if isinstance(reply, list) or reply["tokens_out"]:  # so token chi co o dong cuoi: thieu la bi cat ngang
                return reply
            why = "câu trả lời bị cắt ngang"
        except urllib.error.HTTPError:
            raise
        except (OSError, http.client.HTTPException) as error:
            why = type(error).__name__
        note("%s: mất kết nối (%s), %d giây nữa thử lại" % (name, why, RETRY))
        time.sleep(RETRY)
        try:
            connect([*MODELS, EMBED])
            failed += 1  # noi lai duoc ngay ma van hong thi loi nam o chinh loi goi nay
        except SystemExit:  # may ban con ngu hoac Ollama con tat: cho, khong tinh la hong
            pass
    raise RuntimeError("hong ba lan lien tiep: " + why)


def after_rest(*args, **options):
    """Cau dau tien sau luc nghi: go mo hinh khoi card roi moi hoi. bge-m3 van nam trong RAM, nhu PIS."""
    unload(EMBED)
    return chat(*args, **options)


def answer(name, asks):
    replies, speeds = [], []
    for index, ask in enumerate(asks, 1):
        if index % 10 == 1:
            note("%s: lượt %d trên %d" % (name, index, len(asks)))
        replies.append(patiently(name, partial(after_rest if ask.get("cold") else chat, ask["model"], ask["messages"], ask["limit"],
                                               think=ask.get("think", False), schema=ask.get("schema"), options={"temperature": 0})))
        speeds.append(replies[-1]["tokens_per_second"])
        if len(speeds) >= 8 and median(speeds[-8:]) < SLOW:
            note("%s: card đang bận, nghỉ %d phút rồi làm tiếp" % (name, REST // 60))
            time.sleep(REST)
            speeds.clear()
    return replies


def work(path):
    try:
        job = json.loads(path.read_text(encoding="utf-8"))
    except ValueError:  # file dang chep do, vong sau doc lai
        time.sleep(1)
        return
    name, start = path.stem.removeprefix("job-"), time.perf_counter()
    try:
        done = ({"vectors": patiently(name, partial(embed, job["texts"]))} if "texts" in job
                else {"replies": answer(name, job["asks"])})
    except urllib.error.HTTPError as error:
        done = {"error": error.read().decode()}
    except RuntimeError as error:
        done = {"error": str(error)}
    done["seconds"] = time.perf_counter() - start
    temporary = LAB / ("writing-" + name)
    temporary.write_text(json.dumps(done, ensure_ascii=False), encoding="utf-8")
    temporary.replace(LAB / ("done-%s.json" % name))
    print("\r%-70s" % ("%s: %s sau %.0f giây" % (name, "hỏng" if "error" in done else "xong", done["seconds"])))


def main():
    LAB.mkdir(exist_ok=True)
    connect([*MODELS, EMBED])
    print("Sẵn sàng. Cứ để cửa sổ này mở; Ctrl+C để dừng.")
    while True:
        waiting = [path for path in sorted(LAB.glob("job-*.json"))
                   if not (LAB / path.name.replace("job-", "done-")).exists()]
        for path in waiting:
            work(path)
        if not waiting:
            note("Đang chờ việc")
            time.sleep(3)


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    try:
        main()
    except KeyboardInterrupt:
        print("\nĐã dừng.")
