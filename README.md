# 🗂️ PIS - Personal Intelligence System

Hệ thống quản lý mục tiêu, dự án, công việc và lịch trình cá nhân (PIS 1.0), có trợ lý AI chạy trong nhà, Memory và Telegram (PIS 2.0). PIS 3.0 (chủ động nhắc) đang ở đợt im lặng: PIS tự tìm điều đáng nhắc nhưng chưa nhắn.

## 🛠️ Công nghệ & Công cụ
* **Hệ quản trị CSDL:** PostgreSQL 16 (image `pgvector/pgvector:pg16`) chạy bằng **Docker Compose**
* **Backend:** Spring Boot 4.1.2, Java 21 (LTS, `maven-enforcer-plugin` chặn JDK khác 21), Spring Data JPA
* **Quản lý phiên bản CSDL:** Flyway (migration tự chạy khi ứng dụng khởi động)
* **Xác thực:** Spring Security + JWT ký HS256, dùng module OAuth2 Resource Server của Spring (không thêm thư viện JWT riêng)
* **Tài liệu API:** springdoc-openapi (Swagger UI), chỉ bật khi chạy profile `dev`
* **Frontend:** React 19, TypeScript, Vite 8, Tailwind 4, shadcn/ui; React Router 8 và TanStack Query 5; kiểu dữ liệu API sinh bằng `openapi-typescript`
* **AI worker (PIS 2.0):** Python 3.14, FastAPI, thư viện `anthropic` để gọi Claude, chạy trong container riêng (xem mục [Worker AI](#worker-ai-pis-20))
* **Bản chạy thật:** một cổng, Spring Boot trả luôn giao diện React; đóng gói bằng `Dockerfile` nhiều tầng (Node 24.11.0, JDK 21, JRE 21)
* **Sao lưu:** `pg_dump` hằng đêm, mã hóa bằng age (khóa hậu lượng tử), lưu lên Backblaze B2 bằng rclone; healthchecks.io theo dõi backup và máy chủ, báo qua Telegram (xem mục [Backup](#backup))
* **Quản trị CSDL (tùy chọn):** pgAdmin 4
* **Thiết kế sơ đồ:** dbdiagram.io (DBML) & draw.io

## 🎯 Phạm vi PIS 1.0
* **Có:** Goal → Project → Task (subtask dùng `task.parent_task_id`), Tag, Calendar Event đơn lẻ, Reminder + Telegram một chiều, lịch sử dời hạn, thống kê, Export JSON một chiều, Xóa toàn bộ dữ liệu (giữ tài khoản; mặc định tắt).
* **Một tài khoản chủ duy nhất:** không có đăng ký, không lọc `user_id` theo dòng. Bảo vệ bằng JWT và mạng riêng Tailscale.
* **Xóa dữ liệu:** xóa thật (hard delete). Việc bỏ dở chuyển sang trạng thái `CANCELLED`, không dùng `deleted_at`.
* **Đã bỏ khỏi 1.0 (hướng phát triển):** Note (`note`, `note_tag`), Habit (`habit`, `habit_log`), Import (`import_job`).

## 🎯 Phạm vi PIS 2.0
* **Có:** hỏi đáp trên dữ liệu công việc, lịch và Memory bằng AI chạy trong nhà (trang Trợ lý và Telegram); trò chuyện; thêm, dời, dặn lịch qua tin nhắn; nhắc trước hạn 1 giờ; tin buổi sáng; nút Hỏi Claude (mặc định tắt).
* **Để sau khi nộp khóa luận:** Claude nối vào PIS qua MCP; xóa và đánh dấu xong qua Telegram.
* Danh sách đủ, kèm việc nào đã làm, làm một phần hay hoãn: `DocumentTestDatabase/PIS_Requirement_Analysis.xlsx`.

## 🎯 Phạm vi PIS 3.0
* **Đã có:** đợt im lặng của [đề xuất chủ động](#đề-xuất-chủ-động-pis-30) (mặc định tắt): mỗi sáng PIS ghi tối đa ba điều đáng nhắc lên trang Hôm nay để chủ chấm.
* **Chưa làm:** đợt nhắn (đề xuất nằm trong tin buổi sáng và có nút bấm), làm sau khi có kết quả chấm; các việc để sau ở SRS mục P13.

## 🗺️ Kiến trúc miền nghiệp vụ (Domain Map)
Các bảng chia thành 4 nhóm: Quản lý công việc (`core_work`), Lịch & Nhắc nhở (`calendar_reminder`), Trợ lý AI (`ai_assistant`) và Chủ động (`proactive`). Bản đồ miền đầy đủ, gồm cả phần không có bảng riêng (phần PIS 3.0 ở đó còn là bản nháp): `DocumentTestDatabase/PIS_Domain_Discovery.drawio`.

CSDL có hai schema: `core` (10 bảng của PIS 1.0, thêm `suggestion` của PIS 3.0) và `ai` (4 bảng của PIS 2.0, SRS mục H):

| Bảng (schema `ai`) | Vai trò |
|---|---|
| `ai_log` | Nhật ký mỗi câu hỏi có gọi AI: kết cục, hàm, số token, thời gian. Không có nội dung câu hỏi (H11) |
| `memory` | Những điều chủ muốn trợ lý nhớ lâu dài. Chỉ chủ thêm, sửa, xóa; AI chỉ đọc (H12) |
| `embedding` | Vector của mỗi task, sự kiện và Memory để tìm theo nghĩa. Tạo lại được từ dữ liệu gốc, nên không có trong file xuất (H5) |
| `claude_request` | Mỗi dòng là một lần Hỏi Claude: câu hỏi, đúng phần đã gửi, câu trả lời, số token và chi phí, hoặc lý do hỏng (H9) |

## 📊 Sơ đồ quan hệ thực thể (Physical ERD)
Cấu trúc 15 bảng dữ liệu (11 bảng ở schema `core`, 4 bảng ở schema `ai`), đầy đủ khóa chính, khóa ngoại, quy tắc xóa (`CASCADE`, `SET NULL`), ràng buộc `CHECK` và chỉ mục:

![Sơ đồ ERD của PIS](./DocumentTestDatabase/ERDdbdiagramPIS.png)

Hình khớp migration V12 (27/12/2026), **chưa có** bảng `suggestion` của V13. Đổi CSDL thì sửa `PIS_Logical_ERD.dbml` rồi xuất lại hình.

| Bảng (schema `core`) | Vai trò |
|---|---|
| `app_user` | Tài khoản chủ (một dòng, seed từ `.env`, mật khẩu băm BCrypt); giữ `telegram_chat_id`, `timezone` |
| `goal` | Mục tiêu (tầng cao nhất); có `completed_at`; tiến độ tính bằng Java, không lưu cột |
| `project` | Dự án, thuộc một goal (nullable); có `completed_at`; `ARCHIVED` = cất đi |
| `task` | Công việc; subtask qua `parent_task_id`; có `progress`, `blocked_by_task_id`, `estimated_minutes`, `actual_minutes`, `completed_at`, `cancelled_at`; `project_id` rỗng = Inbox |
| `tag`, `task_tag` | Nhãn và quan hệ nhiều-nhiều với task |
| `task_reschedule_history` | Lịch sử mỗi lần đổi hạn (hạn cũ, hạn mới, lý do, nguồn USER hoặc AI) |
| `calendar_event` | Sự kiện lịch đơn lẻ; `project_id`, `task_id` tùy chọn và độc lập; cả ngày neo nửa đêm theo múi giờ tài khoản (luật E1 đến E8) |
| `reminder` | Nhắc việc (cho task hoặc sự kiện, đúng một trong hai); `remind_at` là giờ nhắc gốc; `minutes_before_due` có giá trị là nhắc tự động trước hạn của task; trạng thái gửi `PENDING`, `SENT`, `FAILED`, `SKIPPED` kèm `attempts`, `next_attempt_at`, `finished_at`, `skip_reason` (luật R12) |
| `notification_log` | Nhật ký gửi: mỗi lần thử gửi hoặc bỏ qua một nhắc, và mỗi lần thử gửi tin buổi sáng, ghi một dòng (`SENT`, `FAILED`, `SKIPPED`); `type` là `REMINDER` hoặc `DAILY_BRIEF` |
| `suggestion` | Mỗi dòng là một đề xuất của một buổi sáng: luật nào, câu đã hiện, đích (một task, hai sự kiện, hoặc không có), nút chủ đã bấm (luật P4 đến P12) |

Quy tắc xóa khóa ngoại (đủ 18 khóa, xem bảng trong `DocumentTestDatabase/SRS_A3-A5_cap_nhat.md`): xóa `goal` thì `project.goal_id` về `NULL`; xóa `project` thì `task.project_id` về `NULL` (task về Inbox) và `calendar_event.project_id` về `NULL`; xóa `task` thì `blocked_by_task_id` và `calendar_event.task_id` của các dòng khác về `NULL`, còn `task_reschedule_history`, `reminder`, `task_tag` và subtask bị xóa theo (`CASCADE`); xóa `tag` thì gỡ khỏi mọi task; xóa `calendar_event` thì xóa nhắc việc của nó; xóa `reminder` thì `notification_log.reminder_id` về `NULL` (nhật ký vẫn giữ); xóa task, sự kiện hay Memory thì vector của nó bị xóa theo; xóa task hay sự kiện thì đề xuất về nó cũng bị xóa theo. **Luật nghiệp vụ** (trạng thái, tiến độ, dời hạn, đóng và mở lại Project, Goal) nằm ở cùng file SRS, mục R1 đến R12; luật của lịch ở mục E1 đến E8.

## 📂 Cấu trúc thư mục
* `backend/`: mã nguồn Spring Boot (gói gốc `dh13c4.minhduc.backend`, chia gói theo tính năng).
  * `auth/`: đăng nhập (`AuthController`, `TokenService`, `AdminSeeder`, `LoginRequest`, `LoginResponse`).
  * `user/`: entity `AppUser` (có `timezone`, chỉ đọc), `AppUserRepository`, `AccountTimeZone` (múi giờ tài khoản đang đăng nhập).
  * `instance/`: tên môi trường đang chạy (`InstanceName`) và `GET /api/instance` (xem [Tên môi trường](#tên-môi-trường)).
  * `ai/`: trang Trợ lý: đọc câu hỏi, tìm kiếm, trả lời (xem mục [API Trợ lý](#api-trợ-lý-pis-20)), và nút [Hỏi Claude](#hỏi-claude-pis-20); `memory/`: thêm, sửa, xóa Memory.
  * `event/`: Calendar Event (`CalendarEvent`, `EventService`, `EventController`, `EventRequest`, `EventResponse`, các `Agenda*Response`), `EventTimes` (nơi **duy nhất** quy đổi giờ địa phương và trải sự kiện ra từng ngày, lớp thuần).
  * `tag/`: CRUD Tag (`Tag`, `TagRepository`, `TagService`, `TagController`, `TagRequest`, `TagResponse`).
  * `telegram/`: bot Telegram: ba lệnh `/homnay`, `/tre`, `/tuan`, câu xã giao, tin buổi sáng, chuyển câu hỏi cho AI (xem mục [Lệnh Telegram](#lệnh-telegram)), và [nhóm có bot Claude](#nhóm-có-bot-claude).
  * `suggestion/`: đề xuất chủ động: luật phát hiện, quét mỗi sáng, khung chấm (xem mục [Đề xuất chủ động](#đề-xuất-chủ-động-pis-30)).
  * `goal/`, `project/`: CRUD Goal và Project, có hành động trạng thái (`complete`, `archive`, `restore`, `reopen`) và tiến độ.
  * `task/`: CRUD Task (`Task`, `TaskService`, `TaskController`, các `Task*Request`/`TaskResponse`), `TaskStateRules` (luật status/progress của task lá và cách suy task cha, lớp thuần), `ProgressCalculator` (công thức tiến độ Goal/Project/task cha, lớp thuần), `ProgressService`.
  * `work/`: `WorkStatus` và `WorkStatusRules` (luật chuyển trạng thái Goal, Project, lớp thuần); `common/TimeConfig.java`: bean `Clock` dùng chung.
  * `security/SecurityConfig.java`: mã hóa mật khẩu, khóa và bộ ký/kiểm JWT, quy tắc truy cập.
  * `web/SpaWebConfig.java`: bản một cổng, trả file giao diện trong `static/` của jar, đường của giao diện không có file thì trả `index.html`, đặt bộ nhớ đệm (xem mục [Bản chạy một cổng](#bản-chạy-một-cổng-docker)).
  * `docs/OpenApiConfig.java`: thông tin tài liệu API và nút Authorize (bearer JWT) của Swagger UI.
  * `backend/src/main/resources/application-dev.properties`: chỉ nạp ở profile `dev`, bật tài liệu API; `application-exp.properties`: chỉ nạp ở profile `exp`, bản chạy thực nghiệm với dữ liệu tự bịa; `application-c2.properties`: nạp thêm khi đo cấu hình C2 của khóa luận (`exp,c2`), cổng 8081 (xem `experiment/README.md`).
  * `backend/src/main/resources/application.properties`: cấu hình datasource, Flyway, xác thực.
  * `backend/src/main/resources/db/migration/`: **nguồn chuẩn** của cấu trúc CSDL. `V1__init.sql` (10 bảng, khóa ngoại, chỉ mục, `CHECK`), `V2__task_state_guards.sql` (`task.cancelled_at` và `CHECK` nối trạng thái với mốc thời gian), `V3__goal_project_completed_at.sql` (`completed_at` của Goal và Project), `V4__reschedule_history_changed.sql` (không ghi dòng dời hạn không đổi gì), `V5__calendar_event_all_day_check.sql` (sự kiện cả ngày dài ít nhất một ngày), `V6__reminder_delivery.sql` (trạng thái gửi của nhắc việc: `SKIPPED`, số lần thử, lúc thử tiếp, lúc xong, lý do bỏ qua), `V7__reminder_before_due.sql` (nhắc tự động trước hạn: `minutes_before_due`, mỗi task tối đa một; tạo sẵn cho task đang mở có hạn còn hơn 60 phút), `V8__notification_type.sql` (loại tin trong nhật ký gửi: nhắc việc hoặc tin buổi sáng), `V9__ai_log.sql` (nhật ký hỏi AI, bảng đầu tiên của schema `ai`), `V10__memory_and_embedding.sql` (Memory và vector), `V11__claude_request.sql` (các lần Hỏi Claude), `V12__reminder_note.sql` (lời dặn trong tin nhắc), `V13__suggestion.sql` (đề xuất chủ động).
* `frontend/`: giao diện React (Vite, TypeScript, Tailwind, shadcn).
  * `vite.config.ts`: cấu hình Vite, gồm proxy `/api` sang backend khi chạy dev.
  * `src/lib/api/schema.d.ts`: kiểu dữ liệu API **do máy sinh** (`npm run gen:api`), không sửa tay.
  * `src/lib/api/client.ts`, `errors.ts`: lớp gọi API (gắn token, xử lý 401) và dịch lỗi sang thông báo.
  * `src/lib/auth/token-store.ts`: giữ JWT trong `localStorage` (khóa `pis.accessToken`).
  * `src/features/auth/`, `src/features/tag/`, `src/features/goal/`, `src/features/project/`, `src/features/task/`, `src/features/event/`, `src/features/today/`, `src/features/assistant/`, `src/features/data/`: trang đăng nhập, Tag, Goal (kèm Project), Task, Lịch, Hôm nay, Trợ lý, Dữ liệu, chia thư mục theo tính năng giống backend; `src/features/suggestion/` là khung "PIS định nhắc" của trang Hôm nay; `src/features/instance/` là nhãn tên môi trường; `src/features/work/` chứa phần dùng chung của Goal và Project (biểu mẫu, dòng kèm tiến độ, menu "⋯", nhãn trạng thái, thanh tiến độ, làm mới chéo ba danh sách); `src/components/layout/` là khung chung: điều hướng và nút Đăng xuất (`app-layout.tsx`), phím tắt (`shortcuts.tsx`).
* `db/init/01-init-schemas.sql`: Docker chạy một lần khi tạo volume mới, để tạo schema `core`, `ai` và extension `vector`; `db/init/02-create-test-db.sql` tạo database riêng cho test `pis_test` (cùng cấu trúc khởi tạo).
* `worker/`: AI worker (FastAPI): `app/main.py` (các đường gọi), `app/slip.py` (điền phiếu), `app/answer.py` (trả lời từ các đoạn tìm được), `app/ollama.py` (gọi Ollama), `app/claude.py` (gọi Claude), `app/prompt.py` và `app/prompts/` (lời nhắc), `tests/`, `requirements*.in` (thư viện cần dùng), `requirements*.txt` (bản đã ghim kèm mã băm, do máy sinh), `Dockerfile` (xem mục [Worker AI](#worker-ai-pis-20)).
* `docker-compose.yaml`: dựng PostgreSQL (container `pis_postgres`, cổng máy chủ `5433`) và worker AI (`pis_worker`, cổng `8000`, chỉ nghe ở chính máy này).
* `Dockerfile`, `.dockerignore`: đóng gói bản chạy một cổng (giao diện nằm trong jar); `.dockerignore` chặn `.env` ở mọi cấp thư mục, và `worker.env`.
* `deploy/`: phát hành lên máy chủ (xem mục [Phát hành lên máy chủ](#phát-hành-lên-máy-chủ)). `docker-compose.prod.yml` (compose bản thật), `release.ps1` (chạy trên laptop hoặc PC), `remote-release.sh` (chạy trên máy chủ, do `release.ps1` chép lên và gọi), `common.ps1` (hàm dùng chung của các script PowerShell), `restore-drill.ps1` (diễn tập khôi phục trên laptop), `backup/` (script sao lưu và heartbeat, 5 unit systemd, luật lifecycle B2, mẫu `backup.env`, khóa công khai age, `test/` với các lệnh giả lập).
* `.gitattributes`: file `.sh`, `.service`, `.timer` và mọi file trong `deploy/backup/` luôn xuống dòng LF (CRLF làm bash và systemd đọc sai).
* `.env.example`: mẫu biến môi trường; sao chép thành `.env` (file `.env` không được commit).
* `worker.env.example`: mẫu file khóa Claude; sao chép thành `worker.env` khi muốn dùng nút [Hỏi Claude](#hỏi-claude-pis-20) (file `worker.env` không được commit).
* `DocumentTestDatabase/`: tài liệu thiết kế.
  * `PIS_Logical_ERD.dbml`: mã nguồn sơ đồ DBML dùng trên dbdiagram.io (schema `core` và `ai`, khớp các migration V1 đến V13).
  * `SRS_A3-A5_cap_nhat.md`: nơi ghi đủ luật: quy tắc xóa 18 khóa ngoại, task và tiến độ (R1 đến R15), lịch (E), trang Hôm nay (T), dữ liệu (D), thống kê (S), Telegram (TG), quản gia (QG), AI (H), Claude qua MCP (C), đề xuất chủ động (P), và danh sách thay đổi phạm vi.
  * `PIS_Requirement_Analysis.xlsx`: bảng yêu cầu chức năng kèm trạng thái, quy tắc nghiệp vụ, từ điển dữ liệu, yêu cầu phi chức năng kèm kết quả đo, ma trận truy vết, vấn đề còn mở.
  * `PIS_Entities_Attributes.xlsx`: 15 thực thể, 129 thuộc tính, khớp từng cột với CSDL.
  * `PIS_Conceptual_ERD.drawio`, `PIS_Domain_Discovery.drawio`: ERD khái niệm và bản đồ miền (mở bằng draw.io). `ERDdbdiagramPIS.png`: ảnh ERD mức vật lý.
  * `PIS_So_do_thiet_ke.drawio`: năm sơ đồ dùng ở Chương 3 của khóa luận: Use Case tổng quát, Use Case của trợ lý AI, vòng đời một công việc, kiến trúc, đường đi của một câu hỏi.
  * `PIS.docx`: ghi chú ý tưởng ban đầu, giữ làm tư liệu, không cập nhật.
  * `Init.sql`: bản SQL xuất ban đầu từ dbdiagram.io (thiết kế cũ, 13 bảng, tên bảng viết hoa, chưa tách schema). Đã ghi chú lỗi thời ở đầu file; chỉ để tham khảo, **không chạy tay**.
* `experiment/`: dữ liệu tự bịa, câu hỏi, cách chấm và script đo cho thực nghiệm PIS 2.0 (xem `experiment/README.md`). Không chứa dữ liệu thật, không nằm trong image.

## 🚀 Hướng dẫn dựng Database và chạy backend
Các lệnh dưới đây dùng PowerShell trên Windows. Cần cài sẵn Docker Desktop và JDK 21.

1. **Tạo file `.env`** ở thư mục gốc dự án:
   ```powershell
   Copy-Item .env.example .env
   ```
   Mở `.env` và đặt `POSTGRES_PASSWORD` (thay giá trị mẫu). `POSTGRES_DB` và `POSTGRES_USER` có thể giữ nguyên. Hai biến tùy chọn `POSTGRES_HOST`, `POSTGRES_PORT` mặc định là `localhost` và `5433`. Đặt thêm ba biến xác thực `APP_ADMIN_USERNAME`, `APP_ADMIN_PASSWORD`, `APP_JWT_SECRET` (xem mục [Xác thực](#xác-thực)); backend không khởi động nếu hai biến đầu để trống. Đặt `APP_NOTIFY_SENDER=log` (chế độ gửi nhắc việc, bắt buộc, xem mục [API Nhắc việc](#api-nhắc-việc)).
2. **Dựng PostgreSQL** ở thư mục gốc dự án:
   ```powershell
   docker compose up -d pg
   docker ps
   ```
   Đợi container `pis_postgres` hiện `(healthy)`. Lần đầu tiên, Docker tự tạo database `pis_db`, schema `core`, `ai` và extension `vector`.
3. **Chạy backend** (Flyway tự chạy các migration `V1` đến `V13` khi khởi động; nếu CSDL đã có dữ liệu thì xem mục [Áp dụng migration có CHECK mới](#áp-dụng-migration-có-check-mới) trước):
   ```powershell
   cd backend
   .\mvnw.cmd spring-boot:run
   ```
   Hoặc chạy kiểm thử, xem mục [Chạy kiểm thử](#chạy-kiểm-thử).
4. **Kiểm tra kết quả:**
   ```powershell
   docker exec -it pis_postgres psql -U pis_user -d pis_db -c "\dt core.*"
   ```
   Phải thấy 12 dòng: 10 bảng của PIS 1.0, bảng `suggestion` của PIS 3.0 và bảng lịch sử `flyway_schema_history`. Đổi `pis_user` và `pis_db` nếu bạn đã đặt tên khác trong `.env`.

Muốn xem CSDL bằng pgAdmin 4, tạo kết nối tới `localhost`, cổng `5433`, database `pis_db`, user và mật khẩu lấy từ `.env`.

### Xác thực
Hệ thống chỉ có một tài khoản chủ, không có đăng ký. Đăng nhập một lần để lấy JWT dài hạn, các API khác gửi kèm token đó.

**Cấu hình trong `.env`:**

| Biến | Ý nghĩa |
|---|---|
| `APP_ADMIN_USERNAME`, `APP_ADMIN_PASSWORD` | Tên đăng nhập và mật khẩu của tài khoản chủ. Không được để trống |
| `APP_JWT_SECRET` | Khóa ký JWT, tối thiểu 32 byte |

Sinh khóa bằng PowerShell (chạy được ở bản 5.1 và 7):
```powershell
$b = New-Object byte[] 48; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
```

**Tài khoản chủ.** Mỗi lần khởi động, `AdminSeeder` đảm bảo bảng `app_user` có đúng một dòng khớp `.env`: chưa có thì tạo (mật khẩu được băm BCrypt, không lưu bản rõ), đã có mà `.env` đổi tên hoặc mật khẩu thì cập nhật. Muốn đổi mật khẩu: sửa `.env` rồi khởi động lại backend. Bảng có nhiều hơn một dòng thì backend dừng khởi động.

**Đăng nhập:**
```http
POST /api/auth/login
Content-Type: application/json

{"username": "...", "password": "..."}
```
Đúng thì trả 200 kèm `{"accessToken": "...", "expiresAt": "..."}`. Sai tên, sai mật khẩu hoặc thiếu trường đều trả 401 với cùng một thông báo. Các API khác gửi header `Authorization: Bearer <accessToken>`; thiếu hoặc sai token thì trả 401. Thử bằng PowerShell:
```powershell
$r = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login -ContentType 'application/json' -Body '{"username":"<ten>","password":"<mat_khau>"}'
$r.accessToken
```

**Đặc điểm của token:** ký HS256, sống 30 ngày (đổi ở `app.auth.jwt-ttl-days` trong `application.properties`), không có refresh token. Không thu hồi được từng token; muốn vô hiệu hóa tất cả thì đổi `APP_JWT_SECRET` rồi khởi động lại.

**Quy tắc truy cập** (theo thứ tự trong `SecurityConfig`, luật khớp đầu tiên thắng):
1. Mở `POST /api/auth/login` và `/error` (để lỗi 400/404 không bị đổi thành 401).
2. Profile `dev`: mở `/v3/api-docs/**`, `/swagger-ui/**`, `/swagger-ui.html`.
3. Mọi đường dưới `/api` (kể cả đường không tồn tại) cần token, không bao giờ rơi về `index.html`.
4. Không có profile `dev` (bản thật): tài liệu API và `/actuator/**` vẫn cần token, **trừ `GET /actuator/health`** (heartbeat gọi): không token chỉ trả `status`, có token thấy thêm các thành phần.
5. Phần còn lại (file tĩnh và đường của giao diện React): chỉ mở `GET`. Mọi phương thức khác (kể cả `HEAD`) cần token.

Vì luật 5 mở `GET` cho mọi đường ngoài `/api`, **mọi controller phải nằm dưới `/api`**: `web/ApiPathConventionTest` duyệt toàn bộ ánh xạ của Spring MVC và đỏ nếu có controller lọt ra ngoài (ngoại lệ ghi tường minh: `/error`, đường của Swagger). Chạy dev:
```powershell
$env:SPRING_PROFILES_ACTIVE = "dev"
.\mvnw.cmd spring-boot:run
```
Mở http://localhost:8080/swagger-ui.html, gọi `POST /api/auth/login` ngay trên trang, chép `accessToken`, bấm **Authorize** và dán vào (không cần gõ chữ `Bearer`); từ đó thử được các API khác. Biểu tượng ổ khóa ở endpoint đăng nhập chỉ là hiển thị, endpoint này không đòi token.

**Chưa làm (chủ ý):** giới hạn số lần đăng nhập sai (hệ thống chạy trong mạng riêng Tailscale), refresh token, phân quyền theo vai trò.

### API Tag
Tất cả endpoint cần token (xem mục Xác thực). Bảng `core.tag`: `name` tối đa 50 ký tự, duy nhất (phân biệt hoa thường); `color` dạng `#RRGGBB` hoặc để trống.

| Method | Đường dẫn | Kết quả |
|---|---|---|
| `GET` | `/api/tags` | 200, danh sách xếp theo tên |
| `GET` | `/api/tags/{id}` | 200, hoặc 404 nếu không có |
| `POST` | `/api/tags` | 201 kèm tag vừa tạo; 400 nếu dữ liệu sai; 409 nếu tên đã tồn tại |
| `PUT` | `/api/tags/{id}` | 200; thay toàn bộ (`color` bỏ trống là xóa màu); 400, 404, 409 như trên |
| `DELETE` | `/api/tags/{id}` | 204, hoặc 404. DB tự gỡ tag khỏi mọi Task (`ON DELETE CASCADE` ở `task_tag`) |

Thử bằng curl trong PowerShell (dùng `curl.exe`; đẩy JSON qua stdin để tránh lỗi dấu nháy, và dùng tên không dấu vì PowerShell 5.1 có thể làm hỏng ký tự có dấu):
```powershell
$login = '{"username":"<ten>","password":"<mat_khau>"}' | curl.exe -s -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" --data-binary "@-"
$auth = "Authorization: Bearer $(($login | ConvertFrom-Json).accessToken)"

# Tao
$tag = '{"name":"Work","color":"#3366FF"}' | curl.exe -s -X POST http://localhost:8080/api/tags -H $auth -H "Content-Type: application/json" --data-binary "@-"
$id = ($tag | ConvertFrom-Json).id
# Doc
curl.exe -s http://localhost:8080/api/tags -H $auth
curl.exe -s http://localhost:8080/api/tags/$id -H $auth
# Sua
'{"name":"Study","color":null}' | curl.exe -s -i -X PUT http://localhost:8080/api/tags/$id -H $auth -H "Content-Type: application/json" --data-binary "@-"
# Xoa
curl.exe -s -i -X DELETE http://localhost:8080/api/tags/$id -H $auth
```

### API Goal và Project
Tất cả endpoint cần token. Luật đầy đủ (R1 đến R12) ở `DocumentTestDatabase/SRS_A3-A5_cap_nhat.md`. Goal và Project có cùng bộ endpoint; Project thêm `goalId` (tùy chọn) và bộ lọc `GET /api/projects?goalId=`.

| Method | Đường dẫn (`/api/goals` hoặc `/api/projects`) | Kết quả |
|---|---|---|
| `GET` | `/`, `/{id}` | 200, hoặc 404 |
| `POST` | `/` | 201; 400 nếu dữ liệu sai (tên rỗng, quá 150 ký tự, ngày kết thúc trước ngày bắt đầu, `goalId` không tồn tại); 409 nếu tạo Project đang mở trong Goal đã đóng |
| `PUT` | `/{id}` | 200; không đổi trạng thái (dùng các hành động bên dưới) |
| `DELETE` | `/{id}` | 204. Xóa Goal: Project giữ lại; xóa Project: task về Inbox |
| `POST` | `/{id}/complete` | ACTIVE sang COMPLETED, chỉ khi không còn task mở (Project) hoặc Project ACTIVE (Goal); sai thì 409 |
| `POST` | `/{id}/archive` | Sang ARCHIVED (cất đi), giữ `completedAt` nếu có |
| `POST` | `/{id}/restore` | Từ ARCHIVED: có `completedAt` thì về COMPLETED, không thì về ACTIVE |
| `POST` | `/{id}/reopen` | Từ COMPLETED về ACTIVE, xóa `completedAt` |

`progress` (0 đến 100) là trung bình tiến độ các task lá khác CANCELLED; Goal tính mọi Project, kể cả ARCHIVED. **Không có trường `progress` trong JSON** nghĩa là chưa có tiến độ (không phải 0%). Công thức chỉ nằm ở `task/ProgressCalculator.java`.

### API Task
Tất cả endpoint cần token. Luật đầy đủ (R1 đến R12) ở `DocumentTestDatabase/SRS_A3-A5_cap_nhat.md`; mọi thay đổi `status`, `progress`, `completedAt`, `cancelledAt` đi qua `task/TaskStateRules.java`.

| Method | Đường dẫn (`/api/tasks`) | Kết quả |
|---|---|---|
| `GET` | `/` với lọc `projectId`, `inbox=true`, `parentTaskId`, `status` | 200, xếp ưu tiên cao trước, hạn gần trước |
| `GET` | `/{id}` | 200, hoặc 404 |
| `POST` | `/` | 201, task mới luôn TODO và progress 0; `dueAt` chỉ đặt được lúc tạo, có `dueAt` thì máy chủ tạo luôn nhắc tự động trước hạn 60 phút (R12). 400 nếu dữ liệu sai (tiêu đề rỗng hoặc quá 255 ký tự, số phút âm, tag/project/cha không tồn tại); 409 nếu tạo việc mở trong khối đã đóng hoặc subtask của subtask |
| `PUT` | `/{id}` | 200. Sửa nội dung, tag (thay toàn bộ), đổi Project, cha hoặc task chặn (`blockedByTaskId`, bỏ trống là gỡ chặn); **không** có `status`, `progress`, `dueAt` |
| `PUT` | `/{id}/progress` | 200. Đặt 0 đến 100 cho task lá (R3) |
| `PUT` | `/{id}/status` | 200. Đặt `TODO`, `IN_PROGRESS` hoặc `DONE` cho task lá |
| `POST` | `/{id}/reopen` | 200. Mở lại task DONE hoặc CANCELLED (task lá về TODO, 0) |
| `POST` | `/{id}/cancel` | 200. Hủy task đang mở (task DONE trả 409, phải Mở lại trước). Task cha hủy luôn các subtask đang mở với cùng một `cancelledAt`; subtask DONE giữ nguyên (R6) |
| `PUT` | `/{id}/due-at` | 200. Đổi hạn, **đường duy nhất** đổi `dueAt` sau lúc tạo: ghi một dòng lịch sử cùng transaction (kể cả đặt hạn lần đầu và bỏ hạn); `dueAt` rỗng là bỏ hạn; `reason` tùy chọn tối đa 255 ký tự; hạn không đổi thì không ghi gì. Cùng transaction, các nhắc `PENDING` của task dời theo **số ngày** chênh lệch và giữ giờ trong ngày, nhắc tự động trước hạn thì tính lại theo hạn mới (R12) |
| `GET` | `/{id}/reschedules` | 200, lịch sử dời hạn, mới nhất trước (`oldDueAt` vắng mặt = lần đặt đầu, `newDueAt` vắng mặt = bỏ hạn) |
| `DELETE` | `/{id}` | 204. Xóa luôn subtask, nhắc việc, liên kết Tag, lịch sử dời hạn; tính lại task cha nếu là subtask |

Phản hồi có `dueLocalDate` (ngày của `dueAt` theo múi giờ tài khoản, do máy chủ tính) khi task có hạn, để giao diện không phải dùng múi giờ trình duyệt. Ghi chú hành vi: task có subtask khác CANCELLED thì `hasEligibleSubtasks = true` và status, progress do subtask quyết định (đặt tay trả 409); subtask chỉ một cấp và luôn cùng Project với cha; việc mở không đưa được vào khối đã đóng (Project COMPLETED/ARCHIVED, Goal đã đóng, task cha CANCELLED) và việc đã đóng không mở lại được trong khối đó (409). Hủy là đóng việc nên được phép cả trong khối đã đóng.

**Chặn lẫn nhau** (`blockedByTaskId`): mỗi task bị chặn bởi tối đa một task, nhiều task có thể cùng chờ một task, được chặn xuyên Project và Inbox. `blocked = true` chỉ là **cờ hiển thị** tính khi đọc (task đang mở và task chặn còn mở), không ép buộc trạng thái. Backend từ chối (409) khi tạo vòng chờ nhau (vòng thẳng, vòng dài, vòng ngầm qua quan hệ cha chờ các con) và khi task cha và subtask của nó chặn nhau; tự chặn chính mình hoặc task chặn không tồn tại là 400. Xóa task chặn thì DB gỡ chặn cho các task đang chờ (`ON DELETE SET NULL`). Luật nằm ở `task/BlockingRules.java` (lớp thuần).

**Mã lỗi nghiệp vụ (409):** phản hồi có dạng chuẩn RFC 9457 (`type`, `title`, `status`, `detail`) cộng trường **`code`** là một giá trị của `work/ConflictCode.java` (ví dụ `BLOCK_CYCLE`, `PARENT_CHILD_BLOCK`, `SUBTASK_DEPTH`, `HAS_SUBTASKS`, `PARENT_CANCELLED`, `PARENT_DERIVED`, `PROJECT_CLOSED`, `GOAL_CLOSED`, `TASK_CANCELLED`, `NOT_REOPENABLE`, `NOT_CANCELABLE`, `GOAL_HAS_ACTIVE_PROJECTS`, `PROJECT_HAS_OPEN_TASKS`, `INVALID_STATUS`, `REMINDER_NOT_FAILED`; `CONFLICT` là mặc định). Giao diện đọc `code` để hiển thị đúng lý do (`describeApiError` nhận thêm bảng mã sang thông báo); `detail` chỉ dành cho lập trình viên. Tên mã là hợp đồng API nên đổi tên phải sửa cả giao diện. Lỗi 400, 404, 401 giữ nguyên, giao diện chỉ cần mã trạng thái.

### API Calendar Event
Tất cả endpoint cần token. Luật đầy đủ (E1 đến E8) ở `DocumentTestDatabase/SRS_A3-A5_cap_nhat.md`. **Ngày giờ trong API là giờ địa phương theo `app_user.timezone`** (mặc định `Asia/Ho_Chi_Minh`), không phải UTC và không theo múi giờ trình duyệt; mọi phép quy đổi nằm ở `event/EventTimes.java`.

| Method | Đường dẫn (`/api/events`) | Kết quả |
|---|---|---|
| `GET` | `/` với lọc `taskId` hoặc `projectId` | 200, xếp theo thời điểm bắt đầu |
| `GET` | `/agenda?from=YYYY-MM-DD&to=YYYY-MM-DD` | 200, mỗi ngày một mục (kể cả ngày trống), kèm `timezone` và `today`. `from`, `to` **bao gồm**; bỏ trống là hôm nay đến 30 ngày sau; `to < from` hoặc quá 366 ngày là 400. Mỗi ngày có `items` (sự kiện) và `tasks` (task có hạn trong ngày, SRS T11, xem mục API Trang Hôm nay). |
| `GET` | `/{id}` | 200, hoặc 404 |
| `POST` | `/` | 201. Gửi `title`, `allDay`, `startDate`, `endDate` (**bao gồm**) và khi không cả ngày thì `startTime`, `endTime` (`HH:mm`); `description`, `location`, `projectId`, `taskId` tùy chọn. 400 nếu thời gian sai (kết thúc trước bắt đầu, cả ngày mà có giờ, có giờ mà thiếu giờ), Project hoặc task không tồn tại, hoặc Project khác Project của task |
| `PUT` | `/{id}` | 200, thay toàn bộ; cùng luật như `POST`. Đổi giờ bắt đầu hoặc đổi giữa cả ngày và có giờ thì các nhắc `PENDING` dời cùng transaction: có giờ cả trước và sau thì dời đúng độ lệch, còn lại dời theo số ngày và giữ giờ (R12) |
| `DELETE` | `/{id}` | 204. Xóa luôn nhắc việc của sự kiện |

Phản hồi của sự kiện có cả giờ địa phương (`startDate` đến `endTime`) và mốc tuyệt đối trong DB (`startAt`, `endAt`, trong đó `endAt` **loại trừ**: cả ngày "20 đến 22" có `endAt` là 00:00 ngày 23 theo giờ địa phương). Ghi chú hành vi: có `taskId` mà `projectId` trống thì máy chủ tự điền Project của task; sau khi lưu, task đổi Project hay bị xóa thì sự kiện vẫn giữ Project đã lưu; xóa task hoặc Project chỉ gỡ liên kết (`SET NULL`); đổi trạng thái task không đổi sự kiện. Trong agenda, sự kiện qua nửa đêm hoặc nhiều ngày hiện ở mỗi ngày nó phủ (`startTime` vắng mặt nếu bắt đầu từ hôm trước, `endTime` vắng mặt nếu kéo sang hôm sau), sự kiện cả ngày nằm đầu ngày.

### API Nhắc việc
Tất cả endpoint cần token. Luật đầy đủ ở mục R12 của `DocumentTestDatabase/SRS_A3-A5_cap_nhat.md`; mọi luật (gửi, bỏ qua, thử lại, Gửi lại, dời giờ) nằm ở `reminder/ReminderRules.java` (lớp thuần). **Ngày giờ nhắc là giờ địa phương theo `app_user.timezone`** như sự kiện; quy đổi qua `event/EventTimes.java`. Nhắc tạo qua API riêng này **sau khi** task hoặc sự kiện đã lưu, nên hợp đồng API của task và sự kiện không đổi. Riêng **nhắc tự động trước hạn 60 phút** của task do máy chủ tạo cùng transaction với việc tạo task có hạn hoặc đổi hạn (`ReminderService.syncAutoReminder`), không cần gọi API: mỗi task tối đa một, xóa được, và chỉ có lại khi đổi hạn. Việc **gửi** nhắc do bộ lập lịch làm (mục **Bộ lập lịch** bên dưới).

| Method | Đường dẫn | Kết quả |
|---|---|---|
| `GET` | `/api/tasks/{taskId}/reminders?includeSubtasks=true` | 200, xếp theo giờ nhắc; `includeSubtasks=true` gồm cả nhắc của subtask (đếm cho hộp xóa task). Task không tồn tại: 404 |
| `POST` | `/api/tasks/{taskId}/reminders` | 201. Gửi `date` (`YYYY-MM-DD`), `time` (`HH:mm`). Thiếu trường hoặc giờ đã qua: 400; task không tồn tại: 404 |
| `GET`, `POST` | `/api/events/{eventId}/reminders` | Như trên, cho sự kiện |
| `DELETE` | `/api/reminders/{id}` | 204; nhật ký gửi của nhắc vẫn giữ. Không có: 404 |
| `POST` | `/api/reminders/{id}/resend` | 200. Gửi lại một nhắc `FAILED` (kể cả đã quá 12 giờ): về `PENDING`, `attempts` về 0, thử ngay. Không phải `FAILED`: 409 `REMINDER_NOT_FAILED` |
| `POST` | `/api/reminders/resend-recent` | 200 `{count}`. Gửi lại hàng loạt, **chỉ** các nhắc `FAILED` có giờ nhắc trong cửa sổ gửi bù |
| `POST` | `/api/reminders/delete-stale-failed` | 200 `{count}`. Xóa hàng loạt các nhắc `FAILED` đã quá cửa sổ gửi bù (giao diện hỏi xác nhận kèm số lượng trước) |
| `GET` | `/api/reminders/attention` | 200 `{failed, skippedLate}` cho hai banner: mọi nhắc `FAILED` (mới nhất trước) và nhắc `SKIPPED` vì `LATE` trong 48 giờ qua. Mỗi mục có `reminder`, `targetTitle`, `lastMessage` (lý do lỗi cuối, nếu có), `resendableInBulk` |

Phản hồi của nhắc có giờ địa phương (`date`, `time`) và mốc tuyệt đối (`remindAt`), cùng trạng thái gửi (`status`, `attempts`, `nextAttemptAt`, `finishedAt`, `skipReason`); nhắc tự động trước hạn có thêm `minutesBeforeDue`. Cửa sổ gửi bù đặt ở `app.reminder.catch-up-window` (mặc định trong `application.properties`: `12h`).

**Giao diện nhắc việc** (`frontend/src/features/reminder/`): form **tạo** task, subtask và sự kiện có khối "Nhắc việc" (nút chọn nhanh và giờ tự nhập); nhắc được gửi lên **sau khi** bản ghi lưu xong, nhắc nào lỗi thì đầu trang hiện thông báo có nút "Thử lại" (chỉ gửi phần còn lại; bản ghi giữ nguyên). Panel **Sửa** của task và sự kiện có danh sách nhắc (thêm, xóa, gửi lại có hiệu lực ngay, không cần bấm Lưu); nhắc tự động ghi "Tự động, trước hạn 1 giờ". Nút chọn nhanh ở `reminder-presets.ts` (hàm thuần, có test); nút nào đã qua giờ thì bị tắt theo giờ máy chủ (`GET /api/clock`), không theo đồng hồ trình duyệt. Hai banner ở `reminder-banner.tsx` (trong khung chung `app-layout.tsx`) tự làm mới mỗi phút và khi quay lại tab. Hộp xóa task đếm nhắc của task và subtask, hộp xóa sự kiện đếm nhắc của sự kiện (đọc thẳng từ API ngay trước khi hỏi).

**Bộ lập lịch** (`reminder/ReminderScheduler.java`, `ReminderDispatcher.java`, `ReminderStore.java`): một luồng quét mỗi phút, lần sau bắt đầu khi lần trước xong. Mỗi vòng lấy tối đa 50 nhắc `PENDING` đã tới lúc xét (lần thử tiếp nếu có, không thì giờ nhắc), sớm nhất trước. Mỗi nhắc xử lý và bắt lỗi riêng, mỗi bước CSDL một transaction riêng, gọi kênh gửi **ngoài** transaction; lỗi bất ngờ ở một nhắc tính là một lần thử (theo lịch 1, 4, 10 phút) và không chặn nhắc sau. Mỗi lần thử hoặc bỏ qua ghi một dòng `notification_log`. Hết vòng ghi mốc "quét thành công" (`ReminderScanStatus`). **Giám sát:** `ReminderSchedulerHealthIndicator` đưa mốc này ra `/actuator/health` thành thành phần `reminderScheduler`: `DOWN` (cả health trả 503) khi mốc cũ hơn 5 phút; 5 phút đầu sau khi khởi động vẫn `UP`; bộ lập lịch tắt thì không có thành phần này. Health gồm thêm `db` và `diskSpace` (mặc định của Spring Boot). Một vòng gặp nhiều lỗi mạng có thể chạy vài phút (mỗi lần gửi chờ tối đa 15 giây), nên health có thể `DOWN` thoáng qua; heartbeat có 30 phút ân hạn nên không báo. Tin nhắn là chữ thường, giờ theo múi giờ tài khoản, giọng quản gia (SRS QG1), ví dụ `Thưa cậu, đừng quên: Nộp CV` / `Hạn: 23:59 27/12/2026` / `(Trễ 3 giờ)`.

| Thuộc tính | Mặc định | Ý nghĩa |
|---|---|---|
| `app.notify.sender` | **không có**, lấy từ biến `APP_NOTIFY_SENDER` | `log`: chỉ ghi tin vào log và coi như đã gửi (dev, test). `telegram`: gửi thật (mục **Telegram** bên dưới). Thiếu hoặc sai thì backend **không khởi động**, vì gửi vào log mà vẫn ghi `SENT` là lỗi im lặng nặng nhất. Dòng log khởi động ghi chế độ đang dùng |
| `app.reminder.scheduler.enabled` | `true` | Tắt bộ lập lịch. Cấu hình test luôn tắt (test gọi thẳng `ReminderDispatcher` với đồng hồ cố định) |
| `app.reminder.poll-interval` | `PT1M` | Chu kỳ quét, dạng ISO-8601 |
| `app.reminder.batch-size` | `50` | Số nhắc tối đa mỗi vòng |
| `app.reminder.catch-up-window` | `12h` | Cửa sổ gửi bù và gửi lại hàng loạt |
| `app.telegram.bot-token` | trống, lấy từ `APP_TELEGRAM_BOT_TOKEN` | Bắt buộc khi `telegram` |
| `app.telegram.chat-id` | trống, lấy từ `APP_TELEGRAM_CHAT_ID` | Bắt buộc khi `telegram`; đồng bộ vào `app_user.telegram_chat_id` mỗi lần khởi động (như tên đăng nhập), để trống thì cột về rỗng |
| `app.telegram.api-base-url` | `https://api.telegram.org` | Địa chỉ Bot API (test dùng máy chủ giả trên localhost) |
| `app.telegram.commands.enabled` | `true`, lấy từ `APP_TELEGRAM_COMMANDS_ENABLED` | Nhận lệnh từ bot (mục [Lệnh Telegram](#lệnh-telegram)); chỉ có tác dụng khi `app.notify.sender` là `telegram` |
| `app.telegram.group-id`, `app.telegram.claude-bot-token` | trống, lấy từ `APP_TELEGRAM_GROUP_ID` và `APP_TELEGRAM_CLAUDE_BOT_TOKEN` | [Nhóm có bot Claude](#nhóm-có-bot-claude). Phải có cùng nhau; sai định dạng thì backend không khởi động |
| `app.telegram.daily-brief-at` | `07:00`, lấy từ `APP_DAILY_BRIEF_AT` | Giờ gửi tin buổi sáng, dạng `HH:mm`, trước 12:00. Để trống thì tắt; sai dạng thì backend không khởi động |

**Telegram** (`reminder/TelegramNotificationSender.java`, `TelegramApi.java`, `TelegramReply.java`): gọi `sendMessage` của Bot API bằng `HttpClient` của JDK, gửi dạng form, tin là chữ thường (không `parse_mode`). Chờ kết nối 5 giây, chờ phản hồi 10 giây. Phân loại: 2xx kèm `ok=true` là gửi được; 429 là lỗi tạm thời, chờ ít nhất `retry_after`; 5xx, lỗi mạng, hết thời gian chờ là lỗi tạm thời; còn lại (400 sai `chat_id`, 401 sai token, 403 bot bị chặn, 404) là lỗi cố định, `FAILED` ngay.

**Chống lộ token:** token chỉ nằm trong `.env` hoặc `app.env` và trong URL gọi Telegram. Mọi lời gọi đi qua `TelegramApi`; lớp này không ghi log; lý do lỗi (vào `notification_log` và banner) chỉ gồm mã HTTP, mô tả của Telegram và **tên** loại lỗi, không bao giờ dùng thông điệp của lỗi kết nối (thường kèm cả URL); nếu lý do lỡ chứa token thì thay bằng `***`. Token sai định dạng bị từ chối lúc khởi động mà không in lại token. Không bật log gỡ lỗi của HTTP client (thuộc tính JVM `jdk.httpclient.HttpClient.log`).

Cài lần đầu (dev hoặc bản thật):
1. Tạo bot bằng BotFather trong Telegram, lấy token dạng `123456789:AA...`. Mở bot và gửi `/start` để bot được phép nhắn cho bạn.
2. Lấy `chat_id`: chạy trong terminal của chính bạn (URL có token, đừng dán vào chỗ chia sẻ). Làm trước khi chạy app với bot này, vì app đang chạy sẽ đọc hết tin:
   ```powershell
   Invoke-RestMethod "https://api.telegram.org/bot<TOKEN>/getUpdates" | ConvertTo-Json -Depth 6
   ```
   Tìm `message.chat.id`.
3. Ghi vào `.env` (dev) hoặc `app.env` (máy chủ): `APP_NOTIFY_SENDER=telegram`, `APP_TELEGRAM_BOT_TOKEN=...`, `APP_TELEGRAM_CHAT_ID=...`. Khởi động lại; dòng log phải là `Che do gui nhac: telegram`.

Thử gửi thật trên dev: dùng **bot riêng cho dev** (mục [Lệnh Telegram](#lệnh-telegram)), đặt ba biến trên trong `.env`, tạo một nhắc 2 phút sau qua Swagger, chờ tin tới điện thoại, rồi trả `.env` về `APP_NOTIFY_SENDER=log` để dev không nhắn vào điện thoại nữa.

> **Bản thật bắt buộc gửi qua Telegram.** Trước khi dump hay đụng vào bản đang chạy, `remote-release.sh` gọi `deploy/check-app-env.sh` kiểm `~/pis/app.env`: đủ biến bắt buộc, `APP_NOTIFY_SENDER=telegram` (từ chối `log`), token và `chat_id` đúng định dạng, hai biến của [nhóm có bot Claude](#nhóm-có-bot-claude) nếu có thì phải đủ và đúng, `APP_SUGGESTIONS` chỉ nhận `off` hoặc `silent`, không biến nào lặp hai lần, không xuống dòng kiểu Windows, và **Xóa toàn bộ không còn bật** (`APP_DATA_WIPE_ENABLED` chỉ được vắng, để trống hoặc `false`; SRS D7, D12). Script chỉ in **tên** biến lỗi, không in giá trị. Nó cũng dừng nếu đồng hồ máy chủ chưa đồng bộ NTP (`timedatectl` phải có `System clock synchronized: yes`), vì giờ nhắc tính từ đồng hồ đó.

`GET /api/clock` (cần token) trả `{timezone, today, now}` theo múi giờ tài khoản, `now` tính đến phút: nguồn "hôm nay" và "bây giờ" duy nhất của giao diện (tắt nút chọn nhanh nhắc việc đã qua giờ; sau này dùng cho lịch).

### Tên môi trường
Laptop và máy chủ là hai bản PIS riêng, mỗi bản có CSDL và file cấu hình của mình:

| | Laptop (`dev`) | Máy chủ (`server`) |
|---|---|---|
| Để làm gì | Viết và thử mã | Dùng hằng ngày |
| File cấu hình | `.env` ở thư mục gốc | `~/pis/app.env` trên máy ảo |
| `APP_NOTIFY_SENDER` | `log`, trừ lúc thử bot dev | `telegram` |

Tên lấy từ `app.instance-name` (biến `APP_INSTANCE_NAME`, SRS D7). Máy chủ là `server`, do `docker-compose.prod.yml` đặt sẵn; để trống thì là `dev`. Bản nào không phải `server` thì ghi tên mình ở đầu mọi tin Telegram (`[dev] Quá hạn: ...`) và trên thanh đầu trang web, cạnh chữ PIS. Giao diện hỏi `GET /api/instance` (cần token), trả `{label}`; ở máy chủ `label` là `null` nên không hiện gì. Tên sai dạng (chữ thường không dấu, số, gạch ngang, 2 đến 20 ký tự) thì backend không khởi động.

### API Trang Hôm nay
Cần token. Luật ở mục **T1 đến T10** của `DocumentTestDatabase/SRS_A3-A5_cap_nhat.md`; mọi quyết định "task nào ở mục nào" nằm ở `today/TodayRules.java` (lớp thuần, test `TodayRulesTest`), định nghĩa "lá" dùng chung với `ProgressCalculator`. Không có migration.

| Method | Đường dẫn | Kết quả |
|---|---|---|
| `GET` | `/api/today` | 200: `timezone`, `today`, `now` (theo múi giờ tài khoản); `events` (sự kiện hôm nay theo thứ tự agenda, mỗi mục có `item` như agenda, kèm `task` nếu task gắn với nó đang hiện, hoặc `linkedTaskTitle`, `linkedTaskStatus` nếu task gắn không hiện); `overdue`, `dueToday`, `inProgress` (danh sách task); `nextDays` (từ mai đến 7 ngày sau, gom theo ngày); `activeGoals` (Goal `ACTIVE` kèm tiến độ); `doneLast7Days` |

Mỗi task trên trang có `task` (giống hệt task ở `GET /api/tasks`), hạn hiệu lực (`effectiveDueAt`, `effectiveDueDate`, `effectiveDueTime`; subtask không có hạn thì lấy hạn của task cha, `dueSource` là `OWN` hoặc `PARENT`), `parentTitle` nếu là subtask, và `overdue`. Mỗi task xuất hiện tối đa một lần. Chỉ có task lá đang mở, không nằm trong Project hay Goal đã đóng.

Agenda `GET /api/events/agenda` dùng cùng luật: mỗi ngày có thêm `tasks` (SRS T11), mỗi phần tử có `task` cùng dạng trên và `eventId` khi task gắn một sự kiện cùng ngày hạn (giao diện hiện task trong dòng sự kiện đó). Task quá hạn chỉ ở ngày hạn gốc. `TodayService` và `AgendaTasks` đọc task qua chung `TaskSnapshotReader`.

**Giao diện** (`frontend/src/features/today/`): trang **Hôm nay** là trang chủ `/` (cũng là nơi về sau khi đăng nhập và khi gõ đường dẫn lạ). Trang chỉ hiển thị dữ liệu của API trên, không tự phân loại; nhãn hạn ghép từ ngày giờ máy chủ trả về (`today-view.ts`, có test). Đánh dấu xong, đổi hạn và hủy dùng lại thao tác task có sẵn; đổi hạn chỉ có ở phần quá hạn và chỉ khi hạn là của chính task. Trang tự làm mới mỗi phút, khi quay lại tab, và sau mọi thao tác trên task hay sự kiện.

**Bố cục** (27/12/2026, thay bản Bento ngày 21/12): danh sách việc nằm ngay màn hình đầu; dải xanh và bốn ô số thu lại thành một dòng dưới tiêu đề (`daySummary`).
* **Thêm nhanh** (`quick-add.tsx`): gõ "nộp báo cáo 17h thứ Sáu", Enter để xem trước, Enter lần nữa là lưu. Web không tự đọc ngày giờ: nó thêm "thêm việc" hoặc "thêm lịch" vào đầu câu rồi gửi `POST /api/ai/chat` và `POST /api/ai/changes/{id}` như trang Trợ lý, nên theo đúng luật TG9 và chạy cả khi AI nghỉ. Việc mới vào Inbox; cần Project hay Tag thì dùng form đầy đủ ở trang Task. Hai mẫu câu ở `quick-add-view.ts` soi theo `ADD` và `INTO_CALENDAR` của `ai/ChangeRequest.java`: sửa bên này thì sửa bên kia.
* **Quá hạn** gom thành một dòng (`overdue-panel.tsx`). "Xem hết" hiện danh sách, 20 dòng đầu kèm "Hiện thêm N". "Xử lý lần lượt" hiện từng việc một: Xong, Bỏ qua, Hủy việc, hoặc đổi hạn sang hôm nay, ngày mai, tuần sau, ngày khác. Đổi nhanh thì giữ giờ của hạn cũ; đổi sang hôm nay mà giờ đó đã qua thì lấy 23:59. Phím: X, B, H, số 1 đến 4, Esc.
* **Làm trước**: tối đa ba việc đầu theo đúng thứ tự máy chủ đã xếp (T5), không tính việc quá hạn; phần còn lại giữ nguyên mục của nó: Còn lại hôm nay, từng ngày của 7 ngày tới, Đang làm (`planDay`, có test). Web không tự chấm điểm và không lưu lựa chọn nào.
* **Cột phải** (điện thoại thì xuống dưới): thẻ đen **Sắp diễn ra** (sự kiện có giờ gần nhất trong agenda mặc định, đếm ngược bằng ngày và giờ địa phương do máy chủ trả; bỏ sự kiện cả ngày và sự kiện đã bắt đầu; kèm hai sự kiện kế tiếp), Sự kiện hôm nay, **Việc có hạn trong tuần** (8 cột từ hôm nay, không tính việc quá hạn), **Tiến độ** của Goal và Project đang làm, mỗi loại tối đa ba dòng.
* Mọi số là độ dài danh sách máy chủ trả về; phép đếm và đếm ngược là hàm thuần ở `week-view.ts` (có test). Không thêm API: Project và agenda dùng chung bộ nhớ tạm với trang Goal và trang Lịch.

Trang **Lịch** hiện hạn task theo SRS T11: task gắn sự kiện cùng ngày nằm ngay dưới dòng sự kiện; task còn lại nằm ở phần "Hạn trong ngày" dưới các sự kiện của ngày, ghi giờ hạn (`Hạn 23:59`, thêm "(theo task cha)" nếu kế thừa). Mỗi task có ô tròn để đánh dấu xong; không đổi hạn được trên Lịch. Ngày chỉ có hạn task cũng hiện. Dòng task dùng chung `today-task-row.tsx` với trang Hôm nay.

Đầu trang Lịch có **lịch tháng nhỏ** (`mini-month.tsx`, bước 6b.2): tuần bắt đầu thứ Hai; chấm xanh là ngày có sự kiện, chấm cam là ngày có hạn task (đọc từ chính API agenda cho các ngày của lưới tháng); ngày đang hiện ở danh sách được tô nền, hôm nay (theo máy chủ) có viền. Bấm một ngày thì danh sách hiện từ ngày đó, giữ nguyên số ngày đang xem; mũi tên đổi tháng không đổi danh sách. Lưới tháng tính bằng hàm thuần `monthGrid` trong `lib/local-date.ts` (có test), không dùng múi giờ trình duyệt. Chấm sự kiện màu xanh da trời (`sky`), chấm hạn task màu cam (`amber`).

Nút **Danh sách / Tháng** đổi sang **lịch tháng lớn** (`month-view.tsx`, bước 6b.3): lưới 7 cột, mỗi ô một ngày, tối đa 3 dòng (sự kiện màu xanh theo thứ tự agenda, rồi hạn task màu cam có dấu ◦, task gắn sự kiện cùng ngày không có dòng riêng) rồi "+N"; màn hình hẹp chỉ hiện chấm. Bấm một ô thì về Danh sách từ ngày đó. Dòng của ô tính bằng hàm thuần `month-cells.ts` (có test); dữ liệu là cùng API agenda của lưới tháng với lịch nhỏ.

**Giao diện của trang Lịch** (21/12/2026; pha 3 của đợt làm lại giao diện): cả hai lịch đều **tiếng Việt, giờ 24h, tuần bắt đầu thứ Hai** (thay cho bản tiếng Anh, AM/PM, tuần từ Chủ nhật của lịch tháng lớn làm sáng cùng ngày), nên chỉ còn một lưới `monthGrid(month)` dùng chung để vẽ và tải dữ liệu; nhãn thứ và số ngày ở `month-labels.ts` (có test), ngày 1 ghi kèm tháng ("1/9"). Màu sự kiện (xanh lá) và hạn task (cam) là biến `--event`, `--task-due` trong `index.css`, dùng chung cho lịch nhỏ, lịch tháng và chú thích (`calendar-legend.tsx`); cả hai đạt tỷ lệ 3:1 của thành phần đồ họa trên nền trắng. Đầu trang có nút chuyển **Danh sách / Tháng** dạng viên thuốc; "Thêm sự kiện" dùng khung gập chung `CreatePanel` (chế độ điều khiển, vì mỗi lúc chỉ mở một khung thêm hoặc sửa). Chế độ Danh sách chia hai cột trên màn hình rộng: lịch nhỏ và chú thích bên trái, mỗi ngày một thẻ bên phải (hôm nay có viền xanh); điện thoại xếp một cột, giờ của sự kiện nằm trên tên. Lịch tháng có sự kiện có giờ và hạn task là vạch màu bên trái kèm giờ và tên, sự kiện cả ngày là viên màu, cột cuối tuần nền nhạt, hôm nay khoanh tròn. Bấm ô, "+N nữa", chấm trên điện thoại giữ như cũ. Sửa và Xóa của sự kiện nằm trong menu "⋯" của dòng (27/12/2026).

### Lệnh Telegram
Nhắn cho bot một trong ba lệnh, bấm nút **Menu** cạnh ô gõ tin, hoặc hỏi bằng câu bình thường. Ba lệnh không cần AI. Luật ở mục **TG1 đến TG10** (lệnh và câu hỏi) và **QG1 đến QG7** (quản gia) của `DocumentTestDatabase/SRS_A3-A5_cap_nhat.md`.

| Lệnh | Trả về | Nguồn |
|---|---|---|
| `/homnay` | Sự kiện hôm nay, việc đến hạn hôm nay, việc đang làm, số việc quá hạn, số việc xong trong 7 ngày | `TodayService`, như trang Hôm nay |
| `/tre` | Mọi việc quá hạn, kể cả việc gắn với một sự kiện hôm nay | `TodayService`, như trang Hôm nay |
| `/tuan` | Sự kiện và việc có hạn, từ mai đến 7 ngày sau | Agenda, như trang Lịch |

Tin từ `chat_id` lạ không có trả lời; log ghi `Bo qua tin Telegram tu chat_id la`.

**Câu xã giao.** Bot nói giọng quản gia, xưng "tôi" và gọi "cậu chủ". Nhắn "chào", "cảm ơn", "ngủ ngon", "khỏe không", "mệt quá", "xong rồi"... thì Java trả lời bằng câu soạn sẵn kèm số liệu thật, không có AI. Hỏi về chính bot ("bạn là ai", "bạn là người hay máy"), "mấy giờ rồi" và "kể chuyện cười đi" cũng nằm ở đây. Cả tin phải là câu xã giao: "chào, mai có gì không" là câu hỏi, bot chuyển cho AI. Thêm câu để nhận ở `SmallTalk`, sửa câu trả lời ở `ButlerMessages` (dòng đầu chỉ là lời nói, số liệu từ dòng hai), rồi thêm ví dụ vào hai test cùng tên.

**Trò chuyện.** Sổ không có gì mà bạn đang kể chuyện hay hỏi chung ("nay bị cô mắng buồn ghê", "làm sao để tập trung học") thì `ai/TalkAnswers` nhờ 4B đáp bằng giọng quản gia. Lời nhắc ở `worker/app/prompts/talk.txt` và `talk_examples.json`; luật chọn tin và soát lời 4B ở `ai/TalkRules`. Mấy câu vừa nói nằm trong RAM tối đa 30 phút (`telegram/RecentTalk`), không lưu ở đâu. Trang Trợ lý dùng chung. Muốn tắt thì thêm `APP_AI_TALK_ENABLED=false` vào `app.env` rồi khởi động lại app; bản thực nghiệm luôn tắt. Sửa lời nhắc thì chạy `python experiment/talk.py` rồi đọc lại lời đáp. Luật ở mục QG6 và QG7.

**Thêm, dời, dặn.** Nhắn "thêm lịch họp nhóm 15h đến 16h30 thứ Ba, nhắc trước 30 phút, dặn mang laptop", "dời họp nhóm sang 17h", hay "dặn họp nhóm: mang sạc". PIS soạn sẵn, bạn bấm **Lưu** thì mới ghi. `ai/ChangeRequest` đọc câu, `ai/WhenReader` đọc ngày giờ (phần ngày dùng lại `QuestionReader`), `ai/ChangeDrafts` tìm mục, giữ bản nháp 15 phút và ghi qua đúng service của web. Không gọi AI. Trang Trợ lý dùng chung, bấm nút qua `POST /api/ai/changes/{id}`. Lời dặn (`reminder_note`, V12) hiện trong tin nhắc, còn Mô tả thì không. Luật ở mục TG9 và R13.

**Gọi Claude bằng lời.** Trong nhóm có bot Claude, nhắn "hỏi Claude: …" thì PIS mở bản xem trước (`telegram/ClaudeCall`, TG10). Vẫn phải bấm **Gửi cho Claude** thì mới gửi và mới mất tiền.

**Hỏi AI.** Câu bình thường, như "mai có gì không" hay "gửi xe công ty tầng nào", thì `ai/TelegramQuestions` hỏi đúng `ChatService` của trang Trợ lý rồi viết thành một tin: cùng luật, cùng giới hạn, cùng nhật ký. Mục "Dựa vào" chép nguyên văn Memory, còn task và sự kiện chỉ ghi tên, vì tin nằm trên máy chủ của Telegram. "Nhớ giúp tôi là…" thì bot nhờ làm trên trang Trợ lý. AI nghỉ thì bot nói rõ, ba lệnh vẫn chạy. Lệnh gõ sai và ảnh thì bot nói chưa hiểu. Muốn hỏi Claude thì mở trang Trợ lý, hoặc hỏi trong [nhóm có bot Claude](#nhóm-có-bot-claude).

**Tin buổi sáng.** Mỗi ngày lúc 07:00 bot tự gửi sự kiện, việc đến hạn, việc đang làm và số việc trễ. Máy bật muộn thì gửi bù tới trước 12:00; gửi lỗi thì 15 phút sau thử lại. Đổi giờ: thêm `APP_DAILY_BRIEF_AT=06:30` vào `app.env` rồi khởi động lại app. Tắt: `APP_DAILY_BRIEF_AT=` (để trống). `DailyBriefScheduler` chạy cùng bộ lập lịch nhắc việc và gọi `DailyBrief` mỗi phút; mỗi lần thử ghi một dòng `notification_log` loại `DAILY_BRIEF`.

**Cách chạy** (gói `telegram/`): `TelegramCommandListener` bật một luồng khi app sẵn sàng; `TelegramCommandReader` hỏi `getUpdates` kiểu long polling (máy chủ chỉ gọi ra, không mở cổng); `TelegramAnswers` gọi service của web; `TelegramMessages` ghép chữ cho ba lệnh, `ButlerMessages` cho câu xã giao và tin buổi sáng; câu hỏi đi qua giao diện `QuestionAnswers` sang gói `ai/`. Chạy khi `app.notify.sender` là `telegram`, log khởi động phải có `Nhan lenh Telegram: bat`. **Bản thật không phải sửa `app.env`.** Muốn tắt riêng phần nhận lệnh thì thêm `APP_TELEGRAM_COMMANDS_ENABLED=false` rồi khởi động lại app; nhắc việc vẫn gửi. Máy chủ tắt thì Telegram giữ tin tối đa 24 giờ, bật lại bot trả lời bằng số liệu lúc đó.

**Dev dùng bot riêng.** Một bot chỉ được có một nơi đọc lệnh. Dev dùng chung token với máy chủ thì Telegram báo 409, và lệnh bạn nhắn có thể được máy dev trả lời bằng dữ liệu dev. Dấu hiệu: bot báo khác trang web, và tin mở đầu bằng `[dev]` (mục [Tên môi trường](#tên-môi-trường)). Cách sửa: đặt `APP_NOTIFY_SENDER=log` trong `.env` trên laptop rồi khởi động lại backend dev; máy chủ đọc `app.env` riêng nên vẫn nhắn bình thường.
1. Trong Telegram, nhắn `/newbot` cho BotFather, đặt tên như `PIS dev`, lấy token. Mở bot vừa tạo và bấm **Start**.
2. Sửa `.env` ở thư mục gốc: `APP_NOTIFY_SENDER=telegram`, `APP_TELEGRAM_BOT_TOKEN=<token của bot dev>`, `APP_TELEGRAM_CHAT_ID=<số như trên máy chủ>`. `chat_id` là số tài khoản Telegram của bạn nên giống nhau ở mọi bot.
3. Chạy backend, nhắn ba lệnh cho bot dev rồi so với trang Hôm nay và trang Lịch của bản dev. Muốn thử câu hỏi thì chạy thêm worker, rồi hỏi cùng một câu trên trang Trợ lý và so hai câu trả lời.
4. Thử xong thì trả về `APP_NOTIFY_SENDER=log`, để dev không nhắn vào điện thoại nữa.

**Test:** `TelegramAnswersTest` so từng dòng tin với API của web trên `pis_test`; `TelegramQuestionsEndToEndTest` chạy trọn từ tin nhắn tới câu trả lời với worker giả; các test khác của gói `telegram` dùng Telegram giả trên localhost (`FakeTelegram`), không cần mạng.

### API Thống kê (bước 8)
Cần token. Luật ở mục **S1 đến S11** của `DocumentTestDatabase/SRS_A3-A5_cap_nhat.md`; mọi phép tính nằm ở `dashboard/DashboardRules.java` (lớp thuần, test `DashboardRulesTest`). Không có migration. Phát hành trong `v0.6.0` (21/12/2026).

| Method | Đường dẫn | Kết quả |
|---|---|---|
| `GET` | `/api/dashboard?from=YYYY-MM-DD&to=YYYY-MM-DD` | 200: `timezone`, `today`, `now`, `from`, `to`; `flow` (từng ngày: `done`, `created`; tổng `created`, `done`, `cancelled`, `net`, `openNow`, `openInClosedBlocks`); `outcomes` (bảy nhóm của S7, `denominator`, `onTimeRate`, `strictOnTimeRate` rỗng khi mẫu số dưới `minSample` = 10); `projects` (cùng các nhóm theo Project, `projectId` rỗng là Inbox, `projectClosed`); `postponements` (`count`, `tasks`, `top` tối đa 5). `from`, `to` **bao gồm**; bỏ trống là 7 ngày đến hôm nay; `to < from` hoặc quá 366 ngày là 400 |

Dùng chung, không chép lại: hạn hiệu lực T4 (`TodayRules.effectiveDue`, kèm task cấp hạn để xét lịch sử dời hạn), định nghĩa "lá" (`ProgressCalculator`), Project đã đóng theo R7 (`project/ClosedProjects`, trang Hôm nay và Lịch cũng dùng), luật khoảng ngày (`common/DateRanges`, agenda cũng dùng). `DashboardRulesTest` và `DashboardControllerTest` đều kiểm tổng "xong" 7 ngày bằng số "Xong trong 7 ngày" của trang Hôm nay.

**Giao diện** (`frontend/src/features/dashboard/`, trang **Thống kê** `/dashboard`): nút nhanh 7, 30, 90 ngày, kỳ tính từ "hôm nay" của máy chủ (`/api/clock`); cột CSS xong và tạo mới theo ngày, tổng của kỳ; hai tỷ lệ luôn hiện tử số trên mẫu số, phần trăm chỉ khi máy chủ trả (mẫu số từ 10, không thì ghi "chưa đủ dữ liệu"); danh sách bảy nhóm (hai nhóm ngoài mẫu số in mờ); bảng theo Project (Inbox, "(đã đóng)"); khối Dời hạn. Trang chỉ hiển thị, không tự tính lại; nhãn và cách chia cột ở `dashboard-view.ts` (có test). Máy chủ gửi `null` cho tỷ lệ khi chưa đủ dữ liệu, nên giao diện xét kiểu số (`hasRate`), không so với `undefined`.

**Bố cục Bento** (21/12/2026, pha 4 của đợt làm lại giao diện): đầu trang là tiêu đề, kỳ đang xem và nút chọn 7, 30, 90 ngày dạng viên thuốc; hàng ô số lớn (Tạo mới, Xong, Hủy, Chênh lệch kèm cách đọc, Đang mở kèm số trong Project/Goal đã đóng); rồi thẻ biểu đồ cột, thẻ đen **Đúng hạn** (số lớn là phần trăm khi máy chủ trả, không thì tử trên mẫu; dòng phụ là tỷ lệ không dời hạn), thẻ Dời hạn, thẻ bảy nhóm kết quả, bảng theo Project; ghi chú "tính từ trạng thái hiện tại" ở cuối trang. Cột "xong" màu xanh rêu, "tạo mới" màu xám chữ phụ (cả hai đạt 3:1 trên nền trắng). Ô số là `components/ui/stat-tile.tsx`; nút chọn dùng chung `components/ui/segmented.tsx` với nút Danh sách / Tháng của trang Lịch.

### API Dữ liệu (bước 7)
Luật ở mục **D1 đến D14** của `DocumentTestDatabase/SRS_A3-A5_cap_nhat.md`. Không có migration. Kế hoạch: 7.1 xuất và tóm tắt (**xong**), 7.2 Xóa toàn bộ (**xong**), 7.3 trang **Dữ liệu** (**xong**), 7.4 cổng khôi phục trên dev (SRS D13, **đạt** 21/12/2026, xem bảng nhật ký diễn tập ở mục Backup) rồi phát hành `v0.5.0` (21/12/2026).

Mã ở `backend/.../data/`. `DataTables` là danh sách bảng **duy nhất** (theo thứ tự khóa ngoại, kèm danh sách cột cho phép và loại trừ của `app_user`); xuất, tóm tắt và xóa đều đọc nó. `DataTablesCatalogTest` so danh sách với CSDL thật: thêm bảng (ở `core` hay `ai`), thêm cột vào `app_user`, đổi tên cột hay đặt bảng sai thứ tự khóa ngoại thì test đỏ. `DataExportService` đọc mọi bảng trong một transaction REPEATABLE READ và **từ chối chạy** nếu bị gọi bên trong một transaction khác (lúc đó Spring bỏ qua mức cô lập đã khai). Giá trị kiểu chưa biết (mảng, `jsonb`, `vector`...) làm xuất báo lỗi thay vì đoán cách ghi (`ExportValues`). Vì lý do trên, `DataControllerTest` **không** chạy trong transaction rollback như các test khác: nó ghi dữ liệu mẫu thật vào `pis_test` và xóa theo id ở cuối mỗi test.

`DataWipeService` kiểm theo thứ tự: đang tắt (409, trước cả mật khẩu), sai tên môi trường, sai mật khẩu (400; mỗi lần sai ghi một dòng `WARN`, không ghi nội dung đã gõ). Rồi xóa các bảng nhóm Dữ liệu trong một transaction theo thứ tự ngược khóa ngoại, ghi một dòng log số dòng đã xóa. `recheckAfterSeconds` tính từ thời gian chờ tối đa của một lần gửi Telegram (`TelegramNotificationSender.maxAttemptDuration()`) cộng 5 giây, hiện là 20. `DataWipeControllerTest` chạy trong transaction rollback như thường (xóa xong vẫn trả lại dữ liệu của `pis_test`); trường hợp đang tắt và thứ tự kiểm nằm ở `DataWipeServiceTest`, không cần CSDL.

| Method | Đường dẫn | Kết quả |
|---|---|---|
| `GET` | `/api/data/summary` | 200: số dòng từng bảng kèm nhóm (`group`: `DATA` bị Xóa toàn bộ, `ACCOUNT` được giữ; lấy từ `DataTables`, giao diện không tự ghi lại danh sách), Xóa toàn bộ đang bật hay tắt, tên môi trường khi bật |
| `GET` | `/api/data/export` | 200: file `pis-export-YYYYMMDD-HHmm.json`, mọi bảng nguyên dạng CSDL trong một ảnh chụp, `app_user` chỉ xuất các cột trong danh sách cho phép (không có `password_hash`, `telegram_chat_id`) |
| `POST` | `/api/data/wipe` | Body `password`, `instanceName`. 200: số dòng đã xóa từng bảng, `recheckAfterSeconds` (lúc giao diện kiểm lại số dòng). 409 `WIPE_DISABLED`; 400 `CONFIRMATION_MISMATCH`, `PASSWORD_MISMATCH` (không phải 401) |

**Giao diện** (`frontend/src/features/data/`, trang **Dữ liệu** `/data`, nhóm dưới của thanh bên): bảng số dòng; nút **Tải bản xuất** (tải bằng `fetch` kèm token qua `api.download` trong `lib/api/client.ts`, tên file lấy từ `Content-Disposition`); vùng **Xóa toàn bộ**. Đang tắt thì chỉ hiện "Xóa toàn bộ đang tắt trên máy chủ này". Đang bật thì nút mở khung xác nhận: tên môi trường, số dòng sắp mất, nhắc backup, nút tải bản xuất trước, ô gõ tên môi trường (tắt tự viết hoa, tự sửa; chỉ bỏ khoảng trắng hai đầu, máy chủ mới so tên), ô mật khẩu (xóa sau mỗi lần thử). Xóa xong thì làm mới mọi dữ liệu đã lưu tạm của giao diện, và kiểm lại số dòng một lần sau `recheckAfterSeconds`; còn dòng thì báo và cho xóa lần nữa (SRS D10). Tên hiển thị của bảng ở `data-view.ts`; bảng mới chưa có tên thì hiện tên bảng gốc.

Xóa toàn bộ **mặc định tắt** (`app.data.wipe-enabled` mặc định `false` trong `application.properties`); bật bằng `APP_DATA_WIPE_ENABLED=true`, đang bật thì log khởi động có một dòng `WARN`. Tên phải gõ lại để xác nhận là [tên môi trường](#tên-môi-trường). Cấu hình test bật, với tên `test`. Bản thật chỉ bật tạm theo quy trình SRS D12, và script phát hành từ chối phát hành khi biến còn bật. File xuất **không mã hóa**: cất nơi an toàn. 1.0 chưa nạp ngược file xuất được; đường lùi sau khi xóa là bản `pg_dump` (mục [Backup](#backup)).

### API Trợ lý (PIS 2.0)
Hỏi bằng câu bình thường về việc, lịch, số liệu và những điều đã ghi trong Memory. Với việc, lịch và số liệu, AI trong nhà chỉ chọn hàm; số và danh sách do Java lấy từ đúng các service của web. Với những điều đã ghi, Java tìm các đoạn liên quan rồi 4B trả lời chỉ bằng các đoạn đó. Luật ở mục **H1 đến H8, H10 đến H12** và **QG5 đến QG7** của `DocumentTestDatabase/SRS_A3-A5_cap_nhat.md`.

| Method | Đường dẫn | Kết quả |
|---|---|---|
| `POST` | `/api/ai/chat` | Body `question` (tối đa 500 ký tự). 200: `answers`, một phần, hoặc hai phần khi câu hỏi có hai ý. Mỗi phần có `text`; phần có hỏi AI thêm `understood` (sau chữ "Tôi hiểu: "), `fn`, `from`, `to`, `projectId`, `projectName`; phần tìm kiếm thêm `sources` (các đoạn 4B đã dựa vào). Lời nhờ ghi nhớ thì trả `memoryDraft`, chưa lưu gì. 503 kèm `code`: `AI_OFFLINE` (không nối được worker hoặc Ollama), `AI_TIMEOUT` (quá 20 giây), `AI_FAILED` (worker hoặc Ollama báo lỗi) |
| `GET` | `/api/ai/memories` | Mọi Memory, mới lưu trước |
| `POST` | `/api/ai/memories` | Body `content` (tối đa 1.000 ký tự), `source`: `MANUAL` hoặc `CHAT`. 201 |
| `PUT`, `DELETE` | `/api/ai/memories/{id}` | Sửa `content`; xóa. 404 khi không còn |
| `GET` | `/api/ai/embeddings` | `total`: số mục tìm được; `ready`: số mục đã có vector |
| `POST` | `/api/ai/embeddings/rebuild` | Bỏ hết vector, làm lại ở nền. 202 |

**Một câu hỏi đi qua** (gói `ai/`):
1. `ChatService`, dùng chung cho trang Trợ lý và bot Telegram (`TelegramQuestions`): ba lệnh và câu xã giao thì trả lời luôn bằng `TelegramAnswers`; câu nhờ thêm, dời, dặn thì `ChangeDrafts` soạn bản nháp; "nhớ giúp tôi là…" thì `RememberRequest` tách ra điều cần nhớ. Cả hai không cần AI.
2. `QuestionReader` viết đủ chữ viết tắt, cắt câu hai ý và đọc ngày. Đây là bản Java của `experiment/reader.py`: `QuestionReaderTest` chạy đúng các bài trong `experiment/reader.json`, nên sửa luật đọc thì sửa cả hai nơi.
3. `SlipFiller` nhờ worker (`AiWorker`) hỏi 4B chọn hàm và Project, kiểm lại phiếu rồi điền ngày. 4B viết lại điều được hỏi trước khi chọn; Java chỉ dùng dòng đó để đọc đúng một tin không dấu lúc trò chuyện.
4. `WorkAnswers` lấy số liệu và ghép câu trả lời. Cách ghi từng dòng (`today/WorkText`) dùng chung với bot Telegram.
5. Riêng hàm `SEARCH` thì `SearchAnswers` làm: `PassageStore` đọc các đoạn chữ kèm độ giống, `PassageRanking` chọn tối đa 8 đoạn đáng đọc nhất (theo nghĩa, cộng thêm một chút cho đoạn trùng chữ), rồi 4B viết một dòng nháp và câu trả lời từ các đoạn đó, worker bỏ dòng nháp, và Java so chữ của câu trả lời với từng đoạn để ghi nguồn. Không đoạn nào đủ gần thì trả lời không biết, không hỏi 4B. 4B không kịp viết thì trang hiện nguyên các đoạn đó. `PassageRanking` là bản Java của `experiment/rag.py`: hai bên cùng qua các bài trong `experiment/ranking.json`.
6. Sổ không có gì, hoặc tin chỉ là một lời kể, thì `TalkAnswers` hỏi 4B xem chủ đang cần gì và đáp (SRS QG6). Câu hỏi về việc và lịch thì `TalkRules` giữ lại, không cho tới bước này.
7. `AiLog` ghi một dòng vào `ai.ai_log`: kết cục, hàm, số token, thời gian. Không có nội dung câu hỏi.

**Vector** do `EmbeddingSync` giữ cho khớp: lưu Memory xong thì làm ngay, còn lại một vòng quét mỗi phút tìm các mục mới hoặc vừa sửa. Lần đầu lên bản có Memory, vòng này tự đổi hết task và sự kiện đang có. AI tắt thì mục đó chờ tới vòng sau; trong lúc chờ, câu hỏi có chữ trùng với nó vẫn tìm ra nó. Ba cấu hình trong `application.properties`: `app.ai.min-similarity` (ngưỡng, chọn theo `experiment/README.md`), `app.ai.search-in` (tìm trong những nguồn nào), `app.ai.embedding.*`.

**Giao diện** (`frontend/src/features/assistant/`, trang **Trợ lý** `/assistant`, phần Memory ở `/assistant?view=memory`). Mỗi câu hỏi là một mutation của TanStack Query được giữ lại, nên cuộc trò chuyện vẫn còn khi đổi trang và hết khi tải lại trang hoặc đăng xuất. Chưa hỏi gì thì ô nhập nằm trên cùng kèm bốn câu gợi ý, hỏi rồi thì bám đáy màn hình; phần hướng dẫn nằm trong nút "?" cạnh ô nhập. Câu báo cho từng mã lỗi ở `assistant-view.ts`.

**Test:** `ChatControllerTest` chạy từ API tới `pis_test` với worker giả trên localhost (`FakeWorker`) và so câu trả lời với API của web. `EmbeddingSyncTest` và `EmbeddingAfterSaveTest` giữ vector khớp với dữ liệu. `WorkerPromptTest` giữ lời nhắc của worker khớp với phần Java. Muốn sửa lời nhắc thì đo lại trước (`experiment/README.md`).

**Xem AI chạy nhanh hay chậm, hay hỏng vì gì:**
```powershell
docker exec -it pis_postgres psql -U pis_user -d pis_db -c "SELECT asked_at, outcome, functions, model_calls, tokens_in, tokens_out, duration_ms FROM ai.ai_log ORDER BY ai_log_id DESC LIMIT 20;"
```

### Hỏi Claude (PIS 2.0)
Dành cho việc khó: xếp lại lịch, chia nhỏ việc lớn, tìm vì sao hay trễ. Claude chỉ được gọi khi bạn bấm nút, và chỉ nhận đúng bản bạn vừa xem trước rồi đồng ý. Luật ở mục **H9** của `DocumentTestDatabase/SRS_A3-A5_cap_nhat.md`.

**Mỗi lần gửi mất tiền thật**, nên nút này mặc định tắt và không ai gọi Claude thật để thử: mọi test dùng một Claude giả. Mười việc khó đo ở bước 3 tốn từ 0,015 đến 0,065 USD mỗi việc, trung bình 0,034 USD. Trần của một lần là khoảng 0,10 USD, và màn xem trước ghi mức cao nhất của đúng lần đó.

**Xem thử màn hình mà không mất tiền:** thêm `APP_CLAUDE_ENABLED=true` vào `.env` nhưng chưa tạo `worker.env`. Soạn và xem trước chạy như thật; bấm gửi thì worker báo thiếu khóa, không có gì ra khỏi máy.

**Bật trên laptop**, ở thư mục gốc:
1. Lấy khóa ở Claude Console, mục API keys. Ở đó đặt luôn giới hạn chi tiêu tháng và để tắt tự nạp tiền.
2. Tạo `worker.env` rồi dán khóa ngay sau dấu `=`, không dấu nháy, không khoảng trắng:
   ```powershell
   Copy-Item worker.env.example worker.env
   notepad worker.env
   docker compose up -d --build worker
   ```
3. Thêm `APP_CLAUDE_ENABLED=true` vào `.env` rồi khởi động lại backend.

**Bật trên máy chủ**, sau khi đã phát hành bản có nút này (trong `ssh pis`):
```bash
cd ~/pis
umask 077
nano worker.env            # một dòng: ANTHROPIC_API_KEY=<khóa>
nano app.env               # thêm một dòng: APP_CLAUDE_ENABLED=true
sudo docker compose up -d
```
Muốn tắt thì bỏ dòng `APP_CLAUDE_ENABLED=true` rồi chạy lại dòng cuối; các câu trả lời cũ vẫn còn. Đổi khóa thì sửa `worker.env` rồi `docker compose up -d worker`. Đừng dùng `docker compose restart`: lệnh đó giữ nguyên khóa cũ. Lộ khóa thì thu hồi ngay ở Claude Console.

| Method | Đường dẫn | Kết quả |
|---|---|---|
| `GET` | `/api/ai/claude-requests` | `enabled`, `sendsLeft` (số lượt còn lại hôm nay), `requests` (20 lần gửi gần nhất, kèm câu trả lời) |
| `POST` | `/api/ai/claude-requests` | Body: `question` (tối đa 2.000 ký tự), `projectId` (rỗng là mọi Project), sáu công tắc `openTasks`, `finishedTasks`, `calendar`, `taskDescriptions`, `rescheduleReasons`, `eventDetails`, và `memoryIds`. 201: bản xem trước, **chưa gửi gì**. Thiếu một công tắc là 400: máy chủ không đoán bạn có cho xem hay không |
| `POST` | `/api/ai/claude-requests/{id}/send` | Body `removedLines`: số thứ tự (từ 0) các dòng của `context` mà bạn bỏ. 202: bắt đầu gửi. 409 kèm `code`: `CLAUDE_DISABLED`, `CLAUDE_DAILY_LIMIT`, `CLAUDE_PREVIEW_EXPIRED` |
| `GET` | `/api/ai/claude-requests/{id}` | `status` (`DRAFT`, `SENDING`, `DONE`, `FAILED`), câu trả lời hoặc `failure`. Giao diện hỏi lại mỗi 2 giây trong lúc chờ |
| `DELETE` | `/api/ai/claude-requests/{id}` | 204: hủy bản xem trước, hoặc xóa một lần đã gửi |

**Một lần gửi đi qua** (gói `ai/`):
1. `ClaudeContext` dựng phần dữ liệu, mỗi việc, sự kiện, Memory một dòng. Đây là **nơi duy nhất** quyết định cái gì được ra khỏi nhà; muốn gửi thêm một trường thì sửa ở đây, sửa bảng của H9 và `ClaudePreviewTest`.
2. `ClaudeService` là **đường duy nhất** tới Claude: kiểm nút đang bật, bản chưa quá 15 phút, còn lượt; bỏ các dòng bạn bỏ tích; rồi đổi `DRAFT` thành `SENDING` bằng một câu `UPDATE`, nên bấm đúp cũng chỉ gửi một lần. Nó chờ ở một luồng riêng và không giữ kết nối CSDL.
3. Worker (`app/claude.py`) gọi Claude đúng một lần, không thêm lời nhắc, tối đa 3 phút. Mọi kiểu hỏng về Java thành một lý do trong `ClaudeFailure`.
4. Trang Trợ lý hiện câu trả lời bằng `components/ui/markdown.tsx`.

Muốn hỏi ngay trong Telegram thì làm thêm mục [Nhóm có bot Claude](#nhóm-có-bot-claude).

Mô hình, giá và các trần nằm ở `app.claude.*` trong `application.properties`. Đổi mô hình thì đổi cả giá. Giao diện ở `frontend/src/features/assistant/claude-*`, phần Claude của trang là `/assistant?view=claude`; câu báo cho từng lý do hỏng ở `claude-view.ts`.

**Test:** `ClaudePreviewTest` (cái gì được gửi, cái gì không), `ClaudeSendTest` (gửi đúng một lần, mọi kiểu hỏng), `ClaudeSwitchedOffTest`, và `worker/tests/test_claude.py` với một Claude giả trên localhost.

### Nhóm có bot Claude
Một nhóm Telegram gồm bạn, bot PIS và một bot thứ hai tên Claude. Bạn hỏi PIS trong nhóm; dưới câu trả lời có nút **Hỏi Claude**. Bấm thì PIS cho xem đúng bản sẽ gửi và giá, bạn bấm **Gửi cho Claude**, rồi bot Claude trả lời ngay dưới câu hỏi. Luật ở mục **TG8** của `DocumentTestDatabase/SRS_A3-A5_cap_nhat.md`.

**Bot Claude chỉ là cái miệng.** PIS giữ token của cả hai bot và không đọc tin bằng bot Claude, nên Claude không thấy nhóm này, chỉ nhận đúng bản bạn duyệt. Khung chat riêng với bot PIS không đổi: nhắc việc và tin buổi sáng vẫn vào đó.

**Cài một lần.** Bật nút [Hỏi Claude](#hỏi-claude-pis-20) trước. Chưa có `worker.env` thì vẫn xem trước được và không mất tiền.
1. Nhắn `/newbot` cho BotFather, đặt tên như `Claude`, lấy token. Đây là bot Claude.
2. Vẫn với BotFather, nhắn `/setprivacy`, chọn **bot PIS**, chọn **Disable**. Bỏ bước này thì trong nhóm bot PIS chỉ thấy lệnh, không thấy câu hỏi. Bot Claude để nguyên.
3. Tạo nhóm mới rồi thêm hai bot. Ai trong nhóm cũng đọc được mọi câu hỏi và câu trả lời, nên đừng thêm người khác. Đừng bật quản trị viên ẩn danh cho mình, vì khi đó PIS không nhận ra bạn.
4. Trong cài đặt nhóm, cho thành viên mới xem lịch sử tin (**Chat history for new members: Visible**). Telegram sẽ nâng nhóm thành supergroup: câu trả lời của Claude nằm đúng dưới câu hỏi, và số của nhóm không đổi nữa.
5. Nhắn một câu trong nhóm rồi tìm số của nhóm trong log của app: `Bo qua tin Telegram tu chat_id la: [-100...]`. Trên máy chủ: `sudo docker compose logs app | grep "chat_id la" | tail -1`.
6. Thêm hai dòng vào `.env` (dev) hoặc `app.env` (máy chủ):
   ```
   APP_TELEGRAM_GROUP_ID=-100...
   APP_TELEGRAM_CLAUDE_BOT_TOKEN=...
   ```
   rồi khởi động lại backend (máy chủ: `sudo docker compose up -d`). Log phải có `Nhan lenh Telegram: bat, ca trong nhom` và `Nhom Telegram: bot Claude da o trong nhom`; còn thiếu gì thì log nói rõ.

**Dev và máy chủ mỗi nơi một nhóm**, vì hai bot PIS ở chung một nhóm thì cả hai cùng trả lời. Bot Claude dùng chung được, do không nơi nào đọc tin bằng nó.

**Giới hạn.** Mỗi lần bấm là một câu hỏi riêng, Claude không nhớ lần trước. Muốn mở mô tả, địa điểm, lý do dời hạn, Memory, hay bỏ từng dòng thì dùng trang Trợ lý. App Telegram quá cũ thì không hiện được bảng và phần gập lại.

| Dấu hiệu | Nguyên nhân thường gặp |
|---|---|
| PIS im lặng với câu hỏi, nhưng trả lời `/homnay` | Thêm bot PIS vào nhóm trước khi tắt Group Privacy: bỏ bot ra khỏi nhóm rồi thêm lại |
| PIS im lặng với mọi tin trong nhóm | Số của nhóm trong cấu hình không đúng: xem số trong log (bước 5) |
| "Bot Claude chưa nhắn được vào nhóm" | Chưa thêm bot Claude, hoặc token là của bot khác |
| Không thấy nút Hỏi Claude | `APP_CLAUDE_ENABLED` chưa bật, hoặc đó là câu xã giao, lệnh, "nhớ giúp tôi" |
| Tin "Đã gửi cho Claude" đứng yên quá 5 phút | App khởi động lại giữa chừng: xem kết quả ở trang Trợ lý, phần Claude |

**Cách chạy:** `TelegramCommandReader` nhận thêm lần bấm nút (`callback_query`); `TelegramGroup` là nơi duy nhất nói vào nhóm và giữ token của bot Claude; `ai/TelegramClaude` đặt nút, dựng bản xem trước và gửi qua `ClaudeService`; chữ của các tin ở `ai/TelegramClaudeText`. **Test:** `TelegramClaudeTest` chạy trọn từ câu hỏi tới câu trả lời của bot Claude, với Telegram giả và worker giả; `TelegramGroupTest` kiểm cấu hình và các lúc Telegram từ chối.

### Đề xuất chủ động (PIS 3.0)
Mỗi sáng, ngay trước khi soạn [tin buổi sáng](#lệnh-telegram), PIS tự soát việc và lịch rồi chọn tối đa ba điều đáng nhắc: hai sự kiện trùng giờ, một ngày dồn việc, việc dời nhiều lần, việc quá hạn lâu. Không gọi AI. Luật ở mục **P1 đến P13** của `DocumentTestDatabase/SRS_A3-A5_cap_nhat.md`.

Hiện chỉ có **đợt im lặng**: đề xuất nằm trong khung **PIS định nhắc** trên trang Hôm nay, dưới danh sách việc. Bấm **Đáng nói** hoặc **Bỏ qua** để chấm; hai nút không đổi việc hay lịch nào. Không có đề xuất thì không hiện khung. Telegram không nhắn gì thêm.

| Biến | Mặc định | Ý nghĩa |
|---|---|---|
| `APP_SUGGESTIONS` | `off` | `silent` là bật đợt im lặng. Giá trị khác, kể cả `on`, thì app không khởi động |
| `APP_SUGGESTION_KINDS` | `CLASH,BUSY_DAY,POSTPONED,OVERDUE` | Các luật đang bật. Bỏ một tên là tắt riêng luật đó |
| `APP_SUGGESTION_BUSY_DAY_TASKS` | `7` | Dồn việc: một ngày có từ bấy nhiêu việc đến hạn |
| `APP_SUGGESTION_POSTPONED_TIMES` | `3` | Dời nhiều lần: việc đã dời hạn từ bấy nhiêu lần |
| `APP_SUGGESTION_OVERDUE_DAYS` | `3` | Quá hạn lâu: ngày của hạn đã qua từ bấy nhiêu ngày |

**Bật trên máy chủ**, sau khi đã phát hành bản có phần này (trong `ssh pis`):
```bash
cd ~/pis
nano app.env               # thêm một dòng: APP_SUGGESTIONS=silent
sudo docker compose up -d --no-deps --force-recreate app
```
Sáng hôm sau, log phải có một dòng `De xuat sang nay: chon ... trong ... dieu dang nhac`: `sudo docker compose logs app | grep "De xuat"`. Tắt thì bỏ dòng đó rồi chạy lại dòng cuối. Trên laptop thì thêm vào `.env` rồi khởi động lại backend. Tắt tin buổi sáng (`APP_DAILY_BRIEF_AT` để trống) thì cũng không có quét.

**Xem kết quả chấm** (P8), sau đủ 7 buổi sáng có quét. Đổi ngày ở lệnh thứ hai thành sáng đầu tiên có quét:
```bash
cd ~/pis
sudo docker compose exec -T db psql -U pis_user -d pis_db -c "select kind, count(*) as da_neu, count(answer) as da_cham, count(*) filter (where answer = 'USEFUL') as dang_noi from core.suggestion where mode = 'SILENT' group by kind order by kind" < /dev/null
sudo docker compose exec -T db psql -U pis_user -d pis_db -c "select count(distinct (sent_at at time zone 'Asia/Ho_Chi_Minh')::date) as buoi_sang from core.notification_log where type = 'DAILY_BRIEF' and sent_at >= '2027-01-02'" < /dev/null
```

| Method | Đường dẫn | Kết quả |
|---|---|---|
| `GET` | `/api/suggestions` | 200: đề xuất của hôm nay theo thứ tự đã chọn, mỗi mục có `id`, `message`, `answer` (`null` khi chưa bấm). Đang tắt thì rỗng |
| `POST` | `/api/suggestions/{id}/answer` | Body `answer`: `USEFUL` (Đáng nói) hoặc `DISMISSED` (Bỏ qua); bấm lại thì đổi. 404 khi việc hoặc sự kiện đã bị xóa, 409 khi là đề xuất của ngày khác |

**Cách chạy** (gói `suggestion/`): `DailyBrief` gọi `SuggestionScan` trước mỗi lần gửi tin buổi sáng; quét hỏng thì chỉ ghi log, tin vẫn gửi. `SuggestionScan` đọc dữ liệu và ghi vào `core.suggestion`; bốn luật, câu chữ, thứ tự chọn và thời gian nghỉ nằm ở `SuggestionRules` (lớp thuần). Việc nào được xét và hạn nào được tính dùng chung `TodayRules` với trang Hôm nay và Lịch; thế nào là một lần dời dùng chung `DashboardRules` với trang Thống kê. **Test:** `SuggestionRulesTest` (từng luật, không cần CSDL), `SuggestionScanTest` (đọc và ghi thật trên `pis_test`, nghỉ qua nhiều ngày), `SuggestionControllerTest`, `SuggestionSettingsTest`, `DailyBriefTest`.

### Chạy frontend
Dùng Node **24.11.0**, cùng bản với `Dockerfile` (tối thiểu 22.22.0 do React Router 8). Nâng Node ở máy dev thì sửa dòng `FROM node:...` trong `Dockerfile` cùng lúc. Các lệnh chạy trong thư mục `frontend/`.
```powershell
cd frontend
npm install
npm run dev
```
* **Proxy:** khi chạy dev, trình duyệt gọi `/api/...` trên cùng địa chỉ với trang web, Vite chuyển tiếp sang backend `http://localhost:8080` (cấu hình ở `vite.config.ts`), nên không cần CORS. Backend phải đang chạy. Kiểm tra (thay cổng bằng cổng Vite in ra, thường `5173`; nếu bận thì Vite tự đổi sang cổng kế tiếp): `curl.exe -i http://localhost:5173/api/tags` phải trả **401** (từ Spring Security, vì chưa có token).
* **Sinh kiểu dữ liệu từ API:** chạy backend ở profile `dev` (xem mục Xác thực) rồi chạy `npm run gen:api`. Lệnh đọc `http://localhost:8080/v3/api-docs` và ghi `src/lib/api/schema.d.ts`. File này được commit và bị Prettier/ESLint bỏ qua; chạy lại mỗi khi API backend thay đổi.
* **Gói `openapi-typescript`** khai báo cần TypeScript 5 trong khi dự án dùng TypeScript 6, nên `package.json` có khối `overrides` để npm không báo xung đột. Giữ khối này khi cài lại gói.
* **Kiểm tra mã:** `npm run build` (kiểm kiểu rồi đóng gói) và `npm run lint`.
* **Giao diện:** `/login` (đăng nhập bằng tài khoản trong `.env` của backend), `/goals` (Goal, Project lồng bên trong: thêm, sửa, xóa, Đánh dấu xong, Cất đi, Khôi phục, Mở lại, tiến độ kèm số việc đã nhập), `/projects` (chuyển sang `/goals`, giữ tham số `goal`), `/tasks` (Task: mỗi việc một dòng, bấm tên để mở chi tiết; xem theo Tất cả, Inbox hoặc một Project; subtask thụt vào dưới cha, task cha gập sẵn; đặt tiến độ bằng **thanh kéo** trong phần chi tiết, 0–95, bước 5 (kéo chỉ đổi số tại chỗ, thả tay hoặc nhả phím mới lưu; chạm mà không kéo thì không lưu; lỗi thì trở về giá trị cũ; 100% đi qua ô tròn đầu dòng vì đó là chuyển trạng thái, SRS R3; task cha, task Xong, task Hủy chỉ xem; một component `WorkProgress` dùng chung với Goal, Project, Hôm nay, luật ở `features/work/progress-drag.ts` có test); Mở lại, Sửa (gắn Tag, chọn task chặn), Đổi hạn kèm lịch sử, Thêm subtask và **Hủy việc** nằm trong menu "⋯" cuối dòng; việc đang chờ có nhãn "Đang bị chặn bởi ..."; **Xóa vĩnh viễn nằm cuối menu đó**, sau vạch ngăn, và có xác nhận nói rõ hậu quả, kèm số subtask, số task được mở chặn và số sự kiện trên lịch được giữ lại (tính cả sự kiện của subtask); hộp xóa Project cũng nói số sự kiện giữ lại), `/calendar` (Lịch: danh sách theo ngày; ngày và giờ do máy chủ tính theo múi giờ tài khoản, sự kiện cả ngày đứng đầu, sự kiện qua nửa đêm hiện ở mỗi ngày nó phủ; nút Trước, Hôm nay, Sau; thêm, sửa, xóa sự kiện bằng ô ngày và ô giờ địa phương, ngày kết thúc tính cả ngày đó; gắn task thì Project lấy theo task) và `/tags`; đường dẫn khác chuyển về `/`. Mục đã cất ẩn mặc định (có ô tick để hiện); tiến độ vắng mặt hiển thị "Chưa có tiến độ". JWT lưu trong `localStorage`, không dùng refresh cookie. Mọi yêu cầu `/api` tự kèm `Authorization: Bearer ...`; gặp 401 thì xóa token và quay về `/login`.
* **Đi từ Goal xuống Task** (21/12/2026, sửa 27/12/2026): Project nằm ngay dưới Goal của nó, bấm tên Project mở `/tasks?project=<id>`. Trang Goal nhận `?goal=<id>` (chỉ một Goal) hoặc `?goal=none` (Project không thuộc Goal nào), ô Xem của trang Task nhận `project`: id hoặc `inbox`. Cả hai đọc và ghi URL bằng `lib/url-filter.ts` (có test), nên tải lại trang vẫn giữ bộ lọc và khung Thêm tự điền theo bộ lọc. Đổi bộ lọc thay URL hiện tại, không chồng lịch sử. Id không còn tồn tại hoặc giá trị lạ thì hiện Tất cả. Goal đã cất mà còn Project chưa cất thì vẫn hiện, vì cất Goal không đổi Project của nó (R7).
* **Tìm và lọc trên trang Task** (27/12/2026, SRS R15): ô tìm theo tiêu đề và mô tả, và nút **Lọc** gom ô Xem cùng bốn ô lọc theo trạng thái, hạn, ưu tiên, Tag. Đang lọc gì thì hiện thành nhãn dưới ô tìm, bấm nhãn để bỏ riêng điều đó. Lọc trúng subtask thì subtask hiện ngay dưới task cha. Luật nằm ở `features/task/task-filter.ts` (hàm thuần, có test), giao diện ở `task-filter-bar.tsx`, phần đọc và ghi URL ở `use-task-filter.ts`. Ba mốc hạn lấy từ `GET /api/today`, chỉ tải khi đang lọc theo hạn. Không đổi API hay CSDL. Ô tìm dùng chung hàm `matchesSearch` (`lib/search.ts`) với ô tìm Memory. Đo trên bản build thật với 1.000 việc trên màn hình: mỗi chữ gõ ra kết quả trong chưa tới 100 ms. Đo lại sau khi đổi sang dạng dòng, hai bản trên cùng một máy yếu: 131 ms so với 184 ms của bản trước.
* **Quy ước hợp đồng API:** trường trả về luôn có thì đánh dấu `@NotNull` (jakarta.validation) ở backend (xem `TagResponse`, `GoalResponse`), nếu không kiểu sinh ra sẽ có dấu `?` và frontend phải kiểm tra thừa. Trường tùy chọn (như `color`) để trống thì không xuất hiện trong JSON.

### Giao diện chung
**Sắp xếp lại bố cục (27/12/2026).** Sửa dần trên phần đang chạy, không đổi API, luật nghiệp vụ hay xác thực. Bốn điều giữ cho mọi trang giống nhau:
* **Một dòng, một cách bấm.** Việc nào cũng là một dòng `TaskRow`: ô tròn (`done-circle.tsx`) để đánh dấu xong, tên, chữ phụ, nhãn, hạn, và menu "⋯" cho mọi thao tác khác. Goal, Project, sự kiện, Tag, Memory cũng dùng menu "⋯" đó. Thao tác không lấy lại được luôn ở cuối menu, sau vạch ngăn, chữ đỏ.
* **Lỡ tay thì lấy lại được.** Đánh dấu xong hoặc hủy một việc thì có lời mời **Hoàn tác** trong 8 giây (`features/task/undo.ts`, có test): mở lại rồi đặt lại phần trăm cũ, bằng đúng các API có sẵn. Hủy task cha thì không mời, vì Mở lại chỉ mở một mình task cha (R6).
* **100% luôn đi kèm "trên bao nhiêu việc".** Tiến độ là trung bình các việc **đã nhập** (R9), nên 100% chưa có nghĩa là Goal đã xong. Trang Goal ghi "6/6 việc đã nhập", và Goal hay Project đang làm mà đủ 100% thì ghi thêm "Mới xong việc đã nhập, Goal vẫn đang làm". Công thức không đổi.
* **Một bộ từ:** Xong, Đang làm, Đánh dấu xong, Đổi hạn, Hủy việc (bỏ dở một việc), Hủy (bỏ một bản nháp), Đóng (đóng một khung, không lưu gì). Nhãn trạng thái của Goal và Project lấy từ `features/task/task-labels.ts`. "Dời hạn" chỉ còn ở trang Thống kê, nơi nó chỉ đếm những lần đổi sang ngày muộn hơn (S5).

**Phím tắt** (`components/layout/shortcuts.tsx`): N thêm nhanh, / tìm trong trang Task, J và K đi giữa các việc, Space đánh dấu xong, ? mở bảng phím. Đang gõ chữ, hay đang mở menu hoặc hộp nổi, thì phím tắt không chạy. Phím chỉ đưa con trỏ tới thứ có sẵn trên trang, không tự ghi gì.

Đợt làm lại giao diện trước đó (từ 21/12/2026, phong cách Bento, tối giản) **chỉ đổi phần hiển thị**: không đổi API, route, xác thực hay luật nghiệp vụ. Làm theo pha: pha 1 là bộ màu, khung trang và component dùng chung (**xong**); pha 2 trang Hôm nay (**xong**, xem mục [API Trang Hôm nay](#api-trang-hôm-nay)); pha 3 trang Task (**xong**: mỗi task gốc một thẻ, cột tiến độ bên phải trên màn hình rộng, nhãn Tag và nhãn chặn dùng `Pill`) và trang Lịch (**xong**, đoạn "Giao diện của trang Lịch" trong mục [API Trang Hôm nay](#api-trang-hôm-nay)); pha 4 trang Thống kê (**xong**, xem mục [API Thống kê](#api-thống-kê-bước-8)); pha 5 (**xong**): Goal và Project mỗi mục một thẻ, Tag là một thẻ danh sách, Dữ liệu chia ba thẻ (thẻ Xóa toàn bộ viền đỏ), trang Đăng nhập là thẻ trắng trên nền dải xanh; các khung báo (nhắc việc lỗi, nhắc tạo lỗi) và khung sửa trong thẻ bo góc như nhau. Đợt làm lại giao diện **xong** ngày 21/12/2026. Pha 7 (đánh bóng sau góp ý, `v0.6.2`): menu thả xuống (`menu.tsx`) tự đóng khi bấm ra ngoài, nhấn Esc (trả con trỏ về nút mở) hoặc chọn một mục; menu "Tạo mới" của trang Hôm nay mở trang đích với `?create=1` để khung Thêm mở sẵn và con trỏ ở ô đầu tiên (`useCreateOnArrival` trong `lib/url-filter.ts`, tham số tự bỏ khỏi URL sau khi đọc); Xóa vĩnh viễn của Goal và Project chuyển vào menu "Thêm ▾" như Task; Tag hiện chấm màu (`color-dot.tsx`) trên task và trong form; task Xong chỉ làm dịu màu, task Đã hủy mới gạch ngang; thẻ Việc tiếp theo thêm "Đang làm X%" và nhãn bị chặn; thẻ tiến độ chia Goal và Project, mỗi loại tối đa 3 dòng; trên điện thoại trang Hôm nay xếp Việc tiếp theo, Việc cần làm, Sắp diễn ra trước tiến độ và việc trong tuần (lớp `order`); màn hình cảm ứng (`pointer-coarse`) có nút cao tối thiểu 44px, ô nhập và ô chọn 44px, ô ngày của lịch nhỏ 40px, ô tick 20px (`checkbox.tsx` dùng chung). Kiểu ô nhập trên máy tính giữ nguyên.

* **Bộ màu** ở `frontend/src/index.css` (biến CSS của shadcn): nền trang `#F4F4F2`, thẻ trắng, nút chính xanh rêu `#0B1F0A`, nền trang Đăng nhập là dải màu `#0B1F0A` sang `#2E6B0F`, điểm nhấn `#A8D05A` (luôn đi với chữ tối), thẻ nổi bật `#111111`, thanh bên `#ECECE8` tối hơn nền trang một chút để lùi về sau. Các màu thương hiệu dùng qua lớp Tailwind `brand-950`, `brand-700`, `brand-300`, `surface-strong`. **Chỉ có giao diện sáng**: bỏ `ThemeProvider` (trước đây tự theo chế độ tối của máy và phím `d`), vì bộ màu mới chưa có bản tối.
* **Khung trang** (`components/layout/app-layout.tsx`, sửa 27/12/2026): máy tính có **thanh bên** bên trái, năm mục dùng hằng ngày ở trên (Hôm nay, Task, Lịch, Goal, Trợ lý), phần thỉnh thoảng mới mở ở dưới (Thống kê, Tag, Dữ liệu, Phím tắt, Đăng xuất). Điện thoại có năm mục đó ở **thanh dưới**, phần còn lại trong menu "Khác". Cạnh chữ PIS có nhãn [tên môi trường](#tên-môi-trường) khi không phải máy chủ (`features/instance/instance-pill.tsx`). Mọi trang chung một độ rộng `5xl` và một đầu trang `PageHeader`, nên đổi trang thì nội dung không nhảy chỗ.
* **Component dùng chung** ở `components/ui/`: nút bo tròn dạng viên thuốc (`button.tsx`); `Pill` là nhãn trạng thái pastel kèm chữ, mọi nhãn trạng thái và ưu tiên (`features/work/status-badge.tsx`, `features/task/task-badges.tsx`) đều gọi nó; `CreatePanel` là khung gập "Thêm ..." **duy nhất** cho Task, Goal, Project, Tag (Tag mở sẵn để nhập nhanh); `Card` là thẻ Bento (trắng hoặc đen); `Menu` là menu thả xuống dùng chung ("⋯" cuối dòng, "Tạo mới" của trang Hôm nay, "Khác" trên điện thoại) và `Popover` là hộp nổi (nút Lọc, nút "?", bảng phím tắt), cả hai dựa trên Base UI nên tự lo bàn phím, Esc, trả con trỏ và lật chiều khi sát mép. Mọi nút "⋯" chung **một** menu (`MoreMenuRoot`, đặt một lần trong khung trang), nên danh sách cả nghìn dòng vẫn nhẹ; `Markdown` hiện chữ do Claude viết (bảng, danh sách, chữ đậm): thư viện `marked` chỉ đọc cấu trúc, React vẽ ra, nên HTML, link và ảnh trong chữ hiện nguyên văn chứ không chạy. Chấm màu Tag có viền mảnh để màu rất nhạt vẫn thấy.
* **Tương phản** (WCAG, mức AA cho chữ thường là 4,5:1), tính bằng công thức độ sáng tương đối trước khi chốt màu:

| Cặp chữ / nền | Tỷ lệ |
|---|---|
| Chữ chính `#141414` / nền trang `#F4F4F2` | 16,7 |
| Chữ phụ `#64685F` / thẻ trắng; / nền trang | 5,7; 5,2 |
| Chữ trắng / nút chính `#0B1F0A` | 17,3 |
| Mục của thanh bên `#4A4D45`; chữ phụ `#64685F` / `#ECECE8` | 7,3; 4,8 |
| Khung xử lý quá hạn `#0B1F0A`: chữ phụ `#C9D3C4`; chữ lỗi `#FFB4AB` | 11,2; 10,2 |
| Chữ trắng; chữ phụ `#A3A3A3` / thẻ đen `#111111` | 18,9; 7,5 |
| Nhãn xám `#4A4D45` / `#EFEFEC` (Chưa làm, Đã cất) | 7,5 |
| Nhãn xanh lá `#2E5A12` / `#E6F2D3` (Đang làm) | 7,0 |
| Nhãn xanh ngọc `#1B6A3A` / `#DDF3E4` (Xong) | 5,7 |
| Nhãn đỏ `#A3261B` / `#FBE3E1` (Đã hủy, Ưu tiên cao, dòng quá hạn) | 6,0 |
| Câu hỏi `#1E3F0A` / `#E6F2D3` (trang Trợ lý) | 10,2 |
| Nhãn cam `#7A4A00` / `#FCEFD5`; nhãn lam `#1D5B94` / `#E0EEFB` (dự phòng) | 6,6; 6,0 |
| Chữ lỗi `#C9271B` / thẻ trắng | 5,5 |
| Chữ `#0B1F0A` / nút `#A8D05A` (Xong, Hoàn tác) trên nền tối | 9,7 |

  Hai cặp **không đạt** nên không dùng: chữ trắng trên `#A8D05A` (1,8) và chữ trắng mờ 75% trên `#2E6B0F` (4,3). Đổi màu nào thì tính lại bảng này.

### Chạy kiểm thử
Test dùng **database riêng `pis_test`** trong cùng container, không bao giờ chạm `pis_db` (dữ liệu dev hoặc dữ liệu thật).
* **Cấu hình:** `backend/src/test/resources/config/application.properties` đè `spring.datasource.url` sang `pis_test` cho mọi test, kể cả khi chạy từ IDE và bất kể profile (không dùng profile `test`, vì `@ActiveProfiles("dev")` của `ApiDocsDevProfileTest` sẽ thay mất profile đó). User và mật khẩu vẫn lấy từ `.env`.
* **Hàng rào:** `support/TestDatabaseGuard.java` hỏi `current_database()` trên kết nối thật ngay khi `DataSource` được tạo, trước Flyway và trước mọi câu ghi; khác `pis_test` thì test dừng ngay, kể cả khi biến môi trường `SPRING_DATASOURCE_URL` đè cấu hình.
* **Tạo `pis_test` một lần** (volume mới thì Docker tự tạo bằng `db/init/02-create-test-db.sql`):
  ```powershell
  docker exec -it pis_postgres psql -U pis_user -d pis_db -c "CREATE DATABASE pis_test;"
  docker exec -it pis_postgres psql -U pis_user -d pis_test -c "CREATE SCHEMA IF NOT EXISTS core; CREATE SCHEMA IF NOT EXISTS ai; CREATE EXTENSION IF NOT EXISTS vector;"
  ```
  Lần test đầu tiên, Flyway tự chạy mọi migration trên `pis_test` và `AdminSeeder` tạo tài khoản chủ trong đó. Muốn làm sạch thì `DROP DATABASE pis_test;` rồi tạo lại; việc này không đụng `pis_db`.
* Docker Postgres phải chạy trước khi test (container `pis_postgres` ở trạng thái `healthy`).
* `.env` phải có đủ ba biến xác thực (tên và mật khẩu không được trống). Test đăng nhập dùng chính tên và mật khẩu đó trên `pis_test`.
* `TagControllerTest` chạy trong một transaction của test và tự rollback sau mỗi ca. Test dùng chung hàm đăng nhập ở `src/test/.../support/TestAuth.java`; test controller mới sau này dùng lại nó. `GoalControllerTest` và `ProjectControllerTest` cũng chạy trong transaction và rollback; `ProgressCalculatorTest`, `WorkStatusRulesTest`, `TaskStateRulesTest`, `BlockingRulesTest` và `EventTimesTest` (bộ test biên múi giờ của lịch) là test thuần, không dùng Spring hay CSDL; `TaskControllerTest`, `TaskBlockingControllerTest` và `EventControllerTest` chạy trong transaction và rollback như các test controller khác (hàm gọi API dùng chung ở `support/ApiCalls.java`).
* **Frontend:** `cd frontend; npm test` (Vitest). Test chạy với múi giờ cố ý "khó" `Pacific/Kiritimati` (UTC+14, đặt trong `vite.config.ts`), để hàm ngày nào lỡ dùng múi giờ trình duyệt sẽ lệch ngày và đỏ. `src/features/event/event-values.ts` (kiểm tra và chuyển dữ liệu form sự kiện) và `src/features/reminder/reminder-presets.ts` (nút chọn nhanh giờ nhắc) cũng có test. `src/lib/local-date.ts` là nơi **duy nhất** ở giao diện cộng trừ ngày (chuỗi `YYYY-MM-DD`, qua `Date.UTC`) và đặt nhãn giờ của lịch; trang lịch không dùng các hàm theo múi giờ trình duyệt trong `lib/format.ts`.
* **Đặc tả chạy được của schema:** `schema/SchemaCheckConstraintsTest` ghi thẳng bằng SQL (không qua service) để chứng minh DB tự từ chối dữ liệu sai: mỗi CHECK và UNIQUE có một ca sai (kiểm mã lỗi PostgreSQL và **tên** ràng buộc) và các dòng hợp lệ ở biên. Một ca đọc danh mục `pg_constraint` và `pg_index` (chỉ mục duy nhất có điều kiện): thêm CHECK hoặc UNIQUE mới trong migration mà chưa viết đặc tả thì test đỏ. `schema/ForeignKeyDeleteRulesTest` làm tương tự cho **18 quy tắc `ON DELETE`**: quy tắc nào cũng có ca kiểm (xóa dòng cha bằng SQL rồi kiểm dòng con bị xóa theo hay chỉ mất liên kết), một ca dây chuyền (xóa task cha kéo theo subtask và nhắc việc của nó, nhật ký gửi vẫn còn), và một ca so kiểu xóa thật của từng khóa ngoại trong danh mục với bản đã chốt.
* **Bản một cổng:** `web/SpaFallbackTest` kiểm đường của giao diện trả `index.html` không cần token, file thiếu trả 404 (không phải `index.html`), `/api/...` không token trả 401 và có token trả 404, phương thức khác `GET` ngoài `/api` trả 401, `GET /actuator/health` không token trả 200 chỉ có `status` (có token thấy `db`, `diskSpace`, không có `reminderScheduler` vì test tắt bộ lập lịch), các đường actuator khác trả 401, và header bộ nhớ đệm. `reminder/ReminderSchedulerHealthIndicatorTest` là test thuần của luật 5 phút. Giao diện trong test là file mẫu `src/test/resources/static/` (không vào jar thật). `web/ApiPathConventionTest` giữ quy ước mọi controller nằm dưới `/api`.
* **Worker AI:** từ thư mục gốc, `docker build --target test worker` (mục [Worker AI](#worker-ai-pis-20)).
* **Luật của bản thật:** `deploy/ProdComposeTest` đọc `deploy/docker-compose.prod.yml` và giữ các luật không được sai: chỉ `app` mở cổng và chỉ ở `127.0.0.1`, worker không chung mạng với `db` và không đọc `app.env`, chỉ worker đọc `worker.env`, `app` không chờ worker.
* **Backup:** từ thư mục gốc, `docker run --rm -v "${PWD}:/w" -w /w ubuntu:24.04 bash deploy/backup/test/run-tests.sh` (34 kiểm tra) và `.../run-heartbeat-tests.sh` (9); kiểm `app.env` và `worker.env` của bản thật: cùng lệnh `docker run` đó với `bash deploy/test/run-app-env-tests.sh` (53). `docker`, `rclone`, `age`, `curl`, `date` là lệnh giả lập trong `deploy/backup/test/stubs/`, không chạm tới B2 hay healthchecks thật; `stubs/rclone` từ chối `copyto` thiếu `--no-check-dest`, giống B2 thật với khóa không có quyền đọc.
* **Phiên bản Java:** `mvnw` chạy bằng JDK khác 21 thì dừng ngay (`maven-enforcer-plugin`). Kiểm tra JDK Maven đang dùng: `.\mvnw.cmd -v`. Đổi `JAVA_HOME` xong phải mở lại terminal (và IntelliJ), vì cửa sổ cũ giữ giá trị cũ.
* Chạy lệnh trong thư mục `backend/` (nơi có `pom.xml`) để ứng dụng tìm thấy `../.env`.
* Lệnh test:
  ```powershell
  cd backend
  .\mvnw.cmd test
  ```

### Bản chạy một cổng (Docker)
Bản thật là **một tiến trình, một cổng**: Spring Boot trả cả API lẫn giao diện. Khi dev vẫn dùng hai cổng như cũ (Vite 5173 và proxy `/api` sang 8080).

**Cách đóng gói** (`Dockerfile` ở thư mục gốc, ba tầng): Node 24.11.0 build giao diện (`npm ci`, `npm run build`); JDK 21 build jar và chép `dist` vào `static/` (bỏ qua biên dịch và chạy test bằng `-Dmaven.test.skip=true`, vì trong image không có DB); tầng cuối chỉ có JRE 21 và `app.jar`, chạy bằng user `pis` (không phải root). File khai báo phụ thuộc (`package.json`, `package-lock.json`, `pom.xml`) được chép trước để lần build sau dùng lại lớp đã cache.

**Luật trả file** (`web/SpaWebConfig.java`):
* File có thật thì trả file. `/assets/*` (tên có mã băm nội dung do Vite đặt) cache 1 năm; `index.html` và phần còn lại `no-cache`, để sau mỗi lần cập nhật trình duyệt lấy ngay bản mới (không bị trang trắng do `index.html` cũ trỏ tới file JS đã xóa).
* Đường của giao diện (`/tasks`, `/calendar`...) không có file thì trả `index.html`, React Router tự xử lý (tải lại trang ở bất kỳ đường nào vẫn chạy).
* Đường `/api...` và đường có dấu chấm ở đoạn cuối mà không có file (ví dụ `/assets/cu.js`) trả **404**, không bao giờ trả `index.html`.

**Quy trình phát hành** (bước trước chưa xanh thì không làm bước sau):
1. `cd backend; .\mvnw.cmd test` xanh (image không chạy test).
2. `cd frontend; npm test; npm run lint` xanh.
3. Ở thư mục gốc: `docker build -t pis:local .` **trên laptop hoặc PC**, không build trên máy ảo (Maven và Vite tranh RAM với bản đang chạy).
4. Chạy thử trên máy dev (bên dưới), rồi mới đưa image lên máy chủ (mục [Phát hành lên máy chủ](#phát-hành-lên-máy-chủ); `release.ps1` tự chạy bước 1 đến 3).

**Chạy thử trên máy dev** (nối vào Postgres dev, cổng 8081 để không đụng backend dev). Bí mật vào qua biến môi trường lúc chạy, không nằm trong image:
```powershell
docker run --rm -d --name pis-smoke -p 127.0.0.1:8081:8080 --env-file .env -e POSTGRES_HOST=host.docker.internal pis:local
docker logs -f pis-smoke   # chờ "Started BackendApplication", Ctrl+C
$u = "http://localhost:8081"
foreach ($p in "/", "/tasks", "/assets/khong-co.js", "/api/tasks", "/actuator/health") {
  "{0,-22} {1}" -f $p, (curl.exe -s -o NUL -w "%{http_code}" "$u$p")
}
docker stop pis-smoke
```
Kết quả đúng: `/` và `/tasks` 200, file thiếu 404, `/api/...` 401, `/actuator/health` 200 (chỉ có `status`). Dùng `GET` (không dùng `curl -I`, vì `HEAD` ngoài `/api` cũng cần token). Mở `http://localhost:8081/tasks`, đăng nhập, chuyển sang `/calendar` rồi F5: trang phải hiện lại bình thường. Trong `--env-file`, dấu nháy quanh giá trị được giữ nguyên, nên `.env` không đặt giá trị trong dấu nháy.

### Phát hành lên máy chủ
Máy chủ là máy ảo Ubuntu (Hyper-V trên máy bàn), vào bằng `ssh pis` qua Tailscale. Máy chủ **không có mã nguồn, không có git, không có khóa đọc kho** (kho riêng tư): image build trên laptop hoặc PC rồi chép sang bằng `scp`, cùng đường với file compose và script. Máy chủ bị xâm nhập cũng không lộ kho.

**Thư mục `~/pis/` trên máy chủ:**

| File | Ai ghi | Nội dung |
|---|---|---|
| `docker-compose.yml` | Script, mỗi lần phát hành | Chép từ `deploy/docker-compose.prod.yml`. **Không sửa tay** trên máy chủ |
| `.env` | Script | Chỉ có `PIS_VERSION=...`; Compose tự đọc, nên mọi lệnh `docker compose` gõ tay đều đúng bản đang chạy |
| `app.env` | **Bạn**, tạo một lần, quyền `600` | Bí mật; script không bao giờ ghi đè. `db` và `app` đọc qua `env_file`; worker không đọc file này |
| `worker.env` | **Bạn**, chỉ khi dùng nút [Hỏi Claude](#hỏi-claude-pis-20), quyền `600` | Đúng một dòng, khóa Claude. Chỉ worker đọc. Không có file thì worker vẫn chạy |
| `init/01-init-schemas.sql` | Script | Tạo schema `core`, `ai`, extension `vector` khi volume còn trống (giống CSDL dev; không có `pis_test`) |
| `backups/` | Script | Bản dump trước mỗi lần phát hành, giữ 10 bản gần nhất; `compose-<bản cũ>.yml` để quay lui |
| `incoming/` | `release.ps1` | File vừa chép lên; image `.tar` bị xóa sau khi nạp |

**Hai quy tắc cứng của `docker-compose.prod.yml`:** Postgres và worker **không** có `ports` (chỉ nối nội bộ trong mạng của compose); app chỉ nghe ở `127.0.0.1:8080` và ra ngoài bằng `tailscale serve` (HTTPS). Cổng Docker mở ra ngoài sẽ vượt qua UFW. Kiểm tra: `sudo ss -ltnp | grep -E ':(5432|8000|8080)\b'` chỉ được có `127.0.0.1:8080`. Giới hạn RAM (máy ảo 4 GB): `db` 512 MB, `app` 1 GB với `-XX:MaxRAMPercentage=70`, `worker` 384 MB; log xoay vòng 3 file x 10 MB; `TZ=Asia/Ho_Chi_Minh` cho log. Health check của app gọi `GET /` qua `bash /dev/tcp` (image JRE không chắc có `curl`): Spring Boot chỉ mở cổng web sau khi khởi động xong (kể cả Flyway), nên 200 nghĩa là bản mới đã lên; actuator vẫn khóa token.

**Cài đặt một lần trên máy chủ** (trong `ssh pis`). Mật khẩu CSDL và khóa JWT sinh ngẫu nhiên ngay trên máy chủ, không đi qua laptop hay chat:
```bash
mkdir -p ~/pis && cd ~/pis
umask 077
cat > app.env <<EOF
POSTGRES_DB=pis_db
POSTGRES_USER=pis_user
POSTGRES_PASSWORD=$(openssl rand -hex 24)
APP_ADMIN_USERNAME=DOI_TEN_DANG_NHAP
APP_ADMIN_PASSWORD=DOI_MAT_KHAU_DANG_NHAP
APP_JWT_SECRET=$(openssl rand -base64 48 | tr -d '\n')
APP_NOTIFY_SENDER=telegram
APP_TELEGRAM_BOT_TOKEN=DOI_TOKEN_BOT
APP_TELEGRAM_CHAT_ID=DOI_CHAT_ID
EOF
chmod 600 app.env
nano app.env    # sửa bốn dòng DOI_... (token và chat_id: mục Telegram)
```
Sau lần phát hành đầu: `sudo tailscale serve --bg 8080` (giữ qua khởi động lại), rồi mở `https://pisserver1.<tên-mạng>.ts.net`. Bản thật có CSDL riêng, không chung dữ liệu với bản dev. `POSTGRES_PASSWORD` chỉ có tác dụng lúc tạo volume lần đầu; đổi về sau phải `ALTER USER` trong Postgres.

**Mỗi lần phát hành** (trên laptop hoặc PC, ở thư mục gốc):
```powershell
git tag v0.1.2            # HEAD phải có đúng một tag vX.Y.Z
git push origin v0.1.2
powershell -ExecutionPolicy Bypass -File .\deploy\release.ps1
```
`release.ps1` từ chối chạy nếu HEAD không có tag hoặc phần đưa vào image (`frontend`, `backend`, `worker`, `deploy`, `db/init`, `Dockerfile`, `.dockerignore`) còn thay đổi chưa commit. Nó chạy `mvnw test`, `npm test`, `npm run lint`, test worker, `docker build` hai image `pis` và `pis-worker` cùng số phiên bản, `docker save -o` (không nối ống: PowerShell 5.1 làm hỏng dữ liệu nhị phân), `scp`, rồi `ssh -t pis` chạy `remote-release.sh`. Trước đó nó kiểm tra `deploy/backup/age-recipient.txt` chỉ chứa khóa công khai. File `.tar` trên laptop luôn được xóa, kể cả khi phát hành hỏng giữa chừng. Trên máy chủ, script: kiểm tra `app.env` và `worker.env` (quyền 600, nội dung qua `check-app-env.sh`) và đồng hồ NTP; **dump CSDL bằng cấu hình cũ** rồi đọc lại hết bản dump (rỗng hoặc đọc không được thì dừng; lần đầu bỏ qua); `docker load`; cất file compose cũ vào `backups/`; cài compose, `init/`, `.env` mới; bật `app` và chờ healthy tối đa 3 phút; bật worker (**hỏng thì chỉ cảnh báo**, phần còn lại vẫn lên bản mới); **cài backup và heartbeat rồi chạy thử một lần backup** (mục [Backup](#backup)); giữ 3 image mới nhất của mỗi loại và bản vừa chạy trước đó. Bạn sẽ được hỏi passphrase SSH ba lần (trừ khi bật `ssh-agent`) và mật khẩu sudo một lần. Chỉ đổi script phát hành cũng cần tag mới (bản vá, ví dụ `v0.1.1`).

**Quay lui** (làm tay; script in sẵn các lệnh này kèm tên bản cũ và file dump khi bản mới không healthy). Chỉ đổi image là chưa đủ nếu migration mới đã chạy, nên đường quay lui thật là image cũ, file compose cũ và bản dump ngay trước lần phát hành (dữ liệu nhập sau thời điểm dump sẽ mất). Phải trả lại cả file compose: v0.7.1 trở về trước chưa có worker, dùng compose mới thì Docker đi tìm image `pis-worker:0.7.1` không tồn tại và không bật gì cả:
```bash
cd ~/pis
sudo docker compose stop app
sudo docker compose cp backups/pre-<ban moi>-<thoi diem>.dump db:/tmp/pis-restore.dump
sudo docker compose exec -T db sh -c 'pg_restore -f /tmp/pis-restore.sql /tmp/pis-restore.dump && psql -q -o /dev/null -1 -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "DROP SCHEMA IF EXISTS core, ai CASCADE" -f /tmp/pis-restore.sql' < /dev/null
cp backups/compose-<ban cu>.yml docker-compose.yml
printf 'PIS_VERSION=%s\n' <ban cu> > .env
sudo docker compose up -d --remove-orphans
```
Lệnh khôi phục xóa hai schema `core` và `ai` rồi nạp lại bản dump, tất cả trong **một giao dịch**: bản dump hỏng thì CSDL vẫn nguyên như trước khi chạy. Từ V10 không dùng `pg_restore --clean` nữa: bản dump cũ không biết bảng `ai.embedding`, mà bảng này trỏ vào `core.task`, nên Postgres không cho gỡ bảng cũ và dữ liệu không quay về (diễn tập ngày 24/12/2026, từ bản có V10 về v0.7.1: cách cũ báo 16 lỗi, cách mới về đúng dữ liệu, sau đó lên lại bản mới được ngay). Dòng `NOTICE: drop cascades to ...` là bình thường.

Khôi phục từ bản sao lưu hằng đêm và diễn tập khôi phục: xem mục [Backup](#backup).

**Bẫy `sudo` trên máy chủ:** Ubuntu mới dùng `sudo-rs`, chạy lệnh trong terminal giả (pty). **Không bao giờ cho dữ liệu nhị phân đi qua `sudo`** (`sudo docker compose exec ... > file` hoặc `< file`): lệnh có thể treo hoặc hỏng dữ liệu. Ghi file bên trong container rồi `sudo docker compose cp` ra (hoặc vào), và thêm `< /dev/null` cho mọi `exec` không cần bàn phím. Kiểm tra một bản dump đọc được:
```bash
cd ~/pis
sudo docker compose cp backups/<file>.dump db:/tmp/check.dump
sudo docker compose exec -T db pg_restore --list /tmp/check.dump < /dev/null | head -15
sudo docker compose exec -T db rm -f /tmp/check.dump < /dev/null
```

### Worker AI (PIS 2.0)
Worker là chương trình Python (FastAPI) chuyên gọi mô hình: Ollama và Claude. Java gửi sang mọi thứ nó cần, nó trả kết quả và không lưu gì (SRS H10).

| Đường dẫn | Việc |
|---|---|
| `GET /health` | Worker còn sống. Không hỏi Ollama: AI nghỉ để nhường card cho game không phải là worker hỏng |
| `POST /internal/route` | Điền phiếu cho một câu hỏi. 503: không nối được Ollama; 504: quá giờ; 502: Ollama báo lỗi |
| `POST /internal/embeddings` | Đổi các đoạn chữ thành vector bằng `bge-m3`. Lỗi như trên |
| `POST /internal/answer` | Trả lời một câu hỏi chỉ bằng các đoạn được đưa (`answer`). Không đoạn nào có điều được hỏi thì `answer` là câu "Không biết: PIS chưa có dữ liệu này". Lỗi như trên |
| `POST /internal/talk` | Trò chuyện khi tra sổ không thấy gì (SRS QG6): xếp tin vào một trong bốn loại (`kind`) rồi viết lời đáp (`reply`). Lỗi như trên |
| `POST /internal/claude` | Hỏi Claude đúng một lần ([Hỏi Claude](#hỏi-claude-pis-20)). Luôn trả 200: hoặc `answer`, hoặc `failure` kèm lý do |

| Biến | Laptop | Máy chủ |
|---|---|---|
| `OLLAMA_URL` | `http://host.docker.internal:11434`: cổng 11434 của chính laptop, nối sang máy bàn bằng đường hầm SSH | `http://10.0.0.1:11434`: gọi thẳng máy bàn qua mạng riêng |
| `AI_MODEL` | mặc định `qwen3.5:4b`; đổi thì sửa theo `app.ai.min-similarity` | như laptop |
| `ANTHROPIC_API_KEY` | trong `worker.env`, chỉ khi dùng nút Hỏi Claude | như laptop |

Hai file Compose đã đặt sẵn `OLLAMA_URL`. App tìm worker qua `APP_AI_WORKER_URL`: laptop mặc định `http://127.0.0.1:8000`, máy chủ đặt trong `docker-compose.prod.yml`.

**Chạy trên laptop**, ở thư mục gốc. Cần Docker Desktop, không cần cài Python:
```powershell
docker compose up -d --build worker
curl.exe http://localhost:8000/health     # {"status":"UP"}
```
Muốn trang Trợ lý trả lời được thì mở thêm đường hầm tới Ollama ở một cửa sổ khác, và để nguyên cửa sổ đó:
```powershell
ssh -N -L 11434:10.0.0.1:11434 pis
```
Xong thì `docker compose stop worker` và đóng cửa sổ đường hầm. Các phần khác của PIS không cần worker, nên bình thường chỉ bật `pg`. Tài liệu API: `http://localhost:8000/docs`.

**Test:** `docker build --target test worker`, chạy trong image bằng đúng các thư viện đã ghim. `release.ps1` tự chạy lệnh này trước khi build.

**Thư viện** ghim cả phiên bản lẫn mã băm, vì worker giữ khóa Claude: gói tải về khác mã băm đã ghi thì build dừng. Thêm thư viện thì sửa `requirements.in` (chạy thật) hoặc `requirements-dev.in` (chỉ để test), rồi ghim lại:
```powershell
pip install uv
cd worker
uv pip compile requirements.in --universal --python-version 3.14 --generate-hashes --exclude-newer "7 days" -o requirements.txt
uv pip compile requirements-dev.in --universal --python-version 3.14 --generate-hashes --exclude-newer "7 days" -o requirements-dev.txt
```
Muốn nâng các bản đang ghim thì thêm `--upgrade`. `--exclude-newer "7 days"` bỏ qua bản ra chưa đầy một tuần, để tránh bản vừa phát hành đã bị cài mã độc (LiteLLM từng bị ngày 24/3/2026).

**Worker không vào CSDL** (SRS H10): nó không có tài khoản nào và khác mạng Docker với Postgres. Trên máy chủ Postgres cũng không mở cổng, nên worker không có đường tới.

**Trên máy chủ**, worker không mở cổng, chỉ `app` gọi được. Xem nhanh: `cd ~/pis && sudo docker compose ps`, cột STATUS của `worker` phải có `(healthy)`. Tắt thử: `sudo docker compose stop worker`; web, nhắc việc, Telegram và heartbeat vẫn chạy như thường. Bật lại: `sudo docker compose start worker`.

### Ollama trên máy bàn (PIS 2.0)
AI trong nhà chạy bằng Ollama trên máy bàn, dùng chung card đồ họa (RTX 3050, 6 GB) với game. Máy ảo gọi sang qua một mạng riêng, không đi qua mạng nhà.

| Phần | Đã đặt (23/12/2026) |
|---|---|
| Mạng riêng | Switch Internal `PIS-AI`: máy bàn `10.0.0.1`, máy ảo `10.0.0.2` (card `AI`, file `/etc/netplan/60-pis-ai.yaml`) |
| Tường lửa Windows | Luật `PIS-Ollama`: chỉ `10.0.0.2` vào được cổng 11434 |
| Ollama | 0.40.24, tắt **Auto-download updates**, không bật **Expose Ollama to the network** |
| Biến của tài khoản Windows | `OLLAMA_HOST=10.0.0.1:11434`, `OLLAMA_KEEP_ALIVE=1m`, `OLLAMA_NO_CLOUD=1` |
| Mô hình | `qwen3:4b-instruct`, `qwen3.5:4b`, `bge-m3`; ID đã chốt nằm ở `EXPECTED` trong `experiment/spike.py` |

* Giữ nguyên bản Ollama và mô hình tới khi xong thực nghiệm (SRS mục H7): không bấm Restart to update, không chạy lại `ollama pull`.
* Ollama chỉ tự chạy sau khi đăng nhập Windows. Chưa đăng nhập thì PIS vẫn chạy, chỉ phần AI nghỉ.
* Trước khi chơi game bấm `Tat AI` trên màn hình máy bàn, chơi xong bấm `Bat AI`.
* Laptop không gọi thẳng được, phải mở đường hầm `ssh -N -L 11434:10.0.0.1:11434 pis` rồi gọi `http://127.0.0.1:11434`.

Lệnh cài từng bước, cách kiểm tra và cách gỡ ra: tab [Bước 2: cài Ollama](https://claude.ai/artifact/4PqvpNE52wQD6aXeWAyEqm#0481f8c8-33c0) của tài liệu tổng quan. Đo mô hình: `experiment/README.md`, mục Đo thử.

### Backup
Mỗi đêm máy chủ tự sao lưu CSDL, mã hóa rồi đẩy lên Backblaze B2; healthchecks.io theo dõi và báo qua Telegram khi backup hỏng hoặc máy chủ ngừng chạy. Khóa giải mã **không bao giờ nằm trên máy chủ**: máy chủ bị chiếm cũng không đọc được các bản trên B2.

**Luồng chạy** (`deploy/backup/pis-backup.sh`, cài thành `/usr/local/sbin/pis-backup`, chạy bằng root nên không dính bẫy `sudo-rs`):
1. 03:15 mỗi đêm (`pis-backup.timer`, trễ ngẫu nhiên tối đa 10 phút; máy tắt đúng giờ đó thì chạy bù khi bật lại, nhờ `Persistent=true`): báo `/start` cho healthchecks.
2. Chờ CSDL sẵn sàng (tối đa 3 phút); `pg_dump -Fc` bên trong container; kiểm tra bằng `pg_restore --list`, chữ ký `PGDMP` và kích thước tối thiểu; `compose cp` ra ngoài.
3. Lưu bản tại chỗ vào `/var/backups/pis/` (thư mục 700, file 600).
4. Mã hóa bằng `age` với khóa công khai.
5. Đẩy lên `daily/`; tháng này chưa có bản nào trong `monthly/` thì đẩy thêm một bản (bản thành công đầu tiên của mỗi tháng). Mỗi lần đẩy đều so kích thước trên B2 với bản tại chỗ.
6. Chỉ sau khi đẩy thành công mới dọn bản tại chỗ, giữ 7 bản mới nhất.
7. Báo thành công kèm tóm tắt (`OK <tên> (N byte); ban thang: ...; tai cho: N ban`). Bước nào hỏng thì báo `/fail` kèm tên bước.

Tên file: `pis-YYYYMMDD-HHMMSS.dump.age`. Bản cũ trên B2 do luật lifecycle của bucket dọn, không phải script.

**Heartbeat** (`deploy/backup/pis-heartbeat.sh`, cài thành `/usr/local/sbin/pis-heartbeat`): mỗi 5 phút (`pis-heartbeat.timer`, bắt đầu 2 phút sau khi bật máy) gọi `GET http://127.0.0.1:8080/actuator/health`; trả 200 (`UP`) thì ping healthchecks, không thì im lặng, để app khởi động lại vài giây lúc phát hành không gây báo giả. Health `DOWN` (503) khi CSDL hỏng, đĩa đầy hoặc bộ lập lịch nhắc việc kẹt quá 5 phút, nên heartbeat báo cả khi app vẫn trả trang web. Healthcheck của container vẫn dùng `GET /` (chỉ trả lời "bản mới đã lên chưa" khi phát hành). Quay lui về bản trước 5.7 thì `/actuator/health` lại cần token, heartbeat không ping và sẽ báo sau 35 phút. Máy ảo **tắt đúng cách** thì `pis-heartbeat-pause.service` gọi API healthchecks tạm dừng check; lần ping sau tự theo dõi lại (Telegram có gửi tin lúc chuyển từ tạm dừng sang xanh, là bình thường). Mất điện, treo máy, mất mạng, app chết, hoặc máy bàn **Sleep** thì không ai tạm dừng, nên khoảng 35 phút sau có cảnh báo.

**Các file trên máy chủ:**

| Đường dẫn | Ai ghi | Nội dung |
|---|---|---|
| `/etc/pis/backup.env` | **Bạn**, một lần, root `600` | 5 biến, mẫu ở `deploy/backup/backup.env.example`: `PIS_DIR`, `B2_TARGET`, `HC_BACKUP_URL`, `HC_HEARTBEAT_URL`, `HC_API_KEY`. Hai URL phải ở dạng UUID (`https://hc-ping.com/<uuid>`), vì lệnh tạm dừng lấy UUID từ cuối URL |
| `/etc/pis/rclone.conf` | **Bạn**, một lần, root `600` | Remote `b2pis` dùng khóa B2 `pis-vm` (`sudo rclone config --config /etc/pis/rclone.conf`) |
| `/etc/pis/age-recipient.txt` | Script phát hành, `644` | Khóa **công khai** age, chép từ `deploy/backup/age-recipient.txt` |
| `/usr/local/sbin/pis-backup`, `/usr/local/sbin/pis-heartbeat` | Script phát hành, `755` | |
| `/etc/systemd/system/pis-backup.{service,timer}`, `pis-heartbeat.{service,timer}`, `pis-heartbeat-pause.service` | Script phát hành, `644` | |
| `/var/backups/pis/` | `pis-backup`, root `700` | 7 bản dump gần nhất, **chưa mã hóa** |

Script phát hành không bao giờ ghi đè `backup.env` và `rclone.conf`. Sau khi app healthy, `remote-release.sh` cài các file trên, bật hai timer và unit tạm dừng, rồi chạy thử một lần backup: in `Backup thu: dat`, hoặc in cảnh báo (cảnh báo không làm hỏng lần phát hành).

**Khóa và nơi giữ:**

| Khóa | Nơi giữ | Quyền, ghi chú |
|---|---|---|
| Khóa riêng age (`AGE-SECRET-KEY-PQ-1...`) | Bitwarden (`PIS - age backup key`) và một bản giấy hoặc USB cất riêng | Chỉ dùng trên laptop khi khôi phục. **Không bao giờ** lên máy chủ, vào git hay vào chat. Mất khóa này là mất mọi bản backup |
| Khóa công khai age (`age1pq1...`) | `deploy/backup/age-recipient.txt` (được commit) | Hậu lượng tử (ML-KEM-768 + X25519), cần age từ 1.3. `release.ps1` từ chối phát hành nếu file này chứa khóa riêng |
| Khóa B2 `pis-vm` | `/etc/pis/rclone.conf` và Bitwarden | Chỉ bucket `pis-backup-k7wcdjvs`; `listBuckets, listAllBucketNames, listFiles, writeFiles`: ghi được, **không đọc, không xóa hẳn** |
| Khóa B2 `pis-restore` | Bitwarden | Tạo trên web, loại Read Only, chỉ bucket trên. Chỉ dùng trên laptop khi diễn tập hoặc khôi phục |
| Khóa chủ B2 | **Không lưu** | Tạo khi cần tạo khóa con; dùng xong thì tạo khóa chủ mới để vô hiệu bản vừa dùng (khóa con không bị ảnh hưởng) |
| Ping URL và API key healthchecks | `/etc/pis/backup.env` và Bitwarden (`PIS - healthchecks`) | API key (read-write) thuộc riêng project "PIS heartbeat": lộ ra cũng chỉ đụng được check heartbeat |

**Tạo lại khóa `pis-vm`.** Trên web chỉ chọn được Read and Write, Read Only hoặc Write Only, không chọn đúng 4 quyền được, nên dùng B2 CLI. Tạo khóa chủ tạm trên web, rồi trên laptop (Docker Desktop đang chạy):
```powershell
$env:B2_APPLICATION_KEY_ID = Read-Host "keyID cua khoa chu"
$env:B2_APPLICATION_KEY = (New-Object System.Net.NetworkCredential('', (Read-Host "applicationKey cua khoa chu" -AsSecureString))).Password
docker run --rm -e B2_APPLICATION_KEY_ID -e B2_APPLICATION_KEY backblazeit/b2:latest b2v4 key create --bucket pis-backup-k7wcdjvs pis-vm listBuckets,listAllBucketNames,listFiles,writeFiles
Remove-Item Env:B2_APPLICATION_KEY_ID, Env:B2_APPLICATION_KEY
```
Kết quả là một dòng `<keyID> <applicationKey>`: lưu vào Bitwarden (keyID ở ô Username, applicationKey ở ô Password), sửa `rclone.conf` trên máy chủ, tạo khóa chủ mới trên web, rồi xóa lịch sử clipboard (`Win+V`, Clear all).

**Backblaze B2:** bucket riêng tư `pis-backup-k7wcdjvs`. Luật lifecycle (`deploy/backup/b2-lifecycle.json`): `daily/` ẩn sau 30 ngày, xóa 90 ngày sau khi ẩn; `monthly/` ẩn sau 400 ngày, xóa 90 ngày sau khi ẩn. Không bao giờ đặt luật với tiền tố rỗng (sẽ áp cho cả bucket).

**healthchecks.io** (chỉ gửi Telegram, đã bỏ email):

| Project | Check | Chu kỳ, ân hạn | Báo khi |
|---|---|---|---|
| PIS | `pis-backup` | 1 ngày, 12 giờ | Backup báo `/fail`, hoặc quá 36 giờ không có backup thành công |
| PIS heartbeat | `pis-heartbeat` | 5 phút, 30 phút | `/actuator/health` không trả 200 (app chết, CSDL hỏng, bộ lập lịch kẹt), hoặc máy ảo ngừng chạy mà không tắt đúng cách |

**Công cụ trên máy chủ (không dùng bản của Ubuntu).** Ubuntu 26.04 chỉ có rclone 1.60.1 và age 1.2.1:
* rclone 1.60 đăng nhập B2 bằng API v1, mà khóa tạo bằng B2 CLI mới (có `--bucket`) là loại Multi-Bucket, chỉ dùng được với API v4 (lỗi `This request is not currently supported on API version number 1`). rclone hỗ trợ loại khóa này từ **1.73.0**.
* age 1.2 không mã hóa được cho khóa hậu lượng tử; cần từ **1.3.0**.

Cài (đã gỡ bản apt bằng `sudo apt remove -y rclone age`):
```bash
# rclone: goi .deb chinh thuc, kiem chu ky phat hanh
mkdir -p /tmp/rc && cd /tmp/rc
VER=$(curl -fsS https://downloads.rclone.org/version.txt | awk '{print $2}'); echo "$VER"
curl -fsSLO "https://downloads.rclone.org/$VER/rclone-$VER-linux-amd64.deb"
curl -fsSLO "https://downloads.rclone.org/$VER/SHA256SUMS"
curl -fsS https://rclone.org/KEYS | gpg --import
gpg --verify SHA256SUMS
h=$(gpg --decrypt SHA256SUMS 2>/dev/null) && echo "$h" | sha256sum -c --ignore-missing -
sudo dpkg -i "rclone-$VER-linux-amd64.deb"
```
`gpg --verify` phải báo `Good signature` với khóa `FBF737ECE9F8AB18604BD2AC93935E02FF3B54FA`; dòng cuối của lệnh kiểm mã băm phải là `rclone-...-linux-amd64.deb: OK`.
```bash
# age: ban phat hanh tren GitHub, so SHA256 voi ma GitHub hien canh file tren trang Releases
AGEVER=v1.4.0
EXPECTED=<sha256 cua age-v1.4.0-linux-amd64.tar.gz tren trang Releases>
mkdir -p /tmp/age && cd /tmp/age
curl -fsSLO "https://github.com/FiloSottile/age/releases/download/$AGEVER/age-$AGEVER-linux-amd64.tar.gz"
echo "$EXPECTED  age-$AGEVER-linux-amd64.tar.gz" | sha256sum -c -
tar -xzf "age-$AGEVER-linux-amd64.tar.gz"
sudo install -m 755 -o root -g root age/age /usr/local/bin/age
cd ~ && rm -rf /tmp/rc /tmp/age
```
Đang chạy (19/12/2026): rclone v1.76.1, age v1.4.0. Hai công cụ này **không** được unattended-upgrades cập nhật: kiểm tra mỗi quý cùng buổi diễn tập. rclone: `sudo rclone selfupdate --package deb` (tự kiểm mã băm và chữ ký); age: làm lại khối lệnh trên với phiên bản mới.

**Vì sao `copyto --no-check-dest`.** Trước khi đẩy, rclone mặc định HEAD file đích để xem đã có chưa; với B2 việc này cần quyền `readFiles`, mà khóa `pis-vm` cố ý không có (lỗi `failed to HEAD for download: 401`). Tên file theo từng giây nên không bao giờ trùng; việc xác nhận file đã lên đủ làm bằng `lsf --format sp` (chỉ cần `listFiles`). Ca thử 17 trong `deploy/backup/test/run-tests.sh` giữ cờ này.

**Hyper-V (máy bàn).** Mặc định Hyper-V **lưu trạng thái** máy ảo khi Windows tắt, nên Ubuntu không được tắt đúng cách và heartbeat báo giả. Đã đặt (chỉ đổi được khi máy ảo đang tắt), trong PowerShell quyền Administrator:
```powershell
Set-VM -Name PIS -AutomaticStopAction ShutDown -AutomaticStartAction Start
```
Từ đó tắt Windows thì Ubuntu tắt đúng cách, bật Windows thì máy ảo tự bật. Máy bàn để **Sleep** vẫn gây cảnh báo: muốn PIS chạy thì tắt chế độ Sleep, hoặc Shut down hẳn.

**Vận hành** (trong `ssh pis`):
```bash
systemctl list-timers 'pis-*' --no-pager                    # phai co 2 timer
sudo systemctl start pis-backup.service                      # backup ngay (khoang 1 phut)
systemctl show pis-backup.service -p Result --no-pager       # Result=success
sudo journalctl -u pis-backup -n 50 --no-pager               # nhat ky (khong chua khoa)
sudo rclone --config /etc/pis/rclone.conf lsf --format sp b2pis:pis-backup-k7wcdjvs/daily/
```

**Thử cảnh báo** (đã làm ngày 19/12/2026; làm lại sau mỗi lần đổi cấu hình backup hoặc healthchecks):
* Backup: `sudo bash -c '. /etc/pis/backup.env && curl -fsS -m 10 --data-raw "Thu canh bao" "$HC_BACKUP_URL/fail"'`, Telegram báo DOWN; rồi `sudo systemctl start pis-backup.service`, Telegram báo UP.
* Heartbeat: `cd ~/pis && sudo docker compose stop app`, khoảng 35 phút sau Telegram báo DOWN; `sudo docker compose start app`, khoảng 5 phút sau báo UP. Trong lúc thử, PIS không truy cập được.
* Tắt đúng cách: `Stop-VM -Name PIS` trên máy bàn, check chuyển sang "paused", không có cảnh báo; `Start-VM -Name PIS`, check xanh lại.

**Diễn tập khôi phục** (mỗi quý, trên laptop, chỉ dùng thông tin trong Bitwarden). Cần Docker Desktop đang chạy, `winget install Rclone.Rclone` và `winget install --id FiloSottile.age`:
```powershell
powershell -ExecutionPolicy Bypass -File .\deploy\restore-drill.ps1
```
Script hỏi keyID và applicationKey của `pis-restore`, rồi dòng `AGE-SECRET-KEY-PQ-1...` (một dòng, gõ ẩn). Nó tải bản `daily/` mới nhất, giải mã, nạp vào một Postgres tạm (`pgvector/pgvector:pg16`, không mở cổng), kiểm tra schema `core` có từ 11 bảng, Flyway từ V5, đúng 1 tài khoản chủ, in số dòng, rồi xóa container, file tạm và khóa. Đạt thì in `DIEN TAP DAT` kèm một dòng để chép vào bảng dưới. Xong thì xóa lịch sử clipboard.

| Ngày | Bản backup | Số dòng khôi phục | Kết quả | Ghi chú |
|---|---|---|---|---|
| 2026-12-19 | `pis-20261219-192945.dump.age` | 0 goal, 0 project, 0 task, 0 tag, 0 sự kiện | đạt | Chưa có dữ liệu thật: mới chứng minh cấu trúc (bảng, Flyway V5, tài khoản chủ). Lần sau (hạn 2027-03-19) đối chiếu số dòng với app |
| 2026-12-21 | cổng D13 (dev): `pg_dump` của `pis_db` | 2 goal, 3 project, 5 task, 3 tag, 1 sự kiện (17 dòng dữ liệu, 10 bảng) | đạt | Xóa toàn bộ (gọi API, cùng đường với nút trên trang Dữ liệu) rồi khôi phục vào **đúng** `pis_db` đang dùng bằng các lệnh của mục Quay lui, sau khi dừng backend; `pg_restore --clean --if-exists` thoát 0; hai file xuất trước và sau giống hệt (schema 6). Lần hai xóa bằng giao diện: "Đã xóa 17 dòng", tự kiểm lại sau 20 giây báo không còn dòng nào, trang Hôm nay và Task trống ngay; khôi phục lại thoát 0, đủ số dòng. Máy chủ dùng cùng lệnh nhưng chưa chạy trên máy chủ |

**Khôi phục thật lên máy chủ:**
* **Máy ảo còn chạy:** dùng bản tại chỗ, không cần B2. Làm như phần Quay lui ở mục [Phát hành lên máy chủ](#phát-hành-lên-máy-chủ), nhưng chép từ `/var/backups/pis/`: `sudo docker compose cp /var/backups/pis/<file>.dump db:/tmp/pis-restore.dump`, và giữ nguyên `PIS_VERSION` nếu không đổi bản.
* **Mất máy ảo:** dựng máy mới và phát hành như mục Phát hành (tạo `app.env` mới: đặt lại tài khoản chủ, mọi JWT cũ mất hiệu lực), cấu hình backup như trên, rồi tải và giải mã trên laptop:
```powershell
. .\deploy\common.ps1
$env:RCLONE_B2_ACCOUNT = Read-Host "keyID cua pis-restore"
$env:RCLONE_B2_KEY = Read-Secret "applicationKey cua pis-restore"
rclone lsf ":b2:pis-backup-k7wcdjvs/daily/"
$f = "<ten file>.dump.age"
rclone copyto ":b2:pis-backup-k7wcdjvs/daily/$f" "$env:TEMP\$f"
# Copy dong AGE-SECRET-KEY-PQ-1... trong Bitwarden roi moi chay dong duoi
Get-Clipboard | Set-Content -Encoding ascii $env:TEMP\khoa.txt
age -d -i $env:TEMP\khoa.txt -o $env:TEMP\restore.dump "$env:TEMP\$f"
Remove-Item $env:TEMP\khoa.txt
scp $env:TEMP\restore.dump pis:pis/backups/
Remove-Item "$env:TEMP\restore.dump", "$env:TEMP\$f"; Remove-Item Env:RCLONE_B2_ACCOUNT, Env:RCLONE_B2_KEY
```
rồi làm như phần Quay lui với `backups/restore.dump`. Đường này **chưa diễn tập trọn trên máy chủ**: buổi diễn tập chỉ khôi phục vào Postgres tạm trên laptop.

**Xóa toàn bộ trên máy chủ** (SRS D12). Chỉ làm sau khi cổng khôi phục trên dev (SRS D13, dòng "cổng D13" trong bảng nhật ký trên) đã đạt. `app.env` thuộc về bạn (quyền `600`) nên sửa bằng `nano`, không cần `sudo`. Máy chủ còn chạy v0.7.1 trở về trước thì thêm cả dòng `APP_INSTANCE_NAME=server`, vì bản đó chưa có sẵn tên:
```bash
cd ~/pis
sudo systemctl start pis-backup.service         # oneshot: chạy xong mới trả lại dấu nhắc
sudo journalctl -u pis-backup -n 5 --no-pager   # dòng cuối là tóm tắt, không có "LOI"
sudo ls -lt /var/backups/pis | head -3          # bản vừa tạo nằm trên cùng: ghi lại tên file
nano app.env                                    # thêm 1 dòng: APP_DATA_WIPE_ENABLED=true
sudo docker compose up -d --no-deps --force-recreate app
sudo docker compose logs app | grep "Xoa toan bo DANG BAT"
```
Mở trang **Dữ liệu**, xóa (gõ `server` và mật khẩu), chờ trang tự kiểm lại số dòng. Rồi tắt ngay:
```bash
nano app.env                                    # bỏ dòng vừa thêm
sudo docker compose up -d --no-deps --force-recreate app
```
Trang Dữ liệu phải hiện "Xóa toàn bộ đang tắt trên máy chủ này". Quên bước tắt thì lần phát hành sau bị `check-app-env.sh` chặn. Xóa nhầm: khôi phục bản vừa tạo như phần Quay lui ở mục [Phát hành lên máy chủ](#phát-hành-lên-máy-chủ), chép từ `/var/backups/pis/<file>.dump` và giữ nguyên `PIS_VERSION`; dữ liệu nhập sau lúc backup sẽ mất.

**Giới hạn đã biết:**
* Khóa `pis-vm` có `writeFiles` nên **ẩn** được file trên B2, và file ẩn bị lifecycle xóa sau 90 ngày. Kẻ chiếm được máy chủ không đọc và không xóa ngay được bản sao lưu, nhưng có thể làm mất chúng sau 90 ngày nếu không ai để ý (backlog: Object Lock).
* `/var/backups/pis/` chứa bản chưa mã hóa (chỉ root đọc được), ngang với chính CSDL nằm trên cùng máy.
* Chỉ sao lưu CSDL. `app.env` không được sao lưu; dựng lại máy chủ thì tạo mới.

### Làm lại CSDL từ đầu
```powershell
docker compose down -v
docker compose up -d pg
```
Lệnh `down -v` **xóa toàn bộ dữ liệu** trong volume `pis_pgdata`, gồm cả `pis_db` và `pis_test`. Chỉ dùng khi không cần giữ dữ liệu. Sau khi dựng lại, Docker tạo lại cả hai database; bảng `app_user` trống và lần khởi động backend kế tiếp tự tạo lại tài khoản chủ từ `.env`.

### Áp dụng migration có CHECK mới
V2 đến V8 thêm ràng buộc `CHECK`. `ADD CONSTRAINT` sẽ báo lỗi (và backend không khởi động) nếu dữ liệu cũ vi phạm. Migration **không điền tạm** mốc thời gian cho dòng cũ, vì điền theo đoán là bịa ra dữ liệu hành vi. Trước lần chạy backend đầu tiên có các file này, kiểm tra bốn con số:
```powershell
docker exec -it pis_postgres psql -U pis_user -d pis_db -c "select (select count(*) from core.task) as task, (select count(*) from core.goal where status = 'COMPLETED') as goal_completed, (select count(*) from core.project where status = 'COMPLETED') as project_completed, (select count(*) from core.task_reschedule_history) as reschedule;"
```
Cả bốn phải bằng 0. Nếu khác 0, xem từng dòng và sửa hoặc xóa thủ công trước. Riêng `V5` (sự kiện cả ngày dài ít nhất một ngày), CSDL đã chạy tới V4 chỉ cần kiểm số dòng vi phạm bằng 0:
```powershell
docker exec -it pis_postgres psql -U pis_user -d pis_db -c "select count(*) as all_day_too_short from core.calendar_event where is_all_day and end_at <= start_at;"
```
Riêng `V6` (trạng thái gửi của nhắc việc), CSDL đã chạy tới V5 chỉ cần kiểm số nhắc khác `PENDING` bằng 0 (trước V6 chưa có mã nào ghi nhắc việc, nên con số này phải là 0; nếu khác 0 thì đừng điền tạm `finished_at`, xem từng dòng trước):
```powershell
docker exec -it pis_postgres psql -U pis_user -d pis_db -c "select count(*) as reminder_not_pending from core.reminder where status <> 'PENDING';"
```
Bản thật trên máy chủ kiểm cùng câu đó trước lần phát hành đầu tiên có V6 (lát 5.6).

`V7` (nhắc tự động trước hạn) chỉ thêm cột mới nên không cần kiểm trước. Nó tạo sẵn nhắc cho các task đang mở có hạn còn hơn 60 phút; xem đã tạo bao nhiêu:
```powershell
docker exec -it pis_postgres psql -U pis_user -d pis_db -c "select count(*) as auto_reminder from core.reminder where minutes_before_due is not null;"
```

`V8` (loại tin trong nhật ký gửi) chỉ thêm một cột có giá trị mặc định nên không cần kiểm trước. `V9` đến `V13` chỉ thêm bảng hoặc cột mới nên cũng không cần kiểm trước.

Sau khi backend chạy, xác nhận:
```powershell
docker exec -it pis_postgres psql -U pis_user -d pis_db -c "select version, description, success from core.flyway_schema_history order by installed_rank;"
```
Phải thấy 13 dòng (1 đến 13), cột `success` đều là `t`.

### Quy tắc khi thay đổi CSDL
* `V1__init.sql` đã được làm lại một lần (từ 13 bảng xuống 10 bảng) khi chưa có dữ liệu thật. Từ khi có dữ liệu cần giữ thì **không sửa V1 nữa**, vì Flyway lưu checksum và sẽ báo lỗi `Migration checksum mismatch`.
* Mọi thay đổi mới (thêm cột, thêm bảng...) viết thành file migration mới trong cùng thư mục: `V2__...sql`, `V3__...sql`... (tên theo dạng `V<số>__<mô_tả>.sql`, **hai** dấu gạch dưới). Mỗi migration làm một việc.
* Các giá trị trong `CHECK ... IN (...)` phải khớp từng chữ với enum trong mã Java.
* Thứ tự đồng bộ khi đổi thiết kế: SRS → bảng yêu cầu và bảng thực thể (xlsx) → Conceptual ERD → `PIS_Logical_ERD.dbml` → migration mới → README và ERD png.

## 📝 Việc để sau (backlog)
Các việc đã nhận ra nhưng chủ ý chưa làm, ghi lại để không bị bỏ sót:
* **Giờ của Task theo múi giờ tài khoản.** Trang Task đang đổi và hiển thị `dueAt` theo múi giờ **trình duyệt** (`lib/format.ts`). Hiện chưa sai vì trình duyệt và tài khoản cùng giờ Việt Nam, nhưng nên chuyển sang múi giờ tài khoản cho thống nhất với lịch.
* **Tag trùng tên chỉ khác hoa thường** (ví dụ "học" và "Học"): tên Tag hiện phân biệt hoa thường. Muốn coi là một thì cần migration chỉ mục duy nhất trên `lower(name)`, sau khi gộp hoặc xóa các Tag trùng.
* **"Hủy N việc còn mở rồi hoàn thành" cho Project:** cần một thao tác nguyên tử ở backend.
* **Swagger chưa ghi tài liệu phản hồi 409** (`ProblemDetail` kèm `code`): thêm `@ResponseStatus(HttpStatus.CONFLICT)` vào `ApiExceptionHandler` nếu muốn có kiểu trong `schema.d.ts`.
* **Nhật ký thay đổi (audit log):** chưa có. Hiện chỉ ghi lịch sử dời hạn, nhật ký gửi tin, nhật ký hỏi AI và các lần Hỏi Claude (FR-SYS-01). Chốt ngày 27/12/2026: để làm hướng phát triển.
* **So phút ước tính và thực tế của task** (SRS S11): chỉ làm khi đã nhập hai ô phút đều đặn; dữ liệu vẫn có trong file xuất.
* **"Tuần này" trên trang Hôm nay** (số buổi xong trên tổng của một task cha trong tuần): để sau khi nộp khóa luận (SRS mục T10).
* **Lịch:** lịch tuần có trục giờ; báo trùng giờ ngay lúc thêm lịch (hiện mới báo ở lần quét buổi sáng, SRS P13); chuyển sang cột `DATE` cho sự kiện cả ngày khi gặp điều kiện ở luật E7.
* **Object Lock cho bucket B2.** Khóa `pis-vm` không xóa hẳn được, nhưng có `writeFiles` nên ẩn được file, và file ẩn bị lifecycle xóa sau 90 ngày. Object Lock (giữ mỗi bản tối thiểu N ngày) chặn cả việc này. Cần xem chi phí lưu trữ tăng thêm và cách nó đi cùng luật lifecycle.
* **PIS chạy 24/7.** PIS nằm trên máy bàn nên tắt máy là tắt PIS: không vào được app; nhắc việc đến hạn lúc máy tắt chỉ gửi bù nếu trễ không quá 12 giờ (R12); backup 03:15 chạy bù khi bật lại. Muốn liên tục thì cần một máy luôn bật (mini PC, VPS).
