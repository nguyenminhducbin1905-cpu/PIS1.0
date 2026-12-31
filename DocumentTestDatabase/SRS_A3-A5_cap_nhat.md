# Cập nhật SRS: A2, A3, A4, A5 (luật Task, Goal, Project)

Nơi ghi **đủ** luật của PIS. `PIS_Requirement_Analysis.xlsx` chỉ tóm tắt từng yêu cầu và trỏ về mã luật ở đây (R1, H9, TG9…). Khi sửa luật: sửa file này **trước**, rồi mới sửa bảng yêu cầu, bảng test và mã.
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
* **[Mới 20/12/2026]** `reminder.attempts` (int, mặc định 0), `reminder.next_attempt_at`, `reminder.finished_at` (timestamptz, nullable), `reminder.skip_reason` (varchar, nullable): theo dõi lần gửi nhắc (V6, lát 5.1; ý nghĩa ở R12).
* **[Mới 22/12/2026]** `reminder.minutes_before_due` (int, nullable): có giá trị thì đây là nhắc tự động của task, giờ nhắc = hạn **hiện tại** trừ số phút này; trống là nhắc giờ tuyệt đối như cũ (V7; ý nghĩa ở R12, mục Nhắc tự động trước hạn).
* **[Mới 23/12/2026]** `notification_log.type` (varchar, mặc định `REMINDER`): loại tin. `REMINDER` là tin nhắc việc (R12), `DAILY_BRIEF` là tin buổi sáng (V8; ý nghĩa ở QG4).
* **[Mới 24/12/2026]** Bảng `ai.ai_log`, bảng đầu tiên của schema `ai` (V9): nhật ký mỗi câu hỏi có gọi AI, không có nội dung câu hỏi hay câu trả lời (ý nghĩa ở H11). Không có khóa ngoại.
* **[Mới 24/12/2026]** Hai bảng của V10:
  * `ai.memory`: `content` (tối đa 1.000 ký tự), `source` (`MANUAL` nhập tay, `CHAT` nhờ trợ lý nhớ), `created_at`, `updated_at` (ý nghĩa ở H12).
  * `ai.embedding`: vector 1.024 chiều của một task, một sự kiện **hoặc** một Memory, kèm `content_hash` là mã băm của đoạn chữ lúc đổi (H5). Bảng phái sinh: xóa hết rồi tạo lại lúc nào cũng được.
* **[Mới 26/12/2026]** Bảng `ai.claude_request` (V11): mỗi dòng là một lần Hỏi Claude (ý nghĩa ở H9). Gồm câu hỏi, đúng phần dữ liệu đã gửi (`context`), trạng thái (`DRAFT`, `SENDING`, `DONE`, `FAILED`), câu trả lời, mô hình, số token vào và ra, chi phí, lý do hỏng và các mốc thời gian. Không có khóa ngoại.
* **[Mới 27/12/2026]** `task.reminder_note`, `calendar_event.reminder_note` (varchar 500, nullable): lời dặn, hiện trong tin nhắc (V12; ý nghĩa ở R13).
* **[Mới 1/1/2027]** Bảng `core.suggestion` (V13): mỗi dòng là một đề xuất của một buổi sáng (ý nghĩa ở P3 đến P8, P12). Gồm `kind` (luật nào), `situation` (chuỗi nhận ra tình huống, để tính thời gian nghỉ ở P6), `suggested_on` (ngày theo múi giờ tài khoản), `message` (đúng câu đã hiện), `mode` (`SILENT` đợt im lặng, `ON` đợt nhắn), đích (`task_id`, hoặc `event_id` cùng `other_event_id`), `answer` (`USEFUL` là Đáng nói, `DISMISSED` là Bỏ qua, trống là không bấm) và `answered_at`.

## A3. Quy tắc xóa khóa ngoại (đủ 18)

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
| `reminder.task_id` → `task` | `CASCADE` | Xóa task: mất nhắc việc của task, kể cả nhắc của các subtask bị xóa theo; hộp xác nhận nói số nhắc (R12) |
| `reminder.event_id` → `calendar_event` | `CASCADE` | Xóa sự kiện: mất nhắc việc của sự kiện; hộp xác nhận nói số nhắc (R12) |
| `notification_log.reminder_id` → `reminder` | `SET NULL` | Nhật ký thông báo vẫn giữ nội dung (có thể chứa tiêu đề task) |
| `embedding.task_id` → `task` | `CASCADE` | Xóa task: trợ lý không tìm thấy nó nữa, kể cả các subtask bị xóa theo (BR-22) |
| `embedding.event_id` → `calendar_event` | `CASCADE` | Xóa sự kiện: như trên |
| `embedding.memory_id` → `memory` | `CASCADE` | Xóa Memory: trợ lý quên ngay (BR-25) |
| `suggestion.task_id` → `task` | `CASCADE` | Xóa task: mất các đề xuất về nó, kể cả lần chấm (P12) |
| `suggestion.event_id` → `calendar_event` | `CASCADE` | Xóa một trong hai sự kiện trùng giờ: mất đề xuất về cặp đó (P12) |
| `suggestion.other_event_id` → `calendar_event` | `CASCADE` | Như trên |

## A4. Ràng buộc CHECK bổ sung

* **[Mới] V2 (`task`):** `(status = 'DONE') = (completed_at IS NOT NULL)`; `(status = 'CANCELLED') = (cancelled_at IS NOT NULL)`; `progress < 100 OR status = 'DONE'` (kết hợp với CHECK cũ: `DONE` khi và chỉ khi `progress = 100`).
* **[Mới] V3 (`goal`, `project`):** `COMPLETED` thì có `completed_at`; `ACTIVE` thì không có; `ARCHIVED` thì tùy (giữ `completed_at` nếu đã hoàn thành rồi cất).
* **[Mới] V4 (`task_reschedule_history`):** `old_due_at IS DISTINCT FROM new_due_at` (không ghi dòng không đổi gì).
* **[Mới 20/12/2026] V6 (`reminder`, `notification_log`, lát 5.1):** `status` của cả hai bảng thêm `SKIPPED`; `attempts >= 0`; `(status = 'PENDING') = (finished_at IS NULL)`; `skip_reason IN ('LATE', 'TARGET_CLOSED')`; `(status = 'SKIPPED') = (skip_reason IS NOT NULL)`. Như V2, migration **không điền tạm** `finished_at` cho dòng cũ (điền theo đoán là bịa ra dữ liệu hành vi): trước khi chạy, kiểm số nhắc khác `PENDING` bằng 0 (README, mục Áp dụng migration có CHECK mới).
* **[Mới 22/12/2026] V7 (`reminder`):** `minutes_before_due` lớn hơn 0 và chỉ có ở nhắc của task; chỉ mục duy nhất có điều kiện giữ luật mỗi task tối đa một nhắc tự động. Cột mới nên không dòng cũ nào vi phạm, không cần kiểm trước.
* **[Mới 23/12/2026] V8 (`notification_log`):** `type IN ('REMINDER', 'DAILY_BRIEF')`. Dòng cũ đều là tin nhắc việc nên nhận đúng giá trị mặc định, không cần kiểm trước. Hai loại còn lại trong bảng yêu cầu (`OVERDUE_ALERT`, `WEEKLY_REVIEW`) thêm khi làm tính năng đó.
* **[Mới 24/12/2026] V9 (`ai.ai_log`):** `outcome IN ('ANSWERED', 'OFFLINE', 'TIMEOUT', 'FAILED')`. Bảng mới nên không cần kiểm trước.
* **[Mới 24/12/2026] V10 (`ai.memory`, `ai.embedding`):** `source IN ('MANUAL', 'CHAT')`; mỗi vector thuộc đúng một nguồn (`num_nonnulls(task_id, event_id, memory_id) = 1`); mỗi nguồn có tối đa một vector (ba ràng buộc duy nhất). Bảng mới nên không cần kiểm trước.
* **[Mới 1/1/2027] V13 (`suggestion`):** `kind IN ('CLASH', 'BUSY_DAY', 'POSTPONED', 'OVERDUE')`; `mode IN ('SILENT', 'ON')`; `answer IN ('USEFUL', 'DISMISSED')`; `(answer IS NULL) = (answered_at IS NULL)`; đích đúng loại: Dời nhiều lần và Quá hạn lâu có `task_id`, Trùng giờ có đủ hai sự kiện, Dồn việc không có đích; mỗi tình huống mỗi ngày tối đa một dòng (ràng buộc duy nhất). Bảng mới nên không cần kiểm trước.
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

**R10. Hạn (`due_at`).** Đặt lúc tạo task không ghi lịch sử. Mọi thay đổi sau đó (kể cả đặt hạn lần đầu và xóa hạn) chỉ qua thao tác **dời hạn**: ghi một dòng `task_reschedule_history` trong cùng transaction, `reason` tùy chọn, `source` = `USER`. Request cập nhật task không có trường `dueAt`. Trong thống kê, "dời hạn" theo S5 (**[Sửa 21/12/2026]**: có cả `old_due_at` và `new_due_at` **và** ngày của hạn mới muộn hơn; trước đây chỉ cần cả hai khác null).

**R11. Việc bỏ dở và nhập nhầm.** Bỏ dở: Hủy. Chỉ xóa thật khi nhập nhầm (Xóa vĩnh viễn, có xác nhận nói đúng hậu quả theo A3 và nhắc dùng Hủy nếu chỉ bỏ dở). **[Sửa 27/12/2026]** Cả hai nằm trong menu "⋯" cuối dòng; Xóa vĩnh viễn luôn ở cuối menu, sau vạch ngăn, chữ đỏ. Trước đây Hủy là một nút riêng trên thẻ. Xóa thật cũng xóa lịch sử dời hạn, là dữ liệu hành vi cho L2B.

**R12. Reminder và Telegram (bản chốt ngày 16/12/2026, sửa ngày 20/12/2026; áp dụng ở bước 5, lát 5.1 đến 5.7)** **[Mới]**
* **Đích.** Mỗi nhắc gắn đúng một task **hoặc** một sự kiện (`ck_reminder_target`); cả hai loại đều được dùng. Xóa task hoặc sự kiện thì nhắc bị xóa theo (A3); hộp xác nhận xóa theo mục **Hộp xác nhận xóa** bên dưới.
* **Trạng thái.** `PENDING`, `SENT`, `FAILED`, `SKIPPED` (`V6` thêm `SKIPPED` vào CHECK của **cả** `reminder` lẫn `notification_log` và cập nhật `SchemaCheckConstraintsTest` cùng lúc). **[Mới 20/12/2026]** `remind_at` là giờ nhắc gốc: chỉ đổi khi dời theo đích (bên dưới), thử lại hay gửi lại không đổi nó. V6 thêm bốn cột theo dõi cho `reminder` (A2, A4); `notification_log` không thêm cột:
  * `attempts`: số lần đã thử gửi.
  * `next_attempt_at`: lúc thử tiếp (lần thử lại kế tiếp, hoặc lúc bấm Gửi lại); trống thì theo `remind_at`.
  * `finished_at`: lúc rời `PENDING`; trống khi và chỉ khi `PENDING`.
  * `skip_reason`: `LATE` (quá cửa sổ gửi bù) hoặc `TARGET_CLOSED` (đích đã đóng lúc gửi); có khi và chỉ khi `SKIPPED`.
  * Ở `notification_log`, cột `sent_at` hiểu là thời điểm ghi dòng nhật ký (kể cả dòng `FAILED`, `SKIPPED`); giữ tên cột để không kéo theo thay đổi khác.
* **Xét lúc gửi** (thay cho luật cũ "đổi `PENDING` thành `SKIPPED` cùng transaction khi task đóng"). Đến giờ nhắc, nếu task đích đã `DONE` hoặc `CANCELLED`, hoặc Project hay Goal chứa nó không còn `ACTIVE`, thì ghi `SKIPPED` với `skip_reason = TARGET_CLOSED` và một dòng nhật ký. Mở lại task hay khôi phục khối **trước** giờ nhắc thì nhắc vẫn đi, không cần luật khôi phục. Nhắc của sự kiện chỉ mất khi sự kiện bị xóa. Lý do đổi: luật nằm ở một chỗ (bộ lập lịch), không phải sửa nhắc hàng loạt mỗi khi đóng, mở, cất hay khôi phục. **[Mới 20/12/2026]** Nhắc bỏ qua vì `TARGET_CLOSED` không hiện trên banner: người dùng đã chủ động đóng việc nên đó không phải lỗi.
* **Dời theo đích.** **[Mới 20/12/2026]** (thay cho luật cũ "dời cùng độ lệch"). Chỉ dời nhắc `PENDING`, trong cùng transaction với thay đổi gây ra nó. Luật dời nằm ở một chỗ trong Java, để lịch tuần kéo thả sau này dùng chung.
  * **Task:** khi dời hạn mà có cả hạn cũ và hạn mới (R10), nhắc dời theo **số ngày chênh lệch** giữa ngày của hạn cũ và ngày của hạn mới (theo `app_user.timezone`) và **giữ nguyên giờ trong ngày**. Ví dụ: hạn 23:59 đổi thành 10:00 cùng ngày thì nhắc 07:00 giữ nguyên; hạn dời từ 21/12 sang 23/12 thì nhắc 07:00 ngày 21/12 thành 07:00 ngày 23/12. Đặt hạn lần đầu hoặc bỏ hạn: nhắc giữ nguyên. Lý do không dời đúng độ lệch: hạn hiện nhập 23:59, khi sửa thành giờ thật thì nhắc buổi sáng bị kéo lùi sang chiều hôm trước.
  * **Sự kiện:** khi đổi giờ bắt đầu hoặc đổi giữa cả ngày và có giờ. Sự kiện **có giờ cả trước và sau khi sửa**: dời đúng độ lệch của giờ bắt đầu (nhắc "trước 15 phút" luôn đi theo giờ bắt đầu). Mọi trường hợp còn lại (sự kiện cả ngày, đổi giữa cả ngày và có giờ): dời theo số ngày chênh lệch của ngày bắt đầu và giữ giờ trong ngày, vì nhắc như "07:00 ngày diễn ra" gắn với ngày chứ không gắn với giờ bắt đầu.
  * Nhắc bị dời vào quá khứ được xử lý như mọi nhắc đã qua giờ (mục **Trễ**).
  * Nhắc tự động trước hạn không theo hai luật trên mà theo mục **Nhắc tự động trước hạn**.
* **Nhắc tự động trước hạn.** **[Mới 22/12/2026]** Task có hạn riêng thì máy chủ tự tạo một nhắc **trước hạn 60 phút**, không cần AI. Áp cho mọi hạn, kể cả hạn 23:59 (nhắc lúc 22:59).
  * Máy chủ tạo trong cùng transaction với việc tạo task hoặc đặt hạn, để mọi client (web, Telegram, MCP) cùng một luật. Mỗi task có tối đa một nhắc tự động. Subtask kế thừa hạn của task cha (T4) không có nhắc tự động riêng.
  * Giờ nhắc đã qua lúc tạo (còn dưới 60 phút tới hạn): không tạo.
  * Đổi hạn: bỏ nhắc tự động đang `PENDING` và tính lại từ hạn mới, dời đúng theo giờ, kể cả khi nhắc cũ đã gửi. Nhắc cũ đã rời `PENDING` (đã gửi, lỗi, bỏ qua) thì giữ lại làm lịch sử như một nhắc thường (`minutes_before_due` về trống), nên `minutes_before_due` luôn nói về hạn hiện tại. Bỏ hạn: xóa nhắc tự động đang `PENDING`. Nhắc giờ tuyệt đối vẫn dời theo số ngày như trên.
  * Người dùng xóa được nhắc tự động của từng task; nó chỉ được tạo lại khi đổi hạn.
  * Task `DONE`, `CANCELLED` hoặc thuộc khối đã đóng: không gửi, theo mục **Xét lúc gửi**.
  * V7 tạo sẵn nhắc tự động cho các task đang mở có hạn riêng còn hơn 60 phút.
* **Trễ.** **[Mới 20/12/2026]** (thay cho "Trễ do máy tắt"). Nhắc `PENDING` đã qua giờ: độ trễ để **quyết định** tính từ `next_attempt_at` nếu có, không thì từ `remind_at`. Trễ không quá **12 giờ** (cấu hình được) thì gửi bù; quá thì `SKIPPED` với `skip_reason = LATE`, để một lần máy tắt lâu không dội cả loạt nhắc đã hết ý nghĩa. Chữ "trễ X" trong tin **luôn** tính từ `remind_at`, để tin gửi lại cho một nhắc đã lỡ cả ngày ghi "trễ 1 ngày" chứ không phải "trễ 0 phút"; chỉ ghi khi trễ từ 5 phút trở lên (dưới mức đó là độ trễ bình thường của chu kỳ quét).
* **Gửi ít nhất một lần** (thà trùng còn hơn mất). Giữ `PENDING` cho đến khi gửi thành công, rồi ghi `SENT` và nhật ký trong cùng transaction; sập giữa chừng thì lần quét sau gửi lại. Chỉ một bộ lập lịch, quét kiểu lần sau bắt đầu khi lần trước xong, nên không có hai luồng gửi cùng lúc.
* **Lỗi gửi.** **[Mới 20/12/2026]** Nhắc không tới mà không ai biết là lỗi tệ nhất của tính năng này, nên lỗi phải hiện ra sớm nhất có thể. Mỗi lần thử ghi một dòng `notification_log`. Phân loại:
  * **Lỗi cố định** (kênh trả 400, 401, 403: sai `chat_id`, sai token, bot bị chặn): `FAILED` ngay, kèm lý do, vì thử lại cũng không khỏi.
  * **Lỗi tạm thời** (lỗi mạng, hết thời gian chờ, 5xx, 429): thử lại sau lần trước 1 phút, rồi 4 phút, rồi 10 phút (tối đa 4 lần thử, lần cuối khoảng 15 phút sau lần đầu); với 429 chờ ít nhất `retry_after` mà Telegram gửi kèm. Hết lượt vẫn lỗi thì `FAILED`.
  * **Lỗi bất ngờ trong mã** khi xử lý một nhắc: tính như một lần thử thất bại, theo cùng lịch; hết lượt thì `FAILED` với lý do "lỗi nội bộ". Không để nhắc nằm `PENDING` mãi mà không ai thấy.
* **Gửi lại.** **[Mới 20/12/2026]** Đưa nhắc `FAILED` về `PENDING`: `attempts` về 0, `next_attempt_at` là lúc bấm, xóa `finished_at`; `remind_at` giữ nguyên.
  * Từng nhắc: được với mọi nhắc `FAILED`, kể cả đã quá 12 giờ (tin ghi "trễ X" thật).
  * Hàng loạt (nút trên banner): chỉ các nhắc `FAILED` có `remind_at` trong 12 giờ qua, cùng cửa sổ với gửi bù tự động, nên một lần bấm không đổ ra hàng loạt tin trễ nhiều ngày.
  * Nhắc `FAILED` cũ hơn 12 giờ: gửi lại từng cái hoặc xóa; xóa hàng loạt phải hỏi xác nhận kèm số lượng. Xóa nhắc không xóa nhật ký gửi (A3).
* **Banner.** **[Mới 20/12/2026]**
  * Đỏ, "N nhắc gửi lỗi": mọi nhắc `FAILED`, hiện đến khi được gửi lại hoặc xóa.
  * Vàng, "N nhắc bị bỏ qua vì quá giờ": nhắc `SKIPPED` với `skip_reason = LATE` có `finished_at` trong 48 giờ qua; tự hết sau 48 giờ để không treo mãi một nhắc trễ từ tuần trước. Nhắc `TARGET_CLOSED` không hiện.
  * Tự làm mới mỗi phút và khi quay lại tab.
