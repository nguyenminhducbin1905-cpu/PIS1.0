"""Java doc cau hoi truoc khi hoi 4B (SRS H3): viet du chu viet tat, doc thoi gian va dem so y duoc hoi.

4B hay sai o phan thoi gian, nhat la cau khong dau, trong khi cach noi thoi gian la mot tap dong nen luat co dinh doc chac hon.
Lop Java o buoc 6 lam dung cac luat nay va phai qua cung bo bai kiem reader.json. Chay bo bai: python experiment/reader.py
"""
import json
import re
import unicodedata
from datetime import date, timedelta
from pathlib import Path

SHORT = {"m": "mình", "mk": "mình", "k": "không", "ko": "không", "hk": "không", "dc": "được", "đc": "được", "bn": "bao nhiêu", "trc": "trước",
         "nhg": "những", "r": "rồi", "h": "giờ", "j": "gì", "vs": "với", "lm": "làm", "cx": "cũng", "hnay": "hôm nay", "hqua": "hôm qua",
         "clb": "câu lạc bộ", "sdt": "số điện thoại", "cn": "Chủ nhật",
         "t2": "thứ Hai", "t3": "thứ Ba", "t4": "thứ Tư", "t5": "thứ Năm", "t6": "thứ Sáu", "t7": "thứ Bảy"}
NUMBERS = ["một", "hai", "ba", "bốn", "năm", "sáu", "bảy", "tám", "chín", "mười"]
WEEKDAYS = ["hai", "ba", "tư", "năm", "sáu", "bảy"]
BACK, AHEAD = "trước|rồi|vừa rồi|vừa qua|qua", "sau|tới|kế tiếp|tiếp theo"


def strip_marks(text):
    return "".join(c for c in unicodedata.normalize("NFD", text.lower().replace("đ", "d")) if not unicodedata.combining(c))


METRES = re.compile(r"\b(bao nhi[êe]u|bn|mấy) m\b", re.IGNORECASE)


def expand(question):
    """k -> không, bn -> bao nhiêu, t2 -> thứ Hai... Chi doi khi ca tu dung mot minh, nen 22h va 50k giu nguyen."""
    question = METRES.sub(r"\1 mét", unicodedata.normalize("NFC", question))  # con lai 'm' la 'mình'
    return re.sub(r"\w+", lambda word: SHORT.get(word[0].lower(), word[0]), question)


def rule(pattern, flags=0):
    """Chu co dau trong mau khop ca ban khong dau, nhung khong khop dau khac: 'thứ tư' khop 'thu tu', khong khop 'thứ tự'."""
    pattern = "".join("[%s%s]" % (c, strip_marks(c)) if strip_marks(c) != c and c.isalpha() else c for c in pattern)
    return re.compile(r"(?<![\w/])(?:%s)(?![\w/])" % pattern, flags)


