# Cập nhật SRS: A2, A3, A4, A5 (luật Task, Goal, Project)

Bản chữ để dán vào `PIS.docx` và `PIS_Requirement_Analysis.xlsx`. Khi sửa luật: sửa file này (hoặc SRS) **trước**, rồi mới sửa bảng test và mã.
Thay đổi so với bản A1-A6 cũ được đánh dấu **[Mới]**.

---

## A2. Bổ sung về schema

* **[Mới]** `task.cancelled_at` (timestamptz, nullable): thời điểm bị Hủy.
* **[Mới]** `goal.completed_at`, `project.completed_at` (timestamptz, nullable): thời điểm hoàn thành.
* **[Mới] Ý nghĩa trạng thái Goal và Project:**
  * `ACTIVE`: đang làm.
  * `COMPLETED`: đã hoàn thành, **do người dùng xác nhận** (là nhãn; tiến độ mới là số đo).
  * `ARCHIVED`: **cất đi**, không có nghĩa là bỏ dở. Việc bỏ dở được ghi ở mức Task (`CANCELLED`). Goal và Project không có `CANCELLED` trong 1.0.
* **[Mới] Inbox:** `task.project_id = NULL` nghĩa là Inbox. Task trong Inbox không thuộc Project hay Goal nào nên **không tính vào tiến độ**.
* **[Mới] Ưu tiên:** `priority` 1 = HIGH, 2 = MEDIUM (mặc định), 3 = LOW. API và giao diện dùng tên HIGH, MEDIUM, LOW.

## A3. Quy tắc xóa khóa ngoại (đủ 12)

| Khóa ngoại | Khi xóa bản ghi được trỏ tới | Hệ quả cho người dùng (hộp xác nhận phải nói rõ) |
|---|---|---|
| `project.goal_id` → `goal` | `SET NULL` | Xóa Goal: các Project giữ lại, thành không thuộc Goal nào |
| `task.project_id` → `project` | `SET NULL` | Xóa Project: "N task về Inbox" |
| `task.parent_task_id` → `task` | `CASCADE` | Xóa task cha: xóa luôn các subtask |
| `task.blocked_by_task_id` → `task` | `SET NULL` | Xóa task chặn: các task bị chặn tự được mở chặn |
| `task_tag.task_id` → `task` | `CASCADE` | Xóa task: mất liên kết Tag |
| `task_tag.tag_id` → `tag` | `CASCADE` | Xóa Tag: gỡ khỏi mọi task |
| `task_reschedule_history.task_id` → `task` | `CASCADE` | Xóa task: mất lịch sử dời hạn |
| `calendar_event.project_id` → `project` | `SET NULL` | Sự kiện giữ lại |
| `calendar_event.task_id` → `task` | `SET NULL` | Sự kiện giữ lại thành sự kiện độc lập (có thể đổi sang `CASCADE` nếu coi sự kiện chỉ là khung giờ của task) |
| `reminder.task_id` → `task` | `CASCADE` | Xóa task: mất nhắc việc của task |
| `reminder.event_id` → `calendar_event` | `CASCADE` | Xóa sự kiện: mất nhắc việc của sự kiện |
| `notification_log.reminder_id` → `reminder` | `SET NULL` | Nhật ký thông báo vẫn giữ nội dung (có thể chứa tiêu đề task) |

## A4. Ràng buộc CHECK bổ sung

* **[Mới] V2 (`task`):** `(status = 'DONE') = (completed_at IS NOT NULL)`; `(status = 'CANCELLED') = (cancelled_at IS NOT NULL)`; `progress < 100 OR status = 'DONE'` (kết hợp với CHECK cũ: `DONE` khi và chỉ khi `progress = 100`).
* **[Mới] V3 (`goal`, `project`):** `COMPLETED` thì có `completed_at`; `ACTIVE` thì không có; `ARCHIVED` thì tùy (giữ `completed_at` nếu đã hoàn thành rồi cất).
* **[Mới] V4 (`task_reschedule_history`):** `old_due_at IS DISTINCT FROM new_due_at` (không ghi dòng không đổi gì).
* `IN_PROGRESS` ở 0% **được phép** (không có CHECK cấm).

## A5. Quy ước nghiệp vụ

