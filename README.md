# 🗂️ PIS 1.0 - Personal Intelligence System

Hệ thống quản lý mục tiêu, dự án, công việc và lịch trình cá nhân (PIS 1.0, chưa có AI). Các bản sau (2.0, 3.0) thêm trợ lý AI và AI chủ động.

## 🛠️ Công nghệ & Công cụ
* **Hệ quản trị CSDL:** PostgreSQL 16 (image `pgvector/pgvector:pg16`) chạy bằng **Docker Compose**
* **Backend:** Spring Boot 4.1.2, Java 21, Spring Data JPA
* **Quản lý phiên bản CSDL:** Flyway (migration tự chạy khi ứng dụng khởi động)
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
| `app_user` | Tài khoản chủ (một dòng, seed từ `.env`); giữ `telegram_chat_id`, `timezone` |
| `goal` | Mục tiêu (tầng cao nhất) |
| `project` | Dự án, thuộc một goal (nullable) |
| `task` | Công việc; subtask qua `parent_task_id`; có `progress`, `blocked_by_task_id`, `estimated_minutes`, `actual_minutes` |
| `tag`, `task_tag` | Nhãn và quan hệ nhiều-nhiều với task |
| `task_reschedule_history` | Lịch sử mỗi lần đổi hạn (hạn cũ, hạn mới, lý do, nguồn USER hoặc AI) |
| `calendar_event` | Sự kiện lịch; `task_id` (nullable) để gán task vào khung giờ |
| `reminder` | Nhắc việc (cho task hoặc sự kiện, đúng một trong hai) |
| `notification_log` | Nhật ký thông báo đã gửi |

Quy tắc xóa khóa ngoại: xóa `goal` thì `project.goal_id` về `NULL`; xóa `task` thì `blocked_by_task_id` và `calendar_event.task_id` của các dòng khác về `NULL`, còn `task_reschedule_history`, `reminder`, `task_tag` và subtask bị xóa theo (`CASCADE`).

## 📂 Cấu trúc thư mục
* `backend/`: mã nguồn Spring Boot.
  * `backend/src/main/resources/application.properties`: cấu hình datasource, Flyway.
  * `backend/src/main/resources/db/migration/V1__init.sql`: **nguồn chuẩn** của cấu trúc CSDL (10 bảng, khóa ngoại, chỉ mục, `CHECK`).
* `frontend/`: giao diện React (Vite, TypeScript, Tailwind, shadcn).
* `db/init/01-init-schemas.sql`: Docker chạy một lần khi tạo volume mới, để tạo schema `core`, `ai` và extension `vector`.
* `docker-compose.yaml`: dựng PostgreSQL (container `pis_postgres`, cổng máy chủ `5433`).
* `.env.example`: mẫu biến môi trường; sao chép thành `.env` (file `.env` không được commit).
* `DocumentTestDatabase/`: tài liệu thiết kế.
  * `PIS_Logical_ERD.dbml`: mã nguồn sơ đồ DBML dùng trên dbdiagram.io (khớp `V1__init.sql`).
  * `Init.sql`: bản SQL xuất ban đầu từ dbdiagram.io (thiết kế cũ, 13 bảng, tên bảng viết hoa, chưa tách schema). Chỉ để tham khảo, **không chạy tay**.

## 🚀 Hướng dẫn dựng Database và chạy backend
Các lệnh dưới đây dùng PowerShell trên Windows. Cần cài sẵn Docker Desktop và JDK 21.

1. **Tạo file `.env`** ở thư mục gốc dự án:
   ```powershell
   Copy-Item .env.example .env
   ```
   Mở `.env` và đặt `POSTGRES_PASSWORD` (thay giá trị mẫu). `POSTGRES_DB` và `POSTGRES_USER` có thể giữ nguyên. Hai biến tùy chọn `POSTGRES_HOST`, `POSTGRES_PORT` mặc định là `localhost` và `5433`.
2. **Dựng PostgreSQL** ở thư mục gốc dự án:
   ```powershell
   docker compose up -d
   docker ps
   ```
   Đợi container `pis_postgres` hiện `(healthy)`. Lần đầu tiên, Docker tự tạo database `pis_db`, schema `core`, `ai` và extension `vector`.
3. **Chạy backend** (Flyway tự chạy `V1__init.sql` khi khởi động):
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

### Chạy kiểm thử
Test `contextLoads` khởi động cả ứng dụng, nên dùng chính PostgreSQL ở trên (cùng `.env`), chưa có CSDL riêng cho test.
* Docker Postgres phải chạy trước khi test (container `pis_postgres` ở trạng thái `healthy`).
* Chạy lệnh trong thư mục `backend/` (nơi có `pom.xml`) để ứng dụng tìm thấy `../.env`.
* Lệnh test:
  ```powershell
  cd backend
  .\mvnw.cmd test
  ```

### Làm lại CSDL từ đầu
```powershell
docker compose down -v
docker compose up -d
```
Lệnh `down -v` **xóa toàn bộ dữ liệu** trong volume `pis_pgdata`. Chỉ dùng khi không cần giữ dữ liệu.

### Quy tắc khi thay đổi CSDL
* `V1__init.sql` đã được làm lại một lần (từ 13 bảng xuống 10 bảng) khi chưa có dữ liệu thật. Từ khi có dữ liệu cần giữ thì **không sửa V1 nữa**, vì Flyway lưu checksum và sẽ báo lỗi `Migration checksum mismatch`.
* Mọi thay đổi mới (thêm cột, thêm bảng...) viết thành file migration mới trong cùng thư mục: `V2__...sql`, `V3__...sql`... (tên theo dạng `V<số>__<mô_tả>.sql`, **hai** dấu gạch dưới). Mỗi migration làm một việc.
* Các giá trị trong `CHECK ... IN (...)` phải khớp từng chữ với enum trong mã Java.
* Thứ tự đồng bộ khi đổi thiết kế: SRS/Entities → Conceptual ERD → `PIS_Logical_ERD.dbml` → `V1__init.sql` hoặc migration mới → README và ERD png.