* **Tạo nhắc.** **[Mới 20/12/2026]**
  * Qua API riêng của nhắc việc, gọi **sau khi** task hoặc sự kiện đã lưu; không gộp vào request tạo task hay sự kiện, nên hợp đồng API cũ không đổi. Tạo nhắc lỗi không làm mất bản ghi đã lưu: form chuyển sang chế độ sửa của bản ghi vừa tạo, báo lỗi, và "Thử lại" chỉ tạo lại nhắc (không tạo trùng task hay sự kiện).
  * Giờ nhắc là giờ tuyệt đối. API nhận và trả ngày giờ địa phương theo `app_user.timezone`; máy chủ quy đổi trong `EventTimes` (cùng nguyên tắc E2, vẫn đúng một lớp quy đổi). Giờ đã qua: 400.
  * Không có thao tác sửa nhắc: xóa rồi tạo lại.
  * Nút chọn nhanh chỉ để điền giờ (vẫn lưu giờ tuyệt đối):
    * Task: "07:00 ngày hạn", "07:00 hôm trước". Không bật sẵn: bật sẵn cho mọi task sẽ thành hàng chục tin lúc 07:00. **[Sửa 22/12/2026]** Nhắc trước hạn 60 phút do máy chủ tự tạo (mục **Nhắc tự động trước hạn**), không phải nút chọn nhanh.
    * Sự kiện có giờ: "trước 15 phút" (**bật sẵn khi tạo mới**, bỏ chọn được), "trước 1 giờ".
    * Sự kiện cả ngày: "07:00 ngày diễn ra". Không bật sẵn ("trước 15 phút" sẽ thành 23:45 hôm trước).
    * Khi sửa sự kiện không bật sẵn gì, để khỏi tạo nhắc trùng.
    * Nút nào cho ra giờ đã qua thì tắt. "Hiện tại" lấy từ máy chủ theo `app_user.timezone` (như `today` ở E6), không dùng đồng hồ hay múi giờ trình duyệt.
* **Hộp xác nhận xóa.** **[Mới 20/12/2026]**
  * Xóa task: nói số nhắc bị xóa theo, **gồm cả nhắc của các subtask** (xóa task cha kéo theo subtask, A3).
  * Xóa sự kiện: nói số nhắc bị xóa theo.
  * Xóa Project hoặc Goal: không nói về nhắc, vì task chỉ về Inbox (hoặc Project chỉ mất liên kết Goal); nhắc vẫn còn.
* **Kênh gửi.** Interface `NotificationSender`, bản đầu là Telegram. **[Mới 20/12/2026]** Chế độ gửi chọn bằng `app.notify.sender` (biến `APP_NOTIFY_SENDER`), nhận `log` hoặc `telegram`, **không có giá trị mặc định**: thiếu hoặc sai thì app không khởi động (như `APP_JWT_SECRET`), vì "gửi" vào log mà vẫn ghi `SENT` là lỗi im lặng nặng nhất. `.env.example` và cấu hình test đặt `log`; `app.env` của bản thật đặt `telegram`. Với `telegram`, `APP_TELEGRAM_BOT_TOKEN` và `APP_TELEGRAM_CHAT_ID` bắt buộc, thiếu thì không khởi động; script phát hành kiểm các biến này trong `app.env` và dừng **trước** khi đụng vào bản đang chạy (bản thật từ chối cả `log`, biến lặp hai lần và file xuống dòng kiểu Windows; kiểm thêm đồng hồ máy chủ đã đồng bộ NTP vì giờ nhắc tính từ đồng hồ đó; không bao giờ in giá trị). Dòng log khởi động ghi chế độ gửi. Bot token chỉ nằm trong `.env` và `app.env` (không commit, không in ra log, kể cả trong thông báo lỗi kết nối, vì URL gọi Telegram chứa token; không bật log debug cho HTTP client). `chat_id` lưu ở `app_user.telegram_chat_id`, đồng bộ từ `.env` khi khởi động như tên đăng nhập. Tin nhắn là chữ thường (không Markdown), giọng quản gia (QG1); mọi giờ trong tin nhắn theo `app_user.timezone`. **[Mới 19/12/2026]** Cảnh báo backup và cảnh báo máy chủ ngừng chạy **không** đi qua kênh này mà qua tích hợp Telegram của healthchecks.io: tín hiệu phải đến từ bên ngoài máy được theo dõi, vì khi máy ảo hay app chết thì bot của PIS cũng chết theo và không báo được gì.
* **Bộ lập lịch.** **[Mới 20/12/2026]** Quét mỗi 60 giây (cấu hình được). Mỗi vòng lấy tối đa một số nhắc đến hạn (cấu hình được), theo thứ tự giờ nhắc; phần còn lại để vòng sau. Mỗi nhắc xử lý và bắt lỗi **riêng**, trong transaction riêng, để một nhắc hỏng không chặn các nhắc sau; việc gọi kênh gửi nằm ngoài transaction. Nhắc bị xóa trong lúc đang gửi: nhật ký vẫn ghi, không gắn nhắc. "Quét thành công" nghĩa là vòng quét chạy hết, không phải mọi nhắc đều gửi được; app ghi mốc lần quét thành công gần nhất. Bộ lập lịch tắt được bằng cấu hình và luôn tắt khi chạy test (test gọi thẳng phần xử lý với đồng hồ cố định).
* **Giám sát bộ lập lịch.** **[Mới 20/12/2026, làm ở lát 5.7]** `GET /actuator/health` không cần token và chỉ trả trạng thái (xem **Bảo mật API**). Health báo `DOWN` khi mốc quét thành công gần nhất cũ hơn **5 phút**; 5 phút đầu sau khi khởi động vẫn tính `UP`; bộ lập lịch tắt bằng cấu hình thì không xét. Health gồm cả CSDL và dung lượng đĩa (mặc định của Spring Boot; `SpaFallbackTest` kiểm hai thành phần `db`, `diskSpace` có mặt). Heartbeat (healthchecks.io) gọi health thay cho `GET /`, nên báo cả khi app còn chạy mà bộ lập lịch kẹt hoặc CSDL hỏng. Healthcheck của container **vẫn dùng `GET /`**: nó chỉ trả lời "bản mới đã lên chưa" để quyết định phát hành thành công; gộp với health thì một lần CSDL chập chờn hay bộ lập lịch chậm cũng làm lần phát hành bị coi là hỏng.
* **Kiểm tra kênh.** 16/12/2026, từ laptop dev: bot gọi được `getMe`, `getUpdates`, `sendMessage`; tin đến iPhone dùng dữ liệu di động Viettel. 18/12/2026, từ máy chạy bản thật (máy ảo Ubuntu trên Hyper-V ở máy bàn): `getMe` và `sendMessage` đều `ok`, tin đến iPhone. Telegram từng bị chặn ở Việt Nam từ 25/5 đến 10/7/2025, mức chặn khác nhau theo nhà mạng, và chưa thấy thông báo rút lệnh, nên việc hiện `FAILED` trên giao diện là bắt buộc chứ không phải tùy chọn.

**R13. Lời dặn** **[Mới 27/12/2026]**. Task và sự kiện có thêm ô Lời dặn, tối đa 500 ký tự, hiện nguyên văn trong **mọi** tin nhắc của mục đó, ở dòng "Dặn: …". Lời dặn thuộc về mục, không thuộc về từng giờ nhắc, nên dời hạn hay dời lịch không làm mất.
* Tách khỏi Mô tả vì tin nhắc nằm trên máy chủ của Telegram: Mô tả không bao giờ rời PIS theo đường nhắc, còn lời dặn là câu chủ cố ý cho gửi. Ô trên web nói rõ điều này.
* AI không viết lại lời dặn. Lời dặn không đưa vào vector tìm kiếm (H5) và không có trong bản gửi Claude (H9).

**R14. Việc phải chờ nhau** **[Ghi lại 27/12/2026, mã có từ lát C]**. Một task phải chờ tối đa **một** task khác (`blocked_by_task_id`); nhiều task có thể cùng chờ một task, kể cả khác Project hay ở Inbox.
* Không nhận quan hệ tạo ra vòng chờ nhau (409): vòng thẳng (A chờ B, B chờ A), vòng dài, và vòng ngầm qua task cha, vì task cha vốn đã chờ các subtask (R4).
* Task cha và subtask của nó không chờ nhau (409). Tự chờ chính mình, hoặc chờ một task không tồn tại, là 400.
* "Bị chặn" chỉ là **nhãn**, tính khi đọc: task còn mở và task nó chờ cũng còn mở. Không đổi trạng thái, không khóa nút Xong (T3, T9).
* Xóa task được chờ thì các task đang chờ tự hết bị chặn (A3).

**R15. Tìm và lọc trên trang Task** **[Mới 27/12/2026]**. Trang lọc ngay trên danh sách đã tải (theo ô Xem), nên gõ tới đâu ra kết quả tới đó và không cần API mới. Có ô tìm và bốn ô lọc; mọi điều kiện phải thỏa **cùng lúc**. Ô Xem và bốn ô lọc nằm trong nút **Lọc**; đang lọc gì thì hiện thành nhãn ngay dưới ô tìm, bấm nhãn để bỏ riêng điều đó.
* **Ô tìm:** mọi chữ đang gõ đều có trong tiêu đề hoặc mô tả, không phân biệt hoa thường, dấu và thứ tự, như ô tìm Memory (H12).
* **Trạng thái:** mặc định là "Đang mở", tức các khối có task gốc còn mở, kể cả subtask đã xong bên trong. Chọn một trạng thái thì xét từng việc; "Mọi trạng thái" thì hiện hết.
* **Hạn:** "Quá hạn", "Hạn hôm nay", "Hạn 7 ngày tới" lấy từ chính dữ liệu của trang Hôm nay (T3 đến T6), kể cả việc gắn với một sự kiện hôm nay, nên luôn ra đúng những việc như trang đó và lệnh `/tre` (TG1). "Không có hạn" là việc lá đang mở mà cả nó lẫn task cha đều không có hạn (T4).
* **Ưu tiên, Tag và chữ của task cha tính cho cả các subtask của nó.** Ví dụ lọc Tag "KLTN" cùng "Hạn 7 ngày tới" thì ra các subtask sắp tới hạn của khối có Tag đó, dù subtask không gắn Tag.
* **Hiển thị:** subtask khớp thì task cha hiện theo để biết nó thuộc việc nào; subtask không khớp thì ẩn, và ngay dưới task cha ghi đang ẩn bao nhiêu. Dòng kết quả đếm subtask, task không có subtask đếm là một. Đang xem việc mở mà có việc khớp đã đóng thì dòng này nói ra, để khỏi tưởng là mất việc.
* Việc đang mở khung sửa và việc vừa thêm luôn hiện, dù không khớp.
* Bốn ô lọc nằm trên URL như ô Xem, tải lại trang vẫn giữ. Chữ trong ô tìm thì chỉ giữ trong trang.

## Bảo mật API **[Mới]**

Hệ một chủ, không phân quyền theo vai trò: mọi lỗi xác thực (thiếu, sai, hết hạn token) là **401**; **403 không áp dụng trong 1.0** (CSRF tắt vì dùng bearer token, không có luật theo vai trò, không cấu hình CORS). Bản chạy một cổng chỉ mở thêm đường dẫn file tĩnh; mọi đường dưới `/api` (kể cả đường không tồn tại) vẫn trả 401 khi không có token, không bao giờ rơi về `index.html`. Swagger (`/v3/api-docs`, `/swagger-ui`) chỉ có ở profile `dev`.

**[Mới 20/12/2026, từ lát 5.7]** Thêm đúng một đường không cần token: `GET /actuator/health`, để heartbeat gọi được; không token thì chỉ trả trạng thái (`UP` hoặc `DOWN`), không trả chi tiết. Có token (chủ tài khoản) thì thấy thêm các thành phần (`db`, `diskSpace`, `reminderScheduler`) để tìm nguyên nhân khi `DOWN`. Mọi đường `/actuator/**` khác vẫn cần token (R12, mục Giám sát bộ lập lịch).

**[Mới 20/12/2026, bước 7]** Sai mật khẩu ở hộp xác nhận Xóa toàn bộ trả **400** (mã `PASSWORD_MISMATCH`), không phải 401: phiên đăng nhập vẫn hợp lệ, chỉ là xác nhận sai, và 401 sẽ làm giao diện đăng xuất (mục D8).

## Thống kê (ghi nhận)

* Thống kê hoàn thành đo trên **task lá**: `completed_at` của task cha là suy ra nên đếm cả cha lẫn con sẽ đếm đôi.
* "Lá" được xác định **tại thời điểm truy vấn**: task từng hoàn thành khi còn là lá, sau đó được thêm subtask, không còn được tính ở lá.

## Thay đổi phạm vi so với A5 cũ (ghi lại, không xóa lặng lẽ)

1. Luật "mở lại task DONE thì về TODO, progress 0" áp cho **task lá**; task cha theo R4.
2. Tiến độ Goal **không** loại Project ARCHIVED (giữ đúng A5 gốc); đã cân nhắc loại và bỏ vì tiến độ Goal sẽ tụt khi người dùng chỉ cất một Project đã hoàn thành.
3. Thêm hai mốc thời gian (`cancelled_at`, `completed_at` của Goal và Project) vì mốc đã qua không thể lấp lại, cần cho L2B.
4. R12: bỏ luật "đổi nhắc sang `SKIPPED` ngay khi task đóng", chuyển sang **xét lúc gửi** (16/12/2026).
5. R12: cảnh báo backup chuyển từ bot Telegram của PIS sang healthchecks.io (19/12/2026).
6. R12: nhắc của task dời theo **số ngày** và giữ giờ trong ngày (trước đây dời đúng độ lệch, làm nhắc buổi sáng lùi sang chiều hôm trước khi sửa hạn 23:59 thành giờ thật); sự kiện chỉ dời đúng độ lệch khi có giờ cả trước và sau khi sửa (20/12/2026).
7. R12: `SKIPPED` có thêm trong nhật ký gửi; thêm bốn cột theo dõi lần gửi và hai lý do bỏ qua (`LATE`, `TARGET_CLOSED`); banner chỉ hiện nhắc bỏ qua vì `LATE` (20/12/2026).
8. R12: lỗi gửi chia thành lỗi cố định (`FAILED` ngay) và lỗi tạm thời (thử lại); lỗi bất ngờ trong mã tính là một lần thử; gửi lại hàng loạt chỉ trong cửa sổ 12 giờ (20/12/2026).
9. R12: chế độ gửi `app.notify.sender` không có giá trị mặc định; thêm luật tạo nhắc, hộp xác nhận xóa, bộ lập lịch, và giám sát bộ lập lịch qua `/actuator/health` (20/12/2026).
10. Thống kê: "dời hạn" chỉ tính khi hạn sang **ngày** muộn hơn (S5), vì sửa hạn 23:59 thành giờ thật cũng ghi lịch sử; task đã hủy có subtask không tính chính nó (S4) (21/12/2026).
11. R12: thêm nhắc tự động trước hạn 60 phút cho mọi task có hạn riêng, kể cả hạn 23:59; thay cho nhận định cũ "trước hạn N giờ vô nghĩa" (22/12/2026).
12. PIS 2.0: AI trong nhà chỉ chọn hàm, Java trả lời (luật H1 đến H8); vector phủ cả task và sự kiện, không chỉ Memory (23/12/2026).
13. PIS 2.0: Claude báo cáo vào PIS qua MCP (luật C1 đến C7) chuyển sang sau khi nộp khóa luận. Trước lúc đó, mọi đường qua Telegram và AI chỉ đọc dữ liệu công việc; phần tạo task và đánh dấu hoàn thành của FR-TG-02 cũng để sau (23/12/2026).
14. PIS 2.0: chốt luật H1 đến H9. OI-01 chọn mô hình chạy trong nhà; Claude là phần mở rộng, chỉ gọi khi chủ bấm nút (H9). Gọi thẳng Ollama và thư viện của Anthropic, không dùng LiteLLM. Lên máy chủ hai lần: v0.7.0 (nhắc trước hạn và ba lệnh Telegram, chưa có AI), v0.8.0 (AI trong nhà và Memory) sau khoảng 10/1/2027 (23/12/2026).
15. PIS 2.0: sửa H1, H2, H3, H7 theo số đo của Spike. Java đọc thời gian từ câu hỏi thay cho 4B; `bge-m3` chạy bằng CPU và nằm sẵn trong RAM (23/12/2026).
16. PIS 2.0: chốt luật ba lệnh Telegram (TG1 đến TG6). `/tuan` theo trang Lịch, có cả sự kiện, thay cho mục "7 ngày tới" của trang Hôm nay (23/12/2026).
17. PIS 2.0: bot nói giọng quản gia ("tôi" và "cậu chủ"), trả lời câu xã giao và tự gửi tin buổi sáng (QG1 đến QG5). Tin buổi sáng là phần tóm tắt của FR-PRO-01, làm sớm vì không cần AI; phần gợi ý ưu tiên vẫn để PIS 3.0. `/tre` kể thêm việc quá hạn gắn với một sự kiện hôm nay (23/12/2026).
18. D7: bản không phải máy chủ ghi tên môi trường ở đầu mọi tin Telegram và trên thanh đầu trang web; không đặt tên thì là `dev` (24/12/2026).
19. PIS 2.0: thêm luật cho worker AI (H10), kèm một **thay đổi so với đề cương**. Đề cương ghi AI Worker (FastAPI, pgvector) lo cả nạp, lập chỉ mục và truy xuất. Nay worker không vào CSDL: nó tạo vector và viết câu trả lời, còn Java lưu vào pgvector và tìm (H5). Hai căn cứ: phải tìm cả theo chữ, mà tiêu đề và mô tả của task, sự kiện nằm ở schema `core`, nơi BR-21 không cho worker đọc (số đo ở H5); và worker sẽ giữ khóa Claude. pgvector vẫn lưu và tìm vector trong PostgreSQL, chỉ đổi bên gọi (24/12/2026).
20. PIS 2.0: sửa H1, câu hỏi hai ý thì Java cắt ra và hỏi 4B từng ý, thay cho hỏi cả câu một lần. Đã đo trên 20 câu mới do người khác viết (24/12/2026).
21. PIS 2.0: làm xong phần hỏi đáp trên dữ liệu công việc (trang Trợ lý) và chốt các luật còn để ngỏ: nội dung câu trả lời của từng hàm (H4), giờ hạn 20 giây và ba mã lỗi (H7), bản thực nghiệm chạy bằng profile `exp` (H8), nhật ký hỏi AI (H11). **Khác bảng yêu cầu:** chưa làm bảng `CHAT_MESSAGE`; cuộc trò chuyện chỉ nằm trong trình duyệt, máy chủ không lưu câu hỏi và câu trả lời (24/12/2026).
22. PIS 2.0: làm Memory và tìm kiếm (H5, H6, H12). **Khác bảng yêu cầu** (FR-MEM-01, BR-25 và bảng `MEMORY`): không chia năm loại, không có trạng thái duyệt và độ tin cậy. Hai đường vào đều do chủ tự bấm lưu nên cái gì đã nằm trong bảng là đã duyệt. Khi nào AI được tự đề xuất Memory thì thêm trạng thái chờ duyệt bằng một migration. Tìm theo chữ dùng BM25 trong Java thay cho full-text của PostgreSQL; đoạn chữ của sự kiện có thêm địa điểm (24/12/2026).
23. PIS 2.0: đổi sang `qwen3.5:4b` và bắt 4B viết lại điều được hỏi trước khi chọn hàm (H1, H6, H7). Chốt cách chấm ba cấu hình của khóa luận: hai người chấm mù (H8) (25/12/2026).
24. PIS 2.0: sửa luật đọc thời gian (H3): "tới" nghĩa là "đến", tuần và tháng nói một lần cho nhiều mốc, khoảng chỉ nói một đầu; `STATS` không lấy một ngày hay một tháng ở tương lai. Hai người chấm khóa luận đọc lại thêm các bài cả hai cùng ghi Sai (H8) (26/12/2026).
25. PIS 2.0: có kết quả ba cấu hình của khóa luận (H8) và năm lần đo câu đầu tiên sau lúc nghỉ (H7) (26/12/2026).
26. PIS 2.0: bot Telegram chuyển câu hỏi của chủ cho AI trong nhà (TG7), trước đây bot trả lời "chưa hiểu". Bot vẫn chỉ đọc (26/12/2026).
27. PIS 2.0: làm xong nút Hỏi Claude (H9). **Chặt hơn bản chốt ngày 23/12:** không loại dữ liệu nào được gửi sẵn, chủ mở từng loại cho từng lần và bỏ được từng dòng ở màn xem trước. Không gọi Claude thật để thử nghiệm (26/12/2026).
28. PIS 2.0: hỏi Claude được ngay trong một nhóm Telegram có bot Claude (TG8): PIS đăng bản xem trước, chủ đồng ý, bot Claude trả lời dưới câu hỏi. **Đổi so với bản viết trước đó trong ngày:** bản xem trước không còn chỉ nằm trên web. Mô tả, lý do dời hạn, địa điểm và Memory thì vẫn chỉ mở được trên web (26/12/2026).
29. PIS 2.0: thêm, dời và dặn qua tin nhắn (TG9), lời dặn trong tin nhắc (R13), gọi Claude bằng lời (TG10), và bot đáp khi được gọi (QG2, QG3). **Đổi so với TG7:** bot không còn chỉ đọc, nhưng chỉ ghi sau khi chủ bấm Lưu. Memory vẫn chỉ lưu trên web (27/12/2026).
30. PIS 2.0: bot biết mình là ai (QG2, QG3), trò chuyện được bằng AI trong nhà (QG6) và nhớ mấy câu vừa nói (QG7). **Đổi so với H4:** khi sổ không có gì, 4B được hỏi thêm một lần xem chủ có đang trò chuyện không. Bản thực nghiệm tắt phần này, nên số đã đo ở H8 không đổi (27/12/2026).
31. Tài liệu thiết kế sửa cho khớp bản v0.10.0: bảng yêu cầu, bảng thực thể và thuộc tính, ERD khái niệm, bản đồ miền, ảnh ERD. Không đổi mã. So với bảng yêu cầu bản đầu (27/12/2026):
    * **Chuyển sang hướng phát triển:** Note (FR-NOTE-01), tìm toàn văn (FR-NOTE-03), Import (FR-IMP-01 đến 03), việc lặp lại (FR-TASK-06), nhật ký thay đổi (FR-SYS-01), MCP (FR-MCP-01). Riêng nhật ký thay đổi thì chưa có quyết định bỏ, còn chờ chủ xác nhận (OI-07).
    * **Làm khác:** xóa mềm và thùng rác 30 ngày thành Hủy và Xóa vĩnh viễn (R11); đổi mật khẩu và nối Telegram thì khai trong file cấu hình, không có màn hình và mã xác nhận; một JWT 30 ngày thay cho token 60 phút kèm refresh token; không khóa tài khoản sau 5 lần sai; tên Project được trùng; tên Tag phân biệt hoa thường.
    * **Làm một phần:** trang Task mới lọc theo Project và trạng thái, chưa có ô tìm và lọc theo Tag, hạn, ưu tiên (FR-TASK-05, OI-08); lịch chưa có dạng tuần (FR-CAL-02); Telegram chưa xóa và chưa đánh dấu xong được (FR-TG-02).
    * **Thêm vào bảng 12 yêu cầu đã làm mà bảng còn thiếu:** Goal và tiến độ, subtask và việc chờ nhau, dời hạn, trang Hôm nay, thống kê, nhắc trước hạn, lời dặn, báo nhắc hỏng, xuất dữ liệu, xóa toàn bộ, giám sát, quản gia.
