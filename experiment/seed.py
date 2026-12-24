"""Nap du lieu tu bia (data/work.json, data/memories.json) vao database rieng pis_exp. Chi dung thu vien chuan cua Python.

Chay:  python experiment/seed.py           (nap thang vao container pis_postgres)
       python experiment/seed.py --print   (chi in SQL)

Phan nao da co du lieu thi giu nguyen, nen chay lai bao nhieu lan cung duoc.
"""
import json
import subprocess
import sys
from datetime import date, timedelta
from pathlib import Path

DATABASE = "pis_exp"
PSQL = ["docker", "exec", "-i", "pis_postgres", "psql", "-U", "pis_user", "-d", DATABASE, "-v", "ON_ERROR_STOP=1", "-q"]
PRIORITY = {"HIGH": 1, "MEDIUM": 2, "LOW": 3}

# Chan nham: khong bao gio nap vao DB co du lieu that.
GUARD = f"""do $$ begin
  if current_database() <> '{DATABASE}' then raise exception 'Chi nap vao database {DATABASE}'; end if;
end $$;"""
# psql tu xem phan nao con trong, in ra hai chu t hoac f, roi chi nap phan do. Ket qua cua cac cau SQL khac thi bo di.
WHAT_IS_MISSING = """select not exists (select 1 from core.project) and not exists (select 1 from core.task) as work,
  not exists (select 1 from ai.memory) as memories \\gset
\\echo :work :memories
\\o /dev/null"""


def literal(value):
    if value is None:
        return "null"
    if isinstance(value, bool):
        return str(value).lower()
    if isinstance(value, int):
        return str(value)
    return "'" + value.replace("'", "''") + "'"


def insert(table, rows):
    columns = ", ".join(rows[0])
    values = ",\n".join("(" + ", ".join(literal(value) for value in row.values()) + ")" for row in rows)
    return f"insert into {table} ({columns}) values\n{values};"


def after_ids(table, column):
    """Id ghi tay thi bo dem tu tang phai duoc keo len theo."""
    return f"select setval(pg_get_serial_sequence('{table}', '{column}'), (select max({column}) from {table}));"


def next_day(day):
    return str(date.fromisoformat(day) + timedelta(days=1))


def block(row):
    """Cot chung cua goal va project."""
    return {
        "name": row["name"], "description": row.get("description"), "status": row["status"],
        "start_date": row.get("start"), "due_date": row.get("due"), "completed_at": row.get("completed"),
        "created_at": row["created"], "updated_at": row.get("completed", row["created"]),
    }


def work_sql(work):
    tag_ids = {name: index for index, name in enumerate(work["tags"], 1)}
    tasks = [{
        "task_id": t["id"], "project_id": t.get("project"), "parent_task_id": t.get("parent"),
        "blocked_by_task_id": t.get("blockedBy"), "title": t["title"], "description": t.get("description"),
        "status": t["status"], "priority": PRIORITY[t["priority"]], "progress": t["progress"],
        "estimated_minutes": t.get("estimatedMinutes"), "actual_minutes": t.get("actualMinutes"),
        "due_at": t.get("due"), "completed_at": t.get("completed"), "cancelled_at": t.get("cancelled"),
        "created_at": t["created"], "updated_at": t.get("completed") or t.get("cancelled") or t["created"],
    } for t in work["tasks"]]
    # Su kien ca ngay: end_at la 00:00 ngay sau ngay cuoi (SRS E2).
    events = [{
        "event_id": e["id"], "project_id": e.get("project"), "task_id": e.get("task"), "title": e["title"],
        "description": e.get("description"), "location": e.get("location"), "start_at": e["start"],
        "end_at": next_day(e["end"]) if e.get("allDay") else e["end"], "is_all_day": bool(e.get("allDay")),
    } for e in work["events"]]
    return [
        insert("core.goal", [{"goal_id": g["id"], **block(g)} for g in work["goals"]]),
        insert("core.project", [{"project_id": p["id"], "goal_id": p.get("goal"), **block(p)} for p in work["projects"]]),
        insert("core.tag", [{"tag_id": index, "name": name} for name, index in tag_ids.items()]),
        insert("core.task", tasks),
        insert("core.task_tag", [{"task_id": t["id"], "tag_id": tag_ids[name]} for t in work["tasks"] for name in t.get("tags", [])]),
        insert("core.task_reschedule_history", [{
            "task_id": r["task"], "old_due_at": r["old"], "new_due_at": r["new"], "reason": r.get("reason"), "created_at": r["at"],
        } for r in work["reschedules"]]),
        insert("core.calendar_event", events),
        *(after_ids("core." + table, column) for table, column in [
            ("goal", "goal_id"), ("project", "project_id"), ("tag", "tag_id"), ("task", "task_id"), ("calendar_event", "event_id")]),
    ]


def memories_sql(memories):
    rows = [{"memory_id": m["id"], "content": m["text"], "source": "MANUAL", "created_at": m["saved"], "updated_at": m["saved"]} for m in memories]
    return [insert("ai.memory", rows), after_ids("ai.memory", "memory_id")]


def main():
    data = Path(__file__).parent / "data"
    work, memories = (json.loads((data / name).read_text(encoding="utf-8")) for name in ("work.json", "memories.json"))
    sql = "\n".join([
        GUARD, WHAT_IS_MISSING, "begin;", f"set local time zone {literal(work['timezone'])};",
        "\\if :work", *work_sql(work), "\\endif", "\\if :memories", *memories_sql(memories["memories"]), "\\endif", "commit;", ""]).encode("utf-8")
    if "--print" in sys.argv:
        sys.stdout.buffer.write(sql)
        return
    done = subprocess.run(PSQL, input=sql, stdout=subprocess.PIPE)
    if done.returncode:
        sys.exit("Chưa nạp được gì. pis_postgres có đang chạy không, và backend profile exp đã tạo bảng chưa?")
    for name, missing in zip(("Dữ liệu công việc", "Memory"), done.stdout.split()):
        print("%s: %s" % (name, "đã nạp." if missing == b"t" else "đã có sẵn, giữ nguyên."))


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    main()
