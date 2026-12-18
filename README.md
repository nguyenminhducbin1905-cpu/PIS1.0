# 🗂️ PIS 1.0 - Personal Intelligence System

Hệ thống quản lý mục tiêu, dự án, công việc và lịch trình cá nhân (PIS 1.0, chưa có AI). Các bản sau (2.0, 3.0) thêm trợ lý AI và AI chủ động.

## 🛠️ Công nghệ & Công cụ
* **Hệ quản trị CSDL:** PostgreSQL 16 (image `pgvector/pgvector:pg16`) chạy bằng **Docker Compose**
* **Backend:** Spring Boot 4.1.2, Java 21 (LTS, `maven-enforcer-plugin` chặn JDK khác 21), Spring Data JPA
* **Quản lý phiên bản CSDL:** Flyway (migration tự chạy khi ứng dụng khởi động)
* **Xác thực:** Spring Security + JWT ký HS256, dùng module OAuth2 Resource Server của Spring (không thêm thư viện JWT riêng)
* **Tài liệu API:** springdoc-openapi (Swagger UI), chỉ bật khi chạy profile `dev`
* **Frontend:** React 19, TypeScript, Vite 8, Tailwind 4, shadcn/ui; React Router 8 và TanStack Query 5 (đã cài, sẽ nối vào giao diện ở bước sau); kiểu dữ liệu API sinh bằng `openapi-typescript`
* **Bản chạy thật:** một cổng, Spring Boot trả luôn giao diện React; đóng gói bằng `Dockerfile` nhiều tầng (Node 24.11.0, JDK 21, JRE 21)
* **Quản trị CSDL (tùy chọn):** pgAdmin 4
* **Thiết kế sơ đồ:** dbdiagram.io (DBML) & draw.io

## 🎯 Phạm vi PIS 1.0
* **Có:** Goal → Project → Task (subtask dùng `task.parent_task_id`), Tag, Calendar Event đơn lẻ, Reminder + Telegram một chiều, lịch sử dời hạn, thống kê, Export JSON một chiều.
* **Một tài khoản chủ duy nhất:** không có đăng ký, không lọc `user_id` theo dòng. Bảo vệ bằng JWT và mạng riêng Tailscale.
* **Xóa dữ liệu:** xóa thật (hard delete). Việc bỏ dở chuyển sang trạng thái `CANCELLED`, không dùng `deleted_at`.
* **Đã bỏ khỏi 1.0 (hướng phát triển):** Note (`note`, `note_tag`), Habit (`habit`, `habit_log`), Import (`import_job`).

## 🗺️ Kiến trúc miền nghiệp vụ (Domain Map)
Hệ thống chia thành 2 phân hệ: Quản lý công việc (`core_work`) và Lịch & Nhắc nhở (`calendar_reminder`).

CSDL có hai schema: `core` (10 bảng của PIS 1.0) và `ai` (dành cho các bản sau, hiện chưa có bảng).

## 📊 Sơ đồ quan hệ thực thể (Physical ERD)
Cấu trúc 10 bảng dữ liệu, đầy đủ khóa chính, khóa ngoại, quy tắc xóa (`CASCADE`, `SET NULL`), ràng buộc `CHECK` và chỉ mục:

![Sơ đồ ERD PIS 1.0](./DocumentTestDatabase/ERDdbdiagramPIS.png)

> **Lưu ý:** hình ERD trên được xuất từ bản thiết kế cũ (13 bảng, tên bảng viết hoa như `User`, `TaskTag`...), chưa có `goal` và `task_reschedule_history`, còn có các bảng đã bỏ. Cần xuất lại hình từ `PIS_Logical_ERD.dbml`, rồi xóa ghi chú này.

| Bảng (schema `core`) | Vai trò |
|---|---|
| `app_user` | Tài khoản chủ (một dòng, seed từ `.env`, mật khẩu băm BCrypt); giữ `telegram_chat_id`, `timezone` |
| `goal` | Mục tiêu (tầng cao nhất); có `completed_at`; tiến độ tính bằng Java, không lưu cột |
| `project` | Dự án, thuộc một goal (nullable); có `completed_at`; `ARCHIVED` = cất đi |
| `task` | Công việc; subtask qua `parent_task_id`; có `progress`, `blocked_by_task_id`, `estimated_minutes`, `actual_minutes`, `completed_at`, `cancelled_at`; `project_id` rỗng = Inbox |
| `tag`, `task_tag` | Nhãn và quan hệ nhiều-nhiều với task |
| `task_reschedule_history` | Lịch sử mỗi lần đổi hạn (hạn cũ, hạn mới, lý do, nguồn USER hoặc AI) |
| `calendar_event` | Sự kiện lịch đơn lẻ; `project_id`, `task_id` tùy chọn và độc lập; cả ngày neo nửa đêm theo múi giờ tài khoản (luật E1 đến E8) |
| `reminder` | Nhắc việc (cho task hoặc sự kiện, đúng một trong hai) |
| `notification_log` | Nhật ký thông báo đã gửi |

