# 🗂️ PIS 1.0 - Personal Intelligence System

Hệ thống quản lý thông tin cá nhân, công việc, thói quen và lịch trình tích hợp trợ lý AI.

## 🛠️ Công nghệ & Công cụ
* **Hệ quản trị CSDL:** PostgreSQL 16 (image `pgvector/pgvector:pg16`) chạy bằng **Docker Compose**
* **Backend:** Spring Boot 4.1.2, Java 21, Spring Data JPA
* **Quản lý phiên bản CSDL:** Flyway (migration tự chạy khi ứng dụng khởi động)
* **Quản trị CSDL (tùy chọn):** pgAdmin 4
* **Thiết kế sơ đồ:** dbdiagram.io (DBML) & draw.io

## 🗺️ Kiến trúc miền nghiệp vụ (Domain Map)
Hệ thống được chia thành 4 phân hệ cốt lõi: Quản lý công việc (`core_work`), Lịch & Nhắc nhở (`calendar_reminder`), Theo dõi thói quen (`habit_tracking`) và Nhật ký hệ thống (`system_log`).

CSDL có hai schema: `core` (13 bảng của PIS 1.0) và `ai` (dành cho các bản sau, hiện chưa có bảng).

## 📊 Sơ đồ quan hệ thực thể (Physical ERD)
Cấu trúc 13 bảng dữ liệu đạt chuẩn 3NF, đầy đủ khóa chính, khóa ngoại, quy tắc xóa (`CASCADE`, `SET NULL`), ràng buộc `CHECK` và chỉ mục tối ưu truy vấn:

![Sơ đồ ERD PIS 1.0](./DocumentTestDatabase/ERDdbdiagramPIS.png)

> **Lưu ý:** hình ERD trên được xuất từ bản thiết kế cũ, còn dùng tên bảng viết hoa (`User`, `TaskTag`...). Tên bảng thật trong CSDL là `snake_case` (bảng đối chiếu bên dưới). Cần xuất lại hình từ `PIS_Logical_ERD.dbml`, rồi xóa ghi chú này.

| Tên trong hình ERD cũ | Tên bảng thật (schema `core`) |
|---|---|
| `User` | `app_user` |
| `Project` | `project` |
| `Task` | `task` |
| `Tag` | `tag` |
| `TaskTag` | `task_tag` |
| `Note` | `note` |
| `NoteTag` | `note_tag` |
| `CalendarEvent` | `calendar_event` |
| `Reminder` | `reminder` |
| `Habit` | `habit` |
| `HabitLog` | `habit_log` |
| `ImportJob` | `import_job` |
| `NotificationLog` | `notification_log` |

## 📂 Cấu trúc thư mục
* `backend/`: mã nguồn Spring Boot.
  * `backend/src/main/resources/application.properties`: cấu hình datasource, Flyway.
  * `backend/src/main/resources/db/migration/V1__init.sql`: **nguồn chuẩn** của cấu trúc CSDL (13 bảng, khóa ngoại, chỉ mục, `CHECK`).
* `db/init/01-init-schemas.sql`: Docker chạy một lần khi tạo volume mới, để tạo schema `core`, `ai` và extension `vector`.
* `docker-compose.yaml`: dựng PostgreSQL (container `pis_postgres`, cổng máy chủ `5433`).
* `.env.example`: mẫu biến môi trường; sao chép thành `.env` (file `.env` không được commit).
* `DocumentTestDatabase/`: tài liệu thiết kế.
  * `PIS_Logical_ERD.dbml`: mã nguồn sơ đồ DBML dùng trên dbdiagram.io.
  * `Init.sql`: bản SQL xuất ban đầu từ dbdiagram.io (tên bảng viết hoa, chưa tách schema, chưa có `CHECK` thật). Chỉ để tham khảo, **không chạy tay**.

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
   Phải thấy 14 dòng: 13 bảng của PIS 1.0 và bảng lịch sử `flyway_schema_history`. Đổi `pis_user` và `pis_db` nếu bạn đã đặt tên khác trong `.env`.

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
* `V1__init.sql` đã chạy trên một CSDL nào cần giữ dữ liệu thì **không sửa nữa**, vì Flyway lưu checksum và sẽ báo lỗi `Migration checksum mismatch`.
* Mọi thay đổi mới (thêm cột, thêm bảng...) viết thành file migration mới trong cùng thư mục: `V2__...sql`, `V3__...sql`... (tên theo dạng `V<số>__<mô_tả>.sql`, **hai** dấu gạch dưới).
* Các giá trị trong `CHECK ... IN (...)` phải khớp từng chữ với enum trong mã Java.