32. Làm xong ô tìm và bốn ô lọc của trang Task (R15), nên FR-TASK-05 đủ như bảng yêu cầu bản đầu (OI-08). Chốt hai việc còn treo: nhật ký thay đổi (FR-SYS-01, OI-07) là **hướng phát triển**, vì PIS chỉ có một người dùng mà làm thì phải sửa mọi chỗ ghi dữ liệu; mục "Tuần này" (T10) để sau khi nộp khóa luận (27/12/2026).
33. Sắp xếp lại bố cục web sau một lượt góp ý: năm mục chính ở thanh bên; việc quá hạn gom một dòng, thêm Làm trước, Thêm nhanh và Hoàn tác (T9); mỗi việc một dòng với menu "⋯" (R11); lọc gộp vào một nút (R15); Project lồng trong Goal; có phím tắt. **Không đổi API, CSDL hay luật tính.** Tiến độ vẫn theo R9: 100% nghĩa là mọi việc **đã nhập** đều xong, không phải Goal đã xong, nên web ghi kèm số việc đã nhập và nói rõ khi Goal vẫn đang làm (27/12/2026).
34. PIS 3.0: thêm nhóm luật P (đề xuất chủ động), làm hai đợt là im lặng rồi mới nhắn. **Khác lộ trình, phần E:** Java phát hiện và soạn câu, nên không có hàng đợi `ai_jobs` và đường `/internal/analyze-event`; quét một lượt mỗi sáng thay cho mỗi 15 đến 30 phút, nên không cần máy chạy 24/7; hành động là Dời và Đã xong, còn chia nhỏ việc chuyển sang nhờ Claude (P13); mốc đạt là từ 20 đề xuất thay cho trên 50 (P11). Chốt BR-27: mỗi ngày nhiều nhất một tin chủ động, trong đó tối đa ba đề xuất. Nút Đã xong trên Telegram (FR-TG-02) làm ở đợt nhắn, sớm hơn dự định (chủ duyệt ngày 1/1/2027).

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

**E8. Nhắc việc của sự kiện** theo R12: dời khi đổi giờ bắt đầu hoặc đổi giữa cả ngày và có giờ, nút chọn nhanh, hộp xác nhận xóa. **[Mới 20/12/2026]**

---

## A5 bổ sung: Trang Hôm nay (bước 6a) **[Mới 20/12/2026]**

Trả lời câu hỏi "hôm nay làm gì, cái gì đã trễ". Luật phân loại nằm ở **máy chủ** (một lớp thuần, có test), để giao diện web, lệnh Telegram "xem việc hôm nay" (FR-TG-02) và tóm tắt đầu ngày (FR-PRO-01) dùng chung một luật. Không có migration.

**T1. Phạm vi và tên.** API `GET /api/today`, trang "Hôm nay" là trang chủ `/` của giao diện. Trang chỉ đọc; thao tác trên trang (Xong, Đổi hạn, Hủy) dùng lại thao tác task có sẵn (R3, R6, R10), và ô Thêm nhanh dùng lại TG9. Trang này **không phải thống kê**: tỷ lệ hoàn thành, số lần dời hạn và các số đo khác vẫn là mục thống kê của phạm vi 1.0, làm sau; tên `dashboard` để dành cho phần đó.

**T2. Thời điểm.** `now` lấy từ đồng hồ máy chủ; `today` là ngày của `now` theo `app_user.timezone`. Mọi ranh giới ngày tính theo múi giờ tài khoản, qua `EventTimes` (như E6). Phản hồi kèm `timezone`, `today`, `now` để giao diện không dùng đồng hồ hay múi giờ trình duyệt.

**T3. Task được xét.** Task **lá** (R1) đang mở (`TODO`, `IN_PROGRESS`), không nằm trong khối đã đóng (R7: Project hoặc Goal chứa nó không còn `ACTIVE`; đây cũng là định nghĩa "đích đã đóng" của R12). Task ở Inbox luôn được xét. Task cha (có con đủ điều kiện) không bao giờ có dòng riêng: trạng thái của nó suy ra từ con (R4) nên nút Xong vô nghĩa. Task bị chặn vẫn được xét và vẫn đánh Xong được: cờ chặn chỉ để hiển thị (lát C).

**T4. Hạn hiệu lực.** Bằng `due_at` của chính task; nếu trống và task là subtask thì lấy `due_at` của task cha (subtask chỉ một cấp, R2); vẫn trống thì task không có hạn. Phản hồi ghi nguồn hạn (của chính task hay của task cha) và tên task cha. Hạn hiệu lực tính khi đọc, không lưu, không đổi R10: dời hạn luôn chỉ đổi hạn của chính task.

**T5. Phân mục.** Mỗi task hiện **tối đa một lần** trên trang. Xét theo thứ tự, task rơi vào mục đầu tiên khớp:
1. **Trong dòng sự kiện hôm nay** (T6).
2. **Quá hạn:** hạn hiệu lực `< now`.
3. **Hôm nay:** `now <=` hạn hiệu lực `<` 00:00 ngày mai. Task hạn 23:59 hôm nay ở đây đến hết ngày.
4. **7 ngày tới:** ngày của hạn hiệu lực từ `today + 1` đến `today + 7`, **bao gồm cả hai đầu** (đủ 7 ngày, gồm cùng thứ của tuần sau). Gom theo ngày.
5. **Đang làm:** task `IN_PROGRESS` chưa rơi vào mục nào ở trên (không có hạn, hoặc hạn sau `today + 7`).

Task `TODO` không có hạn hoặc có hạn sau `today + 7` không hiện (vẫn ở trang Task). Thứ tự trong mỗi mục: hạn hiệu lực tăng dần (không có hạn xếp cuối), rồi ưu tiên (1 trước), rồi `task_id`.

**T6. Sự kiện hôm nay.** Đúng luật E6 cho ngày `today`: gồm sự kiện qua nửa đêm từ hôm qua, sự kiện kết thúc đúng 00:00 hôm nay không hiện, thứ tự cả ngày rồi kéo dài từ hôm trước rồi giờ bắt đầu. Sự kiện gắn một task thỏa T3 thì task đó hiện **trong dòng sự kiện** (kèm nút Xong, và nhãn "Quá hạn" nếu hạn hiệu lực `< now`) và không hiện lại ở mục khác. Nhiều sự kiện hôm nay cùng gắn một task: task nằm ở sự kiện đầu tiên theo thứ tự trên; các sự kiện sau chỉ ghi tên task. Sự kiện gắn task không thỏa T3 (đã `DONE` hay `CANCELLED`, là task cha, nằm trong khối đã đóng) chỉ ghi tên task và trạng thái, không có nút.

**T7. Số đếm "xong trong 7 ngày".** Số task **lá** (xác định tại thời điểm truy vấn, mục Thống kê) ở trạng thái `DONE` có `completed_at` từ 00:00 ngày `today - 6` (theo múi giờ tài khoản) đến `now`. Không đếm task cha (đếm đôi). Tính mọi task lá, kể cả trong khối đã đóng và Inbox.

**T8. Tiến độ Goal.** Các Goal `ACTIVE` kèm tiến độ theo R9, dùng đúng công thức hiện có (`ProgressCalculator`), không tính lại theo cách khác.

**T9. Giao diện.**
* Tự làm mới mỗi phút và khi quay lại tab, nên tab mở qua đêm tự sang ngày mới theo `today` của máy chủ.
* **[Sửa 27/12/2026] Quá hạn gom thành một dòng** ("13 việc quá hạn, cũ nhất từ 12/12"), để không đẩy việc của hôm nay xuống dưới. Mở ra bằng hai cách: "Xem hết" hiện danh sách, 20 dòng đầu kèm "Hiện thêm N" (API vẫn trả đủ); "Xử lý lần lượt" hiện từng việc một theo thứ tự T5, chọn Xong, Bỏ qua, Hủy việc hoặc đổi hạn.
* **[Mới 27/12/2026] Làm trước:** tối đa ba việc đầu, lấy đúng thứ tự mục và thứ tự dòng của T5, không tính việc quá hạn. Phần còn lại giữ nguyên mục của nó, nên mỗi việc vẫn hiện tối đa một lần. Không chấm điểm và không lưu lựa chọn nào.
* **[Mới 27/12/2026] Thêm nhanh:** gõ một câu có ngày giờ, xem bản nháp rồi mới lưu. Cùng luật và cùng đường gọi với TG9.
* Nút **Xong** dùng thao tác đặt `DONE` có sẵn (R3). Task bị chặn hiện nhãn "Đang bị chặn bởi X", nút Xong vẫn bật.
* Việc quá hạn có nút **Đổi hạn** (R10, thao tác dời hạn có sẵn) chỉ khi hạn là của chính task. Hạn kế thừa từ task cha thì ghi "hạn theo task cha X" và không có nút: đổi ở subtask sẽ âm thầm gán cho nó một hạn riêng, phá luật kế thừa. Đổi nhanh sang hôm nay, ngày mai, tuần sau thì giữ giờ của hạn cũ; sang hôm nay mà giờ đó đã qua thì lấy 23:59, nếu không việc lại quá hạn ngay.
* **[Mới 27/12/2026] Hoàn tác:** đánh dấu xong hoặc hủy một việc, ở trang nào cũng vậy, thì có lời mời Hoàn tác trong 8 giây. Hoàn tác là Mở lại (R3) rồi đặt lại phần trăm cũ; nhắc chưa tới giờ vẫn đi như thường (R12, mục Xét lúc gửi). Hủy task cha thì không mời, vì Mở lại không mở lại các subtask đã bị hủy theo (R6).
* Subtask hiện kèm tên task cha. Banner nhắc việc (R12) giữ nguyên, trang không lặp lại.

**T10. Để sau, ghi lại để không bỏ sót.**
* **"Tuần này"** (số buổi xong trên tổng trong tuần của một task cha, ví dụ thể dục 2/5): cần luật mới (tuần bắt đầu thứ mấy, đếm theo hạn hay theo ngày xong, có tính subtask đã hủy không). **Quyết ngày 27/12/2026: để sau khi nộp khóa luận,** vì mới dùng thật một tuần, chưa đủ để biết nên đếm theo hạn hay theo ngày xong. Dữ liệu thật ngày 20/12/2026: 23 subtask, 18 có hạn riêng, 5 không có hạn.
* **Thống kê** (T1): đã làm ở bước 8 (S1 đến S11).

**T11. Hạn task trên Lịch (bước 6b.1) [Mới 20/12/2026].** Mỗi ngày của agenda (E6) có thêm danh sách task có hạn trong ngày đó, tính ở máy chủ bằng đúng luật của trang Hôm nay:
* Task được xét như T3 (lá đang mở, không trong khối đã đóng); `DONE`, `CANCELLED` không lên Lịch. Lịch để nhìn trước; việc đã làm thuộc phần thống kê.
* Task nằm ở ngày của **hạn hiệu lực** (T4, gồm hạn kế thừa từ task cha), theo múi giờ tài khoản, nếu ngày đó trong khoảng xem. Task quá hạn chỉ nằm ở **ngày hạn gốc**, không lặp lại vào hôm nay (mục Quá hạn của trang Hôm nay lo việc đó).
* Mỗi task một lần trong ngày: task gắn một sự kiện **cùng ngày hạn** thì hiện trong dòng sự kiện đầu tiên gắn nó (thứ tự E6), như T6; không thì hiện thành dòng hạn riêng ở phần "Hạn trong ngày" bên dưới các sự kiện, không trộn vào trục giờ của sự kiện ("lúc này làm" khác "xong trước giờ này").
* Trong ngày: hạn tăng dần, rồi ưu tiên, rồi `task_id`. Mỗi task có nút Xong (R3). Ngày chỉ có hạn task, không có sự kiện, vẫn hiện.

---

## A5 bổ sung: Dữ liệu, xuất và xóa toàn bộ (bước 7) **[Mới 20/12/2026]**

Hai chức năng trên trang **Dữ liệu**: **Xuất** toàn bộ dữ liệu ra một file JSON (NFR-12, phạm vi 1.0 "Export JSON một chiều") và **Xóa toàn bộ** dữ liệu mà vẫn giữ tài khoản. 1.0 **không có import**: file xuất không nạp ngược vào PIS được; đường lùi duy nhất sau khi xóa là bản `pg_dump` (mục Backup của README). Không có migration.

**D1. Phân loại bảng (một danh sách dùng chung).** Mọi bảng thật (`BASE TABLE`, không tính view) trong schema `core` và `ai` thuộc **đúng một** nhóm:
* **Dữ liệu** (13 bảng): `goal`, `project`, `task`, `tag`, `task_tag`, `calendar_event`, `reminder`, `notification_log`, `task_reschedule_history`, `suggestion`, `ai.ai_log`, `ai.memory`, `ai.claude_request`. Được xuất và bị Xóa toàn bộ.
* **Tài khoản**: `app_user`. Được xuất (trừ cột ở D3), **không** bị xóa.
* **Hệ thống**: `flyway_schema_history` (nằm ở schema `core`, nên phải xếp sẵn vào nhóm này) và `ai.embedding`. Không xuất, không có lệnh xóa riêng. Phiên bản schema ghi ở đầu file (D2). Vector tạo lại được từ dữ liệu gốc nên không cần xuất, và mất theo khi dòng gốc bị xóa (A3), nên Xóa toàn bộ vẫn không để sót vector nào; có test kiểm.

Danh sách nằm ở **một chỗ** trong mã, theo **thứ tự khóa ngoại**: `app_user`, `goal`, `project`, `task`, `tag`, `task_tag`, `calendar_event`, `reminder`, `notification_log`, `task_reschedule_history`, `suggestion`, `ai_log`, `memory`, `claude_request`. Xuất, tóm tắt và xóa đều đọc danh sách này. Một test so danh sách với `information_schema`: có bảng mới mà chưa xếp nhóm, hoặc danh sách ghi một bảng không còn tồn tại, thì test đỏ, nên không thể có bảng bị xuất thiếu hoặc xóa sót mà không ai biết. Thêm bảng ở migration sau này thì phải quyết nhóm cho nó cùng lúc.

**D2. Định dạng file xuất.** Một đối tượng JSON, UTF-8:
* Phần đầu: `format` = `"pis-export"`; `formatVersion` (bắt đầu từ `1`); `exportedAt` (thời điểm xuất, UTC); `timezone` (múi giờ tài khoản); `schemaVersion` (phiên bản Flyway mới nhất đã chạy thành công).
* `tables`: **mảng** (để thứ tự là một phần của định dạng, không phụ thuộc thứ tự khóa của đối tượng JSON) theo đúng thứ tự D1, mỗi phần tử gồm `name`, `count` (số dòng) và `rows`. `count` luôn bằng số phần tử của `rows`: hai số lệch nhau nghĩa là file bị cắt dở hoặc hỏng, nên test và script đối chiếu (D13) kiểm luôn điều này.
* Mỗi dòng giữ **nguyên dạng bảng CSDL**: tên trường là tên cột (`snake_case`), có id thật và khóa ngoại, đủ mọi cột trừ cột ở D3. Không có số liệu suy ra (tiến độ, cờ bị chặn, hạn hiệu lực): những thứ đó tính lại được từ dữ liệu gốc và sẽ thay đổi khi luật đổi. Cột thêm ở migration sau tự có trong file.
* Giá trị: `timestamptz` là chuỗi ISO-8601 UTC có `Z`; `date` là `YYYY-MM-DD`; số là số JSON; `NULL` là `null`. Dòng trong mỗi bảng xếp theo khóa chính tăng dần.
* `formatVersion` tách khỏi `schemaVersion`: chỉ tăng khi đổi cấu trúc file (trường phần đầu, cách biểu diễn giá trị, cách chia nhóm bảng). Thêm cột hay bảng qua migration thì **không** tăng `formatVersion`, vì `schemaVersion` đã ghi lại.
* Ghi cho người viết import sau này: xếp bảng theo thứ tự khóa ngoại vẫn chưa đủ cho bảng `task`, vì task trỏ vào chính bảng đó (`parent_task_id`, `blocked_by_task_id`; một task có thể bị chặn bởi task có id lớn hơn). Mọi khóa ngoại của schema đều `DEFERRABLE`, nên import chạy trong một transaction với `SET CONSTRAINTS ALL DEFERRED`.
* Tên file `pis-export-YYYYMMDD-HHmm.json` theo giờ tài khoản. Phản hồi có `Content-Disposition: attachment` và `Cache-Control: no-store`.

