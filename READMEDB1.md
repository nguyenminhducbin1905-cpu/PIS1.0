# 🗂️ PIS - Thiết kế cơ sở dữ liệu

Bản tóm tắt riêng cho phần cơ sở dữ liệu, khớp migration V13 (1/1/2027). Vai trò từng bảng, cách dựng và cách chạy: xem [README.md](./README.md).

## 🛠️ Công nghệ
* **Hệ quản trị CSDL:** PostgreSQL 16 kèm pgvector, chạy bằng Docker Compose
* **Quản lý phiên bản CSDL:** Flyway, tự chạy khi backend khởi động
* **Thiết kế sơ đồ:** dbdiagram.io (DBML) & draw.io

## 🗺️ Các nhóm bảng
15 bảng, 129 cột, 18 khóa ngoại, chia thành 4 nhóm:

| Nhóm | Schema | Bảng |
|---|---|---|
| Quản lý công việc (`core_work`) | `core` | `app_user`, `goal`, `project`, `task`, `task_reschedule_history`, `tag`, `task_tag` |
| Lịch & Nhắc nhở (`calendar_reminder`) | `core` | `calendar_event`, `reminder`, `notification_log` |
| Trợ lý AI (`ai_assistant`) | `ai` | `ai_log`, `memory`, `embedding`, `claude_request` |
| Chủ động (`proactive`) | `core` | `suggestion` |

## 📊 Sơ đồ quan hệ thực thể (Physical ERD)
![Sơ đồ ERD của PIS](./DocumentTestDatabase/ERDdbdiagramPIS.png)

Hình khớp V12, chưa có bảng `suggestion` của V13.

## 📂 Tài liệu
* `backend/src/main/resources/db/migration/`: **nguồn chuẩn** của cấu trúc CSDL (V1 đến V13).
* `DocumentTestDatabase/PIS_Logical_ERD.dbml`: mã nguồn sơ đồ, mở bằng dbdiagram.io.
* `DocumentTestDatabase/PIS_Conceptual_ERD.drawio`: ERD khái niệm.
* `DocumentTestDatabase/PIS_Entities_Attributes.xlsx`: từng thực thể, thuộc tính và quan hệ.
* `DocumentTestDatabase/SRS_A3-A5_cap_nhat.md`: luật nghiệp vụ và quy tắc xóa của từng khóa ngoại.

## 🚀 Dựng CSDL
Không chạy file SQL nào bằng tay. Docker tạo database, còn Flyway tạo bảng khi backend khởi động. Các bước ở [README.md](./README.md#-hướng-dẫn-dựng-database-và-chạy-backend).