Mọi luật dưới đây nằm ở **một chỗ** trong Java (phương thức luật của Task và hàm tính tiến độ thuần, không phụ thuộc DB). Mọi đường thay đổi `status`, `progress`, `completed_at`, `cancelled_at`, `due_at` đều đi qua đó.

**R1. Lá.** Con đủ điều kiện = subtask có trạng thái khác `CANCELLED`. Lá = task **không có** con đủ điều kiện. "Có con" (kể cả con đã hủy) chỉ dùng cho luật độ sâu R2.

**R2. Độ sâu.** Subtask chỉ **một cấp** trong 1.0. Task đã có dòng con (kể cả đã hủy) không được thành subtask; subtask không có con. Subtask luôn cùng Project với cha: đổi Project của cha thì đổi theo các con; đổi cha của một subtask thì theo Project của cha mới. Đổi hoặc gỡ cha thì tính lại cả cha cũ lẫn cha mới. Xóa một subtask cũng tính lại cha.

**R3. Task lá.**

| Đang ở | Hành động | Kết quả |
|---|---|---|
| TODO, IN_PROGRESS | `progress` = 0 | Giữ trạng thái |
| TODO, IN_PROGRESS | `progress` = 1-99 | IN_PROGRESS |
| TODO, IN_PROGRESS | `progress` = 100 | DONE, ghi `completed_at` |
| DONE | `progress` = 0 | TODO, xóa `completed_at` |
| DONE | `progress` = 1-99 | IN_PROGRESS, xóa `completed_at` |
| DONE | `progress` = 100 hoặc đặt DONE | Không đổi, **giữ** `completed_at` |
| TODO, IN_PROGRESS | đặt TODO | `progress` = 0 |
| DONE | đặt TODO | `progress` = 0, xóa `completed_at` |
| TODO, IN_PROGRESS | đặt IN_PROGRESS | Giữ `progress` |
| DONE | đặt IN_PROGRESS | `progress` = 0, xóa `completed_at` |
| TODO, IN_PROGRESS | đặt DONE | `progress` = 100, ghi `completed_at` |
| TODO, IN_PROGRESS | **Hủy** | CANCELLED, ghi `cancelled_at`, giữ `progress` |
| DONE | **Hủy** | 409 (phải Mở lại trước); `DONE` sang `CANCELLED` không được |
| DONE, CANCELLED | **Mở lại** | TODO, `progress` = 0, xóa `completed_at` và `cancelled_at` |
| CANCELLED | sửa `status` hoặc `progress` (không phải Mở lại) | 409 |

Chỉ hành động **Mở lại** mới đưa về TODO/0 một cách vô điều kiện. Rời DONE luôn xóa `completed_at`; ở lại DONE (đặt DONE lặp lại, `progress` = 100 lặp lại) thì giữ nguyên `completed_at`.

**R4. Task cha (có con đủ điều kiện).** Giá trị **suy ra từ các con đủ điều kiện**, không nhập tay:
* Trạng thái: tất cả DONE thì DONE; tất cả TODO thì TODO; còn lại IN_PROGRESS (suy từ trạng thái, không từ con số đã làm tròn).
* `progress` = trung bình `progress` của các con đủ điều kiện, làm tròn nửa lên, **tối đa 99 trừ khi tất cả DONE** (để không vi phạm CHECK: `progress` 100 thì phải DONE).
* `completed_at` của cha = `completed_at` **lớn nhất** trong các con đủ điều kiện (ổn định mỗi lần tính lại). Đây là giá trị suy ra, **không phải sự kiện quan sát**.
* Thao tác tay duy nhất: **Hủy** (chỉ khi cha chưa DONE) và **Mở lại từ CANCELLED** (= tính lại từ các con). Sửa `status` hoặc `progress` của cha thì 409.
* Thêm subtask mở vào cha đã DONE thì cha tự tính lại (IN_PROGRESS, xóa `completed_at`); lý do: DONE của cha là suy ra, không phải quyết định của người dùng.
* Ca đã biết: mở lại một cha CANCELLED mà các con đủ điều kiện còn lại đều DONE thì ra **DONE** (với `completed_at` của con xong muộn nhất).

**R5. Cha không còn con đủ điều kiện** (xóa hết hoặc hủy hết) thì hoạt động như lá, giữ trạng thái đã lưu. Nếu không, "tất cả đều DONE" sẽ đúng một cách rỗng và cha tự DONE.