**D3. Cột được xuất.**
* Bảng nhóm Dữ liệu: xuất **mọi cột**, cột thêm ở migration sau tự có trong file. Đây là nội dung của người dùng; thêm cột bí mật (mã, khóa, token) vào các bảng này là trái thiết kế, và nếu buộc phải thêm thì bảng đó chuyển sang cách của `app_user` dưới đây.
* `app_user`: mỗi cột nằm **đúng một** trong hai danh sách. **Xuất**: `user_id`, `username`, `display_name`, `timezone`, `created_at`. **Loại trừ**: `password_hash`, `telegram_chat_id`. Test đỏ khi bảng có cột chưa xếp (ví dụ sau này thêm mã làm mới phiên hay khóa 2FA), hoặc danh sách ghi một cột không còn tồn tại (bắt luôn việc đổi tên cột). Cùng cách với danh sách bảng ở D1: thứ chưa phân loại thì không được lọt ra file. Test cũng kiểm cột loại trừ không có trong file.

**D4. Ảnh chụp cùng một thời điểm.** Mọi bảng đọc trong **một** transaction chỉ đọc ở mức cô lập **REPEATABLE READ**. Mức mặc định của PostgreSQL (READ COMMITTED) cho mỗi câu truy vấn một ảnh chụp riêng, nên giữa bảng này và bảng kia vẫn có thể lọt thay đổi. Test kiểm mức cô lập ngay trong lúc xuất.

**D5. NFR-12 trong 1.0 mới đạt phần xuất.** Phần "nhập lại" chờ chức năng import (2.0). Ở 1.0 kiểm chứng bằng: test so `count` của từng bảng với số dòng thật; và cổng ở D13 (xuất, xóa, khôi phục bản dump, xuất lại, so hai file). File xuất **không mã hóa** và chứa toàn bộ dữ liệu: trang Dữ liệu ghi rõ, cất nơi an toàn. Không làm trong 1.0: xuất CSV (sinh được từ JSON bằng script), xuất theo lịch, mã hóa file xuất, xóa có chọn lọc.

**D6. Tóm tắt.** Trả số dòng từng bảng theo thứ tự D1 (cả `app_user`), Xóa toàn bộ đang bật hay tắt, và tên môi trường (D7) khi đang bật (tắt thì rỗng).

**D7. Tên môi trường, bật và tắt Xóa toàn bộ.** **[Sửa 24/12/2026]**
* Biến `APP_INSTANCE_NAME`: tên môi trường, chữ thường không dấu, số và gạch ngang, 2 đến 20 ký tự; sai dạng thì app không khởi động. Bản thật là `server`, do `docker-compose.prod.yml` đặt sẵn. Để trống thì là `dev`: quên đặt tên thì bản đó bị coi là bản thử, không bao giờ bị nhầm là bản thật.
* **Nhãn.** Môi trường khác `server` thì mọi tin Telegram (nhắc việc, trả lời lệnh, câu xã giao, tin buổi sáng) mở đầu bằng tên trong ngoặc vuông, ví dụ `[dev]`, và web hiện tên đó cạnh chữ PIS (giao diện hỏi `GET /api/instance`, cần token). Bản thật không hiện gì. Lý do: ngày 24/12/2026 bản dev dùng chung bot với máy chủ nên trả lời bằng dữ liệu thử, mà nhìn tin nhắn thì không phân biệt được.
* Biến `APP_DATA_WIPE_ENABLED`, **mặc định tắt trong mã**: thiếu biến thì rơi về phía an toàn. Dev bật trong `.env`; cấu hình test bật; `app.env` của bản thật để tắt và chỉ bật tạm khi cần (D12).
* Đang bật thì app ghi một dòng `WARN` lúc khởi động, kèm tên môi trường.
* Rủi ro chính của "bật tạm" là quên tắt: script kiểm `app.env` lúc phát hành **từ chối phát hành** khi `APP_DATA_WIPE_ENABLED` có giá trị khác `false` hoặc rỗng (và từ chối biến lặp hai lần, như các biến khác).
* Endpoint xóa **luôn có** trong tài liệu API, bật hay tắt cũng vậy, để kiểu sinh ra cho giao diện (`gen:api`) không phụ thuộc `.env` của từng máy.

**D8. Yêu cầu xóa.** Gửi kèm mật khẩu tài khoản và tên môi trường gõ tay. Máy chủ kiểm theo thứ tự và dừng ở lỗi đầu tiên:
1. Đang tắt: **409** mã `WIPE_DISABLED`. Kiểm trước mật khẩu, để lúc tắt endpoint này không thành chỗ dò mật khẩu.
2. Tên môi trường khác tên của máy chủ (so chính xác): **400** mã `CONFIRMATION_MISMATCH`.
3. Sai mật khẩu: **400** mã `PASSWORD_MISMATCH`. Không trả 401: 401 là lỗi phiên đăng nhập và làm giao diện đăng xuất (mục Bảo mật API).

Gõ tên môi trường thay cho một câu cố định: câu cố định dễ thành phản xạ tay, còn gõ tên buộc người dùng nhìn xem mình đang ở dev hay máy chủ. Giao diện **không** tự so tên: máy chủ so. Không giới hạn số lần thử. Quyết định này dựa trên **hai giả định**, phải xem lại nếu một trong hai thay đổi: (1) app chỉ truy cập được qua mạng riêng Tailscale, không mở ra Internet; (2) Xóa toàn bộ mặc định tắt, và lúc tắt máy chủ dừng ở 409 trước khi kiểm mật khẩu. Bước mật khẩu tồn tại chính để chặn người cầm một token bị lấy cắp (token sống nhiều ngày), nên mỗi lần sai tên môi trường hoặc sai mật khẩu app ghi một dòng `WARN` (không ghi nội dung đã gõ), để các lần thử còn để lại dấu vết.

**D9. Xóa.**
* Xóa mọi dòng của các bảng nhóm Dữ liệu trong **một transaction**, theo thứ tự ngược D1. Lỗi giữa chừng thì không mất dòng nào.
* **Giữ** `app_user` (tên đăng nhập, múi giờ; phiên đăng nhập đang dùng vẫn hợp lệ) và `flyway_schema_history`.
* **Không** đặt lại bộ đếm id: id mới không trùng id trong các file đã xuất, để import sau này không bị đụng.
* Ghi một dòng log số dòng đã xóa của từng bảng, không ghi nội dung.
* Phản hồi: số dòng đã xóa của từng bảng, và `recheckAfterSeconds` (D10).
* Quên luôn mấy câu vừa trò chuyện (QG7).

**D10. Tin đang gửi lúc xóa.** Bộ lập lịch gọi kênh gửi ngoài transaction (R12, mục Bộ lập lịch). Nhắc đã bắt đầu gửi đúng lúc xóa thì tin vẫn đến điện thoại, và dòng nhật ký của lần gửi đó được ghi **sau** khi xóa, thành một dòng `notification_log` không gắn nhắc; dòng này có thể chứa tên task. Tin buổi sáng (QG4) cũng vậy. Không thêm khóa giữa bộ lập lịch và Xóa toàn bộ (tình huống rất hiếm, khóa làm mã phức tạp). Một lần gửi kết thúc chậm nhất bằng thời gian chờ kết nối cộng thời gian chờ phản hồi của kênh gửi (hiện 5 + 10 giây). Thời gian kiểm lại **gắn với hai số đó**: máy chủ tính bằng tổng của chúng cộng 5 giây dự phòng (hiện 20 giây) và trả trong phản hồi xóa (`recheckAfterSeconds`); giao diện không tự ghi cứng con số. Ai tăng thời gian chờ của kênh gửi thì lần kiểm lại tự lùi theo, không thành "báo sạch" giả. Sau khi xóa, trang lấy lại số dòng **ngay** và **thêm một lần** sau thời gian đó; còn dòng nào thì báo và cho xóa lần nữa.

**D11. Giao diện.** Trang **Dữ liệu** (`/data`):
* Bảng số dòng từng loại dữ liệu (D6).
* Nút **Tải bản xuất**: tải bằng `fetch` kèm token rồi lưu thành file (đường link thường không gửi được header `Authorization`). Ghi chú: file chưa mã hóa, chứa toàn bộ dữ liệu, cất nơi an toàn; 1.0 chưa nạp ngược được.
* Vùng **Xóa toàn bộ**: đang tắt thì hiện "Xóa toàn bộ đang tắt trên máy chủ này" (không giấu hẳn), kèm chỉ dẫn bật ở README. Đang bật thì có nút mở hộp xác nhận. Hộp ghi tên môi trường và số dòng sắp mất, nhắc chạy backup trước, có nút Tải bản xuất trước, ô gõ tên môi trường (tắt tự viết hoa và tự sửa chính tả, cho bàn phím điện thoại), ô mật khẩu. Nút Xóa bật khi cả hai ô đã có chữ.
* Xóa xong: làm mới mọi dữ liệu đã lưu tạm trong giao diện, kể cả cuộc trò chuyện ở trang Trợ lý (H4), hiện số dòng còn lại, kiểm lại sau `recheckAfterSeconds` (D10). Mỗi mã lỗi ở D8 có câu báo riêng.

**D12. Quy trình xóa trên máy chủ** (ghi vào README ở bước phát hành):
1. Chạy backup ngay (`sudo systemctl start pis-backup.service`) và kiểm báo thành công.
2. Thêm `APP_DATA_WIPE_ENABLED=true` vào `app.env`, tạo lại container app (tên `server` đã có sẵn, D7).
3. Xóa trên trang Dữ liệu, chờ trang tự kiểm lại số dòng (D10).
4. Bỏ dòng đó khỏi `app.env`, tạo lại container app. Quên bước này thì lần phát hành sau bị chặn (D7).

Xóa nhầm thì khôi phục bản dump của bước 1 theo mục "Quay lui" của README; dữ liệu nhập sau thời điểm dump sẽ mất.

**D13. Cổng trước khi được bật trên máy chủ** (bước phát hành 7.4, làm trên dev): `pg_dump` CSDL dev; xuất; Xóa toàn bộ; khôi phục bản dump vào `pis_db` bằng **đúng các lệnh** của mục "Quay lui" (dừng backend, `pg_restore --clean --if-exists`, chạy lại); xuất lần nữa; kiểm `count` bằng số phần tử `rows` ở cả hai file, so `count` từng bảng, và phần `tables` của hai file phải giống hệt nhau. Ghi kết quả thành một dòng mới trong bảng nhật ký diễn tập khôi phục. Buổi diễn tập 19/12/2026 khôi phục vào Postgres tạm với bảng nghiệp vụ còn trống; cổng này chứng minh thêm hai điều mà Xóa toàn bộ cần: khôi phục vào đúng CSDL đang chạy của app, và có dữ liệu. **Chưa qua cổng thì không bật Xóa toàn bộ trên máy chủ.**

**D14. API.** `GET /api/data/summary` (D6), `GET /api/data/export` (D2 đến D4), `POST /api/data/wipe` (D8, D9). Đều cần token. Chỉ thêm API mới, không sửa API có sẵn.

---

## A5 bổ sung: Thống kê (bước 8) **[Mới 21/12/2026]**

Trả lời câu hỏi "nhìn lại một khoảng thời gian: làm được bao nhiêu, giữ hẹn ra sao, hoãn những gì". Luật tính nằm ở **máy chủ** (một lớp thuần, có test, như `TodayRules`) để giao diện web, lệnh Telegram và AI sau này dùng chung một luật. Không có migration. Trang Hôm nay (T1) không phải phần này.

**S1. Phạm vi và tên.** API `GET /api/dashboard?from=&to=` (tên `dashboard` đã để dành ở T1), trang **Thống kê** `/dashboard` của giao diện. Trang chỉ đọc. `from`, `to` là ngày theo `app_user.timezone`, **bao gồm** cả hai đầu; bỏ trống là 7 ngày đến hôm nay (`today - 6` đến `today`); `to < from` hoặc quá 366 ngày là 400 (cùng luật với agenda, E6). Phản hồi kèm `timezone`, `today`, `now` (như T2). Giao diện có nút nhanh 7, 30, 90 ngày.

**S2. Ảnh chụp, không phải nhật ký.** Mọi số đo tính từ trạng thái **hiện tại** của dữ liệu, nên kết quả của một kỳ đã qua có thể đổi: Mở lại task xóa thời điểm xong cũ (R3); đổi hạn task cha đổi hạn kế thừa của subtask (T4); xóa task xóa cả lịch sử dời hạn của nó (R11); chuyển task sang Project khác đổi bảng theo Project. Đây là chủ ý của 1.0 (không có bảng nhật ký sự kiện). Hệ quả đã biết: ngày 20/12/2026 có số "tạo mới" rất cao vì đó là ngày nhập việc thật lần đầu.

**S3. Ngày và giờ.** Mọi ranh giới ngày tính theo `app_user.timezone` qua `EventTimes`, không theo UTC hay múi giờ trình duyệt. Ca phải có test: task xong lúc 05:30 giờ Việt Nam (22:30 UTC hôm trước) nằm ở ngày 05:30 đó. Khi so thời điểm xong hoặc hủy với hạn, **bỏ phần giây** của thời điểm xong, hủy (hạn nhập từ giao diện có giây bằng 0): task hạn 23:59 xong lúc 23:59:40 là đúng hạn, khớp với điều màn hình hiện.

**S4. Task được tính.** Task **lá** xác định tại thời điểm truy vấn (R1, mục Thống kê ghi nhận), **trừ** task `CANCELLED` có subtask: khi Hủy task cha (R6) các con đang mở bị hủy theo, task cha thành lá (R5); nếu tính cả nó thì một kế hoạch 5 buổi bị đếm 6 lần hủy. Khi đó chỉ tính các subtask. Tính cả task ở Inbox và trong khối đã đóng (R7), như T7. Hạn hiệu lực theo T4 (của chính task, không có thì của task cha).

**S5. Dời hạn (định nghĩa dùng cho thống kê).** Một dòng `task_reschedule_history` là **một lần dời** khi có cả `old_due_at` và `new_due_at` và **ngày** của hạn mới (theo múi giờ tài khoản) **muộn hơn** ngày của hạn cũ. Sửa giờ trong cùng ngày (ví dụ hạn 23:59 thành giờ thật), kéo hạn sớm lên, đặt hạn lần đầu, bỏ hạn: không phải dời. R10 vẫn ghi **mọi** lần đổi hạn; định nghĩa này chỉ dùng để soi thói quen hoãn việc. Đếm lịch sử của **mọi** task (cả task cha): mỗi dòng là một hành động thật, không phải giá trị suy ra, nên không đếm đôi. Task "đã từng dời" = task **cấp hạn hiệu lực** (chính nó, hoặc task cha khi hạn kế thừa) có ít nhất một lần dời, bất kể lúc nào.

**S6. Khối 1, dòng chảy công việc.** Với mỗi ngày trong kỳ (kể cả ngày trống): số task được tính (S4) **xong** (`completed_at` trong ngày) và **tạo mới** (`created_at` trong ngày). Tổng của kỳ: tạo mới, xong, hủy (`cancelled_at` trong kỳ), **chênh lệch = tạo mới − xong − hủy** (dương là việc tồn tăng; gần đúng vì S2), và **đang mở hiện tại** (task được tính đang `TODO`, `IN_PROGRESS`), kèm số trong đó nằm trong khối đã đóng. Tổng "xong" của 7 ngày `today - 6` đến `today` **phải bằng** số "xong trong 7 ngày" của trang Hôm nay (T7); có test đối chiếu.

**S7. Khối 2, kết quả của các hạn.** Xét task được tính có **ngày** của hạn hiệu lực trong kỳ. Mỗi task rơi vào đúng một nhóm:
* `DONE`, xong (S3) không muộn hơn hạn: **đúng hạn, chưa dời** hoặc **đúng hạn, đã dời** (S5).
* `DONE`, xong muộn hơn hạn: **xong trễ**.
* Đang mở, hạn `< now`: **còn mở quá hạn**.
* `CANCELLED`, hủy (S3) muộn hơn hạn: **hủy sau hạn** (bỏ lỡ; Hủy là lối thoát duy nhất vì chưa có trạng thái "bỏ lỡ", không tính thì bấm Hủy làm tỷ lệ đẹp lên).
* `CANCELLED`, hủy không muộn hơn hạn: **hủy trước hạn** (đổi kế hoạch).
* Đang mở, hạn `>= now`: **chưa tới hạn**.

Task đã xong được tính **dù hạn chưa tới** (kết quả đã biết), nên con số không nhảy lúc hạn qua. **Mẫu số** = đúng hạn chưa dời + đúng hạn đã dời + xong trễ + còn mở quá hạn + hủy sau hạn. Hai tỷ lệ: **đúng hạn** = (đúng hạn chưa dời + đã dời) / mẫu số; **đúng hạn không dời** = đúng hạn chưa dời / mẫu số (nghiêm khắc, không cần dựng hạn gốc). Hủy trước hạn và chưa tới hạn nằm ngoài mẫu số nhưng vẫn hiện số. Giới hạn đã biết: dời hạn rồi mới hủy thì thành "hủy trước hạn"; khối 3 vẫn thấy lần dời đó.

**S8. Bảng theo Project.** Cùng các nhóm và tỷ lệ của S7, chia theo Project của task (subtask cùng Project với cha, R2); task Inbox là một dòng riêng. Dòng thuộc Project `ARCHIVED` hoặc `COMPLETED` được đánh dấu. Chỉ hiện Project có ít nhất một task trong khối 2; xếp theo mẫu số giảm dần, rồi tên. Không chia theo Goal.

**S9. Khối 3, dời hạn.** Các lần dời (S5) có `created_at` trong kỳ: số lần dời, số task bị dời, và tối đa 5 task bị dời nhiều nhất trong kỳ (số lần giảm dần, rồi `task_id`), kèm tên task cha nếu là subtask.

**S10. Hiển thị tỷ lệ.** Luôn hiện tử số và mẫu số ("12/18"). Phần trăm chỉ có khi mẫu số **từ 10**; dưới 10 máy chủ trả tỷ lệ rỗng và giao diện ghi "chưa đủ dữ liệu" (cùng nguyên tắc "chưa có tiến độ" của R9). Ngưỡng đặt ở máy chủ, một chỗ, để mọi nơi dùng chung. Biểu đồ là cột CSS đơn giản, không thêm thư viện.

**S11. Để sau.** So phút ước tính và thực tế (chỉ làm khi có dữ liệu nhập đều); chia theo Goal; lịch sử theo thời gian thật (cần bảng nhật ký sự kiện, có thể ở L2B); mục "Tuần này" (T10, để sau khi nộp khóa luận).

---

## A5 bổ sung: Lệnh Telegram (bước 4 của PIS 2.0) **[Mới 23/12/2026]**

Ba lệnh chỉ đọc của FR-TG-02. Không cần AI, nên vẫn trả lời khi AI nghỉ. Không có migration. Từ 26/12/2026 bot nhận thêm câu hỏi và chuyển cho AI trong nhà (TG7), và hỏi Claude được trong một nhóm riêng (TG8). Từ 27/12/2026 chủ thêm, dời, dặn được qua tin nhắn (TG9).