Quy tắc xóa khóa ngoại (đủ 12 khóa, xem bảng trong `DocumentTestDatabase/SRS_A3-A5_cap_nhat.md`): xóa `goal` thì `project.goal_id` về `NULL`; xóa `project` thì `task.project_id` về `NULL` (task về Inbox) và `calendar_event.project_id` về `NULL`; xóa `task` thì `blocked_by_task_id` và `calendar_event.task_id` của các dòng khác về `NULL`, còn `task_reschedule_history`, `reminder`, `task_tag` và subtask bị xóa theo (`CASCADE`); xóa `tag` thì gỡ khỏi mọi task; xóa `calendar_event` thì xóa nhắc việc của nó; xóa `reminder` thì `notification_log.reminder_id` về `NULL` (nhật ký vẫn giữ). **Luật nghiệp vụ** (trạng thái, tiến độ, dời hạn, đóng và mở lại Project, Goal) nằm ở cùng file SRS, mục R1 đến R12; luật của lịch ở mục E1 đến E8.

## 📂 Cấu trúc thư mục
* `backend/`: mã nguồn Spring Boot (gói gốc `dh13c4.minhduc.backend`, chia gói theo tính năng).
  * `auth/`: đăng nhập (`AuthController`, `TokenService`, `AdminSeeder`, `LoginRequest`, `LoginResponse`).
  * `user/`: entity `AppUser` (có `timezone`, chỉ đọc), `AppUserRepository`, `AccountTimeZone` (múi giờ tài khoản đang đăng nhập).
  * `event/`: Calendar Event (`CalendarEvent`, `EventService`, `EventController`, `EventRequest`, `EventResponse`, các `Agenda*Response`), `EventTimes` (nơi **duy nhất** quy đổi giờ địa phương và trải sự kiện ra từng ngày, lớp thuần).
  * `tag/`: CRUD Tag (`Tag`, `TagRepository`, `TagService`, `TagController`, `TagRequest`, `TagResponse`).
  * `goal/`, `project/`: CRUD Goal và Project, có hành động trạng thái (`complete`, `archive`, `restore`, `reopen`) và tiến độ.
  * `task/`: CRUD Task (`Task`, `TaskService`, `TaskController`, các `Task*Request`/`TaskResponse`), `TaskStateRules` (luật status/progress của task lá và cách suy task cha, lớp thuần), `ProgressCalculator` (công thức tiến độ Goal/Project/task cha, lớp thuần), `ProgressService`.
  * `work/`: `WorkStatus` và `WorkStatusRules` (luật chuyển trạng thái Goal, Project, lớp thuần); `common/TimeConfig.java`: bean `Clock` dùng chung.
  * `security/SecurityConfig.java`: mã hóa mật khẩu, khóa và bộ ký/kiểm JWT, quy tắc truy cập.
  * `web/SpaWebConfig.java`: bản một cổng, trả file giao diện trong `static/` của jar, đường của giao diện không có file thì trả `index.html`, đặt bộ nhớ đệm (xem mục [Bản chạy một cổng](#bản-chạy-một-cổng-docker)).
  * `docs/OpenApiConfig.java`: thông tin tài liệu API và nút Authorize (bearer JWT) của Swagger UI.
  * `backend/src/main/resources/application-dev.properties`: chỉ nạp ở profile `dev`, bật tài liệu API.
  * `backend/src/main/resources/application.properties`: cấu hình datasource, Flyway, xác thực.
  * `backend/src/main/resources/db/migration/`: **nguồn chuẩn** của cấu trúc CSDL. `V1__init.sql` (10 bảng, khóa ngoại, chỉ mục, `CHECK`), `V2__task_state_guards.sql` (`task.cancelled_at` và `CHECK` nối trạng thái với mốc thời gian), `V3__goal_project_completed_at.sql` (`completed_at` của Goal và Project), `V4__reschedule_history_changed.sql` (không ghi dòng dời hạn không đổi gì), `V5__calendar_event_all_day_check.sql` (sự kiện cả ngày dài ít nhất một ngày).
* `frontend/`: giao diện React (Vite, TypeScript, Tailwind, shadcn).
  * `vite.config.ts`: cấu hình Vite, gồm proxy `/api` sang backend khi chạy dev.
  * `src/lib/api/schema.d.ts`: kiểu dữ liệu API **do máy sinh** (`npm run gen:api`), không sửa tay.
  * `src/lib/api/client.ts`, `errors.ts`: lớp gọi API (gắn token, xử lý 401) và dịch lỗi sang thông báo.
  * `src/lib/auth/token-store.ts`: giữ JWT trong `localStorage` (khóa `pis.accessToken`).
  * `src/features/auth/`, `src/features/tag/`, `src/features/goal/`, `src/features/project/`, `src/features/task/`, `src/features/event/`: trang đăng nhập, Tag, Goal, Project, Task, Lịch, chia thư mục theo tính năng giống backend; `src/features/work/` chứa phần dùng chung của Goal và Project (biểu mẫu, nhãn trạng thái, thanh tiến độ, nhóm nút hành động, làm mới chéo ba danh sách); `src/components/layout/app-layout.tsx` là khung chung có điều hướng và nút Đăng xuất.
* `db/init/01-init-schemas.sql`: Docker chạy một lần khi tạo volume mới, để tạo schema `core`, `ai` và extension `vector`; `db/init/02-create-test-db.sql` tạo database riêng cho test `pis_test` (cùng cấu trúc khởi tạo).
* `docker-compose.yaml`: dựng PostgreSQL (container `pis_postgres`, cổng máy chủ `5433`).
* `Dockerfile`, `.dockerignore`: đóng gói bản chạy một cổng (giao diện nằm trong jar); `.dockerignore` chặn `.env` ở mọi cấp thư mục.
* `deploy/`: phát hành lên máy chủ (xem mục [Phát hành lên máy chủ](#phát-hành-lên-máy-chủ)). `docker-compose.prod.yml` (compose bản thật), `release.ps1` (chạy trên laptop hoặc PC), `remote-release.sh` (chạy trên máy chủ, do `release.ps1` chép lên và gọi).
* `.gitattributes`: file `.sh` luôn xuống dòng LF (CRLF làm bash trên Linux báo lỗi).
* `.env.example`: mẫu biến môi trường; sao chép thành `.env` (file `.env` không được commit).
* `DocumentTestDatabase/`: tài liệu thiết kế.
  * `PIS_Logical_ERD.dbml`: mã nguồn sơ đồ DBML dùng trên dbdiagram.io (khớp các migration V1 đến V5).
  * `SRS_A3-A5_cap_nhat.md`: bản chữ cập nhật SRS (A2 đến A5): quy tắc xóa đủ 12 khóa ngoại, Inbox, luật trạng thái, tiến độ, dời hạn (R1 đến R12) để dán vào `PIS.docx` và file xlsx.
  * `Init.sql`: bản SQL xuất ban đầu từ dbdiagram.io (thiết kế cũ, 13 bảng, tên bảng viết hoa, chưa tách schema). Đã ghi chú lỗi thời ở đầu file; chỉ để tham khảo, **không chạy tay**.

## 🚀 Hướng dẫn dựng Database và chạy backend
Các lệnh dưới đây dùng PowerShell trên Windows. Cần cài sẵn Docker Desktop và JDK 21.

1. **Tạo file `.env`** ở thư mục gốc dự án:
   ```powershell
   Copy-Item .env.example .env
   ```
   Mở `.env` và đặt `POSTGRES_PASSWORD` (thay giá trị mẫu). `POSTGRES_DB` và `POSTGRES_USER` có thể giữ nguyên. Hai biến tùy chọn `POSTGRES_HOST`, `POSTGRES_PORT` mặc định là `localhost` và `5433`. Đặt thêm ba biến xác thực `APP_ADMIN_USERNAME`, `APP_ADMIN_PASSWORD`, `APP_JWT_SECRET` (xem mục [Xác thực](#xác-thực)); backend không khởi động nếu hai biến đầu để trống.
2. **Dựng PostgreSQL** ở thư mục gốc dự án:
   ```powershell
   docker compose up -d
   docker ps
   ```
   Đợi container `pis_postgres` hiện `(healthy)`. Lần đầu tiên, Docker tự tạo database `pis_db`, schema `core`, `ai` và extension `vector`.
3. **Chạy backend** (Flyway tự chạy các migration `V1` đến `V5` khi khởi động; nếu CSDL đã có dữ liệu thì xem mục [Áp dụng migration có CHECK mới](#áp-dụng-migration-có-check-mới) trước):
   ```powershell
   cd backend
   .\mvnw.cmd spring-boot:run
   ```
   Hoặc chạy kiểm thử, xem mục [Chạy kiểm thử](#chạy-kiểm-thử).
4. **Kiểm tra kết quả:**
   ```powershell
   docker exec -it pis_postgres psql -U pis_user -d pis_db -c "\dt core.*"
   ```
   Phải thấy 11 dòng: 10 bảng của PIS 1.0 và bảng lịch sử `flyway_schema_history`. Đổi `pis_user` và `pis_db` nếu bạn đã đặt tên khác trong `.env`.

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
4. Không có profile `dev` (bản thật): tài liệu API và `/actuator/**` vẫn cần token.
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
| `POST` | `/` | 201, task mới luôn TODO và progress 0; `dueAt` chỉ đặt được lúc tạo. 400 nếu dữ liệu sai (tiêu đề rỗng hoặc quá 255 ký tự, số phút âm, tag/project/cha không tồn tại); 409 nếu tạo việc mở trong khối đã đóng hoặc subtask của subtask |
| `PUT` | `/{id}` | 200. Sửa nội dung, tag (thay toàn bộ), đổi Project, cha hoặc task chặn (`blockedByTaskId`, bỏ trống là gỡ chặn); **không** có `status`, `progress`, `dueAt` |
| `PUT` | `/{id}/progress` | 200. Đặt 0 đến 100 cho task lá (R3) |
| `PUT` | `/{id}/status` | 200. Đặt `TODO`, `IN_PROGRESS` hoặc `DONE` cho task lá |
| `POST` | `/{id}/reopen` | 200. Mở lại task DONE hoặc CANCELLED (task lá về TODO, 0) |
| `POST` | `/{id}/cancel` | 200. Hủy task đang mở (task DONE trả 409, phải Mở lại trước). Task cha hủy luôn các subtask đang mở với cùng một `cancelledAt`; subtask DONE giữ nguyên (R6) |
| `PUT` | `/{id}/due-at` | 200. Đổi hạn, **đường duy nhất** đổi `dueAt` sau lúc tạo: ghi một dòng lịch sử cùng transaction (kể cả đặt hạn lần đầu và bỏ hạn); `dueAt` rỗng là bỏ hạn; `reason` tùy chọn tối đa 255 ký tự; hạn không đổi thì không ghi gì |
| `GET` | `/{id}/reschedules` | 200, lịch sử dời hạn, mới nhất trước (`oldDueAt` vắng mặt = lần đặt đầu, `newDueAt` vắng mặt = bỏ hạn) |
| `DELETE` | `/{id}` | 204. Xóa luôn subtask, nhắc việc, liên kết Tag, lịch sử dời hạn; tính lại task cha nếu là subtask |

Ghi chú hành vi: task có subtask khác CANCELLED thì `hasEligibleSubtasks = true` và status, progress do subtask quyết định (đặt tay trả 409); subtask chỉ một cấp và luôn cùng Project với cha; việc mở không đưa được vào khối đã đóng (Project COMPLETED/ARCHIVED, Goal đã đóng, task cha CANCELLED) và việc đã đóng không mở lại được trong khối đó (409). Hủy là đóng việc nên được phép cả trong khối đã đóng.

**Chặn lẫn nhau** (`blockedByTaskId`): mỗi task bị chặn bởi tối đa một task, nhiều task có thể cùng chờ một task, được chặn xuyên Project và Inbox. `blocked = true` chỉ là **cờ hiển thị** tính khi đọc (task đang mở và task chặn còn mở), không ép buộc trạng thái. Backend từ chối (409) khi tạo vòng chờ nhau (vòng thẳng, vòng dài, vòng ngầm qua quan hệ cha chờ các con) và khi task cha và subtask của nó chặn nhau; tự chặn chính mình hoặc task chặn không tồn tại là 400. Xóa task chặn thì DB gỡ chặn cho các task đang chờ (`ON DELETE SET NULL`). Luật nằm ở `task/BlockingRules.java` (lớp thuần).

**Mã lỗi nghiệp vụ (409):** phản hồi có dạng chuẩn RFC 9457 (`type`, `title`, `status`, `detail`) cộng trường **`code`** là một giá trị của `work/ConflictCode.java` (ví dụ `BLOCK_CYCLE`, `PARENT_CHILD_BLOCK`, `SUBTASK_DEPTH`, `HAS_SUBTASKS`, `PARENT_CANCELLED`, `PARENT_DERIVED`, `PROJECT_CLOSED`, `GOAL_CLOSED`, `TASK_CANCELLED`, `NOT_REOPENABLE`, `NOT_CANCELABLE`, `GOAL_HAS_ACTIVE_PROJECTS`, `PROJECT_HAS_OPEN_TASKS`, `INVALID_STATUS`; `CONFLICT` là mặc định). Giao diện đọc `code` để hiển thị đúng lý do (`describeApiError` nhận thêm bảng mã sang thông báo); `detail` chỉ dành cho lập trình viên. Tên mã là hợp đồng API nên đổi tên phải sửa cả giao diện. Lỗi 400, 404, 401 giữ nguyên, giao diện chỉ cần mã trạng thái.

### API Calendar Event
Tất cả endpoint cần token. Luật đầy đủ (E1 đến E8) ở `DocumentTestDatabase/SRS_A3-A5_cap_nhat.md`. **Ngày giờ trong API là giờ địa phương theo `app_user.timezone`** (mặc định `Asia/Ho_Chi_Minh`), không phải UTC và không theo múi giờ trình duyệt; mọi phép quy đổi nằm ở `event/EventTimes.java`.

| Method | Đường dẫn (`/api/events`) | Kết quả |
|---|---|---|
| `GET` | `/` với lọc `taskId` hoặc `projectId` | 200, xếp theo thời điểm bắt đầu |
| `GET` | `/agenda?from=YYYY-MM-DD&to=YYYY-MM-DD` | 200, mỗi ngày một mục (kể cả ngày trống), kèm `timezone` và `today`. `from`, `to` **bao gồm**; bỏ trống là hôm nay đến 30 ngày sau; `to < from` hoặc quá 366 ngày là 400 |
| `GET` | `/{id}` | 200, hoặc 404 |
| `POST` | `/` | 201. Gửi `title`, `allDay`, `startDate`, `endDate` (**bao gồm**) và khi không cả ngày thì `startTime`, `endTime` (`HH:mm`); `description`, `location`, `projectId`, `taskId` tùy chọn. 400 nếu thời gian sai (kết thúc trước bắt đầu, cả ngày mà có giờ, có giờ mà thiếu giờ), Project hoặc task không tồn tại, hoặc Project khác Project của task |
| `PUT` | `/{id}` | 200, thay toàn bộ; cùng luật như `POST` |
| `DELETE` | `/{id}` | 204. Xóa luôn nhắc việc của sự kiện |

Phản hồi của sự kiện có cả giờ địa phương (`startDate` đến `endTime`) và mốc tuyệt đối trong DB (`startAt`, `endAt`, trong đó `endAt` **loại trừ**: cả ngày "20 đến 22" có `endAt` là 00:00 ngày 23 theo giờ địa phương). Ghi chú hành vi: có `taskId` mà `projectId` trống thì máy chủ tự điền Project của task; sau khi lưu, task đổi Project hay bị xóa thì sự kiện vẫn giữ Project đã lưu; xóa task hoặc Project chỉ gỡ liên kết (`SET NULL`); đổi trạng thái task không đổi sự kiện. Trong agenda, sự kiện qua nửa đêm hoặc nhiều ngày hiện ở mỗi ngày nó phủ (`startTime` vắng mặt nếu bắt đầu từ hôm trước, `endTime` vắng mặt nếu kéo sang hôm sau), sự kiện cả ngày nằm đầu ngày.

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
* **Giao diện:** `/login` (đăng nhập bằng tài khoản trong `.env` của backend), `/goals` (Goal: thêm, sửa, xóa, Hoàn thành, Cất đi, Khôi phục, Mở lại, tiến độ), `/projects` (Project: như Goal, thêm bộ lọc và ô chọn Goal), `/tasks` (Task: xem theo Tất cả, Inbox hoặc một Project; subtask thụt vào dưới cha; đặt tiến độ, Xong, Mở lại, **Hủy việc là nút chính**, Đổi hạn kèm lịch sử, Thêm subtask, gắn Tag, chọn task chặn (nhãn "Đang bị chặn bởi ..."); **Xóa vĩnh viễn nằm trong menu "Thêm"** và có xác nhận nói rõ hậu quả, kèm số subtask, số task được mở chặn và số sự kiện trên lịch được giữ lại (tính cả sự kiện của subtask); hộp xóa Project cũng nói số sự kiện giữ lại), `/calendar` (Lịch: danh sách theo ngày; ngày và giờ do máy chủ tính theo múi giờ tài khoản, sự kiện cả ngày đứng đầu, sự kiện qua nửa đêm hiện ở mỗi ngày nó phủ; nút Trước, Hôm nay, Sau; thêm, sửa, xóa sự kiện bằng ô ngày và ô giờ địa phương, ngày kết thúc tính cả ngày đó; gắn task thì Project lấy theo task) và `/tags`; đường dẫn khác chuyển về `/goals`. Mục đã cất ẩn mặc định (có ô tick để hiện); tiến độ vắng mặt hiển thị "Chưa có tiến độ". JWT lưu trong `localStorage`, không dùng refresh cookie. Mọi yêu cầu `/api` tự kèm `Authorization: Bearer ...`; gặp 401 thì xóa token và quay về `/login`.
* **Quy ước hợp đồng API:** trường trả về luôn có thì đánh dấu `@NotNull` (jakarta.validation) ở backend (xem `TagResponse`, `GoalResponse`), nếu không kiểu sinh ra sẽ có dấu `?` và frontend phải kiểm tra thừa. Trường tùy chọn (như `color`) để trống thì không xuất hiện trong JSON.

### Chạy kiểm thử
Test dùng **database riêng `pis_test`** trong cùng container, không bao giờ chạm `pis_db` (dữ liệu dev hoặc dữ liệu thật).
* **Cấu hình:** `backend/src/test/resources/config/application.properties` đè `spring.datasource.url` sang `pis_test` cho mọi test, kể cả khi chạy từ IDE và bất kể profile (không dùng profile `test`, vì `@ActiveProfiles("dev")` của `ApiDocsDevProfileTest` sẽ thay mất profile đó). User và mật khẩu vẫn lấy từ `.env`.
* **Hàng rào:** `support/TestDatabaseGuard.java` hỏi `current_database()` trên kết nối thật ngay khi `DataSource` được tạo, trước Flyway và trước mọi câu ghi; khác `pis_test` thì test dừng ngay, kể cả khi biến môi trường `SPRING_DATASOURCE_URL` đè cấu hình.
* **Tạo `pis_test` một lần** (volume mới thì Docker tự tạo bằng `db/init/02-create-test-db.sql`):
  ```powershell
  docker exec -it pis_postgres psql -U pis_user -d pis_db -c "CREATE DATABASE pis_test;"
  docker exec -it pis_postgres psql -U pis_user -d pis_test -c "CREATE SCHEMA IF NOT EXISTS core; CREATE SCHEMA IF NOT EXISTS ai; CREATE EXTENSION IF NOT EXISTS vector;"
  ```
  Lần test đầu tiên, Flyway tự chạy `V1` đến `V5` trên `pis_test` và `AdminSeeder` tạo tài khoản chủ trong đó. Muốn làm sạch thì `DROP DATABASE pis_test;` rồi tạo lại; việc này không đụng `pis_db`.
* Docker Postgres phải chạy trước khi test (container `pis_postgres` ở trạng thái `healthy`).
* `.env` phải có đủ ba biến xác thực (tên và mật khẩu không được trống). Test đăng nhập dùng chính tên và mật khẩu đó trên `pis_test`.
* `TagControllerTest` chạy trong một transaction của test và tự rollback sau mỗi ca. Test dùng chung hàm đăng nhập ở `src/test/.../support/TestAuth.java`; test controller mới sau này dùng lại nó. `GoalControllerTest` và `ProjectControllerTest` cũng chạy trong transaction và rollback; `ProgressCalculatorTest`, `WorkStatusRulesTest`, `TaskStateRulesTest`, `BlockingRulesTest` và `EventTimesTest` (bộ test biên múi giờ của lịch) là test thuần, không dùng Spring hay CSDL; `TaskControllerTest`, `TaskBlockingControllerTest` và `EventControllerTest` chạy trong transaction và rollback như các test controller khác (hàm gọi API dùng chung ở `support/ApiCalls.java`).
* **Frontend:** `cd frontend; npm test` (Vitest). Test chạy với múi giờ cố ý "khó" `Pacific/Kiritimati` (UTC+14, đặt trong `vite.config.ts`), để hàm ngày nào lỡ dùng múi giờ trình duyệt sẽ lệch ngày và đỏ. `src/features/event/event-values.ts` (kiểm tra và chuyển dữ liệu form sự kiện) cũng có test. `src/lib/local-date.ts` là nơi **duy nhất** ở giao diện cộng trừ ngày (chuỗi `YYYY-MM-DD`, qua `Date.UTC`) và đặt nhãn giờ của lịch; trang lịch không dùng các hàm theo múi giờ trình duyệt trong `lib/format.ts`.
* **Đặc tả chạy được của schema:** `schema/SchemaCheckConstraintsTest` ghi thẳng bằng SQL (không qua service) để chứng minh DB tự từ chối dữ liệu sai: mỗi CHECK và UNIQUE có một ca sai (kiểm mã lỗi PostgreSQL và **tên** ràng buộc) và các dòng hợp lệ ở biên. Một ca đọc danh mục `pg_constraint`: thêm CHECK hoặc UNIQUE mới trong migration mà chưa viết đặc tả thì test đỏ. `schema/ForeignKeyDeleteRulesTest` làm tương tự cho **12 quy tắc `ON DELETE`**: mỗi quy tắc một ca (xóa dòng cha bằng SQL rồi kiểm dòng con bị xóa theo hay chỉ mất liên kết), một ca dây chuyền (xóa task cha kéo theo subtask và nhắc việc của nó, nhật ký gửi vẫn còn), và một ca so kiểu xóa thật của từng khóa ngoại trong danh mục với bản đã chốt.
* **Bản một cổng:** `web/SpaFallbackTest` kiểm đường của giao diện trả `index.html` không cần token, file thiếu trả 404 (không phải `index.html`), `/api/...` không token trả 401 và có token trả 404, phương thức khác `GET` ngoài `/api` trả 401, actuator trả 401, và header bộ nhớ đệm. Giao diện trong test là file mẫu `src/test/resources/static/` (không vào jar thật). `web/ApiPathConventionTest` giữ quy ước mọi controller nằm dưới `/api`.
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
Kết quả đúng: `/` và `/tasks` 200, file thiếu 404, `/api/...` và `/actuator/...` 401. Dùng `GET` (không dùng `curl -I`, vì `HEAD` ngoài `/api` cũng cần token). Mở `http://localhost:8081/tasks`, đăng nhập, chuyển sang `/calendar` rồi F5: trang phải hiện lại bình thường. Trong `--env-file`, dấu nháy quanh giá trị được giữ nguyên, nên `.env` không đặt giá trị trong dấu nháy.

### Phát hành lên máy chủ
Máy chủ là máy ảo Ubuntu (Hyper-V trên máy bàn), vào bằng `ssh pis` qua Tailscale. Máy chủ **không có mã nguồn, không có git, không có khóa đọc kho** (kho riêng tư): image build trên laptop hoặc PC rồi chép sang bằng `scp`, cùng đường với file compose và script. Máy chủ bị xâm nhập cũng không lộ kho.

**Thư mục `~/pis/` trên máy chủ:**

| File | Ai ghi | Nội dung |
|---|---|---|
| `docker-compose.yml` | Script, mỗi lần phát hành | Chép từ `deploy/docker-compose.prod.yml`. **Không sửa tay** trên máy chủ |
| `.env` | Script | Chỉ có `PIS_VERSION=...`; Compose tự đọc, nên mọi lệnh `docker compose` gõ tay đều đúng bản đang chạy |
| `app.env` | **Bạn**, tạo một lần, quyền `600` | Bí mật; script không bao giờ ghi đè. Cả hai service đọc qua `env_file` |
| `init/01-init-schemas.sql` | Script | Tạo schema `core`, `ai`, extension `vector` khi volume còn trống (giống CSDL dev; không có `pis_test`) |
| `backups/` | Script | Bản dump trước mỗi lần phát hành, giữ 10 bản gần nhất |
| `incoming/` | `release.ps1` | File vừa chép lên; image `.tar` bị xóa sau khi nạp |

**Hai quy tắc cứng của `docker-compose.prod.yml`:** Postgres **không** có `ports` (chỉ nối nội bộ trong mạng của compose); app chỉ nghe ở `127.0.0.1:8080` và ra ngoài bằng `tailscale serve` (HTTPS). Cổng Docker mở ra ngoài sẽ vượt qua UFW. Kiểm tra: `sudo ss -ltnp | grep -E ':(5432|8080)\b'` chỉ được có `127.0.0.1:8080`. Giới hạn RAM (máy ảo 4 GB): `db` 512 MB, `app` 1 GB với `-XX:MaxRAMPercentage=70`; log xoay vòng 3 file x 10 MB; `TZ=Asia/Ho_Chi_Minh` cho log. Health check của app gọi `GET /` qua `bash /dev/tcp` (image JRE không chắc có `curl`): Spring Boot chỉ mở cổng web sau khi khởi động xong (kể cả Flyway), nên 200 nghĩa là bản mới đã lên; actuator vẫn khóa token.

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
EOF
chmod 600 app.env
nano app.env    # sửa hai dòng DOI_...
```
Sau lần phát hành đầu: `sudo tailscale serve --bg 8080` (giữ qua khởi động lại), rồi mở `https://pisserver1.<tên-mạng>.ts.net`. Bản thật có CSDL riêng, không chung dữ liệu với bản dev. `POSTGRES_PASSWORD` chỉ có tác dụng lúc tạo volume lần đầu; đổi về sau phải `ALTER USER` trong Postgres.

**Mỗi lần phát hành** (trên laptop hoặc PC, ở thư mục gốc):
```powershell
git tag v0.1.2            # HEAD phải có đúng một tag vX.Y.Z
git push origin v0.1.2
powershell -ExecutionPolicy Bypass -File .\deploy\release.ps1
```
`release.ps1` từ chối chạy nếu HEAD không có tag hoặc phần đưa vào image (`frontend`, `backend`, `deploy`, `db/init`, `Dockerfile`, `.dockerignore`) còn thay đổi chưa commit. Nó chạy `mvnw test`, `npm test`, `npm run lint`, `docker build`, `docker save -o` (không nối ống: PowerShell 5.1 làm hỏng dữ liệu nhị phân), `scp`, rồi `ssh -t pis` chạy `remote-release.sh`. Trên máy chủ, script: kiểm tra `app.env` (quyền 600); **dump CSDL bằng cấu hình cũ** (dump rỗng thì dừng; lần đầu bỏ qua); `docker load`; cài compose, `init/`, `.env` mới; `up -d`; chờ healthy tối đa 3 phút; giữ 3 image `pis` mới nhất. Bạn sẽ được hỏi passphrase SSH ba lần (trừ khi bật `ssh-agent`) và mật khẩu sudo một lần. Chỉ đổi script phát hành cũng cần tag mới (bản vá, ví dụ `v0.1.1`).

**Quay lui** (làm tay; script in sẵn các lệnh này kèm tên bản cũ và file dump khi bản mới không healthy). Chỉ đổi image là chưa đủ nếu migration mới đã chạy, nên đường quay lui thật là image cũ cộng bản dump ngay trước lần phát hành (dữ liệu nhập sau thời điểm dump sẽ mất):
```bash
cd ~/pis
sudo docker compose stop app
sudo docker compose cp backups/pre-<ban moi>-<thoi diem>.dump db:/tmp/pis-restore.dump
sudo docker compose exec -T db sh -c 'pg_restore -U "$POSTGRES_USER" -d "$POSTGRES_DB" --clean --if-exists /tmp/pis-restore.dump' < /dev/null
printf 'PIS_VERSION=%s\n' <ban cu> > .env
sudo docker compose up -d
```
Diễn tập khôi phục thật là một phần của bước backup (3.3).

**Bẫy `sudo` trên máy chủ:** Ubuntu mới dùng `sudo-rs`, chạy lệnh trong terminal giả (pty). **Không bao giờ cho dữ liệu nhị phân đi qua `sudo`** (`sudo docker compose exec ... > file` hoặc `< file`): lệnh có thể treo hoặc hỏng dữ liệu. Ghi file bên trong container rồi `sudo docker compose cp` ra (hoặc vào), và thêm `< /dev/null` cho mọi `exec` không cần bàn phím. Kiểm tra một bản dump đọc được:
```bash
cd ~/pis
sudo docker compose cp backups/<file>.dump db:/tmp/check.dump
sudo docker compose exec -T db pg_restore --list /tmp/check.dump < /dev/null | head -15
sudo docker compose exec -T db rm -f /tmp/check.dump < /dev/null
```

### Làm lại CSDL từ đầu
```powershell
docker compose down -v
docker compose up -d
```
Lệnh `down -v` **xóa toàn bộ dữ liệu** trong volume `pis_pgdata`, gồm cả `pis_db` và `pis_test`. Chỉ dùng khi không cần giữ dữ liệu. Sau khi dựng lại, Docker tạo lại cả hai database; bảng `app_user` trống và lần khởi động backend kế tiếp tự tạo lại tài khoản chủ từ `.env`.

### Áp dụng migration có CHECK mới
V2, V3, V4 và V5 thêm ràng buộc `CHECK`. `ADD CONSTRAINT` sẽ báo lỗi (và backend không khởi động) nếu dữ liệu cũ vi phạm. Migration **không điền tạm** mốc thời gian cho dòng cũ, vì điền theo đoán là bịa ra dữ liệu hành vi. Trước lần chạy backend đầu tiên có các file này, kiểm tra bốn con số:
```powershell
docker exec -it pis_postgres psql -U pis_user -d pis_db -c "select (select count(*) from core.task) as task, (select count(*) from core.goal where status = 'COMPLETED') as goal_completed, (select count(*) from core.project where status = 'COMPLETED') as project_completed, (select count(*) from core.task_reschedule_history) as reschedule;"
```
Cả bốn phải bằng 0. Nếu khác 0, xem từng dòng và sửa hoặc xóa thủ công trước. Riêng `V5` (sự kiện cả ngày dài ít nhất một ngày), CSDL đã chạy tới V4 chỉ cần kiểm số dòng vi phạm bằng 0:
```powershell
docker exec -it pis_postgres psql -U pis_user -d pis_db -c "select count(*) as all_day_too_short from core.calendar_event where is_all_day and end_at <= start_at;"
```
Sau khi backend chạy, xác nhận:
```powershell
docker exec -it pis_postgres psql -U pis_user -d pis_db -c "select version, description, success from core.flyway_schema_history order by installed_rank;"
```
Phải thấy năm dòng (1 đến 5), cột `success` đều là `t`.

### Quy tắc khi thay đổi CSDL
* `V1__init.sql` đã được làm lại một lần (từ 13 bảng xuống 10 bảng) khi chưa có dữ liệu thật. Từ khi có dữ liệu cần giữ thì **không sửa V1 nữa**, vì Flyway lưu checksum và sẽ báo lỗi `Migration checksum mismatch`.
* Mọi thay đổi mới (thêm cột, thêm bảng...) viết thành file migration mới trong cùng thư mục: `V2__...sql`, `V3__...sql`... (tên theo dạng `V<số>__<mô_tả>.sql`, **hai** dấu gạch dưới). Mỗi migration làm một việc.
* Các giá trị trong `CHECK ... IN (...)` phải khớp từng chữ với enum trong mã Java.
* Thứ tự đồng bộ khi đổi thiết kế: SRS/Entities → Conceptual ERD → `PIS_Logical_ERD.dbml` → `V1__init.sql` hoặc migration mới → README và ERD png.

## 📝 Việc để sau (backlog)
Các việc đã nhận ra nhưng chủ ý chưa làm, ghi lại để không bị bỏ sót:
* **Giờ của Task theo múi giờ tài khoản.** Trang Task đang đổi và hiển thị `dueAt` theo múi giờ **trình duyệt** (`lib/format.ts`). Hiện chưa sai vì trình duyệt và tài khoản cùng giờ Việt Nam, nhưng nên chuyển sang múi giờ tài khoản cho thống nhất với lịch.
* **Tag trùng tên chỉ khác hoa thường** (ví dụ "học" và "Học"): tên Tag hiện phân biệt hoa thường. Muốn coi là một thì cần migration chỉ mục duy nhất trên `lower(name)`, sau khi gộp hoặc xóa các Tag trùng.
* **"Hủy N việc còn mở rồi hoàn thành" cho Project:** cần một thao tác nguyên tử ở backend.
* **Swagger chưa ghi tài liệu phản hồi 409** (`ProblemDetail` kèm `code`): thêm `@ResponseStatus(HttpStatus.CONFLICT)` vào `ApiExceptionHandler` nếu muốn có kiểu trong `schema.d.ts`.
* **Hộp xóa sự kiện nói đúng số nhắc việc bị xóa theo** (luật R12): hiện ghi chung "nhắc việc (nếu có)" vì chưa có API nhắc việc để đếm; làm cùng bước 5.2. Hai hộp xóa task và Project cũng nên nói số nhắc việc khi đó.
* **Lịch:** lưới tháng, hiển thị hạn của Task trong lịch, phát hiện trùng giờ; chuyển sang cột `DATE` cho sự kiện cả ngày khi gặp điều kiện ở luật E7.
* **Tài liệu tự cập nhật tay:** dán `SRS_A3-A5_cap_nhat.md` (kể cả mục E1 đến E8) vào `PIS.docx` và file xlsx; cập nhật `PIS_Entities_Attributes.xlsx`; xuất lại ảnh ERD từ DBML.