**R6. Hủy task cha.** Hủy các con đang mở (TODO, IN_PROGRESS) với một mốc `cancelled_at` chung; con DONE giữ nguyên và vẫn được tính vào tiến độ. Cha đã CANCELLED không bị đổi trạng thái khi con thay đổi.

**R7. Khối đã đóng** (theo chuỗi tổ tiên: cha, Project, Goal): task cha CANCELLED; Project COMPLETED hoặc ARCHIVED; Goal COMPLETED hoặc ARCHIVED. **Làm một việc đã đóng thành việc mở** trong khối đó (tạo task mở, chuyển task mở vào, Mở lại task đã đóng, đưa Project ACTIVE vào Goal đã đóng) thì **409**; phải khôi phục khối trước, theo thứ tự từ trên xuống (Goal, rồi Project, rồi Task). Goal ARCHIVED không đổi trạng thái Project bên dưới. Sửa nội dung không đổi trạng thái (tên, mô tả, Tag) trong khối đã đóng vẫn được.

**R8. Đóng và khôi phục Project, Goal.**
* Project chỉ COMPLETED khi không còn task mở (TODO, IN_PROGRESS) trong Project; Goal chỉ COMPLETED khi không còn Project ACTIVE. Nếu còn thì 409 kèm số lượng; giao diện có thể hỏi "Hủy N việc còn mở rồi hoàn thành?".
* ARCHIVED không có điều kiện và **giữ** `completed_at` nếu đã có.
* Khôi phục từ ARCHIVED: có `completed_at` thì về COMPLETED, không có thì về ACTIVE. Mở lại COMPLETED về ACTIVE thì xóa `completed_at`.

**R9. Tiến độ Goal và Project** (không lưu cột, tính khi đọc): trung bình `progress` của các lá có trạng thái khác `CANCELLED`, thuộc **mọi** Project của Goal (kể cả ARCHIVED); task Inbox không tính. Không có lá nào đủ điều kiện thì hiển thị "chưa có tiến độ" (không phải 0% hay 100%). Làm tròn **một lần ở cuối**, nửa lên; bằng 100 chỉ khi mọi lá đủ điều kiện đều DONE, còn lại tối đa 99. Hệ quả đã biết: Goal COMPLETED có thể hiển thị dưới 100% khi còn Project ARCHIVED dở dang (COMPLETED là nhãn do người dùng xác nhận, tiến độ là số đo). Muốn bỏ hẳn phần dở dang đó: Hủy các task còn mở.

**R10. Hạn (`due_at`).** Đặt lúc tạo task không ghi lịch sử. Mọi thay đổi sau đó (kể cả đặt hạn lần đầu và xóa hạn) chỉ qua thao tác **dời hạn**: ghi một dòng `task_reschedule_history` trong cùng transaction, `reason` tùy chọn, `source` = `USER`. Request cập nhật task không có trường `dueAt`. Trong thống kê, "dời hạn" = dòng có cả `old_due_at` và `new_due_at` khác null.

**R11. Việc bỏ dở và nhập nhầm.** Bỏ dở: Hủy (nút chính). Chỉ xóa thật khi nhập nhầm (Xóa vĩnh viễn ở menu phụ, có xác nhận nói đúng hậu quả theo A3). Xóa thật cũng xóa lịch sử dời hạn, là dữ liệu hành vi cho L2B.

**R12. Reminder (ghi nhận cho lát sau).**
* Reminder có trạng thái cuối `SKIPPED` (thêm vào CHECK khi làm lát Reminder).
* Reminder của task DONE hoặc CANCELLED không được gửi (cùng transaction với việc đổi trạng thái: `PENDING` thành `SKIPPED`).
* Khi dời hạn phải quyết định số phận `remind_at` đang `PENDING` (cộng cùng độ lệch hay giữ nguyên).
* Reminder của task thuộc Project hoặc Goal ARCHIVED: chốt ở lát Reminder.

## Thống kê (ghi nhận)

* Thống kê hoàn thành đo trên **task lá**: `completed_at` của task cha là suy ra nên đếm cả cha lẫn con sẽ đếm đôi.
* "Lá" được xác định **tại thời điểm truy vấn**: task từng hoàn thành khi còn là lá, sau đó được thêm subtask, không còn được tính ở lá.

## Thay đổi phạm vi so với A5 cũ (ghi lại, không xóa lặng lẽ)