**TG1. Ba lệnh.** Dữ liệu lấy từ đúng service của web; phần Telegram chỉ ghép chữ, không tự phân loại.

| Lệnh | Trả về | Giống |
|---|---|---|
| `/homnay` | Sự kiện hôm nay kèm task gắn với nó, việc đến hạn hôm nay, việc đang làm; số việc quá hạn và số việc xong trong 7 ngày | Trang Hôm nay (T5 đến T7) |
| `/tre` | Mọi việc quá hạn, không cắt bớt, kể cả việc gắn với một sự kiện hôm nay | Mục Quá hạn và các dòng sự kiện của trang Hôm nay (T5, T6) |
| `/tuan` | Sự kiện và việc có hạn, từng ngày từ `today + 1` đến `today + 7` | Trang Lịch (E6, T11) |

`/tuan` theo trang Lịch chứ không theo mục "7 ngày tới" của trang Hôm nay, vì mục đó không có sự kiện: buổi thi thứ Sáu sẽ không hiện, và việc gắn với một sự kiện hôm nay cũng không hiện (T6). Đây cũng là hàm `AGENDA` (H2) với khoảng "7 ngày tới" (H3), nên hỏi AI và gõ lệnh cho cùng một kết quả.

**TG2. Ai được ra lệnh** (BR-15). Chỉ tin có `chat.id` bằng `app_user.telegram_chat_id`. Tin từ nơi khác: không trả lời, ghi log `chat_id`, không ghi nội dung tin. Câu trả lời đi qua kênh gửi của R12 nên luôn tới `chat_id` của chủ. Trong lúc trả lời, luồng nhận lệnh chạy với tư cách chủ đang đăng nhập, để dùng chung service với web. Trong nhóm thì xét người gửi, không xét nơi gửi (TG8).

**TG3. Cú pháp.** Cả tin phải đúng là một lệnh, không phân biệt hoa thường; chấp nhận dạng `/homnay@TenBot`. Lệnh không nhận tham số: `/homnay mai` là sai cú pháp, để chủ không tưởng bot đã hiểu chữ "mai". Tin khác của chủ: câu xã giao theo mục Quản gia (QG2, QG3), câu hỏi theo TG7. Tin mở đầu bằng "/" mà không phải lệnh thì là gõ sai, không đưa cho AI.

**TG4. Nhận tin.**
* Long polling `getUpdates` trên một luồng riêng: Telegram giữ câu hỏi tối đa 30 giây, chỉ nhận loại `message` và `callback_query` (lần bấm nút, TG8). Máy chủ chỉ gọi ra, không mở cổng nào.
* Chạy khi `app.notify.sender=telegram` và `app.telegram.commands.enabled=true` (mặc định). Đặt `false` thì chỉ tắt phần nhận lệnh, nhắc việc vẫn gửi.
* Một bot chỉ được có **một** nơi đọc. Hai nơi cùng đọc thì Telegram báo 409 và lệnh có thể rơi vào máy dev, nên dev dùng một bot riêng. Tin từ dev có nhãn môi trường (D7).
* Tin gửi lúc máy tắt: Telegram giữ tối đa 24 giờ. Máy bật lại thì bot trả lời bằng số liệu lúc đó. Trong một lần đọc, lệnh giống nhau chỉ trả lời một lần.
* Trả lời xong mới xác nhận đã đọc. App sập giữa chừng thì lệnh được trả lời lại: thà trùng còn hơn mất, như R12.
* App tự đặt menu ba lệnh (`setMyCommands`), chỉ cho cuộc trò chuyện với chủ và nhóm của TG8; người lạ mở bot không thấy.

**TG5. Dạng tin.** Chữ thường như R12. Ba lệnh và tin buổi sáng chỉ có tên, giờ, trạng thái, ưu tiên cao, task cha và task chặn. **Không** có mô tả và địa điểm, vì tin nằm trên máy chủ của Telegram. Dài quá 4.096 ký tự (giới hạn của Telegram) thì cắt theo dòng thành nhiều tin, không bỏ dòng nào; tin nào cũng có nhãn môi trường (D7).

**TG6. Khi lỗi.**
* Không đọc được tin (mất mạng, 409, 429, 5xx): chờ 5 giây rồi thử lại, gấp đôi sau mỗi lần lỗi liên tiếp, tối đa 5 phút; với 429 chờ ít nhất `retry_after`. Chỉ ghi log khi lỗi khác lần trước và khi đọc lại được.
* Đọc dữ liệu lỗi: nhắn cho chủ là PIS gặp lỗi. Gửi câu trả lời lỗi: ghi log, không thử lại, chủ gửi lại lệnh.
* Không đưa vào `/actuator/health`: bot im lặng thì chủ thấy ngay, khác với một lời nhắc không tới (R12).

**TG7. Hỏi AI qua Telegram** (mới 26/12/2026, bước 10 của PIS 2.0).
* Tin có chữ, không phải lệnh và không phải câu xã giao, thì đi đúng đường của trang Trợ lý (H1 đến H8): cùng luật, cùng giới hạn 500 ký tự và 20 giây, cùng nhật ký (H11). Trong lúc chờ, khung chat hiện "đang gõ".
* Sổ không có gì, hoặc chủ chỉ đang kể chuyện, thì bot trò chuyện như trên web (QG6) (27/12/2026).
* Câu trả lời như trên web: "Tôi hiểu: …", nội dung, rồi "Dựa vào". Vì tin nằm trên máy chủ của Telegram, mục "Dựa vào" chép nguyên văn Memory, còn task và sự kiện chỉ ghi tên, không chép mô tả và địa điểm. Câu hỏi về lịch thì có địa điểm trong câu trả lời, vì chủ đang hỏi đúng chuyện đó.
* Chép nguyên văn Memory là để chủ tự đối chiếu (BR-23). Trong thực nghiệm (H8), lỗi hay gặp nhất của câu không dấu là trả lời thiếu ý, và đọc đoạn gốc thì thấy ngay phần thiếu.
* Câu hỏi thì bot **chỉ đọc**; ghi sổ là việc của TG9. Tin "nhớ giúp tôi là…" thì bot nhờ chủ làm trên trang Trợ lý, vì Memory chỉ được lưu sau khi chủ xem bản nháp (H12, BR-25).
* AI nghỉ, quá giờ hoặc báo lỗi (H7) thì bot nói rõ bằng đúng câu của trang Trợ lý, và ba lệnh vẫn chạy.
* Câu hỏi và câu trả lời ở đây đi qua Telegram. Chuyện riêng thì hỏi trên web.
* Muốn hỏi Claude thì mở trang Trợ lý (H9), hoặc hỏi trong nhóm có bot Claude (TG8). Khung chat riêng không có nút Hỏi Claude.

**TG8. Nhóm có bot Claude** (mới 26/12/2026; phần mở rộng như H9). Một nhóm gồm chủ, bot PIS và một bot thứ hai tên Claude, để hỏi Claude ngay trong cuộc trò chuyện với PIS.
* **Bot Claude chỉ là cái miệng.** PIS giữ token của cả hai bot, và không nơi nào đọc tin bằng bot Claude. Vì vậy Claude không thấy gì trong nhóm; thứ duy nhất Claude nhận được là bản chủ đã duyệt (H9). Không để bot Claude tự đọc nhóm: Claude sẽ thấy mọi tin, và tin nào cũng có thể mất tiền.
* **Ai được trả lời** (BR-15). Nhóm nhận ra bằng số khai trong cấu hình; nhóm khác thì PIS không trả lời, dù chủ có ở đó. Trong nhóm, PIS chỉ trả lời tin và chỉ nhận nút bấm có `from.id` bằng `telegram_chat_id` (ở khung chat riêng, số của cuộc trò chuyện cũng là số tài khoản của chủ). Người khác trong nhóm vẫn **đọc được** mọi tin, nên nhóm chỉ nên có đúng ba thành viên.
* **Đường đi.** Chủ hỏi như TG7, PIS trả lời ngay dưới câu hỏi. Dưới câu trả lời của AI, kể cả khi AI đang nghỉ, có nút **Hỏi Claude**. Bấm thì PIS đăng bản xem trước: câu hỏi, đang kèm những gì, nguyên văn bản sẽ gửi (gập lại được), số token, chi phí cao nhất, số lượt còn lại. Dưới đó là ba ô mở hoặc đóng từng loại (việc chưa xong, việc đã xong, lịch sắp tới), nút **Gửi cho Claude** và nút **Hủy**. Gửi rồi thì bot Claude trả lời dưới câu hỏi, còn PIS sửa tin của mình thành chi phí thật, số lượt còn lại và nguyên văn đã gửi.
* **Cùng luật với H9:** cùng một đường gửi và cùng một nơi dựng dữ liệu; mỗi lúc chỉ một bản xem trước, quá 15 phút thì phải xem lại; 10 lần mỗi ngày; mỗi lần đồng ý gọi Claude nhiều nhất một lần; mọi lần đã gửi đều xem lại được ở trang Trợ lý. Ô tích sẵn cũng như trên web.
* **Chỉ mở được việc và lịch**, với các trường ở dòng "Khi chủ mở việc" và "Khi chủ mở lịch" trong bảng của H9. Mô tả, lý do dời hạn, địa điểm, Memory, và việc bỏ từng dòng, thì làm ở trang Trợ lý: bản xem trước trong nhóm nằm trên máy chủ của Telegram.
* **Kiểm trước khi mất tiền.** PIS cho bot Claude hiện "đang gõ" trong nhóm. Không hiện được (bot chưa ở trong nhóm) thì không gửi gì và nói rõ.
* **Câu trả lời không được mất.** Telegram không nhận bản có định dạng thì đăng chữ thường; mạng chập chờn thì thử tối đa ba lần; vẫn không được thì PIS báo câu trả lời nằm ở trang Trợ lý. PIS khởi động lại trong lúc chờ thì tin trong nhóm đứng yên, kết quả xem ở trang Trợ lý. Trong lúc Claude viết, PIS vẫn trả lời các tin khác.
* Ảnh và HTML trong câu trả lời hiện thành chữ, như trên web.
* **Cấu hình.** `APP_TELEGRAM_GROUP_ID` và `APP_TELEGRAM_CLAUDE_BOT_TOKEN` phải có cùng nhau; bỏ cả hai thì không có nhóm và mọi thứ như trước. Sai định dạng, hoặc hai bot trùng nhau, thì app không khởi động. Nhắc việc (R12) và tin buổi sáng (QG4) vẫn vào khung chat riêng.

**TG9. Thêm, dời và dặn qua tin nhắn** **[Mới 27/12/2026]**. Dùng được ở khung chat riêng, trong nhóm và ở trang Trợ lý. Ô Thêm nhanh của trang Hôm nay (T9) cũng đi đường này: web thêm "thêm việc" hoặc "thêm lịch" vào đầu câu rồi gửi như một tin ở trang Trợ lý.

| Chủ nhắn | PIS soạn |
|---|---|
| "thêm lịch họp nhóm 15h đến 16h30 thứ Ba, nhắc trước 30 phút, dặn mang laptop" | Sự kiện mới, một giờ nhắc, lời dặn |
| "thêm việc nộp báo cáo hạn 17h thứ Sáu" | Task mới ở Inbox. Nhắc tự động trước hạn 1 giờ có sẵn (R12) |
| "dời họp nhóm sang 17h", "đổi hạn nộp báo cáo sang thứ Hai" | Giờ mới. Phần không nói tới thì giữ: chỉ nói giờ thì giữ ngày và độ dài |
| "dặn họp nhóm: mang thêm sạc" | Thêm một dòng vào lời dặn, không đè lời dặn cũ |

* **Chưa bấm Lưu thì chưa ghi gì.** PIS đăng bản nháp kèm nút **Lưu** và **Hủy**. Mỗi bản ghi nhiều nhất một lần, dù bấm mấy lần. Mọi bước ghi nằm trong một transaction.
* **Luật cố định, không hỏi AI**, và xét trước khi hỏi 4B (H1), nên chạy cả khi AI nghỉ. Không đổi lời nhắc nào của AI; một test xác nhận không câu nào trong bộ thực nghiệm của khóa luận bị nhận nhầm, nên số liệu của H8 vẫn đúng.
* **Không đoán.** Thiếu ngày hay giờ, "3h" không rõ sáng hay chiều, "tuần sau" không rõ ngày nào, hoặc hai giờ trong một câu, thì hỏi lại. Không nói giờ kết thúc thì sự kiện chỉ có giờ bắt đầu.
* **Tìm mục** trong lịch chưa qua và việc chưa xong: mọi chữ chủ nói phải có trong tên, không phân biệt dấu. Khớp nhiều mục thì chủ chọn, tối đa 5 mục; nhiều hơn thì chủ nói thêm ngày. Câu mở đầu bằng "sửa", "đổi", "chuyển" mà không nói "lịch", "giờ", "việc" hay "hạn" thì chưa chắc là nhờ dời: PIS chỉ nhận khi có mục trùng tên, không có thì để AI trả lời.
* Bản nháp giữ 15 phút trong bộ nhớ, khởi động lại thì mất. Mục đã đổi từ lúc soạn, hoặc giờ nhắc vừa qua, thì không ghi gì và nói rõ.
* Mọi thay đổi qua đúng service của web: dời hạn vẫn vào lịch sử (R10), giờ nhắc vẫn dời theo (R12).
* **Nói rõ điều chủ dễ tưởng là đã có.** Sự kiện không có nhắc tự động như task, nên bản nháp ghi "Chưa có giờ nhắc" khi chủ không đặt. Câu có "mỗi", "hàng tuần" thì bản nháp ghi rõ chỉ một lần. Lời dặn cho mục chưa có giờ nhắc thì nói là lời dặn chưa được gửi.
* **Chưa có:** xóa, đánh dấu xong, lịch lặp lại, thêm thẳng vào một Project, và câu chỉ có giờ nhắc ("nhắc tôi 9h mai gọi cho mẹ"). Nhắn những việc này thì PIS nói rõ là chưa ghi gì và chỉ cách làm, không đưa cho AI trả lời lạc đề.

**TG10. Gọi Claude bằng lời** **[Mới 27/12/2026]**. Trong nhóm (TG8), chủ nhắn "hỏi Claude: …" hoặc "Claude ơi, …" thì PIS đăng ngay bản xem trước của câu đó, chưa kèm việc hay lịch nào. Từ đó mọi luật như TG8: chủ bấm Gửi thì Claude mới nhận được. Chỉ gọi tên, hoặc gọi ngoài nhóm, thì PIS nói cách gọi. Nói **về** Claude ("Claude là ai") thì không tính là gọi.

---

## A5 bổ sung: Quản gia (câu xã giao và tin buổi sáng) **[Mới 23/12/2026]**

Bot nói như một quản gia thân quen. Từ QG1 đến QG5, Java ghép mọi câu từ câu soạn sẵn và số liệu thật, không có AI, nên vẫn chạy khi AI nghỉ. QG6 và QG7 dùng AI trong nhà. Không phần nào ảnh hưởng thực nghiệm của khóa luận.

**QG1. Giọng.** Bot xưng "tôi", gọi chủ là "cậu chủ" hoặc "cậu"; lễ phép, ngắn, thỉnh thoảng đùa nhẹ. Dùng cho câu xã giao, trò chuyện (QG6), tin buổi sáng, tin nhắc việc (R12) và câu báo lỗi. Ba lệnh (TG1) giữ dạng danh sách để đọc nhanh. Mọi con số, tên và giờ lấy từ service của web, không viết sẵn trong câu.

**QG2. Nhận câu xã giao.** Cả tin phải là câu xã giao. Không phân biệt dấu, hoa thường, dấu câu; bỏ qua chữ đệm như "nhé", "quá", "quản gia". Còn dư một chữ lạ thì **không** nhận: "chào, mai có gì không" là câu hỏi, không được trả lời bằng lời chào. Tin có nhiều ý thì chọn ý khai báo sau ở `SmallTalk`: "ok cảm ơn, ngủ ngon" được đáp như lời chúc ngủ ngon. Hỏi về chính bot ("bạn là ai", "mày khác gì ChatGPT") cũng là câu xã giao, vì 4B hay nhầm đó là một điều phải tra sổ (sửa 27/12/2026). Tin nói không muốn sống nữa thì được nhận trước mọi ý khác, và nhận cả khi tin còn chữ khác. Có test giữ: không câu hỏi nào trong `experiment/` bị nhận là câu xã giao.

**QG3. Trả lời.**

| Chủ nhắn | Bot trả lời |
|---|---|
| "chào" | Lời chào theo buổi (sáng từ 4 giờ, trưa từ 11, chiều từ 13, tối từ 18, khuya từ 23), rồi từ dòng thứ hai: số việc còn lại hôm nay kèm việc gần hạn nhất, sự kiện kế tiếp, số việc đang trễ |
| "ngủ ngon" | Lời chúc kèm việc đầu tiên của sáng hôm sau: sự kiện có giờ; không có thì sự kiện cả ngày; không có nữa thì số việc đến hạn. Nhắn từ 0 đến 4 giờ thì "sáng hôm sau" là sáng hôm đó |
| "khỏe không", "mệt quá" | Một câu, kèm số việc đang trễ hoặc việc còn lại hôm nay |
| "buồn quá", "chán quá" | Hỏi có chuyện gì, mời chủ kể (QG6) |
| "mấy giờ rồi", "hôm nay thứ mấy" | Giờ, thứ và ngày theo múi giờ tài khoản |
| "bạn đang làm gì đấy", "ăn cơm chưa", "ngủ chưa" | Một câu ngắn |
| "kể chuyện cười đi", "đố vui đi" | Lần lượt trong 10 chuyện cười và 6 câu đố soạn sẵn. Mô hình nhỏ tự nghĩ ra thì vô nghĩa |
| "cảm ơn", "ok", lời khen, lời chúc, "tạm biệt" | Một câu ngắn. "Cảm ơn", "ok" và lời khen có vài câu thay nhau |
| "xong rồi" | Khen, và nói rõ qua tin nhắn thì bot **chưa** ghi sổ được, nhờ chủ đánh dấu xong ở trang Hôm nay |
| "có ai ở đây không", "PIS đâu rồi", "bạn rảnh không" | "Tôi đây, AI PIS đây thưa cậu chủ. Cậu cần gì ạ?" Trong nhóm, chỉ PIS trả lời |
| "Claude ơi" | Cách gọi Claude (TG10) |
| "bạn là ai", "bạn tên gì", "giới thiệu về bản thân đi" | "Tôi là PIS, quản gia mạng của cậu chủ…", hai cách nói thay nhau |
| "bạn là người hay máy", "bạn có phải ChatGPT không", "ai tạo ra bạn", "bạn mấy tuổi", "bạn ở đâu" | Nói rõ mình là chương trình máy tính, chạy trên máy ở nhà, do chính chủ viết ra, không phải Claude hay ChatGPT |
| "tôi là ai", "bạn biết gì về tôi" | Chủ là người viết ra PIS; bot chỉ biết điều ghi trong sổ và điều chủ nhờ nhớ |
| "bạn làm được gì", `/start`, `/help` | Giới thiệu, nói là hỏi và trò chuyện được bằng câu bình thường, và ba lệnh |
| Nói không muốn sống nữa | Nhờ chủ gọi ngay cho một người chủ tin, số của đường dây Ngày Mai (096 306 1414, 13h đến 20h30, thứ Tư đến Chủ nhật) và 115 |
| Câu khác có chữ | Hỏi AI (TG7), hoặc trò chuyện (QG6) |
| Lệnh gõ sai, ảnh, nhãn dán | Câu này chưa hiểu, kèm ba lệnh |

Số việc tính cả việc gắn với một sự kiện hôm nay, vì trang Hôm nay hiện việc đó trong dòng sự kiện (T6).