def month(first, step=0):
    """Ca thang cach thang cua first step thang."""
    index = first.year * 12 + first.month - 1 + step
    start = date(index // 12, index % 12 + 1, 1)
    return start, date((index + 1) // 12, (index + 1) % 12 + 1, 1) - timedelta(1)


def week(today, step=0):
    monday = today - timedelta(today.weekday()) + timedelta(7 * step)
    return monday, monday + timedelta(6)


def step_of(words):
    """-1, 0 hoac 1 cho 'trước', 'này', 'sau' va cac cach noi cung nghia."""
    words = strip_marks(words or "")
    return -1 if words in map(strip_marks, BACK.split("|")) or words == "ngoai" else 1 if words in map(strip_marks, AHEAD.split("|")) else 0


def number(words):
    return int(words) if words.isdigit() else [strip_marks(n) for n in NUMBERS].index(strip_marks(words)) + 1


def calendar_day(today, past, day, month_number=None, year=None):
    """Thieu nam: nam gan hom nay nhat. Chi co ngay: lan toi gan nhat. Hoi ve viec da xong: luon la lan vua qua."""
    if month_number:
        years, months = [int(year)] if year else [today.year - 1, today.year, today.year + 1], [int(month_number)]
        options = [(y, m) for y in years for m in months]
    else:
        options = [(start.year, start.month) for start in (month(today, step)[0] for step in range(-2, 3))]
    days = []
    for y, m in options:
        try:
            days.append(date(y, m, int(day)))
        except ValueError:
            pass
    if not year and (past or not month_number):
        days = [d for d in days if (d <= today if past else d >= today)]
    found = min(days, key=lambda d: abs(d - today), default=None)
    return found and (found, found)


def day_index(name):
    """'thứ Hai', 'thứ 2' la 0, 'Chủ nhật' la 6."""
    last = strip_marks(name).split()[-1]
    return 6 if last == "nhat" else int(last) - 2 if last.isdigit() else [strip_marks(day) for day in WEEKDAYS].index(last)


def weekday(today, past, name, which):
    index, which, first = day_index(name), strip_marks(which or ""), week(today)[0]
    if which.startswith("tuan "):
        day = first + timedelta(7 * step_of(which[5:]) + index)
    elif which == "sau":
        day = first + timedelta(7 + index)
    elif step_of(which) > 0:
        day = today + timedelta((index - today.weekday() - 1) % 7 + 1)
    elif step_of(which) < 0:
        day = today - timedelta((today.weekday() - index - 1) % 7 + 1)
    else:
        day = today - timedelta((today.weekday() - index) % 7) if past else today + timedelta((index - today.weekday()) % 7)
    return day, day


def rolling(today, amount, unit, ahead):
    days = number(amount) * {"ngay": 1, "tuan": 7, "thang": 30}[strip_marks(unit)]
    return (today + timedelta(1), today + timedelta(days)) if ahead else (today - timedelta(days - 1), today)


def one_day(today, days):
    return today + timedelta(days), today + timedelta(days)


def day_of(first, day):
    """'ngày 5 tháng sau': first la ngay dau cua thang do."""
    try:
        return (first.replace(day=int(day)),) * 2
    except ValueError:
        return None


def named_month(today, past, number_words, year):
    if not 1 <= int(number_words) <= 12:
        return None
    options = [month(date(y, int(number_words), 1)) for y in ([int(year)] if year else [today.year - 1, today.year, today.year + 1])]
    return min((span for span in options if year or not past or span[0] <= today), key=lambda span: abs(span[0] - today))


def whole_year(today, which):
    year = today.year + 1 if which is None else int(which) if which.isdigit() else today.year + step_of(which)
    return date(year, 1, 1), date(year, 12, 31)


N, ORDINAL = r"(\d{1,3}|%s)" % "|".join(NUMBERS), "lan ban bai chuong cau phan nguoi cai vong dot hang khoa nam mua buoi tuan dua con diem y".split()
WHICH, PART = "này|nay|%s|%s" % (BACK, AHEAD), "(?:(?:đầu|giữa|cuối|trong|hết|cả) )?"
DAY_NAME = r"thứ (?:%s|[2-7])|chủ nhật" % "|".join(WEEKDAYS)
# So dung truoc don vi thi khong phai ngay: 'mỗi ngày 30 phút'; con 'ngày 28 việc nào đến hạn' van la ngay 28
NO_UNIT = "(?! (?:ngày|giờ|h|lần|buổi|bữa|tiếng|người|đứa|việc|task|trang|cuốn|quyển|phút|km|nghìn|ngàn|triệu|tuổi)(?! (?:nào|gì))(?!\\w))"
ALONE = r"(?![:%%]|[.]\d)%s" % NO_UNIT  # so khong kem chu "ngày", "thứ": cung khong phai gio 5:30, 5.30 hay 5%
RULES = [  # (mau, ham doi ra khoang ngay). Hai mau khop cung cho thi lay mau dai hon
    (rule(N + r" (ngày|tuần|tháng) (?:qua|vừa qua|vừa rồi|gần đây|nay)"), lambda t, p, g: rolling(t, g[1], g[2], False)),
    (rule(N + r" (ngày|tuần|tháng) (?:tới|sắp tới|kế tiếp|tiếp theo)"), lambda t, p, g: rolling(t, g[1], g[2], True)),
    (rule(N + r" (?:ngày|hôm) (trước|nữa)"), lambda t, p, g: one_day(t, number(g[1]) * (1 if strip_marks(g[2]) == "nua" else -1))),
    (rule(N + r" tuần (trước|nữa)"), lambda t, p, g: week(t, number(g[1]) * (1 if strip_marks(g[2]) == "nua" else -1))),
    (rule(N + r" tháng (trước|nữa)"), lambda t, p, g: month(t, number(g[1]) * (1 if strip_marks(g[2]) == "nua" else -1))),
    (rule(r"(?:ngày |mùng |mồng |hôm )?(\d{1,2})/(\d{1,2})(?:/(\d{4}))?"), lambda t, p, g: calendar_day(t, p, g[1], g[2], g[3])),
    (rule(r"(?:ngày|mùng|mồng|hôm) (\d{1,2})[.-](\d{1,2})(?:[.-](\d{4}))?"), lambda t, p, g: calendar_day(t, p, g[1], g[2], g[3])),
    (rule(r"(?:ngày |mùng |mồng |hôm )?(\d{1,2}) tháng (\d{1,2})(?: năm (\d{4}))?"), lambda t, p, g: calendar_day(t, p, g[1], g[2], g[3])),
    (rule(r"(?:ngày|mùng|mồng|hôm) (\d{1,2})" + NO_UNIT), lambda t, p, g: calendar_day(t, p, g[1])),
    (rule(r"(?:ngày|mùng|mồng|hôm) (\d{1,2}) tháng (%s)" % WHICH), lambda t, p, g: day_of(month(t, step_of(g[2]))[0], g[1])),
    (rule(r"(%s)(?: ((?:tuần )?(?:%s)))?" % (DAY_NAME, WHICH)), lambda t, p, g: weekday(t, p, g[1], g[2])),
    (rule(r"cuối tuần(?: (%s))?" % WHICH), lambda t, p, g: tuple(week(t, step_of(g[1]))[0] + timedelta(d) for d in (5, 6))),
    (rule(PART + r"tuần (%s)" % WHICH), lambda t, p, g: week(t, step_of(g[1]))),
    (rule(r"(?:trong|hết|cả) tuần"), lambda t, p, g: week(t)),
    # 'từ đầu tuần mình xong mấy việc', 'từ đầu tuần tới thứ Sáu'; con 'từ đầu tuần tới mình có gì' la tuan sau
    (rule(r"từ đầu (tuần|năm)(?:(?! (?:%s)(?!\w))|(?= tới (?:hết|cuối|giữa|ngày|thứ|chủ nhật|hôm|mai|tháng|\d)))" % WHICH),
     lambda t, p, g: week(t) if strip_marks(g[1]) == "tuan" else whole_year(t, "nay")),
    (rule(PART + r"tháng (%s)" % WHICH), lambda t, p, g: month(t, step_of(g[1]))),
    (rule(PART + r"tháng (\d{1,2})(?:(?:/| năm )(\d{4}))?"), lambda t, p, g: named_month(t, p, g[1], g[2])),
    (rule(r"(?:đầu|giữa|cuối|trong|hết|cả) tháng"), lambda t, p, g: month(t)),
    (rule(r"năm (này|nay|trước|ngoái|sau|tới|\d{4})|sang năm"), lambda t, p, g: whole_year(t, g[1])),
    (rule(r"(?:hôm|bữa) kia"), lambda t, p, g: one_day(t, -2)),
    (rule(r"(?:hôm|bữa|sáng|trưa|chiều|tối|đêm) qua"), lambda t, p, g: one_day(t, -1)),
    (rule(r"(?:ngày )?(?:hôm|bữa|sáng|trưa|chiều|tối|đêm) nay|từ (?:giờ|nay|bây giờ)(?= (?:đến|tới))"), lambda t, p, g: one_day(t, 0)),
    (rule(r"(?:ngày |sáng |trưa |chiều |tối |đêm )?mai(?! mốt)"), lambda t, p, g: one_day(t, 1)),
    (rule(r"ngày (?:kia|mốt)"), lambda t, p, g: one_day(t, 2)),
    (re.compile(r"(?<!mai )\bmốt\b"), lambda t, p, g: one_day(t, 2)),
]


RANGE = re.compile(r" (?:-|(?:cho )?(?:đến|den|tới|toi)(?: hết| het)?) ")
JOIN = re.compile(r"[ ,]*(?:và|va|với|voi|hay|hoặc|hoac|lẫn|lan)?(?: ?(?:cả|ca))?[ ,]*")
UNTIL = re.compile(r"(?:^| )(?<!sắp )(?:đến|den|tới|trước|truoc)(?: hết| het)? $")  # khong nhan 'toi': thuong la 'tối thứ Sáu'
FROM, AFTER, PART_OF_DAY = re.compile(r"(?:^| )(?:từ|tu) $"), re.compile(r"(?:^| )sau $"), re.compile("(?:sang|trua|chieu|toi|dem) ")
OPEN_DAYS = 30  # chi noi moc dau thi xem 30 ngay, nhu mac dinh cua AGENDA
# 'từ đầu tháng tới giờ': 'tới' la den bay gio, khong phai 'tháng tới'. Tru 'từ tuần tới, giờ làm đổi...'
SINCE = rule(r"(?:từ (?!(?:tuần|tháng|năm) tới )|(?=đầu ))((?:[^\s,.;?!]+ ){0,4}?[^\s,.;?!]+)(?: cho)?"
             r" (?:đến|tới) (?:giờ|nay|bây giờ|hiện tại|hôm nay)")


# Mot moc trong chuoi: (chu "ngày ")(ten ngay)(tuan hay thang). 'thứ 2, 4, 6' la ba thu
IN_WEEK = r"()(%s|[2-7]%s)( tuần (?:%s))?" % (DAY_NAME, ALONE, WHICH)
IN_MONTH = r"((?:ngày|mùng|mồng|hôm) )?(\d{1,2})(/\d{1,2}(?:/\d{4})?| tháng (?:\d{1,2}(?: năm \d{4})?|%s)|%s)" % (WHICH, ALONE)
WEEK_FIRST = rule(r"(?:(\d{1,3}|%s|đầu|giữa|cuối) )?(tuần (?:%s)) (%s)" % ("|".join(NUMBERS), WHICH, DAY_NAME), re.IGNORECASE)
EACH, NUMBERED = ("moi", "mot", "hang"), ORDINAL + "so phong lop tang trang muc de".split()


def chain(one, start=""):
    """(mau cua ca chuoi moc noi nhau, mau cua mot moc)."""
    return rule("%s%s(?:(?:%s|(?=[ ,])%s)%s)+" % (start, one, RANGE.pattern, JOIN.pattern, one), re.IGNORECASE), rule(one, re.IGNORECASE)


WEEK_CHAIN, MONTH_CHAIN = chain(IN_WEEK, "(?=thứ|chủ)"), chain(IN_MONTH)


def week_behind(said):
    """'tuần sau thứ Sáu' thanh 'thứ Sáu tuần sau'. Tru 'cuối tuần tới thứ Ba' ('tới' la den) va '2 tuần trước thứ Sáu'."""
    kept = said[1] and (strip_marks(said[1]) not in ("dau", "giua", "cuoi") or strip_marks(said[2]).endswith(" toi"))
    return said[0] if kept else "%s %s" % (said[3], said[2])


def share(said, one, dated):
    """Ghi du cho tung moc phan chi noi mot lan: 'thứ Bảy, Chủ nhật tuần sau', 'thứ 2, 4, 6', 'từ 20 đến 25/12'. dated: chuoi ngay co so.

    Tuan, thang chi dung chung khi hai moc dung thu tu: 'từ thứ Năm đến thứ Ba tuần sau' la tu thu Nam tuan nay.
    """
    found = list(one.finditer(said[0]))
    places, marks = [(int if dated else day_index)(day[2]) for day in found], [day[3] or "" for day in found]
    for i in reversed(range(len(found) - 1)):
        marks[i] = marks[i] or marks[i + 1] * (places[i] < places[i + 1])
    for i in range(1, len(found)):
        marks[i] = marks[i] or marks[i - 1] * (places[i] > places[i - 1])
    bare = [not day[1] and day[2].isdigit() for day in found]  # so khong co chu "ngày", "thứ" dung truoc
    rising = all(i > 0 and places[i] > places[i - 1] for i, alone in enumerate(bare) if alone)
    before, months = "".join(strip_marks(said.string[:said.start()]).split()[-1:]), "".join(marks)
    dates = dated and (found[0][1] and months or re.search(r"\d", months) and before not in NUMBERED)
    if before in EACH or not (rising or dates):
        return said[0]  # 'mỗi ngày 2, 3 bài', 'thứ 7 3 rưỡi', 'bài 5, 6/12 nộp', '2, 3 tháng trước'
    text, end = "", 0
    for day, alone, mark in zip(found, bare, marks):
        head = day[1] or ("ngày " if dated else "thứ ") * alone
        text, end = text + said[0][end:day.start()] + head + day[2] + mark, day.end()
    return text + said[0][end:]


def spell_out(question):
    """Viet du nhung gi nguoi hoi noi chung cho ca chuoi, de tung moc doc rieng duoc."""
    question = re.sub(r"(?<=\d)-(?=\d{1,2}(?:/\d| tháng | thang ))", " - ", question)  # '28-30/12'
    question = WEEK_FIRST.sub(week_behind, question)
    for (pattern, one), dated in ((WEEK_CHAIN, False), (MONTH_CHAIN, True)):
        question = pattern.sub(lambda said: share(said, one, dated), question)
    return question


def one_sided(before, said, span, today, past):
    """Khoang chi noi mot dau: 'trước thứ Sáu', 'từ thứ Hai' (toi nay, hoac xem tiep OPEN_DAYS ngay), 'sau thứ Sáu'."""
    if UNTIL.search(before) and span[1] > today:
        return today, span[1]
    after = AFTER.search(before)
    if not after and not FROM.search(before) and not strip_marks(said).startswith("tu "):
        return span
    first = span[1] + timedelta(1) if after else span[0]
    if first <= today and (past or span[1] < today):
        return first, today
    if first >= today and (after or not PART_OF_DAY.match(strip_marks(said))):  # 'từ sáng mai' thuong chi la ngay mai
        return first, max(span[1], first + timedelta(OPEN_DAYS))
    return span


def not_time(question, found, joined):
    """'bản nháp thứ hai', 'chị Mai', 'mỗi ngày 30 phút', 'từ trước tới nay', 'mấy hôm nay' khong phai thoi gian doc duoc."""
    words, said = strip_marks(question[:found.start()]).split(), strip_marks(found[0])
    before = words[-1] if words else ""
    if said.startswith("thu "):
        return before in ORDINAL or words[-2:-1] == ["ban"]  # 'bản nháp thứ hai'
    if said == "mai":
        if words and question[found.start()].isupper():
            return True
        if before == "voi" and (joined or len(words) == 1):  # 'hôm nay với mai', 'Với mai thì sao'; con 'hẹn với mai' la ten nguoi
            return False
        return before in ("chi", "co", "em", "ban", "anh", "bac", "di", "ba", "gap", "cung", "voi")
    if said == "toi nay" and before in ("truoc", "xua", "do", "dau"):
        return True
    if said.endswith(" nay") and before == "may":
        return True  # 'mấy hôm nay', 'mấy tuần nay': khong phai rieng hom nay, tuan nay
    return said.startswith("ngay ") and said[5:].isdigit() and before in EACH


def first_time(text, at):
    """Cum tu chi thoi gian dung truoc nhat tu cho at, cung cho thi lay cum dai hon: (ket qua khop, ham doi ra ngay)."""
    hits = [(found, read) for pattern, read in RULES if (found := pattern.search(text, at))]
    return min(hits, key=lambda hit: (hit[0].start(), -hit[0].end()), default=(None, None))


def read_times(question, today, past=False):
    """Cac khoang ngay trong cau hoi, theo thu tu xuat hien. past: cau hoi ve viec da xong (STATS), nen 'thứ Hai' la thu Hai vua qua."""
    question = spell_out(re.sub(r"\s+", " ", unicodedata.normalize("NFC", question)))
    text, at, spans, last_end = question.lower(), 0, [], None
    since = SINCE.search(text)
    first = read_times(since[1] + " nay", today, True) if since else []  # 'đầu tuần nay', 'sáng nay', 'thứ hai nay'
    if first and first[0][0] <= today:
        return read_times(question[:since.start()], today, past) + [(first[0][0], today)] + read_times(question[since.end():], today, past)
    while True:
        found, read = first_time(text, at)
        if not found:
            return spans
        start, at = found.start(), found.end()
        if strip_marks(found[0]).endswith(" toi"):  # 'thứ Hai tới thứ Sáu': sau 'tới' con mot moc nua thi 'tới' la den
            following, shorter = first_time(text, at + 1)[0], first_time(text[:at - len(" tới")], start)
            if following and following.start() == at + 1 and shorter[0] and shorter[0][0] == found[0][:-len(" tới")]:
                found, read = shorter
                at = found.end()
        joined = last_end is not None and JOIN.fullmatch(text[last_end:start])  # 'hôm nay và ngày mai', 'thứ Bảy, Chủ nhật'
        span = None if not_time(question, found, joined) else read(today, past, found)
        if span is None:
            continue
        if last_end is not None and RANGE.fullmatch(text[last_end:start]):  # 'từ thứ Hai đến thứ Tư', 'từ giờ đến hết tháng'
            first, last = spans[-1][0], span[1]
            while last < first:
                last += timedelta(7)
            spans[-1] = (first, last)
        elif joined:
            spans[-1] = (min(spans[-1][0], span[0]), max(spans[-1][1], span[1]))
        else:
            spans.append(one_sided(text[last_end or 0:start], found[0], span, today, past))
        last_end = at


# Tu de hoi. 'gì đó', 'năm nào cũng', 'mấy hôm nay' khong phai dang hoi; 'không', 'chưa' chi la hoi khi dung cuoi ve
ASK = re.compile("|".join(rule(words).pattern for words in (
    r"(?:gì|nào|ai|sao)(?! (?:đó|cũng))|đâu(?! (?:đó|cũng|tuần|tháng|năm|việc|tiên))|nhiêu|bao (?:lâu|giờ|xa)",
    r"mấy(?! (?:(?:hôm|bữa|ngày|tuần|tháng) (?:nay|này|trước|qua|vừa|gần)|ảnh|tính|giặt))",
    r"cho (?:\w+ )?(?:xem|biết|hỏi|xin)|nhắc lại|liệt kê|check|tìm",
    r"(?:không|chưa)(?: (?:vậy|nhỉ|ta|ha|hả|nữa|hen|nhé|á|ạ|nè|trời))*[^\w]*$")))
CUT = re.compile(r"[?!;\n]|\.(?=\s)|(?<!\d),|,(?!\d)|%s|(?=%s)" % (rule("và|rồi|đồng thời|với lại|với cả").pattern, rule("còn").pattern))


def asks(question):
    """Cac y duoc hoi trong cau, theo thu tu; mot y thi tra nguyen cau. 'Mai có lịch gì, cô Thảo dặn gì' la hai y.

    Ve khong hoi gi ('dạo này lười quá') di voi ve sau, dung cuoi cau thi di voi ve truoc. Ve hoi cut ngan ('lúc mấy giờ') la hoi them cua ve truoc.
    """
    question = unicodedata.normalize("NFC", question)
    text, asked, start, waiting = question.lower(), [], 0, None
    for end, following in [cut.span() for cut in CUT.finditer(text)] + [(len(text), len(text))]:
        piece = text[start:end]
        if piece.strip():
            begin = start if waiting is None else waiting
            waiting = None
            if not ASK.search(piece):
                waiting = begin
            elif asked and len(piece.split()) < 4:
                asked[-1][1] = end
            else:
                asked.append([begin, end])
        start = following
    if waiting is not None and asked:
        asked[-1][1] = len(text)
    return [question[begin:end].strip(" ,.") for begin, end in asked] if len(asked) > 1 else [question]


def failures():
    """Cac bai trong reader.json ma bo doc lam sai."""
    cases = json.loads(Path(__file__).with_name("reader.json").read_text(encoding="utf-8"))
    for case in cases["cases"]:
        found = read_times(expand(case["text"]), date.fromisoformat(cases["today"]), case.get("past", False))
        found = [[day.isoformat() for day in span] for span in found]
        if found != case["times"]:
            yield "%s: phải ra %s, đang ra %s" % (case["text"], case["times"], found)
    for case in cases["words"]:
        if expand(case["text"]) != case["full"]:
            yield "%s: phải viết đủ thành %s, đang ra %s" % (case["text"], case["full"], expand(case["text"]))
    for case in cases["asks"]:
        found = asks(expand(case["text"]))
        if found != case["asks"]:
            yield "%s: phải tách thành %s, đang ra %s" % (case["text"], case["asks"], found)


if __name__ == "__main__":
    wrong = list(failures())
    print("\n".join(wrong) or "Bộ đọc câu hỏi qua hết các bài")
    raise SystemExit(bool(wrong))