1. Luật "mở lại task DONE thì về TODO, progress 0" áp cho **task lá**; task cha theo R4.
2. Tiến độ Goal **không** loại Project ARCHIVED (giữ đúng A5 gốc); đã cân nhắc loại và bỏ vì tiến độ Goal sẽ tụt khi người dùng chỉ cất một Project đã hoàn thành.
3. Thêm hai mốc thời gian (`cancelled_at`, `completed_at` của Goal và Project) vì mốc đã qua không thể lấp lại, cần cho L2B.

---

## A5 bổ sung: Calendar Event (lát lịch) **[Mới]**

Phương án đã chọn: **A** (giữ `timestamptz`, máy chủ quy đổi theo múi giờ tài khoản). Quy đổi nằm ở **đúng một** lớp thuần (`event/EventTimes.java`).

**E1. Sự kiện đơn lẻ** (không lặp lại). `title` bắt buộc và tự đứng được (không lấy từ task); `location` tối đa 255 ký tự.

**E2. Thời gian.** API nhận và trả ngày giờ **địa phương theo `app_user.timezone`**: `allDay`, `startDate`, `endDate` (**bao gồm**), `startTime`, `endTime` (bắt buộc khi không cả ngày, cấm khi cả ngày). DB lưu `start_at`, `end_at` (`timestamptz`). Sự kiện cả ngày: `start_at` = 00:00 ngày đầu, `end_at` = 00:00 **ngày sau ngày cuối** (loại trừ, như iCalendar), cả hai theo múi giờ tài khoản. Không bao giờ lưu 00:00 UTC.

**E3. Ràng buộc.** `end_at >= start_at` (V1); cả ngày thì `end_at > start_at` (V5). Sự kiện có giờ được dài 0 phút. DB không kiểm được việc mốc cả ngày đúng nửa đêm theo múi giờ tài khoản: bộ test của `EventTimes` là hàng rào duy nhất cho phần đó.

**E4. Liên kết Project và Task.** Cả hai tùy chọn. Tạo hoặc sửa có `taskId` mà `projectId` trống, và task có Project: máy chủ **tự điền** Project của task (để mọi client, kể cả Telegram và MCP sau này, cùng một luật). Gửi cả hai mà khác Project của task (khi task có Project): 400. Task ở Inbox thì không ràng buộc. Sau khi lưu, hai liên kết **độc lập**: task đổi Project thì sự kiện không đổi theo. Không áp luật khối đã đóng (R7) cho sự kiện.

**E5. Xóa và đổi trạng thái.** Xóa task hoặc xóa Project: sự kiện giữ lại, chỉ mất liên kết (`SET NULL`, giữ nguyên, không đổi sang `CASCADE`). Hộp xác nhận xóa nói rõ "N sự kiện sẽ được giữ lại, chỉ mất liên kết". Đổi trạng thái task (Hủy, Hoàn thành, Mở lại) **không** đổi sự kiện gắn với nó.

**E6. Danh sách theo ngày (agenda).** `from`, `to` là ngày theo múi giờ tài khoản, **bao gồm**; bỏ trống thì từ hôm nay đến 30 ngày sau; `to < from` là 400; tối đa 366 ngày. Sự kiện hiện ở ngày D nếu `[start_at, end_at)` chồng lên `[00:00 D, 00:00 D+1)` theo múi giờ tài khoản: kết thúc đúng 00:00 không hiện sang hôm sau; dài 0 phút hiện ở ngày bắt đầu. Thứ tự trong ngày: cả ngày, rồi mục kéo dài từ hôm trước, rồi theo giờ bắt đầu. Phản hồi kèm `timezone` và `today` để giao diện không phải dùng đồng hồ và múi giờ trình duyệt.

**E7. Điều kiện xem lại (chuyển sang phương án B, cột `DATE` cho sự kiện cả ngày).** Khi thêm chức năng đổi múi giờ tài khoản (bắt buộc neo lại toàn bộ sự kiện cả ngày trong cùng transaction), hoặc khi worker Python hay báo cáo SQL tự đọc sự kiện cả ngày từ DB (lúc đó "đúng một lớp quy đổi" không còn đúng). Chuyển sang B là một migration kèm backfill từ `is_all_day` và `app_user.timezone`. Trong 1.0, `app_user.timezone` chỉ đọc (chưa có nơi đổi).

**E8. Nhắc việc của sự kiện** thuộc lát Reminder.