**QG4. Tin buổi sáng** (phần tóm tắt của FR-PRO-01).
* Mỗi ngày một tin vào giờ `APP_DAILY_BRIEF_AT`, mặc định 07:00 theo múi giờ tài khoản. Nội dung: sự kiện hôm nay, việc đến hạn, việc đang làm (cùng cách ghi với `/homnay`, mục trống thì bỏ) và số việc đang trễ.
* Máy bật muộn thì gửi bù tới trước 12:00, có lời xin lỗi khi muộn quá 15 phút. Từ 12:00 thì bỏ qua ngày đó.
* Gửi lỗi thì 15 phút sau thử lại, tới trước 12:00. Mỗi lần thử ghi một dòng `notification_log` loại `DAILY_BRIEF`, không gắn nhắc nào; lỗi không hiện trên banner, vì banner dành cho nhắc việc (R12).
* "Hôm nay gửi chưa" tra từ nhật ký, nên khởi động lại app không gửi lần hai. Riêng Xóa toàn bộ xóa cả nhật ký: khởi động lại app ngay trong buổi sáng đó thì có thêm một tin, với sổ trống.
* Đúng BR-27: mỗi ngày một tin, sau giờ yên tĩnh, tắt riêng được bằng cách để trống `APP_DAILY_BRIEF_AT`. Giờ sai dạng `HH:mm` hoặc từ 12:00 trở đi thì app không khởi động.
* Dùng chung bộ lập lịch một luồng với nhắc việc, nên tắt bộ lập lịch là tắt cả hai. Tin buổi sáng gửi qua kênh của R12, kể cả khi phần nhận lệnh (TG4) tắt.

**QG5. Khi có AI** (sửa 24/12/2026). Trang Trợ lý xét ba lệnh (TG1) và câu xã giao (QG2) **trước** khi hỏi 4B. Trúng thì trả lời y như bot Telegram, không gọi 4B, nên vẫn dùng được khi AI nghỉ. Câu còn lại thì hỏi 4B (H1). Bot Telegram cũng làm như vậy từ 26/12/2026 (TG7). Hai lời nhắc của 4B đã đo cho khóa luận (H1, H6) giữ nguyên; giọng quản gia nằm ở một lời nhắc riêng (QG6).

**QG6. Trò chuyện** (mới 27/12/2026). Chủ kể chuyện, than thở hay hỏi một điều chung thì AI trong nhà đáp bằng giọng quản gia, thay cho câu "Không biết".
* **Sổ luôn đi trước.** Tin đi hết đường cũ: lệnh, câu xã giao, câu nhờ ghi sổ, phiếu (H1), hàm (H2). Chỉ hỏi 4B thêm một lần khi sổ không có gì, hoặc khi phiếu chọn một danh sách mà tin chỉ là lời kể: phiếu hay đưa "hôm nay tôi lười quá" tới danh sách việc hôm nay. Câu trả lời lấy từ Memory và câu hỏi hai ý thì không bao giờ bị thay.
* **Câu hỏi về sổ không tới phần này.** Java nhận ra bằng luật cố định: có chữ như "việc nào", "lịch", "quá hạn", "còn gì". Chưa trò chuyện thì mọi câu hỏi, và mọi tin một hai chữ như "ngày mai", đều giữ danh sách mà phiếu đã chọn. Đang trò chuyện (QG7) thì giữ khi câu hỏi nhắc tới một ngày ("mai có bận không").
* **4B xếp tin vào một trong bốn loại**, rồi Java quyết định:

| Loại | Ví dụ | Bot đáp |
|---|---|---|
| Tâm sự, kể chuyện | "nay bị cô mắng buồn ghê" | Một đến ba câu do 4B viết |
| Hỏi chung, xin lời khuyên | "làm sao để tập trung học" | Lời của 4B, mở bằng dòng "Tôi hiểu: câu hỏi chung, tôi nói theo hiểu biết của mình chứ không lấy từ sổ" (BR-23). Chủ nhắn không dấu thì bot mời nhắn lại có dấu, vì 4B hay đọc nhầm |
| Nhờ việc | "đặt pizza giúp tôi" | "Việc này tôi chưa làm được", kèm cách nhắn để thêm lịch |
| Không biết | "sếp tôi họ gì ấy nhỉ", "mai trời có mưa không" | "Không biết: PIS chưa có dữ liệu này", như H4 |

* **4B không thấy sổ** lúc trò chuyện: nó chỉ nhận tin của chủ, mấy lượt vừa nói (QG7) và giờ hiện tại. Dù vậy nó vẫn hay nói như đã xem ("chưa thấy việc nào quá hạn, cậu yên tâm"), nên Java soát lại lời nó:
  * Kể chuyện trong sổ, hay tự nhận là nhớ hoặc biết gì về chủ: bỏ cả lời đáp.
  * Hứa sẽ nhắc hay sẽ làm, nói một con số chưa ai nói ra, chen chữ nước khác, lặp lại câu vừa nói ở lượt trước: bỏ riêng câu đó.
  * Không còn câu nào thì với lời kể, bot nói là vẫn đang nghe; với câu hỏi, bot nói không biết.
* AI hỏng giữa chừng thì giữ câu trả lời của phần tra sổ, và nhật ký ghi đúng lý do (H11).
* **Bản thực nghiệm tắt phần này** (`app.ai.talk-enabled=false` ở profile `exp`), nên đường đi của câu hỏi đúng như lúc đo (H8).
* **Căn cứ** (27/12/2026, tin tự bịa, `qwen3.5:4b`). 99 câu hỏi và lời đòi xem việc, lịch, số liệu, thử cả lúc đang trò chuyện lẫn lúc không: cả 198 lượt vẫn ra danh sách như cũ. 103 tin kể chuyện: 89 tin có lời đáp riêng, 4 tin được đáp như câu hỏi chung, 8 tin chỉ được đáp là đang nghe, 2 tin vẫn bị nói không biết. 41 điều riêng mà PIS không có: 40 tin được nói không biết, tin còn lại không bị bịa điều gì. Mười câu bẫy có dấu của bộ chấm khóa luận vẫn đủ mười câu không biết. Cách thử và các lời nhắc đã bỏ nằm ở `experiment/README.md`, mục "Trò chuyện".
* **Chỗ yếu đã biết.** Mô hình nhỏ nên có lúc nói vụng, và kiến thức chung có thể sai. Đang trò chuyện mà hỏi trống "giờ làm gì" thì được đáp như xin lời khuyên, không ra danh sách việc.

**QG7. Nhớ mấy câu vừa nói** (mới 27/12/2026). Để chủ nói tiếp được mà không phải kể lại từ đầu.
* Nhớ tối đa 6 lượt gần nhất, tất cả không quá 1.200 ký tự cho vừa cửa sổ ngữ cảnh của 4B. Im lặng 30 phút thì quên.
* Chỉ nằm trong bộ nhớ của app: không ghi vào CSDL và không ghi log. Khởi động lại hay Xóa toàn bộ (D9) là mất. Điều muốn nhớ lâu thì chủ lưu vào Memory (H12).
* Chung một cuộc cho Telegram và web, vì chỉ có một chủ.
* Chỉ nhớ lời nói của hai bên, không nhớ điều bot đọc từ sổ, để 4B không thể kể sai lịch của chủ. Vì vậy lời đáp câu xã giao (QG3) luôn để số liệu từ dòng thứ hai, và chỉ dòng đầu được nhớ. Có test giữ điều này cho mọi loại câu.

---

## A5 bổ sung: Hỏi đáp với AI trong nhà (PIS 2.0) **[Mới 23/12/2026]**

Nguyên tắc: Java tính, AI diễn giải, không bịa. Mô hình 4B đọc câu hỏi và điền một **phiếu**; Java kiểm phiếu, chạy và in kết quả.

Đã làm ở bước 6 (24/12/2026): H1 đến H4, H7, H8 (đồng hồ), H10, H11. Ở bước 7: H5, H6, H12 và ba cấu hình của H8. Ở bước 10 (26/12/2026): hỏi qua Telegram (TG7) và hỏi Claude trong nhóm Telegram (TG8). Ở bước 9 (26/12/2026): H9.

**H1. Phiếu** (sửa 25/12/2026). 4B trả một phiếu JSON theo khuôn cố định: viết lại điều được hỏi thành một câu ngắn (trường `need`), rồi mới tới một hoặc hai lời gọi (hai lời gọi dành cho câu cần cả dữ liệu công việc lẫn Memory). Mỗi lời gọi có: hàm (H2), Project và từ khóa (tùy chọn). Phiếu **không** có thời gian, Java tự đọc từ câu hỏi (H3). Câu xã giao thì Java trả lời luôn, không hỏi 4B (QG5). Trước khi hỏi 4B, Java viết đủ chữ viết tắt (`k` thành "không", `t2` thành "thứ Hai"). Tên Project chọn từ danh sách Java đưa vào khuôn, không gõ tự do. Java kiểm lại phiếu; sai khuôn thì xử lý như `NONE`. Ví dụ: `{"need":"Tuần này nhà trọ có gì? Bác Sơn thu tiền ngày nào?","calls":[{"fn":"AGENDA","project":"Nhà trọ"},{"fn":"SEARCH","keyword":"bác Sơn thu tiền ngày nào"}]}`.
* **Vì sao bắt viết lại trước** (25/12/2026): người ta hay kể một tình huống rồi mới hỏi ("mai thi rồi mà hồi hộp quá, có cách nào cho bình tĩnh không"), và 4B hay chọn hàm theo tình huống. Có dòng viết lại, thêm luật và ví dụ về loại câu này, thì số phiếu dùng được của `qwen3.5:4b` từ 463 lên 511 trên 538 lượt luyện. Java không dùng dòng đó để tra sổ. Từ 27/12/2026 worker gửi nó về, chỉ để đọc đúng một tin không dấu lúc trò chuyện (QG6).
* **Câu hỏi hai ý** ("Mai mình có lịch gì, và cô dặn mang theo gì?"): Java cắt câu bằng luật cố định, hỏi 4B riêng từng ý và đọc thời gian trong chính ý đó. Các ý ra đúng hai lời gọi, một `SEARCH` và một hàm dữ liệu công việc, thì ghép lại. Mọi trường hợp khác thì hỏi 4B cả câu và dùng phiếu đó. Bản mẫu là `asks()` trong `experiment/reader.py`; lớp Java phải qua đúng các bài `asks` trong `experiment/reader.json`.
* Căn cứ: đo ngày 24/12/2026 trên 20 câu mới do người khác viết. Câu hai ý đúng từ 38 lên 45 trên 60 lượt; câu hỏi nhiều vế về cùng một thứ không mất lượt nào. Trên 30 câu chính thức thì hòa, 94 trên 120 lượt. Việc đổi được quyết định sau khi đã xem điểm theo loại câu, nên báo cáo phải ghi cả điểm trước và sau (`experiment/README.md`).

**H2. Hàm đọc.** Chỉ đọc, và gọi lại service có sẵn để web, Telegram và AI dùng chung một luật:

| Hàm | Gọi lại | Câu hỏi ví dụ |
|---|---|---|
| `TODAY` | `TodayService` (T1 đến T8) | "Hôm nay còn việc gì, việc nào trễ?" |
| `STATS` | `DashboardService` (S1 đến S10) | "Tháng trước xong bao nhiêu việc?" |
| `AGENDA` | `EventService`, `AgendaTasks` (E6, T11), lọc thêm theo Project | "Tuần này dự án khóa luận còn hạn gì?" |
| `TASKS` | `TaskService` | "Dự án khóa luận có những task nào?" |
| `SEARCH` | tìm theo nghĩa và theo chữ (H5, H6) | "Cô hướng dẫn thích nhận báo cáo kiểu gì?" |
| `NONE` | không gọi gì | câu nằm ngoài dữ liệu của PIS |

Trường mỗi hàm dùng: `STATS` dùng khoảng thời gian; `AGENDA` dùng khoảng thời gian và Project; `TASKS` dùng Project; `SEARCH` dùng từ khóa; `TODAY` và `NONE` không dùng trường nào. Khoảng thời gian do Java điền (H3), không nằm trong phiếu. 4B chọn `TODAY` mà câu hỏi nói một ngày khác thì Java đổi sang `AGENDA` của ngày đó. Trường thừa thì Java bỏ qua.

**H3. Khoảng thời gian** (sửa 23/12/2026 theo Spike, sửa 26/12/2026). 4B không đọc và không tính thời gian. Java đọc thẳng từ câu hỏi bằng luật cố định, nhận cả câu không dấu, rồi đổi ra `from`, `to` theo `app_user.timezone` (như S1, E6). Bản mẫu là `experiment/reader.py`; lớp Java phải qua đúng các bài trong `experiment/reader.json`.
* Đọc được: hôm nay, hôm qua, hôm kia, ngày mai, ngày kia; tên thứ; ngày có số (`22/12`, "ngày 28 tháng 12", "ngày 28"); cuối tuần (thứ Bảy và Chủ nhật); tuần, tháng, năm trước, này, sau; tháng có số; N ngày, tuần, tháng qua hoặc tới; "từ … đến …"; "từ … đến nay"; "trước thứ Sáu".
* "Tới" có hai nghĩa. Ngay sau nó còn một mốc nữa, hoặc là "giờ", "nay", thì "tới" là "đến": "từ thứ Hai tới thứ Sáu", "từ đầu tháng tới giờ". Còn lại thì "tới" là "sau": "tháng tới", "thứ Hai tới".
* Phần chung nói một lần thì dùng cho cả chuỗi: "thứ Bảy, Chủ nhật tuần sau", "tuần sau thứ Sáu", "thứ 2, 4, 6", "ngày 28, 29", "từ 28 đến 30/12". Tuần và tháng chỉ dùng chung khi hai mốc đúng thứ tự: "từ thứ Năm đến thứ Ba tuần sau" bắt đầu từ thứ Năm tuần này.
* Khoảng chỉ nói một đầu: "trước thứ Sáu", "tới thứ Sáu" là từ hôm nay tới ngày đó. "Từ thứ Hai", "sau thứ Sáu" kéo tới hôm nay nếu mốc đã qua, còn lại xem tiếp 30 ngày như mặc định của E6.
* Tuần là thứ Hai đến Chủ nhật, như trang Lịch. "7 ngày qua" là `today - 6` đến `today` (như S1, T7); "7 ngày tới" là `today + 1` đến `today + 7` (như T5).
* Thiếu năm thì chọn năm gần hôm nay nhất. Tên thứ, hoặc ngày không kèm tháng, là lần gần nhất từ hôm nay trở đi. Riêng `STATS` thì cả ba đều là lần gần nhất đã qua, vì việc đã xong không nằm ở tương lai.
* Câu có nhiều khoảng thì gán lần lượt cho các lời gọi cần thời gian.
* Không đọc được khoảng nào, hoặc câu chỉ nói chung như "sắp tới", "gần đây": `AGENDA` lấy hôm nay đến 30 ngày sau (mặc định của E6), `STATS` lấy 7 ngày đến hôm nay (mặc định của S1). Dòng "Tôi hiểu: …" (H4) cho chủ thấy khoảng đang dùng.
* Lý do: trong lần đo có 32 phiếu sai trên 160, 23 phiếu chỉ sai phần thời gian. Để Java đọc thì không còn phiếu nào trong 200 phiếu sai phần này.

**H4. Câu trả lời.**
* Số và danh sách do Java in theo khuôn có sẵn, không do 4B viết. Cách ghi từng dòng dùng chung với bot Telegram, nên hỏi ở đâu cũng ra cùng một câu.
* Luôn mở bằng dòng **"Tôi hiểu: …"** ghi hàm, khoảng ngày đã đổi và Project. Lý do: 4B chọn nhầm hàm thì con số vẫn đúng, nhưng cho một câu hỏi khác; dòng này để người dùng thấy ngay. Câu hỏi không nói ngày nào thì ghi thêm "(câu hỏi không nói ngày)".
* Nội dung của từng hàm:
  * `TODAY`: sự kiện hôm nay, việc quá hạn (kể đủ như `/tre`), việc đến hạn hôm nay, việc đang làm, số việc xong trong 7 ngày.
  * `STATS`: số việc xong, tạo mới, hủy (S6); số hạn đúng và năm nhóm kết quả (S7); số lần dời hạn (S9).
  * `AGENDA`: từng ngày có sự kiện hoặc việc có hạn, như trang Lịch (T11). Có Project thì chỉ giữ sự kiện và việc của Project đó.
  * `TASKS`: tiến độ của Project, việc đang mở (việc con ghi dưới việc cha), việc đã xong; số đếm chỉ tính việc lá (S4). Câu hỏi không rõ Project nào thì kể mọi việc đang mở, gom theo Project.
* Khoảng dài hơn 366 ngày thì cắt cho vừa (E6, S1): lịch giữ phần đầu, thống kê giữ phần cuối. Dòng "Tôi hiểu" ghi khoảng đã thật sự xem.
* `SEARCH`: câu trả lời do 4B viết, kèm mục **"Dựa vào"** ghi nguyên văn từng đoạn mà câu trả lời dựa vào và loại của đoạn đó (Memory, Task, Lịch) để chủ tự đối chiếu (BR-23). Ngoài phần trò chuyện (QG6), đây là chỗ duy nhất 4B viết ra chữ cho chủ đọc.
* `NONE`, hoặc `SEARCH` dưới ngưỡng (H6): Java trả lời "Không biết: PIS chưa có dữ liệu này" và **không gọi 4B lần nữa**. Có test đếm số lần gọi. 4B đọc các đoạn rồi thấy không đoạn nào có điều được hỏi thì cũng ra đúng câu đó. Từ 27/12/2026, trừ ở bản thực nghiệm, 4B được hỏi thêm một lần xem chủ có đang trò chuyện không (QG6).
* **Trang Trợ lý** (`/assistant`): ba phần, Hỏi đáp, Claude (H9) và Memory (H12). Câu hỏi dài tối đa 500 ký tự; dưới mỗi câu trả lời có link tới trang có cùng số liệu. Cuộc trò chuyện chỉ nằm trong trình duyệt: đổi trang vẫn còn; tải lại trang, đăng xuất hoặc Xóa toàn bộ thì hết. Máy chủ chỉ nhớ mấy câu gần nhất trong 30 phút (QG7).

