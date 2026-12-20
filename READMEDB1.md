# 🗂️ PIS 1.0 - Personal Intelligence System (Database Design)

Hệ thống quản lý thông tin cá nhân, công việc, thói quen và lịch trình tích hợp trợ lý AI.

## 🛠️ Công nghệ & Công cụ
* **Hệ quản trị CSDL:** PostgreSQL 16
* **Quản trị & Triển khai:** pgAdmin 4
* **Thiết kế sơ đồ:** dbdiagram.io (DBML) & draw.io

## 🗺️ Kiến trúc miền nghiệp vụ (Domain Map)
Hệ thống được chia thành 4 phân hệ cốt lõi: Quản lý công việc (`core_work`), Lịch & Nhắc nhở (`calendar_reminder`), Theo dõi thói quen (`habit_tracking`) và Nhật ký hệ thống (`system_log`).

## 📊 Sơ đồ quan hệ thực thể (Physical ERD)g
Dưới đây là cấu trúc 13 bảng dữ liệu đạt chuẩn 3NF, đầy đủ khóa chính, khóa ngoại, quy tắc xóa (`CASCADE`, `SET NULL`) và chỉ mục tối ưu truy vấn:

![Sơ đồ ERD PIS 1.0](./DocumentTestDatabase/erd-diagram.png)

## 📂 Cấu trúc thư mục
* `DocumentTestDatabase/schema.dbml`: Mã nguồn thiết kế chuẩn DBML dùng trên dbdiagram.io.
* `DocumentTestDatabase/init.sql`: Mã lệnh SQL khởi tạo bảng trên PostgreSQL 18.

## 🚀 Hướng dẫn dựng Database
1. Mở **pgAdmin 4** và kết nối tới máy chủ **PostgreSQL 18**.
2. Tạo một Database mới tên là `pis_db`.
3. Mở công cụ **Query Tool**, nạp tệp `init.sql` và nhấn **Execute (F5)** để tạo toàn bộ bảng.