**H5. Nguồn để tìm** (sửa 25/12/2026). Mỗi nguồn là một đoạn chữ: nội dung của Memory; tiêu đề và mô tả của task; tên, địa điểm và mô tả của sự kiện. Mô tả dài thì chỉ lấy 1.000 ký tự đầu. Bảng `ai.embedding` có ba khóa ngoại `task_id`, `event_id`, `memory_id` (đúng một cột có giá trị, cùng kiểu với bảng `reminder`) và `content_hash`. Java lưu vector và tìm, worker chỉ đổi chữ thành vector (H10). Đoạn chữ đưa cho 4B luôn đọc từ bảng gốc, không đọc từ bảng vector.
* **Xóa nguồn thì xóa vector** (BR-22): ba khóa ngoại đều `ON DELETE CASCADE`, nên PostgreSQL xóa vector ngay trong transaction xóa nguồn, kể cả của subtask bị xóa theo task cha.
* **Không gọi worker trong transaction.** Java lưu dòng gốc trước. Transaction xong mới gọi worker lấy vector, rồi ghi vector bằng một transaction ngắn, và chỉ ghi khi nội dung chưa đổi (so `content_hash`). Thêm hay sửa Memory thì làm ngay; việc còn lại, và mọi lần lỗi, do một vòng quét mỗi phút làm. Vòng này chạy trên luồng riêng, không chung với bộ lập lịch nhắc việc: AI chậm hay tắt không được làm trễ tin nhắc. Nhờ vậy Ollama tắt cũng không làm lỗi thao tác sửa.
* **Dòng đang chờ** là dòng chưa có vector hoặc còn vector của nội dung cũ, không cần cột trạng thái riêng. Dòng đang chờ mà có chữ trùng với từ khóa thì coi như gần nghĩa nhất, nên vừa lưu xong là hỏi được; không trùng chữ nào thì bỏ qua.
* **Tạo lại từ đầu** (BR-22): nút ở cuối phần Memory xóa hết vector, vòng quét làm lại. Cạnh nút ghi đã xong bao nhiêu mục trên tổng số.
* **Không tạo chỉ mục HNSW hay IVFFlat.** Vài trăm dòng thì so hết vẫn nhanh. Không có chỉ mục thì pgvector tìm chính xác, nên Recall@K ở bước 8 đo đúng chất lượng của `bge-m3`.
* **Tìm theo nghĩa, cộng thêm một chút cho đoạn trùng chữ.** Điểm của một đoạn là độ giống cosine giữa vector của từ khóa và của đoạn, cộng 0,1 × (điểm BM25 của đoạn chia cho điểm BM25 cao nhất). BM25 (k1 = 1,2, b = 0,75) bỏ dấu cả hai bên, Java tự tính. Bỏ các đoạn trùng chữ nhau, lấy tối đa 8 đoạn đầu và không quá 5.000 ký tự tất cả, để lời nhắc luôn vừa cửa sổ ngữ cảnh của 4B.
* **Vì sao bỏ cách ghép hai thứ hạng (RRF)** đã dùng tới 24/12/2026: khi câu hỏi dùng chữ khác lúc ghi, vài đoạn chỉ trùng mấy chữ thường gặp cũng đẩy được đoạn đúng ra ngoài. Đo trên câu luyện, đoạn cần tìm có mặt trong phần đưa cho 4B, cũ so với mới: câu luyện khó có dấu 36 và 51 trên 56 lượt, không dấu 23 và 36 trên 53; câu luyện cũ có dấu 103 và 105 trên 105, không dấu 77 và 79 trên 88.
* **Vì sao BM25 trong Java** chứ không dùng full-text của PostgreSQL như dự định đầu: trên 197 từ khóa luyện, BM25 thấy đúng đoạn ở 184 lượt, full-text ở 176, và không phải cài thêm `unaccent`. Vài nghìn đoạn thì tính trong Java vẫn dưới một phần mười giây.
* Bản mẫu của cách tìm là `experiment/rag.py`; lớp Java phải qua đúng các bài trong `experiment/ranking.json`. Cách chọn và số đo nằm ở `experiment/README.md`, từ mục "Chọn cách tìm và cách trả lời" tới "Vòng luyện cuối".

**H6. Ngưỡng độ giống và câu trả lời** (sửa 25/12/2026). Java so độ giống theo nghĩa của đoạn gần nhất với ngưỡng (`app.ai.min-similarity`); dưới ngưỡng thì trả lời theo H4. Trong các đoạn được chọn có đoạn đang chờ vector thì chưa biết nó giống tới đâu, nên bỏ qua ngưỡng và để 4B đọc. Ngưỡng chọn trên một bộ câu riêng, không lấy từ bộ dùng để chấm.
* Trên ngưỡng thì 4B nhận câu hỏi, các đoạn có đánh số và ngày hôm nay (vì có điều chỉ đúng tới một ngày nào đó). Nó viết một **dòng nháp** (cần biết điều gì, đoạn số mấy cho biết điều đó), rồi mới viết câu trả lời: một hoặc hai câu, chỉ dùng các đoạn chứa đúng điều được hỏi.
* Dòng nháp không hiện ra: worker bỏ nó đi, chỉ gửi câu trả lời về Java. 4B viết chưa tới câu trả lời thì tính là hỏng (H7). Trước khi có dòng nháp và các ví dụ hỏi khác chữ, 4B hay nói không biết dù đoạn đúng nằm ngay đó: trên câu luyện khó, `qwen3:4b-instruct` đúng 18 trên 60 lượt khi chưa có, 30 khi có. Trên 24 tin kiểm lại (mỗi tin hai bản) thì chỉ ngang cách cũ, 32 và 31 trên 48 lượt, nên có thêm vòng luyện cuối; cách đang dùng (H7) đúng 43 trên 60 lượt câu luyện khó đó.
* Không đoạn nào chứa điều được hỏi thì 4B viết đúng câu "Không biết: PIS chưa có dữ liệu này", và Java nhận ra lời từ chối bằng chính câu đó. Phần lớn việc nói không biết dựa vào đây: ngưỡng 0,503 chỉ chặn được 9 trên 119 lượt luyện không có đáp án, vì đoạn tìm thấy thường rất gần nhưng thiếu đúng điều được hỏi.
* **Nguồn do Java ghi**, không hỏi 4B: đoạn trùng chữ với câu trả lời nhất, rồi mỗi đoạn thêm được chữ mà các đoạn trước không có (chữ đã nằm trong câu hỏi thì không tính). Trên câu luyện, cả 215 lượt trả lời đủ ý đều ghi đúng nguồn. Bắt 4B tự ghi số của đoạn trước khi viết thì nó trả lời kém hẳn: đúng 69 thay vì 106 trên 125 lượt.
* Câu hỏi hai ý thì 4B chỉ nhận ý đã sinh ra lời gọi `SEARCH`, không nhận cả câu. Java không cắt được mà phiếu của cả câu có hai lời gọi (H1) thì 4B nhận từ khóa của lời gọi đó (25/12/2026): trên câu luyện sửa được 9 lượt, làm hỏng 2.
* Phiếu không có `SEARCH` thì Java **không** tự tìm thêm trong Memory. Đã thử hai lần trên câu luyện, lần sau với cách trả lời mới: được 6 lượt mà hỏng 22 lượt, vì câu trả lời bằng số liệu bị chèn thêm một điều không ai hỏi.

**H7. Gọi Ollama.** Đặt `num_ctx` rõ ràng và gửi `truncate: false`, để ngữ cảnh quá dài thì báo lỗi. Mặc định Ollama lặng lẽ bỏ phần đầu, đúng chỗ ghi luật "không biết thì nói không biết". Java bỏ bớt dữ liệu theo thứ tự ưu tiên trước khi gửi và ghi đã bỏ bao nhiêu mục. `keep_alive` của 4B là 1 phút, vì một câu `SEARCH` gọi 4B hai lần. Riêng khi đổi chữ thành vector thì gửi `truncate: true`: bớt phần cuối của một đoạn quá dài thì vector vẫn dùng được, còn báo lỗi thì hỏng cả mẻ. `bge-m3` chạy bằng CPU (`num_gpu` 0) và luôn nằm sẵn trong RAM (`keep_alive` -1), tốn 1,2 GB khi Ollama đang bật (sửa 23/12/2026 theo Spike). Nhờ vậy câu đầu tiên sau khi nghỉ vẫn bắt đầu trả lời trong 10 giây (NFR-02): đo với `qwen3.5:4b` được 8,7 giây, để `bge-m3` trên card thì 11,4 giây. Giữ nguyên phiên bản Ollama và mô hình từ Spike tới khi xong thực nghiệm.
* **Mô hình đang dùng: `qwen3.5:4b`** (25/12/2026; trước đó là `qwen3:4b-instruct`). Chọn bằng luật viết trước khi đo, trên 269 câu luyện, mỗi mô hình dùng cách tốt nhất của nó: 449 so với 427 trên 538 lượt. Kiểm lại một lần trên tin nhắn của một người viết khác: 34 trên 46 lượt, cách dùng trước đó 29. Mức chênh này là dấu hiệu tốt, chưa phải bằng chứng chắc (`experiment/README.md`, mục "Vòng luyện cuối"). Câu đầu tiên sau lúc nghỉ trả lời xong trong 8,5 giây; đo lại năm lần ở bước 8 (25/12/2026) thì ở giữa là 8,9 giây, một lần mất 12,5 giây. Cổng của bước 7 đạt ở lần hỏi thứ hai (25/12/2026), vừa đúng mốc: 25 trên 30 câu có dấu, 9 trên 10 câu bẫy.
* **Đổi mô hình** (`AI_MODEL` của worker) thì đổi theo ngưỡng (`app.ai.min-similarity`, H6), vì mỗi mô hình viết từ khóa một kiểu.
* **Giờ hạn** (24/12/2026). Mỗi câu hỏi có 20 giây, tính chung cho mọi lần gọi 4B của câu đó. Quá giờ thì dừng, và Ollama cũng ngừng viết để trả card. Không nối được trong 3 giây thì coi là AI đang nghỉ.
* **Khi hỏng**, API trả 503 kèm một trong ba mã, trang Trợ lý có câu báo riêng cho từng mã: `AI_OFFLINE` (không nối được worker hoặc Ollama), `AI_TIMEOUT` (quá giờ hạn), `AI_FAILED` (worker hoặc Ollama báo lỗi).
* **Đã tìm được đoạn rồi mới hỏng** (thường là quá giờ vì card đang chia cho game) thì không bỏ phí: API trả 200, nói rõ là AI chưa kịp viết câu trả lời, và đưa nguyên văn các đoạn đó để chủ tự đọc. `ai_log` vẫn ghi đúng lý do hỏng.

**H8. Ba cấu hình thực nghiệm của đề cương** (C1, C2, C3 của khóa luận, không phải luật C1 đến C7 ở mục sau).
* C1 (LLM không ngữ cảnh): 4B chỉ có câu hỏi và ngày hôm nay.
* C2 (RAG): H1 đến H6, `SEARCH` chỉ tìm trong `TASK` và `EVENT`. Chạy bằng profile `exp,c2`, ở cổng 8081, nên C2 và C3 trả lời được trong cùng một lần đo.
* C3 (RAG kết hợp Memory): như C2, `SEARCH` thêm `MEMORY`.

`SEARCH` nhận danh sách nguồn được phép (`app.ai.search-in`), nên C2 và C3 chạy trên cùng một mã.

**Cách chấm** (chốt 25/12/2026, trước khi C1 và C2 trả lời câu nào). Mỗi câu hỏi ba lần trên từng cấu hình. Hai người chấm riêng mà không biết câu trả lời nào của cấu hình nào: chủ, và một người không biết PIS làm việc ra sao. Bài nào hai người khác nhau thì đọc lại rồi mới chốt; ngày 26/12/2026 đọc lại thêm các bài cả hai cùng ghi Sai ở câu có đáp án, vì cả hai đã ghi Sai cho câu nói không biết. Người đọc lại là một người bạn của chủ. So sánh chính là C2 với C3 trên câu có dấu. Luật đầy đủ ở mục "Ba cấu hình của khóa luận" của `experiment/README.md`.

**Kết quả** (mở ngày 26/12/2026). Câu có dấu: C1 đạt 10, C2 đạt 17, C3 đạt 28 trên 30. Thêm Memory được 11 câu, không mất câu nào (McNemar chính xác, p = 0,001). Câu không dấu: 10, 17 và 22; C3 hơn C2 nhưng chưa đủ chắc để kết luận (p = 0,13). Chủ giữ nguyên ba bài câu bẫy được chốt là đạt dù không hề nói không biết; tính theo đúng chữ của luật chấm thì C3 còn 27 và 20, và kết luận không đổi. Ở giữa, C2 và C3 trả lời xong trong 3,6 giây. Bảng đầy đủ nằm cùng chỗ với luật.

Dữ liệu, câu hỏi và cách chấm nằm trong thư mục `experiment/`, khóa bằng commit trước Spike (bước 3) và không sửa nữa. Tất cả là dữ liệu tự bịa, không bao giờ dùng dữ liệu thật của chủ. Bản chạy thực nghiệm là backend chạy với profile `exp`: database riêng `pis_exp`, không gửi tin cho ai, và đồng hồ đứng yên ở `now` của `experiment/data/work.json` để đáp án không đổi theo ngày chạy. Bản trên máy chủ từ chối khởi động nếu đồng hồ bị đặt đứng yên.

**H9. Nút Hỏi Claude và dữ liệu được gửi** (chốt 23/12/2026, làm xong và sửa 26/12/2026; phần mở rộng, không có trong đề cương). Claude chỉ được gọi khi chủ bấm nút, và chỉ nhận đúng bản chủ vừa xem trước rồi đồng ý (BR-24). Cả nút này mặc định tắt (`APP_CLAUDE_ENABLED`).

**Đường đi.** Nút nằm dưới câu trả lời của AI trong nhà, kể cả khi AI đang nghỉ, và ở phần Claude của trang Trợ lý. Trong nhóm Telegram có bot Claude cũng hỏi được, với ít lựa chọn hơn (TG8). Chủ viết điều cần nhờ (tối đa 2.000 ký tự), chọn Claude được xem gì, xem bản sẽ gửi, rồi bấm **Gửi cho Claude** hoặc **Hủy**. Câu trả lời được giữ lại, kèm mô hình, số token, chi phí và nguyên văn bản đã gửi. Claude chỉ gợi ý: đổi hạn hay thêm việc thì chủ tự làm.

**Mặc định đóng hết.** Chủ mở từng loại, cho đúng một lần gửi:
* Việc chưa xong; việc đã xong trong 60 ngày qua (để hỏi vì sao hay trễ). Của một Project, hoặc của mọi Project; xem mọi Project thì bỏ việc đang mở của Project đã đóng.
* Lịch sắp tới của mọi Project, vì giờ bận nào cũng ảnh hưởng kế hoạch: từ hôm nay tới hạn xa nhất của các việc được gửi, ít nhất 14 ngày, nhiều nhất 60 ngày.
* Memory, chọn từng mục.
* Không mở gì thì Claude chỉ thấy câu hỏi và ngày hôm nay. Chỉ một chỗ được tích sẵn: bấm nút dưới câu trả lời nói về một Project thì việc chưa xong của Project đó.

| Dữ liệu | AI trong nhà | Claude |
|---|---|---|
| Task: tiêu đề, trạng thái, tiến độ, ưu tiên, hạn, task cha, task chặn | Có | Khi chủ mở việc |
| Task: Project, Goal, Tag, phút ước tính, phút thực tế | Có | Khi chủ mở việc |
| Task: số lần dời hạn, xong đúng hạn hay trễ | Có | Khi chủ mở việc |
| Sự kiện: tên, ngày, giờ | Có | Khi chủ mở lịch |
| Task: mô tả; lý do dời hạn | Có | Khi chủ tích thêm |
| Sự kiện: địa điểm, mô tả | Có | Khi chủ tích thêm |
| Memory | Có | Từng mục chủ chọn |
| Mô tả của Project và Goal | Không | Không bao giờ |
| Tài khoản, mật khẩu băm, `chat_id`, token, nhật ký gửi tin | Không | Không bao giờ |

**Màn xem trước.** Mỗi việc, sự kiện, Memory nằm trọn trên một dòng có ô tích. Bỏ một việc thì việc con và mô tả của nó đi theo. Chỉ bỏ bớt được, không thêm được: mọi chữ của phần dữ liệu đều do Java dựng ở một chỗ (Context Builder, `ClaudeContext`), dùng chung với đường MCP sau này (C1). AI trong nhà không chọn và không tóm tắt phần này. Worker chuyển nguyên văn, không thêm lời nhắc nào, đúng như cách đã đo ở bước 3. Tiêu đề có thể chứa chuyện riêng mà máy không nhận ra, nên màn này là chốt chặn cuối.

**Các trần.**
* Gửi đi tối đa 8.000 token, Claude viết tối đa 8.000 token. Số token ước tính tại máy (1,5 ký tự một token, theo số đo ở bước 3), vì hỏi Claude để đếm cũng là gửi dữ liệu đi.
* Dài quá thì giữ theo thứ tự: Memory đã chọn, việc quá hạn, việc đến hạn trong 14 ngày, việc đang làm, lịch 14 ngày tới, việc đã xong (mới trước), việc còn lại, lịch còn lại. Bản gửi ghi rõ đã bỏ bao nhiêu việc và sự kiện.
* 10 lần gửi mỗi ngày, tính cả lần hỏng. Xóa một lần đã gửi thì lần đó không còn được tính.
* 5 USD mỗi tháng, đặt ở Claude Console. Màn xem trước ghi chi phí cao nhất của lần sắp gửi.

**Mỗi lần bấm chỉ gọi Claude nhiều nhất một lần.** Bấm đúp cũng chỉ gửi một lần. Lỗi thì không tự thử lại, kể cả thư viện của Anthropic (mặc định nó thử lại hai lần). Chỉ giữ một bản xem trước: tạo bản mới thì bản cũ mất, bản quá 15 phút phải tạo lại.

**Khi hỏng**, lần gửi chuyển `FAILED` kèm một lý do, và trang nói rõ phải làm gì:

| Lý do | Khi nào |
|---|---|
| `KEY` | Worker chưa có khóa, hoặc Claude không nhận khóa đó |
| `REJECTED` | Claude từ chối: hết tiền nạp, chạm hạn mức tháng, yêu cầu sai. Trang hiện nguyên lời của Claude |
| `BUSY` | Claude quá tải |
| `OFFLINE`, `WORKER_OFF` | Worker không nối được tới Claude; worker đang tắt. Chưa gửi gì |
| `TIMEOUT` | Quá 3 phút chưa xong. Có thể đã mất tiền |
| `EMPTY` | Claude dùng hết số token để suy nghĩ, chưa viết được chữ nào. Đã mất tiền |
| `LOST` | Mất liên lạc giữa chừng, hoặc 5 phút không có kết cục. Không rõ đã mất tiền chưa |

Xin xem trước hay gửi mà không được thì API trả 409 kèm mã: `CLAUDE_DISABLED` (nút đang tắt), `CLAUDE_DAILY_LIMIT` (hết lượt trong ngày), `CLAUDE_PREVIEW_EXPIRED` (bản quá 15 phút).

**Lưu lại** ở `ai.claude_request`, một bảng nhóm Dữ liệu (D1): có trong file xuất, mất khi Xóa toàn bộ, và xóa riêng từng lần được. Khác nhật ký H11, bảng này có nội dung, vì chủ cần đọc lại câu trả lời đã trả tiền và biết chính xác cái gì đã ra khỏi nhà. Log của app và worker thì không có nội dung và không có khóa.

**Khóa Claude** nằm trong `worker.env`, chỉ worker đọc được. Script kiểm lúc phát hành từ chối khi khóa nằm trong `app.env`, hoặc khi nút đã bật mà chưa có khóa.

**Không gọi Claude thật để thử nghiệm** (chủ quyết 26/12/2026). Mọi test dùng một Claude giả; cấu hình test và profile `exp` tắt hẳn nút này. Chất lượng và chi phí lấy từ kết quả bước 3.

**H10. Worker AI** (mới 24/12/2026). Worker là chương trình Python (FastAPI) chuyên gọi mô hình. Java gửi mọi dữ liệu nó cần trong lời gọi, nó trả kết quả và không lưu gì (BR-21).
* Không mở cổng ra ngoài: trên máy chủ chỉ app gọi được.
* Không thấy khóa JWT, token Telegram và mật khẩu CSDL của app. Nó có file riêng `worker.env`, trong đó chỉ có khóa Claude (H9).
* Tắt hoặc hỏng thì phần còn lại của PIS vẫn chạy: app không chờ worker lúc khởi động, `/actuator/health` không hỏi worker nên heartbeat không báo động, và phát hành chỉ cảnh báo.
* **Không vào CSDL** (chốt 24/12/2026, thay cho role riêng trên schema `ai` của lộ trình cũ): không có tài khoản, không có thư viện kết nối, và trên máy chủ không chung mạng với Postgres. Java lưu vector, tìm và đọc đoạn chữ (H5, H6); worker chỉ đổi chữ thành vector và viết câu trả lời. `ProdComposeTest` kiểm phần mạng mỗi lần phát hành.
* **Vì sao vẫn cần worker** khi nó chỉ gọi mô hình: đó là ranh giới an toàn. Thành phần có đường ra Internet và giữ khóa Claude thì không có đường vào CSDL, nên một thư viện bị cài mã độc chỉ thấy phần Java đưa. Prompt và bộ đo thực nghiệm cũng viết bằng Python.
* Lời nhắc chỉ có một bản, nằm trong worker. Script đo (`experiment/spike.py`, `experiment/rag.py`, `experiment/talk.py`) gọi thẳng mã của worker, nên cái được đo là cái đang chạy; muốn sửa thì đo lại trước. `WorkerPromptTest` giữ cho lời nhắc khớp với phần Java: câu hỏi trong ví dụ viết đúng như Java gửi, câu từ chối đúng như Java nhận ra.

**H11. Nhật ký hỏi AI** (mới 24/12/2026). Mỗi câu hỏi có gọi AI ghi một dòng vào `ai.ai_log`: lúc hỏi, kết cục (`ANSWERED`, `OFFLINE`, `TIMEOUT`, `FAILED`), các hàm đã chạy (trò chuyện thì thêm `TALK`, ví dụ `NONE+TALK`), mô hình, số lần gọi 4B (không tính `bge-m3`), số token vào và ra, thời gian. **Không lưu câu hỏi và câu trả lời**, kể cả trong log của app và worker. Lệnh, câu xã giao và lời nhờ ghi nhớ (H12) không qua AI nên không ghi. Lần Hỏi Claude ghi ở bảng riêng (H9). Dùng để đo tốc độ thật và biết AI hay hỏng vì gì.

**H12. Memory** (mới 24/12/2026). Những điều chủ muốn trợ lý nhớ lâu dài: lời dặn, thói quen, quy định, cỡ áo của người thân. Mỗi Memory là một đoạn chữ tối đa 1.000 ký tự, kèm ngày lưu và nguồn.
* **Vào bằng hai đường.** Nhập tay ở phần Memory của trang Trợ lý. Hoặc gõ trong ô chat "nhớ giúp tôi là…", "ghi nhớ:…", "hãy nhớ rằng…" (có dấu hay không dấu): trợ lý hiện lại câu đó trong một ô sửa được, bấm **Lưu** thì mới thành Memory. Java nhận ra lời nhờ bằng luật cố định, không hỏi AI. Có test bảo đảm không câu nào của bộ thực nghiệm bị nhầm thành lời nhờ.
* **AI chỉ đọc.** Không AI nào tự thêm, sửa hay xóa Memory, nên mọi Memory đều đã được chủ duyệt (BR-25). Vì vậy không có trạng thái chờ duyệt và không có độ tin cậy.
* **Không chia loại.** Tìm bằng ô tìm (không phân biệt dấu) hoặc hỏi trợ lý.
* **Sửa, xóa** ở phần Memory. Sửa thì vector làm lại ngay; xóa thì trợ lý quên ngay, vì vector mất trong cùng transaction.
* Memory có trong file xuất (D1), và không gửi cho Claude, trừ những mục chủ chọn cho đúng lần gửi đó (H9).
* Bot Telegram chưa nhận lời nhờ ghi nhớ: thêm Memory thì làm ở trang Trợ lý (TG7). Qua Telegram chỉ thêm, dời và dặn được việc và lịch (TG9).

---

## A5 bổ sung: Claude xem dữ liệu và báo cáo vào PIS (PIS 2.0) **[Mới 23/12/2026, chưa làm; làm sau khi nộp khóa luận]**

Claude là AI bên ngoài, gọi vào PIS qua MCP (FR-MCP-01). Claude chỉ đề nghị, chủ quyết định.

**C1. Quyền xem mặc định đóng.** Claude không xem được gì cho tới khi chủ mở quyền cho đúng một task hoặc một Project, sau khi xem trước nội dung (BR-24). Quyền tự hết hạn sau 2 giờ hoặc khi chủ bấm Đóng. Java giữ quyền này; AI của PIS không tự mở được. Tài khoản, mật khẩu băm, `chat_id` và token không bao giờ mở được. Mỗi lần Claude xem đều ghi nhật ký. Nội dung đi qua **cùng** bộ lọc mức Claude và cùng trần 8.000 token với nút Hỏi Claude (H9), không có đường lọc thứ hai.

**C2. Token riêng.** Claude dùng token MCP riêng, thu hồi được (BR-26), chỉ làm được hai việc: đọc phần đang mở và gửi báo cáo cho task đang mở. Không xóa, không sửa, không đổi trạng thái. Đường dẫn đặt dưới `/api`.

**C3. Báo cáo.** Gắn với một task **lá** (R1) đang mở, gồm: đã làm gì, kết quả, còn thiếu gì, số phút (tùy chọn). Lưu ngay với trạng thái **chờ xác nhận**, nguồn là Claude. Báo cáo không đổi task.

**C4. Xác nhận trên Telegram.** Lưu xong, bot nhắn cho chủ tên task và tóm tắt ngắn, kèm hai nút:
* **Xác nhận:** báo cáo thành đã xác nhận và task được đặt `DONE` theo R3, trong cùng transaction.
* **Chưa xong:** báo cáo thành bị từ chối và vẫn giữ lại; task không đổi.

Chỉ nhận nút bấm từ `chat_id` của chủ (BR-15). Bấm lặp lại không đổi gì thêm: báo cáo chỉ đổi trạng thái khi nó **còn** chờ xác nhận, bằng một lệnh `UPDATE` có điều kiện trạng thái. Không dựa vào `update_id` để chống trùng, vì bấm đúp tạo hai `update_id` khác nhau. Task đã đóng, đã hủy hoặc đã xóa lúc bấm thì chỉ báo lại tình trạng. Báo cáo đầy đủ xem trên web, để không đưa hết nội dung qua Telegram.

**C5. Khi Telegram lỗi.** Tin báo cáo thử lại theo lịch của R12. Báo cáo chờ xác nhận luôn hiện trên trang Hôm nay với hai nút như trên. Trong lúc chờ, nhắc hạn của task vẫn gửi.

**C6. AI của PIS đọc báo cáo.** Chỉ báo cáo **đã xác nhận** được coi là việc đã làm. Báo cáo đang chờ hoặc bị từ chối phải nói rõ là chưa được xác nhận.

**C7. Điều khoản dữ liệu.** Đường này đi qua Claude Desktop, nên gói cá nhân (Free, Pro, Max) theo điều khoản tiêu dùng, khác với API: cho phép huấn luyện thì dữ liệu được giữ 5 năm, không cho thì 30 ngày. Nội dung thô đọc qua MCP không dùng để huấn luyện, trừ phần chép vào cuộc trò chuyện (xem ngày 23/12/2026). Trước khi bật đường này phải kiểm lại cài đặt quyền riêng tư của tài khoản Claude.

---

## A5 bổ sung: Đề xuất chủ động (PIS 3.0) **[Mới 1/1/2027]**

Trả lời câu hỏi "có chuyện gì tôi nên biết mà chưa hỏi". PIS tự phát hiện, nói rõ lý do rồi đề nghị; chủ quyết định. Làm hai đợt:
* **Đợt im lặng** (P1 đến P8): PIS ghi đề xuất lên trang Hôm nay để chủ chấm, không nhắn Telegram và không đổi việc nào. Chạy 7 buổi sáng.
* **Đợt nhắn** (P9 đến P11): đề xuất nằm trong tin buổi sáng và có nút bấm. Chỉ viết mã sau khi có kết quả đợt im lặng, và xem lại ba luật này một lần nữa trước khi viết.

**P1. Java phát hiện, không hỏi AI.** Mỗi đề xuất ra từ một luật cố định, tính trên số liệu thật, viết bằng câu soạn sẵn có nêu lý do (BR-28). Không gọi 4B và không gọi Claude, nên vẫn chạy khi AI nghỉ.
* Căn cứ: trong 10 việc khó đo ngày 26/12/2026, `qwen3.5:4b` đạt 6 trên 27 dòng kiểm khi lập kế hoạch và 11 trên 19 khi chia nhỏ việc.
* Mô hình, lời nhắc và ngưỡng đã đo cho khóa luận (H8) không đổi. Bản thực nghiệm (profile `exp`) luôn tắt phần này.

**P2. Ba chế độ.** Chọn bằng biến `APP_SUGGESTIONS`:

| Giá trị | PIS làm gì |
|---|---|
| `off` | Không quét. Đây là mặc định: thiếu biến hoặc để trống cũng là tắt |
| `silent` | Quét mỗi sáng, ghi đề xuất lên trang Hôm nay với hai nút Đáng nói và Bỏ qua (P7). Không gửi Telegram, không đổi ô "Làm trước" |
| `on` | Đề xuất nằm trong tin buổi sáng và có nút bấm (P9, P10) |

Giá trị khác thì app không khởi động, và script phát hành kiểm biến này trước, như `APP_CLAUDE_ENABLED`; nó cũng từ chối khi `silent` mà `APP_DAILY_BRIEF_AT` để trống, vì như vậy không sáng nào có quét (P3). Đổi chế độ là sửa một dòng trong `app.env` rồi tạo lại container app, không phải phát hành lại. **Bản của đợt im lặng chưa nhận `on`:** đặt `on` thì app cũng không khởi động, để không ai tưởng đã bật nhắn.

**P3. Mỗi sáng một lượt.** Quét ngay trước khi soạn tin buổi sáng (QG4), nên cùng giờ (`APP_DAILY_BRIEF_AT`, mặc định 07:00) và cùng cách chạy bù: máy bật muộn thì vẫn quét, tới trước 12:00. Tắt tin buổi sáng thì cũng không quét.
* Mỗi ngày chỉ chọn một lần. Tin buổi sáng gửi lỗi rồi gửi lại thì dùng đúng các đề xuất đã chọn.
* Quét lỗi thì ghi log, tin buổi sáng vẫn gửi như thường.
* Không quét thêm trong ngày: chuyện phát sinh sau đó chờ sáng hôm sau. Nhắc trước hạn 60 phút (R12) vẫn chạy như cũ.
* Lý do: máy chủ bật tắt tùy lúc, và gom vào một tin thì đỡ phiền hơn nhiều tin lẻ. Trong thí nghiệm của [Fitz và cộng sự (2019)](https://doi.org/10.1016/j.chb.2019.07.016) trên 237 người, gom thông báo thành ba đợt mỗi ngày có lợi cho sự tập trung và tâm trạng.

**P4. Bốn luật phát hiện.** Việc được xét theo T3, hạn theo T4, "một lần dời" theo S5.

| Luật | Khi nào | Ví dụ |
|---|---|---|
| Trùng giờ (`CLASH`) | Hai sự kiện có giờ, từ bây giờ đến hết ngày `today + 7`, chồng giờ nhau | "Thứ Ba 05/01: Họp nhóm (15:00–16:30) trùng giờ với Gặp cô (16:00–17:00)." |
| Dồn việc (`BUSY_DAY`) | Một ngày từ `today` đến `today + 7` có từ **7** việc cùng đến hạn (đếm như T11) | "Thứ Năm 07/01 có 8 việc cùng đến hạn." |
| Dời nhiều lần (`POSTPONED`) | Việc còn mở đã dời hạn từ **3** lần | "Viết CV đã dời 4 lần, hạn hiện tại là 08/01." |
| Quá hạn lâu (`OVERDUE`) | Ngày của hạn đã qua từ **3** ngày | "Viết CV quá hạn 6 ngày, hạn là 26/12." |

* Ba con số 7, 3, 3 là phỏng đoán ban đầu (chủ nâng số đầu từ 5 lên 7, vì việc lặp nhập mỗi buổi một subtask nên ngày thường đã sẵn vài việc); đợt im lặng dùng để chỉnh chúng (P8). Các con số và danh sách luật đang bật nằm ở cấu hình, đổi được trong `app.env`.
* **Đích là việc giữ hạn** (T4): năm subtask cùng lấy hạn của một task cha thì ra một đề xuất cho task cha, không phải năm. Subtask có hạn riêng thì câu kèm tên task cha: "Buổi 2 (thuộc "Ôn TOEIC") quá hạn 6 ngày, hạn là 26/12."
* Một việc khớp cả Dời nhiều lần và Quá hạn lâu thì chỉ ra Dời nhiều lần: đề nghị dời thêm lần nữa là vô ích.
* Sự kiện cả ngày không tính là trùng giờ. Hai sự kiện nối nhau, cái trước kết thúc đúng lúc cái sau bắt đầu, cũng không tính. Sự kiện chỉ có giờ bắt đầu thì xét đúng thời điểm đó: trùng khi nó rơi vào sự kiện kia, kể cả đúng lúc sự kiện kia bắt đầu.

**P5. Tối đa ba đề xuất mỗi sáng.** Chọn theo thứ tự Trùng giờ, Dồn việc, Dời nhiều lần, Quá hạn lâu. Trong cùng một luật: hai luật đầu lấy ngày gần nhất trước; hai luật sau lấy ưu tiên cao trước, rồi hạn cũ hơn trước. Phần dư chờ các sáng sau. Đợt im lặng dùng đúng trần này, để cái chủ chấm là cái sẽ được gửi.

**P6. Không nhắc đi nhắc lại.** Mỗi đề xuất gắn với một **tình huống**: một việc cùng hạn hiện tại của nó, một ngày bị dồn việc, hoặc hai sự kiện cùng giờ của chúng.
* Bấm **Bỏ qua** hoặc **Đáng nói**: nghỉ **7 ngày** rồi mới được nêu lại.
* **Không bấm gì:** hết ngày thì đề xuất hết hiệu lực, nghỉ **3 ngày**. Không có luật này thì ba việc cũ chiếm hết chỗ mỗi sáng.
* Tình huống đổi (việc được đổi hạn, sự kiện được dời giờ) thì tính lại từ đầu.
* Thời gian nghỉ chỉ tính trong cùng một chế độ: chuyển từ `silent` sang `on` thì bắt đầu lại.

**P7. Khung "PIS định nhắc"** (đợt im lặng), trên trang Hôm nay. Hiện các đề xuất của hôm nay, mỗi dòng một câu và hai nút **Đáng nói**, **Bỏ qua**.
* Hai nút chỉ là chấm điểm: không đổi hạn, không đánh dấu xong, không đổi gì ở việc hay lịch.
* Bấm nhầm thì bấm nút kia, trong ngày.
* Khung nằm dưới danh sách việc, để không đẩy việc của hôm nay xuống (T9). Không có đề xuất thì không hiện khung.
* API: `GET /api/suggestions` (đề xuất của hôm nay) và `POST /api/suggestions/{id}/answer`.

**P8. Cách chấm đợt im lặng, viết trước khi chạy.** Đủ **7 buổi sáng có quét**; sáng nào máy tắt tới 12:00 thì không tính. Xét riêng từng luật, trên các đề xuất đã chấm. Đề xuất không bấm thì không tính, vì đợt này không có tin báo nên có thể chủ chưa mở trang.
* Đã chấm từ 5 đề xuất mà dưới một nửa là Đáng nói: chỉnh ngưỡng, hoặc tắt luật đó.
* Chấm dưới 5 đề xuất: chưa đủ để kết luận. Giữ luật như cũ và ghi rõ là chưa đủ.

**P9. Đề xuất trong tin buổi sáng** (đợt nhắn).
* Tin buổi sáng có thêm ô "Làm trước" (T9) và các đề xuất của hôm nay. Luật chọn "Làm trước" chuyển từ web về máy chủ, để web và Telegram luôn ra cùng ba việc.
* Việc đang có đề xuất trong ngày thì không nằm ở "Làm trước", cả trên web lẫn Telegram, để PIS không vừa bảo làm vừa bảo dời. Bấm Bỏ qua thì việc quay lại. Luật này chỉ chạy ở chế độ `on`: ở `silent` mà áp dụng thì việc biến khỏi "Làm trước" trong khi chủ không được báo gì.
* **Trần (BR-27):** mỗi ngày nhiều nhất một tin chủ động, chính là tin buổi sáng. Không có tin lẻ, nên không bao giờ rơi vào giờ yên tĩnh 22:00 đến 07:00. Nhắc trước hạn và nhắc do chủ đặt (R12) không tính vào đây.

**P10. Nút bấm** (đợt nhắn), ở Telegram và trang Hôm nay.

| Luật | Nút |
|---|---|
| Quá hạn lâu | Dời sang ngày gợi ý, Đã xong, Bỏ qua |
| Dồn việc | Dời một việc sang ngày gợi ý, Bỏ qua |
| Trùng giờ | Để tôi sửa, Bỏ qua |
| Dời nhiều lần | Để tôi xem lại, Bỏ qua |

* **Ngày gợi ý** là ngày có ít việc đến hạn nhất từ `today + 1` đến `today + 7`; bằng nhau thì lấy ngày gần hơn. Giữ giờ của hạn cũ (như T9).
* **Việc được đề nghị dời khỏi ngày dồn** là việc có hạn riêng và ưu tiên thấp nhất, không bao giờ là việc ưu tiên cao. Không có việc nào như vậy thì PIS chỉ báo, và nút là Để tôi xem lại.
* **Đã xong** chỉ có khi đích là task lá, vì trạng thái của task cha suy ra từ các con (R4).
* Dời đi qua thao tác dời hạn có sẵn (R10), ghi lịch sử với nguồn `AI`, nghĩa là do PIS đề nghị. Đã xong đi qua thao tác đặt `DONE` (R3). Cùng luật với web, nên giờ nhắc cũng dời theo (R12).
* Mỗi đề xuất làm nhiều nhất một lần, bấm đúp cũng vậy (như C4). Việc đã đổi hạn, đã đóng hoặc đã xóa từ lúc soạn thì không làm gì và nói rõ. Chỉ nhận nút bấm của chủ (BR-15).
* Để tôi sửa và Để tôi xem lại không đổi gì. Sau 3 ngày mà tình huống vẫn còn thì nêu lại.

**P11. Cách chấm đợt nhắn, viết trước khi bật.** Đủ **21 buổi sáng có quét**. Đồng ý là bấm một nút khác Bỏ qua. Tỷ lệ đồng ý tính trên **mọi** đề xuất đã gửi, kể cả cái không bấm. Đạt khi có đủ hai điều:
* Từ 20 đề xuất trở lên và tỷ lệ đồng ý từ 30%. Dưới 20 đề xuất thì chỉ ghi số, không kết luận. Lộ trình cũ ghi trên 50 đề xuất, nhưng với trần ba cái mỗi sáng thì nhiều nhất cũng chỉ có 63.
* Không đề xuất nào lặp lại trong thời gian nghỉ (P6).

Trong lúc đo không đổi luật và ngưỡng; buộc phải đổi thì đếm lại từ đầu.

**P12. Lưu và riêng tư.** Bảng `core.suggestion` (migration V13) giữ: luật nào, tình huống, ngày, câu đã hiện, chế độ, nút đã bấm và lúc bấm.
* Nhóm Dữ liệu (D1): có trong file xuất, mất khi Xóa toàn bộ. Xóa việc hoặc sự kiện thì đề xuất về nó mất theo (`CASCADE`).
* Tin Telegram chỉ có tên, ngày giờ và số đếm, không có mô tả và địa điểm (TG5). Đề xuất không gửi cho Claude (H9). Log chỉ ghi số lượng, không ghi nội dung.
* Cột, khóa ngoại và CHECK ghi vào A2, A3, A4 và D1 cùng lúc với V13.

**P13. Để sau, ghi lại để không bỏ sót.** Tổng kết tuần (FR-PRO-03); chia nhỏ việc nhờ Claude từ đề xuất Dời nhiều lần, qua nút Hỏi Claude (H9); báo trùng giờ ngay lúc thêm lịch; nhắc trong ngày; để AI viết câu mềm hơn.
