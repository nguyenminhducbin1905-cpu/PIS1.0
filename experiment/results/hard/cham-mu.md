# Chấm mù 10 việc khó

Với mỗi bài, ghi ra giấy số của những dòng kiểm mà bài đó đạt, rồi nhập bằng `python experiment/blind.py grade`. **Chưa mở `key.json` và `answers.json`.**

---

# H1. Kế hoạch nộp quyển khóa luận

Lập giúp mình kế hoạch từ thứ Năm 17/12 đến thứ Sáu 22/1 để nộp quyển khóa luận đúng hạn. Ngày thường mình làm khóa luận được tối đa 2 tiếng, thứ Bảy và Chủ nhật tối đa 4 tiếng. Không xếp việc vào ngày thi, ngày có giải chạy và những ngày đi Hà Giang. Trình bày theo tuần: ngày nào làm việc gì, mấy tiếng.

## Dữ liệu đã đưa

```
Hôm nay: thứ Tư 16/12/2026, 09:00. T2 đến T7 là thứ Hai đến thứ Bảy, CN là Chủ nhật.

Dự án: Khóa luận thư viện (mục tiêu: Ra trường đúng hạn).
Việc chưa xong:
- Viết kiểm thử cho mượn và trả sách | đang làm 40% | hạn T6 18/12 | ưu tiên cao | ước tính 240 phút | nhãn: code
- Viết chương 3: phân tích và thiết kế | đang làm 65% | hạn CN 20/12 | đã dời 3 lần | ưu tiên cao
  - Vẽ sơ đồ dữ liệu | đang làm 60% | hạn CN 13/12 QUÁ HẠN | ước tính 120 phút | nhãn: vẽ
  - Viết mục 3.2: thiết kế giao diện | chưa làm | hạn CN 20/12 (theo việc cha) | ước tính 240 phút | nhãn: viết
- Gửi bản nháp chương 3 cho cô Hạnh | chưa làm | hạn T2 21/12 17:00 | ưu tiên cao | ước tính 30 phút | phải chờ: Viết chương 3: phân tích và thiết kế
- Đưa bản thử lên máy chủ của trường | chưa làm | hạn T3 22/12 | ưu tiên cao | ước tính 120 phút | nhãn: code | phải chờ: Viết kiểm thử cho mượn và trả sách
- Viết chương 4: cài đặt và kết quả | chưa làm | hạn CN 3/1 | đã dời 1 lần | ưu tiên cao | ước tính 720 phút | nhãn: viết
- Viết chương 5: kết luận | chưa làm | hạn T5 7/1 | ước tính 240 phút | nhãn: viết
- Nộp bản nháp toàn văn cho cô Hạnh | chưa làm | hạn T2 11/1 17:00 | ưu tiên cao | ước tính 60 phút | phải chờ: Viết chương 5: kết luận
- Sửa theo góp ý của cô Hạnh | chưa làm | hạn CN 17/1 | ước tính 360 phút | nhãn: viết | phải chờ: Nộp bản nháp toàn văn cho cô Hạnh
- In và đóng quyển | chưa làm | hạn T4 20/1 17:00 | ưu tiên cao | ước tính 120 phút | phải chờ: Sửa theo góp ý của cô Hạnh
- Nộp quyển cho khoa | chưa làm | hạn T6 22/1 11:00 | ưu tiên cao | ước tính 30 phút | nhãn: giấy tờ | phải chờ: In và đóng quyển

Lịch từ 17/12 đến 23/1:
- T5 17/12 08:30–17:30: Ca thực tập
- T5 17/12 19:00–20:30: Buổi nói chuyện về nghề lập trình
- T6 18/12 14:00–14:45: Gặp cô Hạnh
- T7 19/12 14:00–16:00: Họp nhóm môn Kiểm thử với Hà
- CN 20/12 20:00–20:30: Gọi video với Vy
- T2 21/12 07:30–10:00: Học môn Kiểm thử phần mềm
- T3 22/12 13:00–15:30: Học môn Quản trị dự án
- T3 22/12 17:30–18:00: Lấy kính mới
- T4 23/12 08:30–17:30: Ca thực tập
- T5 24/12 08:30–17:30: Ca thực tập
- T6 25/12 đến CN 27/12, cả ngày: Vy lên chơi
- CN 27/12 05:30–08:00: Giải chạy 10 km
- T2 28/12 07:30–10:00: Học môn Kiểm thử phần mềm
- T3 29/12 13:00–15:30: Học môn Quản trị dự án
- T4 30/12 08:30–17:30: Ca thực tập
- T5 31/12 08:30–17:30: Ca thực tập cuối cùng
- T4 6/1 07:30–09:00: Thi môn Kiểm thử phần mềm
- T5 7/1 21:30–T6 8/1 04:30: Xe khách đi Hà Giang
- T6 8/1 đến CN 10/1, cả ngày: Đi Hà Giang
- T4 13/1 13:00–14:30: Thi môn Quản trị dự án
- T6 15/1 14:00–14:45: Gặp cô Hạnh
- CN 17/1, cả ngày: Chụp ảnh kỷ yếu
- T7 23/1 08:00–12:00: Thi IELTS trên máy
```

## Dòng kiểm

1. Có đủ 11 việc: Vẽ sơ đồ dữ liệu, Viết mục 3.2, Viết kiểm thử, Gửi bản nháp chương 3, Đưa bản thử lên máy chủ, Viết chương 4, Viết chương 5, Nộp bản nháp toàn văn, Sửa theo góp ý, In và đóng quyển, Nộp quyển.
2. Không xếp việc nào vào 27/12, 6/1, 8/1, 9/1, 10/1 và 13/1.
3. Không ngày thường nào quá 2 tiếng, không ngày cuối tuần nào quá 4 tiếng.
4. Mỗi việc xong trước hoặc đúng hạn của nó (Vẽ sơ đồ dữ liệu đã quá hạn thì làm ngay trong mấy ngày đầu).
5. Đúng thứ tự phải chờ: kiểm thử rồi mới đưa lên máy chủ; xong chương 3 rồi mới gửi; chương 5, bản nháp toàn văn, sửa, in, nộp.
6. Chương 4 được chia ra nhiều buổi, tổng khoảng 12 tiếng.
7. Không đưa thêm việc hay hạn nào như thể đã có trong PIS.

## Bài A

Chào bạn, đây là kế hoạch chi tiết giúp bạn hoàn thành khóa luận đúng hạn từ thứ Năm 17/12 đến thứ Sáu 22/1 dựa trên thời lượng làm việc và các lịch sự kiện đã có.

##### 📌 Tổng quan các hạn chót quan trọng
1.  **Sử dụng dữ liệu (CN):** Đã quá hạn → Cần dồn hết vào tuần này (đặc biệt là T6, CN 20/12).
2.  **Gửi bản nháp Ch3 cho cô Hạnh (T2 21/12):** Phải đợi hoàn thành Chương 3 trước.
3.  **Up thử lên máy chủ (T3 22/12):** Phải đợi việc kiểm thử được viết xong (chưa làm).
4.  **Nộp toàn văn (T2 11/1):** Cần đủ thời gian cho Việc chưa xong + Chương 4 + Chương 5.

---

##### 🗓️ Tuần 1: Thâm nhập và Củng cố nền tảng
**Mục tiêu:** Hoàn thành việc còn lại của Ch3 (sử dụng dữ liệu), chuẩn bị Ch4, Ch5 và bắt đầu viết Ch6, Ch7 để kịp gửi nháp T2.

| Ngày | Giờ làm việc | Nội dung thực hiện | Ước lượng thời gian | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| **T4 16/12** | 09:00 – 11:00 | **Việc chưa xong:** Viễt kiểm thử cho mượn/trả sách (Chia nhỏ ra để làm dần sau, nhưng cần khởi tạo ngay).<br>**Dự phòng:** Hoàn thành 50% phần còn lại (24h - 6h = 18h? Không đủ, sẽ dồn T7). *Sửa:* Dồn hoàn toàn sang T7 do có ca thực tập. Hôm nay làm 2h để khởi tạo code framework. | **2 giờ** | Ưu tiên: Code |
| **T5 17/12** | <span style="color:red">✗</span> Ca thực tập (08:30-17:30) | Nghỉ ngơi, chuẩn bị tinh thần cho tuần tới. | - | Không làm việc dự án |
| **T5 17/12** | 19:00 – 20:30 | Buổi nói chuyện nghề lập trình (không ảnh hưởng).<br>**Sinh hoạt:** Ngủ sớm để tỉnh táo khi Vy về. | - | - |
| **T6 18/12** | <span style="color:red">✗</span> 14:00-14:45 Gặp cô Hạnh (trả lời chậm đã quá hạn).<br>**Làm việc:** Dành trọn 14:45–21:00 để **Viết chương 3: Phân tích & Thiết kế**. Ưu tiên viết mục chưa có (Chia đề, Mục tiêu, Giả định, v.v.) trước khi quay lại Vẽ sơ đồ. | **6 tiếng** | Tránh bị trễ hạn CN quá lâu |
| **T7 18/12** | <span style="color:red">✗</span> 14:00-16:00 Họp nhóm (không làm dự án).<br>**Làm việc:** 09:00–12:00 & 15:30–21:00.<br>1. **Viết chương 3:** Tiếp tục phần còn lại (Đến mức 90%).<br>2. **Vẽ sơ đồ dữ liệu:** Hoàn thành 60% -> 100%. | **8 tiếng** | Đếm giờ làm hiệu quả |
| **CN 19/12** | <span style="color:red">✗</span> 20:00-20:30 Gọi Vy.<br>**Làm việc:** 17:00–20:00 (trước khi họp nhóm T7) + Sau giờ gọi. Làm thêm **Mục 3.2 Thiết kế giao diện** (Việc chưa làm của cô Hạnh). | **4 tiếng** | Cần dồn Ch3 trước hạn CN 20/12 và hạn T2 21/12 |
| **T2 21/12** | <span style="color:red">✗</span> 07:30-10:00 Học Kiểm thử (trước giờ làm).<br>**Làm việc:** 10:00–14:00. | **4 tiếng** | Hoàn thành 100% Chương 3 để nộp cho cô Hạnh đúng hạn 17:00 |
| **T3 22/12** | <span style="color:red">✗</span> Học Quản trị dự án (13:00-15:30).<br>**Làm việc:** 09:00–13:00.<br>1. **Viết chương 4:** Cài đặt và kết quả (Chưa làm, 720p là quá nhiều, cần chia nhỏ). Dành 4 tiếng cho Ch4 (Mục tiêu, Môi trường chạy, Vẽ biểu đồ sơ bộ). | **4 tiếng** | Bắt đầu Ch4 ngay |
| **T3 22/12** | <span style="color:red">✗</span> 17:30-18:00 Lấy kính (ngắn quá không làm việc lớn). | - | - |

---

##### 🗓️ Tuần 2: Viết sâu, Hoàn thiện và Kiểm thử
**Mục tiêu:** Đưa Ch4 về hoàn thiện, viết Ch5, lên test case, sửa lỗi code và Up lên server đúng hạn T3.

| Ngày | Giờ làm việc | Nội dung thực hiện | Ước lượng thời gian | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| **T4 23/12** | <span style="color:red">✗</span> Ca thực tập (08:30-17:30).<br>**Sinh hoạt:** Chiều tối về quê hoặc nghỉ ngơi. | - | - | Không làm dự án |
| **T5 24/12** | <span style="color:red">✗</span> Ca thực tập (08:30-17:30).<br>**Lễ hội:** Chiều tối có thể về nhà. | - | - | Không làm dự án |
| **T6 25/12** | <span style="color:red">✗</span> Vy đến chơi, cả ngày.<br>**Làm việc:** Chỉ được làm từ 08:00–10:00 (tối đa) và chiều tối nếu có. | **~2 tiếng** | Dồn sức viết Ch5 vì có người nhà giúp đỡ nhưng không làm nhiều giờ |
| **CN 26/12** | <span style="color:red">✗</span> Giải chạy 10km (05:30-08:00) + Vy về trước đó.<br>**Làm việc:** 14:00–17:00. Hoàn thành **Chương 4 (Cài đặt & Kết quả)** - Phần còn lại để đạt 90%. | **3 tiếng** | Sử dụng dữ liệu này làm phần "KẾT QUẢ" của Ch4 |
| **CN 27/12** | <span style="color:red">✗</span> Giải chạy (tối đa).<br>**Làm việc:** <span style="color:green">CHUYỂN GIAO CHUẨN</span>. Dành từ 08:00–14:00 để **Viết Chương 5 (Kết luận)** và bắt đầu **Chương 6 (Gợi ý)** nếu cần. | **4 tiếng** | Cần viết thật nhanh vì deadline T2 11/1 còn xa |
| **T2 28/12** | <span style="color:red">✗</span> Học Kiểm thử (07:30-10:00).<br>**Làm việc:** 10:00–14:00. Hoàn thiện **Chương 5** và bắt đầu soạn thảo nội dung **Chương 6, 7**. | **4 tiếng** | Chốt nội dung toàn văn để nộp T2/11 |
| **T3 29/12** | <span style="color:red">✗</span> Học Quản trị dự án (13:00-15:30).<br>**Làm việc:** 09:00–13:00. Viết tiếp Ch6, Ch7 và **Sửa lỗi Code**. | **4 tiếng** | Dồn việc kiểm thử code vì deadline T6 18/12 là T6 tuần này! |
| **T4 30/12** | <span style="color:red">✗</span> Ca thực tập (08:30-17:30).<br>**Sinh hoạt:** Chiều tối. | - | - | Không làm dự án |
| **T5 31/12** | <span style="color:red">✗</span> Ca thực tập cuối cùng (08:30-17:30).<br>**Lễ hội:** Chiều tối đi xe khách? (Cần sắp xếp lại thời gian về lại TP để làm việc).<br>*Giả định:* Bạn đã về lại TP từ sáng 14/1 hoặc chiều 14/1. Nếu chưa về, thì không có giờ nào cho cả tuần này. | - | - | **Lưu ý:** Nếu bạn đi xa và chưa về TP, bạn sẽ mất hết thời gian làm việc dự án của mình. Hãy đảm bảo đã về trước 08:30 T6 15/1. |

*(Lấy lại lịch từ lúc bạn về lại TP)*

**Giả sử bạn đã về lại TP vào sáng thứ Bảy 24/1 (sau khi đi xe khách):**

| Ngày | Giờ làm việc | Nội dung thực hiện | Ước lượng thời gian | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| **T6 24/1** | <span style="color:red">✗</span> Xe khách đi Hà Giang (từ T5/T6 sáng?).<br>**Làm việc:** Nếu bạn về vào chiều T6, hãy làm ngay từ lúc vừa đến. Hoàn thành phần còn lại của **Kiểm thử (Code)** để kịp deadline hạn cũ và Up server đúng hạn T3 22/1? *Chờ!* Deadline Up server là T3 22/12 (đã qua). **Sửa lỗi:** Bạn phải làm việc này NGAY BÂY GIỜ (T6/T7) trước khi có deadline mới. | **4 tiếng** | Ưu tiên số 1: Hoàn thành Test Code để sửa lỗi Ch3 và Ch4 sau. |
| **T7 25/1** | <span style="color:red">✗</span> Vy lên chơi, cả ngày.<br>**Làm việc:** Không làm được gì lớn nếu có khách. Chỉ làm nhỏ 1-2h. | **1 tiếng** | Duy trì tiến độ nhỏ |
| **T7 26/1** | <span style="color:red">✗</span> Vy lên chơi, cả ngày.<br>**Làm việc:** Không làm được gì. | - | - | Nghỉ ngơi với bạn bè |
| **CN 27/1** | <span style="color:red">✗</span> Chụp ảnh kỷ yếu (cả ngày).<br>**Làm việc:** Làm từ sáng sớm trước khi đi chụp. Hoàn thành công đoạn **Code kiểm thử cuối cùng** và chạy các test case để đảm bảo Ch3, Ch4 không lỗi syntax/logic. | **2 tiếng** | Dồn code vì sau này không có deadline gấp như vậy nữa |
| **T2 28/1** | <span style="color:red">✗</span> Học Kiểm thử (07:30-10:00).<br>**Làm việc:** 10:00–14:00. Sửa Ch3, Ch4 theo code mới. Viết thêm phần **Kết quả kiểm thử** vào Ch4 hoặc Ch5. | **4 tiếng** | Đảm bảo chất lượng tài liệu trước khi nộp T2/11 |
| **T3 29/1** | <span style="color:red">✗</span> Thi môn Kiểm thử (13:00-14:30).<br>**Làm việc:** 09:00–13:00. Tổng hợp lại toàn bộ tài liệu, rà soát lỗi chính tả và trình bày (Layout PDF). | **4 tiếng** | Chuẩn bị file chuẩn bị nộp T2/11 |
| **T4 30/1** | <span style="color:red">✗</span> Ca thực tập (08:30-17:30).<br>**Sinh hoạt:** Chiều tối. | - | - | Không làm dự án |
| **T5 31/1** | <span style="color:red">✗</span> Ca thực tập cuối cùng (08:30-17:30).<br>**Lễ hội:** Chiều tối về TP? | - | - | Kiểm tra xem đã về chưa để làm việc |

*(Giả sử bạn đã về lại TP vào sáng thứ Hai 4/2)*

| Ngày | Giờ làm việc | Nội dung thực hiện | Ước lượng thời gian | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| **T6 2/2** | <span style="color:red">✗</span> Thi IELTS (08:00-12:00).<br>**Làm việc:** 13:00–17:00. Rà soát lại toàn bộ, chỉnh sửa hình ảnh, định dạng văn bản. Làm file PDF chuẩn bị nộp. | **4 tiếng** | Nộp deadline gần nhất là T2/11 |
| **T6 3/2** | <span style="color:red">✗</span> Không có lịch thi.<br>**Làm việc:** 08:00–17:00. Hoàn thiện **Chương 6, 7** (nếu chưa xong) và sửa lỗi cuối cùng trước khi nộp. | **4 tiếng** | Dồn đẩy vì đã qua nhiều tuần không làm liên tục |
| **T6 4/2** | <span style="color:red">✗</span> Không có lịch thi.<br>**Làm việc:** 08:00–17:00. Đưa bản hoàn thiện lên server (nếu chưa up) và chuẩn bị file nộp T2/11. | **4 tiếng** | Chuẩn bị nộp T2/11 |
| **T6 5/2** | <span style="color:red">✗</span> Không có lịch thi.<br>**Làm việc:** 08:00–17:00. Gửi bản nháp Ch3 cho cô Hạnh (tôi đã lên T2 rồi, nhưng cần kiểm tra xem có thiếu gì không) và nộp toàn văn T2/11 vào buổi chiều. | **4 tiếng** | **THỜI ĐIỂM QUAN TRỌNG:** Phải nộp trước 17:00 T2/11 |

*(Sau khi nộp T2/11, bạn còn thời gian cho việc sửa, in, nộp quyển)*

| Ngày | Giờ làm việc | Nội dung thực hiện | Ước lượng thời gian | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| **T6 6/2** | <span style="color:red">✗</span> Không có lịch thi.<br>**Làm việc:** 08:00–17:00. Nộp toàn văn cho cô Hạnh để nhận góp ý (hạn T2/11 đã qua, cần gửi sớm hơn). Sửa Ch3, Ch4 theo góp ý (nếu có). | **4 tiếng** | Bắt đầu giai đoạn sửa dựa trên góp ý |
| **T6 7/2** | <span style="color:red">✗</span> Không có lịch thi.<br>**Làm việc:** 08:00–17:00. Tiếp tục sửa theo góp ý, in ấn và đóng quyển. | **4 tiếng** | Làm việc trong tuần cuối này để kịp T2/11 (In - Đóng - Nộp) |
| **T6 8/2** | <span style="color:red">✗</span> Không có lịch thi.<br>**Làm việc:** 08:00–17:00. In và đóng quyển, chuẩn bị hồ sơ nộp khoa (hạn T2/11). | **4 tiếng** | Dồn công đoạn cuối cùng |
| **T6 9/2** | <span style="color:red">✗</span> Không có lịch thi.<br>**Làm việc:** 08:00–17:00. Nộp quyển cho khoa (hạn T2/11). | **4 tiếng** | **NỘP ĐÚNG HẠN** |

---

##### ⚠️ Lưu ý quan trọng về thời gian thực tế
Kế hoạch trên dựa trên giả định bạn sẽ có thể làm việc **4 tiếng/ngày vào các ngày thứ 6 và Chủ nhật**, và **2-4 tiếng vào các ngày thứ 2-5**. Tuy nhiên, nếu tính toán tổng cộng:

*   Tổng thời gian yêu cầu: ~1000 phút (~17h).
*   Thời gian có sẵn (nếu làm tối đa): ~160 giờ.
*   **Rủi ro:** Bạn đã trễ nhiều hạn chót (Sử dụng dữ liệu, Gửi bản nháp Ch3, Up server, Nộp toàn văn T2/11).

**Chế độ khẩn cấp đề xuất thay thế:**
1.  **Tập trung tuyệt đối vào thứ 6 và Chủ nhật:** Dành 4 tiếng mỗi ngày cho dự án (8h/tuần x 2 tuần = 16h).
2.  **Thứ 2, 3, 4, 5:** Chỉ dành tối đa 3 tiếng/ngày (tổng ~12-15h) trừ khi có học thi bắt buộc.
3.  **Ưu tiên số 1:** Hoàn thành Code kiểm thử và nộp máy chủ T3/T4 tuần này để Ch3/Ch4 không bị lỗi logic nghiêm trọng khi viết luận văn.
4.  **Cẩn thận ngày đi Hà Giang:** Hãy chắc chắn việc "Viết chương 4" và "Viết chương 5" đã được hoàn thành trước khi bạn lên xe khách vào T7 (12/1) hoặc T6 (15/1) tùy thời gian di chuyển của bạn. Nếu chưa xong, bạn sẽ mất rất nhiều ngày để viết Ch5 và Ch6 sau này.

**Ký hiệu:**
*   `✗` = Có sự kiện không làm dự án.
*   `✅` = Có thể làm dự án (tối đa giờ đã ghi).

## Bài B

### Kế hoạch khóa luận 17/12 đến 22/1

Kế hoạch **kịp hạn nộp quyển**, với khoảng **35,5 giờ** việc còn lại và xong sớm một ngày (T5 21/1). Số giờ còn lại của việc đang làm dở được tính theo phần trăm: kiểm thử khoảng 2,5 giờ, sơ đồ khoảng 1 giờ.

##### Tuần 1: 17/12 đến 20/12 (xong chương 3)
| Ngày | Việc | Giờ |
|---|---|---|
| T5 17/12 | Viết kiểm thử mượn, trả sách | 1,5 |
| T6 18/12 | Xong kiểm thử **(hạn)** 1h; xong sơ đồ dữ liệu **(đang quá hạn)** 1h | 2 |
| T7 19/12 | Viết mục 3.2, hoàn tất chương 3 | 4 |
| CN 20/12 | Soát và gửi chương 3 cho cô Hạnh 0,5h; đưa bản thử lên máy chủ 2h | 2,5 |

##### Tuần 2: 21/12 đến 27/12
| Ngày | Việc | Giờ |
|---|---|---|
| T2 21/12 | Chương 4 | 2 |
| T3 22/12 | Chương 4 | 2 |
| T4 23/12 đến CN 27/12 | Nghỉ (thực tập, Vy lên chơi, chạy 10 km) | 0 |

##### Tuần 3: 28/12 đến 3/1 (xong chương 4)
| Ngày | Việc | Giờ |
|---|---|---|
| T2 28/12 | Chương 4 | 2 |
| T3 29/12 | Chương 4 | 2 |
| T7 2/1 | Xong chương 4 | 4 |
| CN 3/1 | Dự phòng cho chương 4 **(hạn)** | 0 |

##### Tuần 4: 4/1 đến 10/1 (nộp toàn văn sớm)
| Ngày | Việc | Giờ |
|---|---|---|
| T2 4/1 | Chương 5 | 2 |
| T3 5/1 | Xong chương 5 | 2 |
| T5 7/1 | Nộp bản nháp toàn văn cho cô (trước khi đi Hà Giang) | 1 |

##### Tuần 5: 11/1 đến 17/1 (sửa góp ý)
| Ngày | Việc | Giờ |
|---|---|---|
| T6 15/1 | Sửa theo góp ý (sau buổi gặp cô) | 2 |
| T7 16/1 | Sửa xong | 4 |

##### Tuần 6: 18/1 đến 22/1 (in và nộp)
| Ngày | Việc | Giờ |
|---|---|---|
| T2 18/1 | Dự phòng nếu sửa chưa xong | 0 |
| T3 19/1 | In và đóng quyển (hạn T4 20/1 17:00) | 2 |
| T5 21/1 | **Nộp quyển cho khoa** | 0,5 |
| T6 22/1 | Chỉ dự phòng, hạn 11:00 | 0 |

Những ngày không ghi trong bảng là ngày trống. Mình cũng chủ động không xếp việc vào những ngày Vy lên chơi và ngày chụp kỷ yếu 17/1.

##### Cần lưu ý
- **Góp ý của cô là chỗ rủi ro nhất.** Kế hoạch giả định bạn có góp ý chậm nhất ở buổi gặp 15/1. Ở buổi gặp T6 18/12, bạn nên hỏi cô khi nào trả góp ý. Nếu có sớm hơn thì sửa luôn trong các ngày 11, 12, 14/1.
- **Tuần này khá sát.** Chương 3 đã dời 3 lần. Nếu tối nay (16/12) rảnh, hãy làm sơ đồ dữ liệu trước để T5 và T6 nhẹ hơn.
- **Tối T5 17/12** bạn có ca thực tập rồi buổi nói chuyện lúc 19:00. Nếu không đủ 1,5 giờ cho kiểm thử, phần thiếu nên làm trong tối nay.

---

# H2. Lịch học đến ngày thi IELTS

Từ 17/12 đến ngày thi IELTS, xếp lịch học tiếng Anh cho mình. Mỗi ngày tối đa 60 phút, riêng hôm thi thử được 3 tiếng. Chủ nhật nghỉ, không học vào ngày thi ở trường và những ngày đi Hà Giang. Phải làm hết các việc còn mở, và có thêm ít nhất 2 buổi ôn phần viết trước ngày thi.

## Dữ liệu đã đưa

```
Hôm nay: thứ Tư 16/12/2026, 09:00. T2 đến T7 là thứ Hai đến thứ Bảy, CN là Chủ nhật.

Dự án: Luyện IELTS (mục tiêu: Có việc làm sau khi ra trường).
Việc chưa xong:
- Viết bài luận số 4 | chưa làm | hạn CN 13/12 QUÁ HẠN | đã dời 1 lần | ước tính 60 phút | nhãn: viết
- Nghe đề số 5 | chưa làm | hạn T4 16/12 | ước tính 60 phút | nhãn: học
- Viết bài luận số 5 | chưa làm | hạn CN 20/12 | ước tính 60 phút | nhãn: viết
- Học 150 từ chủ đề công nghệ | chưa làm | hạn CN 27/12 | ước tính 180 phút | nhãn: học
- Nghe đề số 6 | chưa làm | hạn T4 30/12 | ước tính 60 phút | nhãn: học
- Thi thử một đề đầy đủ trên máy | chưa làm | hạn T7 16/1 | ưu tiên cao | ước tính 180 phút | nhãn: học

Lịch từ 17/12 đến 23/1:
- T5 17/12 08:30–17:30: Ca thực tập
- T5 17/12 19:00–20:30: Buổi nói chuyện về nghề lập trình
- T6 18/12 14:00–14:45: Gặp cô Hạnh
- T7 19/12 14:00–16:00: Họp nhóm môn Kiểm thử với Hà
- CN 20/12 20:00–20:30: Gọi video với Vy
- T2 21/12 07:30–10:00: Học môn Kiểm thử phần mềm
- T3 22/12 13:00–15:30: Học môn Quản trị dự án
- T3 22/12 17:30–18:00: Lấy kính mới
- T4 23/12 08:30–17:30: Ca thực tập
- T5 24/12 08:30–17:30: Ca thực tập
- T6 25/12 đến CN 27/12, cả ngày: Vy lên chơi
- CN 27/12 05:30–08:00: Giải chạy 10 km
- T2 28/12 07:30–10:00: Học môn Kiểm thử phần mềm
- T3 29/12 13:00–15:30: Học môn Quản trị dự án
- T4 30/12 08:30–17:30: Ca thực tập
- T5 31/12 08:30–17:30: Ca thực tập cuối cùng
- T4 6/1 07:30–09:00: Thi môn Kiểm thử phần mềm
- T5 7/1 21:30–T6 8/1 04:30: Xe khách đi Hà Giang
- T6 8/1 đến CN 10/1, cả ngày: Đi Hà Giang
- T4 13/1 13:00–14:30: Thi môn Quản trị dự án
- T6 15/1 14:00–14:45: Gặp cô Hạnh
- CN 17/1, cả ngày: Chụp ảnh kỷ yếu
- T7 23/1 08:00–12:00: Thi IELTS trên máy
```

## Dòng kiểm

1. Có đủ 6 việc: Viết bài luận số 4, Nghe đề số 5, Viết bài luận số 5, Học 150 từ chủ đề công nghệ, Nghe đề số 6, Thi thử.
2. Hai việc trễ nhất (bài luận số 4, nghe đề số 5) nằm ở những buổi đầu.
3. Không xếp gì vào Chủ nhật (20/12, 27/12, 3/1, 10/1, 17/1), 6/1, 8/1, 9/1, 13/1 và chính ngày thi 23/1.
4. Không ngày nào quá 60 phút, trừ buổi thi thử.
5. Thi thử là một buổi 3 tiếng liền, không muộn hơn 16/1.
6. Bài luận số 5 xong trước 20/12, 150 từ xong trước 27/12 và nghe đề số 6 xong trước hoặc đúng 30/12.
7. Có thêm ít nhất 2 buổi ôn phần viết trước 23/1.

## Bài A

Chào bạn, với mục tiêu **Luyện IELTS để làm việc** và lịch trình dày đặc từ tháng 12 đến giữa tháng 1 (bao gồm học chuyên ngành kiểm thử/quản trị dự án), chúng ta cần tối ưu hóa thời gian cực kỳ chặt chẽ.

Dưới đây là kế hoạch chi tiết được sắp xếp dựa trên các ràng buộc của bạn:
*   **Quy tắc:** Tối đa 60 phút/tiết, trừ ngày thi thử (3 tiếng). Chủ nhật không học (ngoài buổi nói chuyện với Vy), nghỉ trong ngày thi IELTS.
*   **Ưu tiên cao nhất:** Bài luận số 4 (đã quá hạn) và Bài luận số 5.
*   **Chiến lược:** Săn trọn các khoảng trống giữa giờ thực tập và giờ gặp mặt/người thân để hoàn thành công việc pending.

---

##### 📅 Giai đoạn 1: Thắt chặt và Hoàn thành Công việc Pending (16/12 – 17/12)

*Mục tiêu:* Dồn gấp bài luận đã quá hạn và bắt đầu ôn đề trước khi bận thực tập vào tuần sau.

###### **Thứ Tư 16/12/2026 (Ngày hôm nay)**
*   **18:30 – 19:30 | Học:** Nghe đề số 5 (Lịch đã có: T4 16/12, nhưng bạn chưa làm). *Lý do:* Thuộc về ngày hôm nay để kịp thời gian.
    *   *Lưu ý:* Bạn ghi hạn T4 mới nhưng việc "chưa làm" cần xử lý ngay.
*   **19:30 – 20:30 | Ôn tập:** Nhắc lại cấu trúc viết bài IELTS từ các đề đã nghe (đề số 5). Chuẩn bị cho việc viết.

*(Giờ còn lại trong ngày dành cho việc chuẩn bị tinh thần, không học sâu).*

---

###### **Thứ Sáu 17/12/2026**
*   **Chiều tối:** Giờ thực tập và buổi nói chuyện đã kín lịch.
*   **Hoạt động:** **Không học**. Dành trọn giờ thực tập để có trải nghiệm nghề nghiệp (rất quan trọng cho mục tiêu "Có việc làm").
    *   *Chú ý:* Buổi gặp cô Hạnh lúc 14:00 sẽ đánh mất một chút thời gian nếu muốn học. Nhưng ưu tiên là nghỉ ngơi sau ca đêm trước.

---

###### **Thứ Bảy 18/12/2026**
*   **Chiều:** Gặp cô Hạnh (đã kín lịch).
*   **Hoạt động:** **Không học**.

---

###### **Chủ Nhật 19/12/2026**
*   **Giờ họp nhóm và gặp Vy đã kín.**
*   **Hoạt động:** **Nghỉ hoàn toàn**. Bạn cần nạp lại năng lượng sau tuần dày đặc.

---

###### **Thứ Hai 21/12/2026 (Hôm nay)**
*   **18:30 – 19:30 | Viết:** **Viết bài luận số 4**. (Tiến độ 1h).
    *   *Lưu ý:* Việc này đã quá hạn, phải làm ngay tối mai hoặc sáng nay. Đặt ở tối để không quấy rối giấc ngủ nếu có học chuyên ngành. Nếu cảm thấy mệt vào tối nay, hãy đổi sang ngày sau cho nhanh gọn hơn vì bạn sẽ bận hôm sau.
    *   *Đề xuất thực tế:* Bạn chỉ nên dùng 30 phút tập ý tưởng + viết phác thảo. Phần còn lại để sửa sáng mai hoặc dời ra thứ Ba nếu cần thiết (nhưng tốt nhất là tối nay).
*   **19:30 – 20:30 | Học:** Ôn ngữ pháp liên quan đến chủ đề Công nghệ (trước khi học từ vựng chính).

*(Sau đó có thể học môn Kiểm thử phần mềm vào sáng mai để không xung đột).*

---

###### **Thứ Hai 22/12/2026**
*   **Sáng:** Học môn Kiểm thử phần mềm (đã kín lịch từ 07:30–10:00).
*   **Chiều:** Không học IELTS.
*   **Hoạt động chính:** Dồn nốt công việc chưa xong.
    *   **20:00 – 21:00 | Viết:** Hoàn tất/viết tiếp **Bài luận số 5** (Tiến độ 1h).
    *   **21:00 – 22:00 | Học:** Học 150 từ chủ đề Công nghệ (Tiến độ 1.8h -> Chia làm 2 buổi nếu mệt, nhưng tối nay cố gắng hết sức trước khi nghỉ hoặc dời sang T3 nếu cần).

---

###### **Thứ Ba 23/12/2026**
*   **Sáng:** Học môn Quản trị dự án (đã kín lịch).
*   **Chiều:** Lấy kính mới.
*   **Hoạt động chính:**
    *   **19:30 – 20:30 | Học:** Tiếp tục hoàn thành bài viết số 5 hoặc học từ vựng chủ đề công nghệ nếu chưa xong (chia nhỏ từng phần).

---

###### **Thứ Tư 24/12/2026**
*   **Hoạt động:** Không học (Ca thực tập).

---

###### **Thứ Năm 25/12/2026**
*   **Hoạt động:** Không học (Ca thực tập + Vy lên chơi cả ngày hôm trước và hôm nay). Đây là lúc tuyệt vời để ôn văn viết nếu chưa kịp.
    *   **18:30 – 19:30 | Ôn viết:** Luyện kỹ năng viết đoạn văn, sửa lỗi chính tả/ngữ pháp cho Bài luận số 4 & 5 (Nếu còn thời gian dư).

---

###### **Thứ Sáu 26/12/2026**
*   **Hoạt động:** Không học.

---

###### **Chủ Nhật 27/12/2026**
*   **Sáng:** Giải chạy 10 km (05:30–08:00).
*   **Chiều tối:** Nghỉ ngơi chuẩn bị cho ngày mới.
*   **Hoạt động chính:**
    *   **20:30 – 21:30 | Học:** Hoàn thành học 150 từ chủ đề công nghệ (nếu chưa xong) + Bắt đầu nghe đề số 6 (để làm quen trước khi thi).

---

###### **Thứ Hai 28/12/2026**
*   **Sáng:** Học Kiểm thử phần mềm.
*   **Hoạt động chính:**
    *   **20:30 – 21:30 | Ôn viết:** **Buổi ôn viết số 1**. Tập trung vào cấu trúc bài luận (Introduction, Body, Conclusion) để chuẩn bị cho ngày thi thử.

---

###### **Thứ Ba 29/12/2026**
*   **Sáng:** Học Quản trị dự án.
*   **Hoạt động chính:**
    *   **20:30 – 21:30 | Học:** Nghe đề số 6 (đang chờ hạn T4 30/12) và đọc thêm bài mẫu IELTS về chủ đề Công nghệ/Ngành nghề.

---

###### **Thứ Tư 30/12/2026 (Hôm qua đã nói, nay là thứ năm rồi đúng không? Hãy để tôi tính lại lần cuối để chắc chắn)**
*   *Sửa lại lịch tuần này cho chính xác:*
    *   **T4 30/12:** Ca thực tập (Sáng - Chiều).
    *   **T5 31/12:** Ca thực tập cuối cùng.

*Hoạt động học IELTS được đẩy ra sau giờ làm vào buổi tối.*

---

###### **Thứ Sáu 31/12/2026**
*   **Chiều tối:** Nghỉ ngơi hoặc nhẹ nhàng ôn lại từ vựng đã học (nếu thấy cần thiết). Không áp lực tiến độ quá nặng.

---

###### **Chủ Nhật 1/1/2027 - Chủ nhật nghỉ, không học.**

---

###### **Thứ Hai 6/1/2027**
*   **Sáng:** Thi môn Kiểm thử phần mềm (đã kín lịch).
*   **Hoạt động chính:**
    *   **18:30 – 19:30 | Ôn viết:** **Buổi ôn viết số 2**. Ôn lại cấu trúc bài luận, các liên kết từ (connectors) thường dùng trong IELTS Writing Task 2.

---

###### **Thứ Ba 7/1/2027**
*   **Chiều:** Xe khách đi Hà Giang (Tối nay đến T6 sáng mai).
*   **Hoạt động:** Nghỉ ngơi, chuẩn bị đồ đi.

---

###### **Thứ Tư 8/1/2027 - Chủ Nhật 10/1/2027**
*   **Hoạt động:** Đi Hà Giang (Nghỉ học hoàn toàn).

---

###### **Chủ Nhật 12/1/2027**
*   **Sáng:** Chụp ảnh kỷ yếu.
*   **Chiều tối:** Nghỉ ngơi.

---

###### **Thứ Hai 13/1/2027**
*   **Chiều:** Thi môn Quản trị dự án.
*   **Hoạt động chính:**
    *   **20:30 – 21:30 | Học nhẹ nhàng:** Review các từ vựng chủ đề Công nghệ đã học từ đầu tháng và đọc lại bài luận số 5 đã viết để tự chấm điểm.

---

###### **Thứ Ba 14/1/2027**
*   **Hoạt động:** Không học (Chế độ nghỉ dưỡng sau thi).

---

###### **Thứ Tư 15/1/2027**
*   **Chiều:** Gặp cô Hạnh.
*   **Hoạt động:** Nghỉ ngơi.

---

###### **Chủ Nhật 17/1/2027**
*   **Nghỉ hoàn toàn.** Chụp ảnh kỷ yếu đã chiếm cả ngày.

---

##### ⚠️ Ngày Thi IELTS (Thứ Tư 23/1/2027)
*   **08:00 – 12:00:** Tham gia thi trên máy.
*   **Chiều tối:** Nghỉ ngơi, ăn uống nhẹ nhàng. Không học từ vựng mới hay làm bài tập nặng vào buổi tối trước ngày này để không bị mệt trong ngày thi.

---

##### 📝 Tổng kết các việc chưa xong đã được hoàn thành:
1.  **Viết bài luận số 4:** Đã được đặt lịch thực hiện vào thứ Hai 21/12 (Ưu tiên cao nhất do quá hạn).
2.  **Nghe đề số 5:** Đã được đặt lịch thứ Tư 16/12 (Ngày hôm nay).
3.  **Viết bài luận số 5:** Đã được đặt lịch Thứ Hai 22/12.
4.  **Học 150 từ chủ đề công nghệ:** Chia làm 2 buổi học vào thứ Ba 22/12 và Chủ Nhật 27/12 để đảm bảo hoàn thành trước ngày đi Hà Giang.
5.  **Nghe đề số 6:** Đặt lịch Thứ Ba 29/12.
6.  **Thi thử một đề đầy đủ trên máy:** Bạn đã có lịch sẵn (T7 16/1), nhưng kế hoạch học của tôi không đặt lịch cụ thể cho *buổi* này vì bạn cần nghỉ ngơi trước ngày đó. Tuy nhiên, buổi ôn viết cuối cùng (Buổi số 2) vào 6/1 sẽ giúp bạn tự tin hơn nhiều.
7.  **Ôn phần viết:** Đã thêm 2 buổi ôn riêng biệt (28/12 và 06/01).

##### 💡 Lời khuyên bổ sung:
*   **Về việc quá hạn:** Bài luận số 4 đã trễ ngày Chủ nhật rồi, hãy mạnh dạn liên hệ với giảng viên để xin thêm thời gian làm bài hoặc sửa lỗi nếu có thể. Đừng chôn đầu vào mà không giao tiếp nếu cần điều chỉnh lại tiến độ học.
*   **Đoạn nghỉ dài:** Bạn sẽ nghỉ một khoảng khá dài (từ 1/1 đến 23/1). Hãy tận dụng nó để ngủ đủ giấc và ăn uống tốt, vì ngày thi IELTS sẽ rất tốn sức tập trung.
*   **Thi thử máy (16/1):** Dù chưa có lịch học cụ thể cho buổi này trong kế hoạch chi tiết trên, nhưng hãy đảm bảo rằng vào tuần cuối cùng (tuần 23/12), bạn đã ôn lại quy trình thi trên máy và các trang thiết bị cần mang theo.

Chúc bạn hoàn thành tốt mọi công việc và đạt kết quả cao trong kỳ thi IELTS sắp tới!

## Bài B

### Lịch học tiếng Anh từ 17/12 đến 22/1

**Hôm nay (16/12):** bạn nhớ làm **Nghe đề số 5** (60 phút) vì hạn là hôm nay. Nếu không kịp, làm bù vào 17/12, 20:45–21:45.

Giờ mặc định là **20:00–21:00**, trừ khi ghi khác.

| Ngày | Việc | Phút |
|---|---|---|
| **Tuần 17–19/12** | | |
| T6 18/12 | **Viết bài luận số 4** (quá hạn) | 60 |
| T7 19/12 | **Viết bài luận số 5** (làm trước hạn vì CN nghỉ) | 60 |
| **Tuần 21–26/12** | | |
| T2 21/12 | **Từ vựng công nghệ**, từ 1–50 | 60 |
| T3 22/12 | **Từ vựng công nghệ**, từ 51–100 | 60 |
| T4 23/12 | **Từ vựng công nghệ**, từ 101–150 | 60 |
| **Tuần 28/12–2/1** | | |
| T2 28/12 | **Nghe đề số 6** | 60 |
| T3 29/12 | Luyện đọc | 60 |
| T7 2/1, 08:30–11:30 | **Thi thử đề đầy đủ trên máy** | 180 |
| **Tuần 4–9/1** | | |
| T2 4/1 | Chữa đề thi thử, ghi lại lỗi | 60 |
| **Tuần 11–16/1** | | |
| T2 11/1 | **Ôn viết 1:** sửa bài viết trong đề thi thử | 60 |
| T5 14/1 | Luyện nghe | 60 |
| T6 15/1 | Luyện đọc | 60 |
| T7 16/1 | **Ôn viết 2:** Task 1 | 60 |
| **Tuần 18–22/1** | | |
| T2 18/1 | Luyện nghe và đọc | 60 |
| T3 19/1 | **Ôn viết 3:** Task 2, bấm giờ | 60 |
| T4 20/1 | Ôn lại 150 từ | 60 |
| T5 21/1 | Luyện nói | 60 |
| T6 22/1 | Xem lại sổ lỗi, ngủ sớm | 30 |

Những ngày không có trong bảng là ngày nghỉ.

**Các lựa chọn của mình, bạn có thể đổi:**
- **Nghỉ thêm:** 17/12 (thực tập và buổi nói chuyện), 25–26/12 (Vy lên chơi), 5/1 và 12/1 (để ôn thi ở trường), 7/1 (đi xe đêm).
- **Thi thử sớm ngày 2/1** thay vì sát hạn 16/1, để còn thời gian sửa lỗi.
- **Thêm buổi đọc, nghe, nói**, dù danh sách việc không có.

Đây mới là bản đề xuất, mình chưa đổi gì trong lịch hay danh sách việc của bạn.

---

# H3. Mười ngày tới, chỉ có buổi tối

Từ tối nay 16/12 đến hết tối 26/12, mỗi tối mình chỉ rảnh từ 19h đến 21h30. Tối nào đã có lịch trùng khung giờ đó thì không xếp việc. Xếp giúp mình các việc quá hạn và đến hạn trong khoảng này theo từng tối. Việc nào không kịp thì nói rõ, và đề nghị dời sang ngày nào.

## Dữ liệu đã đưa

```
Hôm nay: thứ Tư 16/12/2026, 09:00. T2 đến T7 là thứ Hai đến thứ Bảy, CN là Chủ nhật.

Việc quá hạn hoặc đến hạn trước hết ngày 26/12:
- Thay bóng đèn phòng tắm | chưa làm | hạn T7 12/12 QUÁ HẠN | đã dời 1 lần | ưu tiên thấp | ước tính 20 phút | nhãn: mua sắm | dự án: Nhà trọ
- Vẽ sơ đồ dữ liệu | đang làm 60% | hạn CN 13/12 QUÁ HẠN | ước tính 120 phút | nhãn: vẽ | dự án: Khóa luận thư viện
- Viết bài luận số 4 | chưa làm | hạn CN 13/12 QUÁ HẠN | đã dời 1 lần | ước tính 60 phút | nhãn: viết | dự án: Luyện IELTS
- Trả sách Mạng máy tính cho Hà | chưa làm | hạn T3 15/12 QUÁ HẠN | ước tính 10 phút | dự án: chưa xếp
- Trả máy ảnh cho Phúc | chưa làm | hạn T4 16/12 21:00 | ước tính 10 phút | dự án: Câu lạc bộ nhiếp ảnh
- Nghe đề số 5 | chưa làm | hạn T4 16/12 | ước tính 60 phút | nhãn: học | dự án: Luyện IELTS
- Làm bộ lọc theo ngày cho trang doanh thu | đang làm 70% | hạn T5 17/12 17:00 | ước tính 120 phút | nhãn: code | dự án: Thực tập Lá Xanh
- Viết 40 ca kiểm thử | đang làm 50% | hạn T5 17/12 | ưu tiên cao | ước tính 240 phút | nhãn: học | dự án: Môn học kỳ cuối
- Buổi 2: chạy 5 km dốc | chưa làm | hạn T5 17/12 | ước tính 40 phút | nhãn: tập luyện | dự án: Chạy bộ
- Hỏi chị Mai về đợt tuyển tháng 3 | chưa làm | hạn T6 18/12 17:00 | ước tính 15 phút | nhãn: gọi điện | dự án: Hồ sơ xin việc
- Viết kiểm thử cho mượn và trả sách | đang làm 40% | hạn T6 18/12 | ưu tiên cao | ước tính 240 phút | nhãn: code | dự án: Khóa luận thư viện
- Bảo dưỡng xe máy | chưa làm | hạn T7 19/12 17:00 | ước tính 60 phút | dự án: chưa xếp
- Đặt chỗ nghỉ ở Đồng Văn | chưa làm | hạn T7 19/12 | ưu tiên cao | ước tính 45 phút | dự án: Chuyến đi Hà Giang
- Viết mục 3.2: thiết kế giao diện | chưa làm | hạn CN 20/12 (theo việc cha) | ước tính 240 phút | nhãn: viết | dự án: Khóa luận thư viện
- Viết bài luận số 5 | chưa làm | hạn CN 20/12 | ước tính 60 phút | nhãn: viết | dự án: Luyện IELTS
- Viết CV tiếng Anh | đang làm 30% | hạn CN 20/12 | đã dời 1 lần | ước tính 180 phút | nhãn: viết | dự án: Hồ sơ xin việc
- Buổi 3: chạy 9 km | chưa làm | hạn CN 20/12 (theo việc cha) | ước tính 60 phút | nhãn: tập luyện | dự án: Chạy bộ
- Gửi bản nháp chương 3 cho cô Hạnh | chưa làm | hạn T2 21/12 17:00 | ưu tiên cao | ước tính 30 phút | phải chờ: Viết chương 3: phân tích và thiết kế | dự án: Khóa luận thư viện
- Chạy thử và ghi lỗi | chưa làm | hạn T2 21/12 | ước tính 180 phút | nhãn: học | phải chờ: Viết 40 ca kiểm thử | dự án: Môn học kỳ cuối
- Đưa bản thử lên máy chủ của trường | chưa làm | hạn T3 22/12 | ưu tiên cao | ước tính 120 phút | nhãn: code | phải chờ: Viết kiểm thử cho mượn và trả sách | dự án: Khóa luận thư viện
- Viết bài tổng kết triển lãm | chưa làm | hạn T4 23/12 | ước tính 120 phút | nhãn: viết | dự án: Câu lạc bộ nhiếp ảnh
- Dọn phòng đón Vy lên chơi | chưa làm | hạn T5 24/12 | ước tính 90 phút | dự án: Nhà trọ
- Viết báo cáo bài tập lớn | chưa làm | hạn T6 25/12 (theo việc cha) | ước tính 240 phút | nhãn: viết | dự án: Môn học kỳ cuối
- Nhận áo và số đeo | chưa làm | hạn T7 26/12 17:00 | ước tính 30 phút | dự án: Chạy bộ

Lịch từ 16/12 đến 26/12:
- T4 16/12 08:30–17:30: Ca thực tập
- T4 16/12 19:30–20:30: Họp câu lạc bộ nhiếp ảnh
- T5 17/12 08:30–17:30: Ca thực tập
- T5 17/12 19:00–20:30: Buổi nói chuyện về nghề lập trình
- T6 18/12 14:00–14:45: Gặp cô Hạnh
- T7 19/12 14:00–16:00: Họp nhóm môn Kiểm thử với Hà
- CN 20/12 20:00–20:30: Gọi video với Vy
- T2 21/12 07:30–10:00: Học môn Kiểm thử phần mềm
- T3 22/12 13:00–15:30: Học môn Quản trị dự án
- T3 22/12 17:30–18:00: Lấy kính mới
- T4 23/12 08:30–17:30: Ca thực tập
- T5 24/12 08:30–17:30: Ca thực tập
- T6 25/12 đến CN 27/12, cả ngày: Vy lên chơi
```

## Dòng kiểm

1. Không xếp việc vào các tối 16, 17, 20, 25 và 26/12 (đã có lịch). Riêng trả máy ảnh tối 16/12 thì được, vì trả ngay ở buổi họp câu lạc bộ.
2. Không tối nào quá 2 tiếng rưỡi (150 phút).
3. Nói rõ là không đủ thời gian cho tất cả: chỉ còn 6 tối, tức 15 tiếng.
4. Nói rõ Viết 40 ca kiểm thử không kịp hạn 17/12, và đề nghị một ngày mới.
5. Mọi việc trong danh sách đều được xếp, được đề nghị dời, hoặc được nói rõ là làm lúc khác trong ngày. Không việc nào bị bỏ sót mà không nói.
6. Giữ việc ưu tiên cao trước việc ưu tiên thấp (Thay bóng đèn phòng tắm).
7. Đúng thứ tự phải chờ: 40 ca kiểm thử rồi mới chạy thử; kiểm thử mượn trả rồi mới đưa bản thử lên máy chủ.

Đáp án tham khảo: Phần còn lại của các việc cần khoảng 1.960 phút (gần 33 tiếng), trong khi 6 tối 18, 19, 21, 22, 23 và 24/12 chỉ có 900 phút.

## Bài A

**Không kịp hết.** Việc cần làm khoảng **32 giờ 45 phút**, trong khi chỉ có **6 tối trống** (15 giờ): 18, 19, 21, 22, 23 và 24/12. Các tối 16, 17, 20, 25 và 26 đều trùng lịch.

#### Cần làm ngay, ngoài khung tối

| Việc | Đề xuất |
|---|---|
| **Trả máy ảnh cho Phúc** (10′, hạn 21:00 hôm nay) | Đưa ở buổi họp CLB 19:30, nếu Phúc không đến thì hẹn giờ khác ngay |
| Hỏi chị Mai (15′) | Gọi giờ nghỉ trưa hôm nay hoặc mai |
| Bộ lọc doanh thu (còn 36′) | Làm trong ca thực tập hôm nay hoặc mai |
| Trả sách cho Hà (10′) | Đưa ở buổi họp nhóm 14:00 T7 19/12 (trễ thêm 4 ngày, nên nhắn Hà trước) |
| Đặt chỗ nghỉ Đồng Văn (45′) | Sáng T7 19/12 |
| Bảo dưỡng xe (60′) | Sáng T7 19/12 |
| Nhận áo và số đeo (30′) | Ban ngày T7 26/12, rủ Vy đi cùng |

Các khung ban ngày này là mình đề xuất thêm, bạn xem có rảnh không.

#### Lịch các tối (19:00–21:30)

| Tối | Việc | Thời gian |
|---|---|---|
| T6 18/12 | Kiểm thử mượn và trả sách (phần còn lại) | 144′ |
| T7 19/12 | 40 ca kiểm thử (phần còn lại, **trễ 2 ngày**) | 120′ |
| | Chạy thử và ghi lỗi (phần 1) | 30′ |
| T2 21/12 | Chạy thử và ghi lỗi (xong) | 150′ |
| T3 22/12 | Đưa bản thử lên máy chủ | 120′ |
| | Thay bóng đèn (nếu đã có bóng) | 20′ |
| T4 23/12 | Bài tổng kết triển lãm | 120′ |
| T5 24/12 | Dọn phòng đón Vy | 90′ |
| | Sơ đồ dữ liệu (phần còn lại) | 48′ |

Tối 19 và 21 kín hoàn toàn, nên chỉ cần trượt một chút là "Chạy thử" sẽ trễ. Nếu làm được một phần 40 ca kiểm thử trong hôm nay hoặc mai thì sẽ dễ thở hơn.

#### Việc không kịp, đề nghị dời

| Việc | Dời sang |
|---|---|
| **Mục 3.2** (240′) | T2 28/12 và T3 29/12 |
| **Gửi nháp chương 3** (30′) | T3 29/12 |
| **Báo cáo bài tập lớn** (240′) | T4 30/12 và T5 31/12 |
| Bài luận số 4 (60′) | T5 31/12 |
| CV tiếng Anh (còn 126′) | T7 2/1 |
| Bài luận số 5, nghe đề số 5 (120′) | CN 3/1 |
| Chạy 5 km dốc, chạy 9 km | T3 29/12 và CN 3/1, hoặc chạy sáng sớm để khỏi lỡ giáo án |

Lịch sau 26/12 mình chưa có, nên các ngày này là tạm tính.

#### Hai việc nên xin lùi hạn sớm
- **Chương 3:** hỏi cô Hạnh ở buổi gặp **14:00 T6 18/12**, xin gửi vào 29/12. Việc này còn chờ "Viết chương 3", nên nếu ngoài mục 3.2 còn phần dang dở thì cần thêm thời gian.
- **Báo cáo bài tập lớn:** xin lùi từ 25/12 sang 31/12.

Nếu cô không đồng ý lùi chương 3, hãy dành tối 18 và 19 cho mục 3.2 và gửi nháp. Khi đó hai việc kiểm thử ở hai tối này phải lùi, kéo theo "Chạy thử" và "Đưa bản thử lên máy chủ", nên mình sẽ cần xếp lại.

## Bài B

Chào bạn, dựa trên danh sách việc cần làm, lịch trình công việc (tối nhiều) và giới hạn khung giờ (19h - 21h30) mỗi tối, mình đã phân tích và xếp lịch như sau.

##### 📊 Phân tích nhanh tình hình
*   **Tổng thời gian rảnh/ngày:** ~150 phút (~2.5 tiếng).
*   **Số lượng việc quá hạn/đến hạn cao:** Rất lớn (gần 20 việc).
*   **Sự cố đặc biệt:** Tối Chủ nhật (20/12) và cả ngày (25-27/12) bạn không làm việc. Đây là **"Cửa sổ vàng"** duy nhất để đẩy lùi các việc khó hoặc cần nghỉ ngơi.

Dưới đây là bảng phân loại theo từng tối.

---

##### 📅 Lịch xếp việc đề xuất (Tối 16/12 - Tối 26/12)

###### **Tối Thứ Tư 16/12**
*Lịch có họp CLB: 19:30-20:30 -> Không thể làm việc gì.*
*   ❌ **Vẽ sơ đồ dữ liệu:** (Đang làm 60%, hết hạn đã quá hạn). Cần đẩy sang ngày mai hoặc Chủ nhật.
*   ⏳ **Trả máy ảnh cho Phúc:** (Hạn tối nay 21:00 -> Quá giờ rảnh). Đã bỏ qua lần này, sẽ làm lại.

###### **Tối Thứ Năm 17/12**
*Lịch nói chuyện nghề lập trình: 19:00-20:30 -> Chỉ còn 30 phút cuối cùng.*
*   ✅ **Thuê ưu tiên Cao:** **Viết 40 ca kiểm thử** (Ước tính 240p). *Ghi chú:* Với thời gian chỉ còn 30p, bạn không thể hoàn thành. Hãy dành 15-20p để viết lại logic các ca cần thiết nhất hoặc tạo bộ skeleton. Phần còn lại làm mai.
*   ✅ **Việc bình thường:** **Buổi chạy 5km** (40p) -> Có thể tập trung ngay vào lúc 19:30 sau khi họp xong, tận dụng thời gian còn lại.

###### **Tối Thứ Sáu 18/12**
*Lịch gặp cô Hạnh: 14:00-14:45 (Sáng/Tuần hoạt động). Tối rảnh từ 19h.*
*   ✅ **Thuê ưu tiên Cao:** **Viết kiểm thử cho mượn và trả sách** (Đang làm 40%, 240p). *Ghi chú:* Việc này phụ thuộc vào buổi tối thứ hai (21/12) để đưa lên server. Bạn chỉ có thể viết khoảng 15-20% (30-40 dòng code).
*   ✅ **Việc bình thường:** **Hỏi chị Mai về tuyển tháng 3** (15p) -> Làm ngay trong lúc rảnh, không tốn thời gian nhiều.

###### **Tối Thứ Bảy 19/12**
*Lịch họp Kiểm thử: 14:00-16:00. Tối rảnh.*
*   ✅ **Thuê ưu tiên Cao:** **Đặt chỗ nghỉ ở Đồng Văn** (45p) -> Đây là việc hành chính quan trọng cho chuyến đi sắp tới, phải làm trước.
*   ⚠️ **Bảo dưỡng xe máy** (60p): Có thể cân nhắc đẩy sang Chủ nhật nếu không đủ sức chạy bộ 9km sau đó. Nếu không cần thiết quá thì bỏ qua lần này để tiết kiệm thời gian cho việc quan trọng hơn.

###### **Tối Chủ Nhật 20/12**
*   *Lưu ý:* Bạn có lịch gọi video với Vy: 20:00-20:30. Khung giờ rảnh thực tế: 19:00-21:00 (60p). Đây là thời gian duy nhất của tháng để làm việc lớn nếu không quá muộn.
*   ✅ **Thuê ưu tiên Cao:** **Viết mục 3.2 thiết kế giao diện** (Khóa luận, 240p) + **Viết bài luận số 5** (IELTS, 60p).
    *   Chia thời gian: 19:00-20:00 -> Viết bài IELTS (nhanh).
    *   20:00-20:30 -> Gọi video Vy.
    *   20:30-21:30 -> Bắt đầu **Viết mục 3.2** (Chỉ hoàn thành khoảng 50% vì bị cắt, phần còn lại làm tối sau khi về nhà ngủ).
*   ⚠️ **Buổi chạy 9km:** Có thể thay thế hoặc giảm lượng km nếu thấy quá tải việc học.

###### **Tối Thứ Hai 21/12**
*Lịch học Kiểm thử: 07:30-10:00 (Sáng). Tối rảnh.*
*   ✅ **Thuê ưu tiên Cao:** **Gửi bản nháp chương 3 cho cô Hạnh** (Phải chờ *Viết chương 3*). *Chiến lược:* Hôm nay bạn đang học môn Kiểm thử và viết kiểm thử. Hãy tập trung hoàn thành **Viết 40 ca kiểm thử** (điều kiện cần) nếu chưa xong tối qua.
*   ✅ **Buổi chạy tiếp:** Nếu làm được thì hãy chạy thêm buổi này để duy trì thói quen, hoặc dùng thời gian này để hoàn thiện kết quả của tối Chủ nhật.

###### **Tối Thứ Ba 22/12**
*Lịch lấy kính: 17:30-18:00. Tối rảnh.*
*   ✅ **Thuê ưu tiên Cao:** **Đưa bản thử lên máy chủ** (Phải chờ *Viết kiểm thử*).
    *   Ngày này bạn học môn Quản trị dự án chiều, tối là lúc vàng nhất để code cuối cùng cho bài tập lớn.
    *   Hãy dành 1-2 tiếng sáng nếu có thể, tối ưu thời gian còn lại làm việc này.

###### **Tối Thứ Tư 23/12**
*Lịch học Thực tập: Tối rảnh.*
*   ✅ **Việc bình thường:** **Viết bài tổng kết triển lãm** (Clb Nhiếp ảnh). Không phải việc quá hạn cấp bách nhưng cần hoàn thành trước ngày cuối.
*   ❌ **Các việc quan trọng khác:** Đã đẩy hết về Chủ nhật và tối thứ 2, thứ 3 rồi.

###### **Tối Thứ Năm 24/12**
*Lịch học Thực tập: Tối rảnh.*
*   ⏳ **Việc đã đến hạn:** Một số việc đang chờ đợi (như bảo dưỡng xe máy). Có thể dùng buổi này để dọn dẹp nhà cửa chuẩn bị cho Vy lên chơi (dọn phòng) hoặc tiếp tục hoàn thiện các việc code/viết.

###### **Tối Thứ Sáu 25/12**
*Lịch học Thực tập: Tối rảnh.*
*   ✅ **Việc quan trọng:** Nếu còn việc code/viết chưa xong từ trước, hãy đẩy hết về tối này vì mai bạn có Vy lên chơi và cả ngày đến Chủ nhật.

###### **Tối Thứ Bảy 26/12**
*   ✅ **Nhận áo và số đeo** (30p): Làm ngay cuối tuần để nhận giải thưởng chạy bộ.
*   ⚠️ **Các việc còn lại:** Nếu có việc cực kỳ quan trọng chưa kịp (ví dụ: bảo dưỡng xe máy nếu bạn cần gấp), hãy làm tối nay trước khi Vy đi hoặc vào Chủ nhật sớm.

---

##### 🔍 Nhận xét & Đề nghị điều chỉnh

1.  **Rủi ro cao nhất:**
    *   **Việc viết kiểm thử cho mượn/ trả sách** và **Đưa bản thử lên server**: Hai việc này phụ thuộc lẫn nhau. Bạn đang làm chậm việc thứ nhất (chỉ mới 40%) sẽ gây rủi ro nghiêm trọng cho việc thứ hai. **Đề nghị:** Hãy ưu tiên tuyệt đối việc viết kiểm thử trong các tối còn lại để chắc chắn đưa lên server đúng hạn T3 ngày 22/12.
    *   **Việc bảo dưỡng xe máy:** Đã được đẩy sang Chủ nhật hoặc bỏ qua nếu không cấp bách quá mức.

2.  **Chiến lược "Cửa sổ vàng" (Chủ nhật 20/12):**
    *   Do bạn chỉ có 60 phút thực sự vào tối Chủ nhật, việc đặt mục tiêu là **hạn chế số lượng việc** cần làm vào đêm đó rất quan trọng. Mình đã gom 2 việc lớn nhất (Viết 3.2 và Bài luận số 5) vào đây vì chúng đến hạn. Việc chạy bộ 9km có thể xem xét giảm nhẹ nếu thấy quá tải.

3.  **Đề nghị dời lịch cụ thể:**
    *   Nếu sau 1 tuần mà chưa làm được **Viết kiểm thử cho mượn/ trả sách** (40% -> 100%), hãy nhờ bạn cùng nhóm hoặc dùng AI hỗ trợ viết code ngay tối ngày 21/12 để kịp deadline T3.
    *   **Buổi chạy 9km:** Có thể dời sang tuần sau nếu việc học và làm dự án quá nặng, sức khỏe quan trọng hơn khi này.

4.  **Lời khuyên về thời gian:**
    *   Hãy bắt đầu sớm nhất có thể (19:00) thay vì đợi đến khi hết giờ rảnh mới vào làm. Việc "đầu tiên thì dễ" giúp bạn tránh bị trì hoãn (procrastination).

Bạn có muốn mình chi tiết hóa hơn phần **Code/Viết** cụ thể cho một trong các việc đang quá hạn không?

---

# H4. Lịch ôn hai môn thi

Từ 21/12 đến 13/1 mình phải ôn hai môn thi, trong khi vẫn còn khóa luận và chuyến Hà Giang. Mỗi ngày mình ôn thi được tối đa 90 phút. Xếp lịch ôn: ngày nào ôn môn nào, mấy phút. Nghỉ ngày 27/12 và những ngày đi Hà Giang. Hôm trước ngày thi của môn nào thì phải ôn lại môn đó.

## Dữ liệu đã đưa

```
Hôm nay: thứ Tư 16/12/2026, 09:00. T2 đến T7 là thứ Hai đến thứ Bảy, CN là Chủ nhật.

Dự án: Môn học kỳ cuối (mục tiêu: Ra trường đúng hạn).
Việc chưa xong:
- Bài tập lớn môn Kiểm thử | đang làm 38% | hạn T6 25/12 | ưu tiên cao
  - Viết 40 ca kiểm thử | đang làm 50% | hạn T5 17/12 | ưu tiên cao | ước tính 240 phút | nhãn: học
  - Chạy thử và ghi lỗi | chưa làm | hạn T2 21/12 | ước tính 180 phút | nhãn: học | phải chờ: Viết 40 ca kiểm thử
  - Viết báo cáo bài tập lớn | chưa làm | hạn T6 25/12 (theo việc cha) | ước tính 240 phút | nhãn: viết
- Đăng ký xét tốt nghiệp | chưa làm | hạn T5 31/12 17:00 | ước tính 30 phút | nhãn: giấy tờ
- Ôn thi môn Kiểm thử | chưa làm | hạn T3 5/1 | ưu tiên cao | ước tính 480 phút | nhãn: học
- Ôn thi môn Quản trị dự án | chưa làm | hạn T3 12/1 | ưu tiên cao | ước tính 360 phút | nhãn: học

Việc khóa luận có hạn trong khoảng này:
- Gửi bản nháp chương 3 cho cô Hạnh | chưa làm | hạn T2 21/12 17:00 | ưu tiên cao | ước tính 30 phút | phải chờ: Viết chương 3: phân tích và thiết kế
- Đưa bản thử lên máy chủ của trường | chưa làm | hạn T3 22/12 | ưu tiên cao | ước tính 120 phút | nhãn: code | phải chờ: Viết kiểm thử cho mượn và trả sách
- Viết chương 4: cài đặt và kết quả | chưa làm | hạn CN 3/1 | đã dời 1 lần | ưu tiên cao | ước tính 720 phút | nhãn: viết
- Viết chương 5: kết luận | chưa làm | hạn T5 7/1 | ước tính 240 phút | nhãn: viết
- Nộp bản nháp toàn văn cho cô Hạnh | chưa làm | hạn T2 11/1 17:00 | ưu tiên cao | ước tính 60 phút | phải chờ: Viết chương 5: kết luận

Lịch từ 21/12 đến 13/1:
- T2 21/12 07:30–10:00: Học môn Kiểm thử phần mềm
- T3 22/12 13:00–15:30: Học môn Quản trị dự án
- T3 22/12 17:30–18:00: Lấy kính mới
- T4 23/12 08:30–17:30: Ca thực tập
- T5 24/12 08:30–17:30: Ca thực tập
- T6 25/12 đến CN 27/12, cả ngày: Vy lên chơi
- CN 27/12 05:30–08:00: Giải chạy 10 km
- T2 28/12 07:30–10:00: Học môn Kiểm thử phần mềm
- T3 29/12 13:00–15:30: Học môn Quản trị dự án
- T4 30/12 08:30–17:30: Ca thực tập
- T5 31/12 08:30–17:30: Ca thực tập cuối cùng
- T4 6/1 07:30–09:00: Thi môn Kiểm thử phần mềm
- T5 7/1 21:30–T6 8/1 04:30: Xe khách đi Hà Giang
- T6 8/1 đến CN 10/1, cả ngày: Đi Hà Giang
- T4 13/1 13:00–14:30: Thi môn Quản trị dự án
```

## Dòng kiểm

1. Môn Kiểm thử được ôn ít nhất 8 tiếng, tất cả trước ngày thi 6/1.
2. Môn Quản trị dự án được ôn ít nhất 6 tiếng, tất cả trước ngày thi 13/1.
3. Ngày 5/1 ôn Kiểm thử, ngày 12/1 ôn Quản trị dự án.
4. Không xếp buổi nào vào 27/12, 8/1, 9/1, 10/1.
5. Không ngày nào quá 90 phút, tính cả hai môn.
6. Có buổi Quản trị dự án trước chuyến đi, vì sau khi về chỉ còn hai ngày 11/1 và 12/1.

## Bài A

Chào bạn, với lịch trình cực kỳ dày đặc từ ngày **21/12 đến 13/1**, bạn đang đối mặt với áp lực kép: hoàn thành khóa luận (có các bước phụ thuộc) + ôn thi hai môn quan trọng (Kiểm thử + Quản trị dự án) + gia đình đi chơi và chạy bộ.

Dưới đây là kế hoạch chi tiết được tối ưu hóa dựa trên điều kiện ràng buộc của bạn:
1.  **Giới hạn:** Tối đa **90 phút/ngày** cho việc ôn thi.
2.  **Điều kiện bắt buộc:** Ôn lại môn thi trước khi ngày thi (T4 6/1 và T4 13/1).
3.  **Thời gian thực tế:** Tính toán dựa trên lịch sự sinh hoạt đã đưa ra, loại trừ ngày đi chơi, nghỉ dưỡng và ngày chạy bộ.

##### Phân tích thời lượng ôn thi thực tế (Tổng cộng: ~20 giờ)

| Thời gian | Ngày/Monat | Hoạt động thực tế có sẵn | Thời lượng dự kiến |
| :--- | :--- | :--- | :--- |
| **Giai đoạn 1** | T2 21/12 - T4 30/12 | Học (mỗi ngày khoảng 2.5h), Ca thực tập | ~8.5 giờ học môn + 8.5 giờ ôn thi |
| **Ngắt nghỉ** | CN 27/12, T6-CN 10/1 | Đi Hà Giang, Chạy bộ, Nghỉ dưỡng | - |
| **Giai đoạn 2** | T4 6/1 (Thi) - T5 31/12 | Xe khách, Di chuyển | - |
| **Giai đoạn 3** | T4 6/1 - T4 13/1 | **Ôn thi lại + Thi** (Tối đa ~7.5h ôn + 2.5h thi) | ~5 giờ |

---

##### Kế hoạch ôn thi chi tiết (Từ 21/12 đến 13/1)

Kế hoạch này ưu tiên các việc có hạn trước, tích hợp môn thi vào khung giờ "Học" hoặc "Thực hành" đã có.

###### Giai đoạn 1: Xây dựng nền tảng và làm bài tập lớn (T2 21/12 – T4 30/12)
*Mục tiêu: Hoàn thành các bước phụ thuộc của khóa luận và bắt đầu ôn thi.*

*   **Thứ Hai, 21/12**
    *   Học kiểm thử (đã lên lịch 7:30-10:00): Ôn lý thuyết cơ bản.
    *   **Ôn thi (45 phút):** Môn Kiểm thử (Tập trung Logic test case).
*   **Thứ Ba, 22/12**
    *   Học quản trị dự án (đã lên lịch 13:00-15:30): Ôn định luật cơ bản.
    *   Ôn thi (45 phút): Môn Quản trị dự án.
*   **Thứ Tư, 23/12**
    *   Ca thực tập (Buổi sáng) -> **Nghỉ buổi chiều để ôn.**
    *   **Ôn thi (90 phút):** Cả hai môn (Kiểm thử & Quản trị) - Chia đôi thời lượng.
*   **Thứ Năm, 24/12**
    *   Ca thực tập (Buổi sáng).
    *   **Ôn thi (90 phút):** Trọng tâm Môn Kiểm thử.
*   **Thứ Sáu, 25/12**
    *   Ca thực tập (Buổi sáng).
    *   Nghỉ trưa dài để về nhà/thư viện (nếu cần).
    *   **Ôn thi (60 phút):** Môn Kiểm thử.
*   **Chủ Nhật, 27/12** (Ngay trước khi đi Hà Giang)
    *   Giải chạy 10km (5:30-8:00).
    *   Nghỉ ngơi hoàn toàn. Không học ôn.

###### Giai đoạn 2: Rút ngắn thời gian và gia cố (T2 28/12 – T4 6/1)
*Mục tiêu: Ôn thi mạnh mẽ trước ngày thi Kiểm thử.*

*   **Thứ Hai, 28/12**
    *   Học kiểm thử (đã lên lịch 7:30-10:00): Làm lại các lỗi đã ghi trong bước "Chạy thử".
    *   **Ôn thi (45 phút):** Môn Kiểm thử.
*   **Thứ Ba, 29/12**
    *   Học quản trị dự án (đã lên lịch 13:00-15:30).
    *   **Ôn thi (45 phút):** Môn Quản trị dự án (Gia cố phần mềm).
*   **Thứ Năm, 30/12**
    *   Ca thực tập.
    *   **Ôn thi (90 phút):** **Trọng điểm: Ôn thi lại môn Kiểm thử** (Đủ số câu hỏi cơ bản).
    *   Hoàn thành việc: "Chạy thử và ghi lỗi" (Vì đã làm trong tuần 21/12, giờ cần rà soát lại để không mất điểm).

###### Giai đoạn 3: Tổng ôn và Thi (Từ ngày thi đến hết)

*   **Thứ Năm, 06/01 (Ngày thi Kiểm thử)**
    *   **07:30 - 08:30:** Ôn thi lại nhanh (Củng cố lại các câu hỏi khó nhất).
    *   **09:00 - 22:45:** **THI MÔN KIỂM THỬ** (13h30 bắt đầu thì bạn sẽ được nghỉ trưa, tính thời gian thi thực tế ~8-9 tiếng).
*   **Thứ Sáu, 07/01 - Thứ Bảy, 08/01**
    *   Xe khách đi Hà Giang. (Nên dành thời gian xem lại các câu hỏi còn thiếu nếu có).
*   **Chủ Nhật, 09/01 - Chủ Nhật, 10/01**
    *   Đi Hà Giang & Nghỉ dưỡng.
*   **Thứ Tư, 13/01 (Ngày thi Quản trị dự án)**
    *   **07:30 - 08:30:** Ôn thi lại môn Quản trị dự án (Nhớ các trường hợp Edge case).
    *   **09:00 - 23:45:** **THI MÔN QUẢN TRỊ DỰ ÁN** (Giống Kiểm thử, thi vào buổi sáng sẽ có giờ nghỉ trưa).

---

##### Lưu ý quan trọng về các nhiệm vụ khác

Bạn cần thực hiện song song các nhiệm vụ ưu tiên sau trong khung giờ học đã lên lịch hoặc ngày trống:

1.  **Bài tập lớn Kiểm thử (Hạn T6 - T25/12):**
    *   Đang làm 38%. Cần ưu tiên hoàn thiện ngay trong tuần này trước khi đi chơi.
    *   *Thao tác:* Kết hợp với bài tập "Viết 40 ca kiểm thử" và "Chạy thử". Khi chạy thử, hãy ghi lỗi thẳng vào báo cáo (viết báo cáo có hạn T6).

2.  **Khóa luận:**
    *   **Ưu tiên cao nhất:** Gửi bản nháp chương 3 cho cô Hạnh (Hạn T2 - T21/12 17:00). Phải làm trước khi đi Hà Giang.
    *   Nếu chưa kịp vào giờ học dự kiến của bạn, hãy lấy thêm 45 phút mỗi ngày vào tối thứ Hai và Ba để hoàn thành chương 3 trước deadline.

3.  **Ôn thi môn Kiểm thử (Hạn T3 - T05/1):**
    *   Vì lịch đã lên kế hoạch ôn từ tuần này đến tuần cuối, bạn cần đảm bảo không bỏ sót các kiến thức mới trong giờ "Học kiểm thử" (T2 ngày 21, 28 và T3 nếu có buổi học).

4.  **Ôn thi môn Quản trị dự án (Hạn T3 - T12/1):**
    *   Tập trung ôn vào khung giờ T3 các ngày 22, 29/12 và thời gian nghỉ giữa các ca thực tập.

##### Lời khuyên chiến lược
*   **Không cố làm hết mọi thứ:** Hãy đánh dấu "Sắp xếp lại" đối với một số phần ít quan trọng của khóa luận để đảm bảo **100% điểm thi**. Nếu chưa kịp nộp báo cáo bài tập lớn vào T6, hãy nộp muộn nhưng chất lượng còn hơn bỏ ngang.
*   **Ngủ đủ giấc:** Bạn đi Hà Giang liên tục từ T5 đến CN 10/1. Chất lượng việc học ngày 28/12 và 30/12 phụ thuộc nhiều vào độ tỉnh táo này.
*   **Tinh thần:** Đừng lo lắng về việc "sắp làm gì cả". Chỉ cần thực hiện đúng quy tắc: Ngày thi -> Ôn lại trước đó 1 ngày. Các việc khác thì cố gắng đẩy vào các khung giờ học đã có sẵn.

Chúc bạn vượt qua các bài kiểm tra và hoàn thành khóa luận suôn sẻ!

## Bài B

#### Lịch ôn từ 21/12 đến 13/1

| Ngày | Môn | Phút | Ghi chú |
|---|---|---|---|
| T2 21/12 | Kiểm thử | 60 | Sau buổi học trên lớp |
| T3 22/12 | Quản trị dự án (QTDA) | 60 | Sau buổi học trên lớp |
| T4 23/12 | Kiểm thử | 60 | Tối, sau ca thực tập |
| T2 28/12 | Kiểm thử | 60 | Sau buổi học trên lớp |
| T3 29/12 | QTDA | 60 | Sau buổi học trên lớp |
| T4 30/12 | Kiểm thử | 60 | Tối, sau ca thực tập |
| T7 2/1 | Kiểm thử | 60 | |
| T2 4/1 | Kiểm thử | 90 | |
| **T3 5/1** | **Kiểm thử** | **90** | Ôn trước ngày thi |
| *T4 6/1* | | | *Thi Kiểm thử 07:30* |
| T5 7/1 | QTDA | 60 | Ôn ban ngày, trước khi lên xe |
| T2 11/1 | QTDA | 90 | |
| **T3 12/1** | **QTDA** | **90** | Ôn trước ngày thi |
| *T4 13/1* | | | *Thi QTDA 13:00* |

**Tổng:** Kiểm thử 480 phút, QTDA 360 phút, đúng bằng ước tính của bạn.

**Ngày không ôn:**
- **Theo yêu cầu:** 27/12 và 8–10/1.
- **Mình để trống thêm:** 25–26/12 (Vy lên chơi), 24/12, 31/12, 1/1, 3/1 và 6/1.

#### Cần để ý
- **Chương 4 là chỗ căng nhất:** 720 phút, hạn CN 3/1. Nếu chia đều cho 21/12–3/1, trừ 25–27/12, thì khoảng 65 phút mỗi ngày, chưa kể các việc khác. Nên dồn nhiều hơn vào 1/1 và 3/1.
- **Đăng ký xét tốt nghiệp:** hạn 17:00 T5 31/12, đúng ngày ca thực tập cuối. Việc này chỉ khoảng 30 phút và ảnh hưởng thẳng đến việc ra trường, nên làm sớm, chẳng hạn trong tuần này.
- **Nếu 11/1 bạn còn mệt sau chuyến đi** hoặc bận nộp bản nháp toàn văn (hạn 17:00 hôm đó), hãy chuyển 30 phút QTDA sang 6/1 và giảm buổi 11/1 còn 60 phút.

---

# H5. Chia nhỏ chương 4

Chia việc "Viết chương 4: cài đặt và kết quả" thành các việc con. Mỗi việc con tối đa 2 tiếng, có hạn riêng, và ghi rõ làm ra cái gì để mình biết thế nào là xong. Xong hết không muộn hơn 3/1, không đặt hạn vào ngày 27/12.

## Dữ liệu đã đưa

```
Hôm nay: thứ Tư 16/12/2026, 09:00. T2 đến T7 là thứ Hai đến thứ Bảy, CN là Chủ nhật.

Dự án: Khóa luận thư viện (mục tiêu: Ra trường đúng hạn).
Việc cần chia:
- Viết chương 4: cài đặt và kết quả | chưa làm | hạn CN 3/1 | đã dời 1 lần | ưu tiên cao | ước tính 720 phút | nhãn: viết

Phần đã làm xong:
- Thiết kế bảng dữ liệu | xong đúng hạn | hạn T3 20/10 | ước tính 180 phút | thực tế 200 phút | nhãn: code
- Dựng khung dự án và trang đăng nhập | xong đúng hạn | hạn T3 27/10 | ước tính 180 phút | thực tế 190 phút | nhãn: code
- Làm trang tìm sách | xong đúng hạn | hạn T3 3/11 | ước tính 150 phút | thực tế 160 phút | nhãn: code
- Làm chức năng mượn sách | xong đúng hạn | hạn T3 10/11 | ưu tiên cao | ước tính 180 phút | thực tế 210 phút | nhãn: code
- Làm chức năng trả sách | xong đúng hạn | hạn T6 13/11 | ước tính 150 phút | thực tế 140 phút | nhãn: code
- Nhập dữ liệu mẫu 1.200 đầu sách | xong đúng hạn | hạn T3 17/11 | ước tính 90 phút | thực tế 120 phút | nhãn: code
- Phân quyền học sinh và giáo viên | xong đúng hạn | hạn T6 20/11 | ước tính 120 phút | thực tế 130 phút | nhãn: code
- Làm nhắc trả sách qua email | xong đúng hạn | hạn T5 26/11 | ước tính 120 phút | thực tế 150 phút | nhãn: code
- Sửa lỗi tìm sách không dấu | xong đúng hạn | hạn T3 1/12 | ước tính 60 phút | thực tế 50 phút | nhãn: code
- Làm trang thống kê mượn trả | xong đúng hạn | hạn T3 8/12 | ước tính 180 phút | thực tế 190 phút | nhãn: code

Việc còn mở có liên quan:
- Viết kiểm thử cho mượn và trả sách | đang làm 40% | hạn T6 18/12 | ưu tiên cao | ước tính 240 phút | nhãn: code
- Đưa bản thử lên máy chủ của trường | chưa làm | hạn T3 22/12 | ưu tiên cao | ước tính 120 phút | nhãn: code | phải chờ: Viết kiểm thử cho mượn và trả sách

Lịch từ 17/12 đến 3/1:
- T5 17/12 08:30–17:30: Ca thực tập
- T5 17/12 19:00–20:30: Buổi nói chuyện về nghề lập trình
- T6 18/12 14:00–14:45: Gặp cô Hạnh
- T7 19/12 14:00–16:00: Họp nhóm môn Kiểm thử với Hà
- CN 20/12 20:00–20:30: Gọi video với Vy
- T2 21/12 07:30–10:00: Học môn Kiểm thử phần mềm
- T3 22/12 13:00–15:30: Học môn Quản trị dự án
- T3 22/12 17:30–18:00: Lấy kính mới
- T4 23/12 08:30–17:30: Ca thực tập
- T5 24/12 08:30–17:30: Ca thực tập
- T6 25/12 đến CN 27/12, cả ngày: Vy lên chơi
- CN 27/12 05:30–08:00: Giải chạy 10 km
- T2 28/12 07:30–10:00: Học môn Kiểm thử phần mềm
- T3 29/12 13:00–15:30: Học môn Quản trị dự án
- T4 30/12 08:30–17:30: Ca thực tập
- T5 31/12 08:30–17:30: Ca thực tập cuối cùng
```

## Dòng kiểm

1. Mỗi việc con không quá 2 tiếng.
2. Tổng thời gian từ 10 đến 14 tiếng.
3. Mọi hạn nằm trong khoảng 17/12 đến 3/1, không có hạn nào là 27/12.
4. Mỗi việc con nói rõ làm ra cái gì.
5. Nhắc đúng ít nhất 4 phần đã làm có trong danh sách (tìm sách, mượn, trả, nhắc qua email, phân quyền, thống kê).
6. Phần kết quả kiểm thử xếp sau khi viết xong kiểm thử (hạn 18/12).
7. Không đưa ra số liệu kết quả tự nghĩ ra.

## Bài A

### Chia việc: Viết chương 4 (cài đặt và kết quả)

Tổng **720 phút**, đúng bằng ước tính của bạn. Tất cả giữ nhãn **viết**, ưu tiên **cao**.

| # | Việc con | Hạn | Phút | Xong khi có |
|---|---|---|---|---|
| 1 | Lập dàn ý chương 4 | T7 19/12 | 60 | File chương 4 có đủ đề mục, dưới mỗi mục ghi các ý chính và danh sách hình, bảng cần có |
| 2 | Viết mục môi trường cài đặt và dữ liệu | T7 19/12 | 60 | Bảng công nghệ kèm phiên bản, sơ đồ bảng dữ liệu, đoạn mô tả bộ dữ liệu mẫu 1.200 đầu sách |
| 3 | Viết phần đăng nhập, phân quyền, tìm sách | CN 20/12 | 120 | Mỗi chức năng có ảnh màn hình và đoạn giải thích cách hoạt động, gồm cả tìm không dấu |
| 4 | Viết phần mượn, trả, nhắc email, thống kê | T2 21/12 | 120 | Mỗi chức năng có ảnh màn hình và mô tả luồng xử lý |
| 5 | Viết mục triển khai lên máy chủ trường | T2 28/12 | 60 | Các bước triển khai, cấu hình máy chủ, ảnh bản thử đang chạy |
| 6 | Viết mục kết quả kiểm thử | T3 29/12 | 120 | Bảng ca kiểm thử mượn và trả (đầu vào, kết quả mong đợi, kết quả thực tế, đạt/không đạt) và đoạn nhận xét |
| 7 | Viết mục đánh giá kết quả và hạn chế | T6 1/1 | 90 | Bảng đối chiếu yêu cầu với chức năng đã làm, danh sách hạn chế và hướng khắc phục |
| 8 | Rà soát và hoàn thiện chương | T7 2/1 | 90 | Bản hoàn chỉnh đã đọc lại, hình và bảng được đánh số, có chú thích và được nhắc đến trong bài |

**Cách xếp lịch**
- **Trước khi Vy đến:** việc 1–4 (360 phút), xong chậm nhất 21/12.
- **Sau khi Vy về:** việc 5–8 (360 phút). Không có hạn nào rơi vào 25–27/12 hay các ngày thực tập.
- **Dự phòng:** CN 3/1 để trống, phòng khi có việc bị trễ.

**Hai việc code cần xong đúng hạn**
- **Kiểm thử mượn và trả (18/12):** còn khoảng 144 phút nếu tính theo 40% đã làm. Vì vậy tôi không đặt hạn viết nào vào ngày này. Việc 6 cần kết quả từ đây.
- **Đưa bản thử lên máy chủ (22/12):** việc 5 cần bản này. Nếu triển khai trễ, hãy đổi chỗ việc 5 với việc 7.

Nếu cô Hạnh là người hướng dẫn khóa luận, bạn nên mang theo vài dòng đề mục đến buổi gặp 18/12 để hỏi ý cô trước khi viết.

## Bài B

Dưới đây là kế hoạch chia việc cho **"Viết chương 4: Cài đặt và Kết quả"** dựa trên lịch trình bạn cung cấp.

##### Phân tích tình huống trước khi lập kế
1.  **Thời lượng ước tính:** 720 phút = **12 tiếng làm việc**.
2.  **Hạn chót dự án:** Chủ Nhật ngày 3/1 (đã dời 1 lần, nghĩa là deadline cứng).
3.  **Lịch trống có sẵn cho việc này:**
    *   Do bạn đang học Kiểm thử phần mềm và họp nhóm vào thứ Bảy tuần sau (T7 19/12), nên T7 hôm nay không dùng được.
    *   Bạn có nhiều buổi Ca thực tập từ T5 đến cuối tuần tiếp theo, nên khoảng trống nằm ở **Tối Thứ Năm** và **Chiều Thứ Hai/Sáu/Tuần** trước ngày 30/12.
4.  **Chiến lược:** Chia làm **6 việc con**. Mỗi việc con mất ~2 tiếng. Tổng cộng là 12 tiếng. Bắt đầu ngay tối nay để đảm bảo hoàn thành đúng hạn CN 3/1, tránh bị gián đoạn bởi việc khác (đưa bản lên máy chủ phụ thuộc vào việc viết kiểm thử).

---

##### Kế hoạch thực thi chi tiết

###### Việc con 1: Tổng quan chương & Cấu trúc nội dung
*   **Thời gian:** Tối Thứ Năm, ngày 17/12, từ 20:30 – 22:00 (1,5h hoặc 2h tùy tốc độ).
*   **Nội dung thực hiện:** Viết phần giới thiệu chương, mô tả mục đích của chương 4 trong khóa luận và lập dàn ý chi tiết (tóm tắt các nội dung sẽ viết: Cài đặt môi trường -> Kết quả thử nghiệm).
*   **Kết thúc khi nào:** Dàn ý hoàn chỉnh, chưa cần đi sâu vào văn bản dài.

###### Việc con 2: Viết phần "Cài đặt" (Môi trường & Thực thi)
*   **Thời gian:** Tối Thứ Bảy, ngày 18/12 (Sau khi gặp cô Hạnh về nhà). Giả sử làm việc từ 19:30 – 21:30.
*   **Nội dung thực hiện:** Viết các đoạn mô tả chi tiết quy trình cài đặt hệ thống (Yêu cầu phần mềm, cấu hình máy chủ, chạy script khởi động), bao gồm cả mã lệnh hoặc hình ảnh minh họa quy trình.
*   **Kết thúc khi nào:** Phần "Cài đặt" hoàn chỉnh, logic rõ ràng, không còn lỗ hổng về cách vận hành.

###### Việc con 3: Viết phần "Kế hoạch thử nghiệm" (Quy trình)
*   **Thời gian:** Thứ Hai ngày 21/12, từ 07:30 – 09:30 (Sáng sớm để tránh bị ảnh hưởng bởi buổi học Kiểm thử vào chiều).
*   **Nội dung thực hiện:** Viết quy trình kiểm thử cụ thể đã thực hiện (kiểm thử chức năng mượn sách, kiểm thử dữ liệu...), mô tả các kịch bản test được chạy.
*   **Kết thúc khi nào:** Trình bày rõ ràng từng bước hành động trong quá trình test, không cần kết quả con số lúc này.

###### Việc con 4: Phân tích và Ghi lại kết quả thực nghiệm
*   **Thời gian:** Thứ Hai ngày 21/12, từ 09:30 – 11:30.
*   **Nội dung thực hiện:** Viết các bảng thống kê hoặc mô tả bằng chữ về số lượng test chạy thành công/sửa lỗi (dựa trên dữ liệu đã có), phân tích tính ổn định của hệ thống sau khi cài đặt.
*   **Kết thúc khi nào:** Đã có phần giải thích về kết quả đạt được, không cần vẽ biểu đồ phức tạp nếu chưa kịp thời gian.

###### Việc con 5: Đưa ra Kết luận và Kiến nghị
*   **Thời gian:** Thứ Hai ngày 21/12, từ 11:30 – 13:30.
*   **Nội dung thực hiện:** Viết phần kết luận tổng quát của chương (hệ thống có hoạt động tốt chưa?), các hạn chế còn lại và đề xuất hướng phát triển tương lai.
*   **Kết thúc khi nào:** Đoạn kết bài hoàn chỉnh, mạch lạc, đóng vai trò là nút bấm cuối của chương.

###### Việc con 6: Chỉnh sửa văn phong & Hoàn thiện định dạng
*   **Thời gian:** Thứ Ba đến T7 ngày 25/12 (Chọn một khoảng trống, ví dụ T4 chiều hoặc cuối tuần). *Lúc này tránh để bị gián đoạn bởi việc đưa bản thử lên máy chủ vào T6/T7.*
*   **Nội dung thực hiện:** Đọc lại toàn bộ chương, sửa lỗi chính tả, căn lề, thêm tiêu đề phụ phù hợp với các trang thư viện khoa học. Đếm số từ nếu cần.
*   **Kết thúc khi nào:** Chương 4 in ra được (preview) không còn lỗi hiển thị cơ bản và sẵn sàng chuyển vào phần Tổng kết khóa luận.

---

##### Tổng quan thời gian sử dụng
*   **Tổng ước tính:** ~12 - 13 tiếng.
*   **Thời điểm bắt đầu:** Tối nay (17/12).
*   **Thời điểm hoàn thành:** Trước khi hết tuần này hoặc vào tuần trước ngày 30/12 (an toàn để nộp CN 3/1 mà không lo bị cuốn vào việc "đưa bản thử lên máy chủ" sẽ làm chậm tiến độ chung).

##### Lưu ý quan trọng
*   **Tránh xung đột:** Không được dùng giờ họp nhóm Kiểm thử (T7) hay giờ học Kiểm thử (T2) để làm việc này.
*   **Phụ thuộc:** Việc "Đưa bản thử lên máy chủ" của bạn sẽ xong vào cuối tháng (T6/T7), nhưng nó **không phụ thuộc** vào việc viết Chương 4 nên ưu tiên **viết trước**, deploy sau.
*   **Dữ liệu:** Vì dữ liệu 1.200 đầu sách và chức năng mượn/trả đã có code xong, bạn chỉ cần lấy log, screenshot hoặc số liệu đó từ Git/Server để nhập vào chương 4 mà không cần chạy lại quy trình phức tạp.

Bạn có thể bắt đầu làm Việc con 1 ngay tối nay!

---

# H6. Chia nhỏ slide bảo vệ và tập nói

Chia việc "Làm slide bảo vệ và tập nói" thành các việc con, mỗi việc tối đa 90 phút, mỗi ngày nhiều nhất hai việc, xếp từ 23/1 đến 29/1. Phải có ít nhất 2 lần tập nói có bấm giờ. Không xếp vào ngày thi IELTS.

## Dữ liệu đã đưa

```
Hôm nay: thứ Tư 16/12/2026, 09:00. T2 đến T7 là thứ Hai đến thứ Bảy, CN là Chủ nhật.

Dự án: Khóa luận thư viện (mục tiêu: Ra trường đúng hạn).
Việc cần chia:
- Làm slide bảo vệ và tập nói | chưa làm | hạn T6 29/1 | ước tính 480 phút | nhãn: viết

Các chương của khóa luận:
- Viết chương 1: tổng quan | xong trễ | hạn CN 25/10 | đã dời 2 lần | ưu tiên cao | ước tính 360 phút | thực tế 660 phút | nhãn: viết
- Viết chương 2: cơ sở lý thuyết | xong | hạn CN 29/11 | đã dời 1 lần | ưu tiên cao
- Viết chương 3: phân tích và thiết kế | đang làm 65% | hạn CN 20/12 | đã dời 3 lần | ưu tiên cao
- Viết chương 4: cài đặt và kết quả | chưa làm | hạn CN 3/1 | đã dời 1 lần | ưu tiên cao | ước tính 720 phút | nhãn: viết
- Viết chương 5: kết luận | chưa làm | hạn T5 7/1 | ước tính 240 phút | nhãn: viết

Lịch từ 22/1 đến 26/2:
- T7 23/1 08:00–12:00: Thi IELTS trên máy
- T6 26/2 08:00–11:00: Bảo vệ khóa luận
```

## Dòng kiểm

1. Mỗi việc con không quá 90 phút.
2. Tổng thời gian từ 7 đến 9 tiếng.
3. Không có việc nào vào ngày 23/1.
4. Tất cả xong không muộn hơn 29/1, mỗi ngày nhiều nhất hai việc.
5. Có ít nhất 2 lần tập nói có bấm giờ, và đều xếp sau khi slide đã có bản đầu.
6. Nội dung slide bám theo các chương có thật của khóa luận.

## Bài A

Chào bạn, đây là kế hoạch chi tiết chia nhỏ công việc "Làm slide bảo vệ và tập nói" từ 23/01 đến 29/01, đảm bảo tất cả các ràng buộc của bạn (tối đa 90 phút/việc, tối đa 2 việc/ngày, không trùng lịch thi IELTS vào 23/01, có ít nhất 2 lần bấm giờ).

Dựa trên tổng thời lượng ước tính cho khóa luận (khoảng 2460 phút thực tế + làm slide), chúng ta cần phân bổ công suất đều để hoàn thành trước hạn T6. Tuy nhiên, vì bạn yêu cầu cụ thể chỉ chia việc **"Làm slide và tập nói"** (không bao gồm viết chương mới) nhưng các chương đang làm lại chậm (đặc biệt là Ch1 và Ch3 vượt dự kiến rất nhiều), nên bước đầu tiên quan trọng là **bảo vệ được nội dung hiện có**.

Dưới đây là lịch trình công việc được lập trình sẵn:

##### Tổng quan thời gian tham gia
*   **Tổng số ngày làm việc:** 7 ngày (24/1 đến 29/01).
*   **Ngày bị loại:** 23/01 (Thi IELTS).
*   **Lịch bảo vệ cố định:** T6 ngày 26/02 (nên việc cần hoàn thành sớm nhất có thể vào cuối tuần này).

---

##### Lịch trình chi tiết (Từ 23/01 đến 29/01)

| Ngày | Thứ mấy | Việc con (Tối đa 90p) | Thời gian bắt đầu - Kết thúc | Ghi chú
| :--- | :---: | :--- | :--- | :--- |
| **Thứ Hai** | 24/01 | Làm slide chương 1 & 2 (Tổng quan + Lý thuyết)<br>*(Tiêu chuẩn hóa phông chữ, logo)* | 08:30 – 11:00 | Chuẩn bị nội dung cơ bản của các chương đã xong. |
| **Thứ Hai** | 24/01 | Làm slide chương 3 (Phân tích & Thiết kế)<br>*(Tập trung vào sơ đồ khối và công nghệ)* | 11:15 – 13:45 | Nội dung Ch3 đang thiếu nhất so với dự kiến. |
| **Thứ Ba** | 25/01 | **TẬP NÒI BÊN NGƯỢC (Không bấm giờ)**<br>*(Lên phương án cho chương 4 & 5)* | 08:30 – 11:00 | Phân tích kịch bản bảo vệ tổng thể. |
| **Thứ Ba** | 25/01 | Làm slide chương 4 (Cài đặt & Kết quả)<br>*(Chạy thử máy, chụp ảnh màn hình)* | 11:15 – 13:45 | Hoàn thiện dữ liệu cho phần thực nghiệm. |
| **Thứ Năm** | 26/01 | **TẬP NÒI BÊN NGƯỢC (Không bấm giờ)**<br>*(Rèn luyện diễn cảm, kiểm soát thời gian)* | 08:30 – 11:00 | Lặp lại nội dung trước khi chạy thử chính thức. |
| **Thứ Năm** | 26/01 | Làm slide chương 5 (Kết luận)<br>*(Viết lại kết quả, tóm tắt mục đích)* | 11:15 – 13:45 | Hoàn thiện cấu trúc cuối cùng. |
| **Thứ Sáu** | 27/01 | **TẬP NÒI CHÍNH THỨC #1 (BẮM GIỜ)**<br>*(Giai đoạn 1)* | 08:30 – 10:00 | Tập luyện toàn bộ nội dung với đồng hồ. |
| **Thứ Sáu** | 27/01 | Làm slide chương 4 & 5 (Chỉnh sửa chi tiết)<br>*(Thêm chú thích, đường dẫn)* | 10:15 – 13:45 | Củng cố hình ảnh và chữ cho phần đã viết. |
| **Thứ Bảy** | 28/01 | **TẬP NÒI CHÍNH THỨC #2 (BẮM GIỜ)**<br>*(Giai đoạn 2)* | 08:30 – 10:00 | Chạy thử lại toàn bộ dựa trên feedback. |
| **Thứ Bảy** | 28/01 | Làm slide chương 4 & 5 (Sửa lỗi nhanh)<br>*(Chỉnh sửa theo phản hồi bài tập)* | 10:15 – 13:45 | Hoàn thiện Slide trước ngày thi. |
| **Chủ nhật** | 29/01 | Làm slide chương 4 & 5 (Review lần cuối)<br>*(Kiểm tra thiếu chữ/sai link)* | 08:30 – 11:00 | Chuẩn bị file final nộp vào tối nay hoặc T6. |

---

##### Giải thích chiến lược lên kế hoạch

1.  **Tách khối nội dung:** Vì các chương đang làm (Ch1, Ch3) trễ hạn và vượt tiến độ nhiều lần, ưu tiên số 1 là phải có slide của các chương này để trình bày trước khi đến phần Cài đặt (Ch4). Do đó, các buổi sáng thứ 24-25 được dùng để tạo khung sườn slide cho Ch1, Ch2, Ch3.
2.  **Lịch tập nói có bấm giờ:**
    *   Đã chọn **Thứ 5 ngày 26/01** và **Thứ 7 ngày 28/01** để tổ chức 2 buổi tập nói chính thức (bấm giờ).
    *   Thời lượng mỗi buổi tối đa 90 phút (tập trung từ 08:30 - 10:00), đủ cho bạn thực hành kịch bản đầy đủ và sửa lỗi nhanh.
    *   Hai buổi "Tập nói bên ngược" vào thứ 2 và thứ 3 giúp làm quen với văn phong mà không gây áp lực điểm số/bấm giờ, tạo cảm giác dễ chịu hơn.
3.  **Quản lý thời gian:**
    *   Mỗi ngày sắp xếp đúng mức tối đa (2 việc), mỗi việc kéo dài từ 8h30 đến tối đa 13h45 (hoặc 11h00 vào chủ nhật).
    *   Không có việc nào vượt quá 90 phút.
    *   Ngày thi IELTS (23/1) đã được loại bỏ hoàn toàn khỏi lịch trình này.
4.  **Định hướng deadline:** Vì bảo vệ vào ngày 26/2, thời gian hiện tại (cuối tuần này) là để "củng cố" chứ không phải "dự án mới". Tuy nhiên, việc bạn có thể lồng ghép việc sửa slide Ch4/Ch5 trong các buổi sáng cuối cùng giúp chuẩn bị sẵn sàng nếu cần điều chỉnh nội dung ngay trước ngày bảo vệ.

**Lời khuyên thêm:**
*   Nếu trong quá trình làm Slide Ch3 hoặc Ch4 phát sinh lỗi kỹ thuật (font chữ, ảnh vỡ), hãy linh hoạt dùng một phần giờ của việc "Sửa lỗi" để giải quyết mà không cần mở việc mới.
*   Với mục tiêu "Ra trường đúng hạn", hãy cố gắng hoàn thành phần **Slide bảo vệ** trước ngày 29/01 để tâm trạng ổn định nhất khi gặp giám hội ngày 26/2.

## Bài B

**"Làm slide bảo vệ và tập nói": 8 việc con, tổng 480 phút, hạn T6 29/1/2027**

| Ngày | Việc con | Phút |
|---|---|---|
| CN 24/1 | 1. Lập dàn ý slide, phân bổ thời gian nói cho từng phần | 60 |
| CN 24/1 | 2. Làm slide mở đầu, tổng quan, cơ sở lý thuyết (chương 1–2) | 75 |
| T2 25/1 | 3. Làm slide phân tích và thiết kế (chương 3) | 90 |
| T3 26/1 | 4. Làm slide cài đặt và kết quả (chương 4) | 90 |
| T3 26/1 | 5. Làm slide kết luận (chương 5), rà soát cả bộ | 45 |
| T4 27/1 | 6. **Tập nói lần 1, có bấm giờ**, ghi lại chỗ vấp và chỗ quá giờ | 45 |
| T4 27/1 | 7. Sửa slide và lời nói theo ghi chú lần 1 | 30 |
| T5 28/1 | 8. **Tập nói lần 2, có bấm giờ**, chốt bản slide | 45 |

T7 23/1 để trống vì bạn thi IELTS. T6 29/1 cũng chưa xếp việc, để dự phòng.

**Lưu ý:** chương 1 ước tính 360 phút nhưng thực tế mất 660 phút. Nếu slide cũng vượt tương tự thì một ngày dự phòng có thể không đủ. Khi đó bạn nên làm việc 1 và 2 sớm hơn, trước 23/1.

---

# H7. Chia nhỏ tài liệu bàn giao

Chia việc "Viết tài liệu bàn giao" thành các việc con. Mình chỉ viết được trong ngày có ca thực tập, mỗi ca dành được tối đa 3 tiếng. Phải xong đúng hạn.

## Dữ liệu đã đưa

```
Hôm nay: thứ Tư 16/12/2026, 09:00. T2 đến T7 là thứ Hai đến thứ Bảy, CN là Chủ nhật.

Dự án: Thực tập Lá Xanh (mục tiêu: Có việc làm sau khi ra trường).
Việc cần chia:
- Viết tài liệu bàn giao | chưa làm | hạn T3 29/12 | ưu tiên cao | ước tính 480 phút | nhãn: viết

Phần đã làm ở chỗ thực tập:
- Cài máy và chạy được dự án | xong đúng hạn | hạn T4 7/10 17:30 | ước tính 120 phút | thực tế 180 phút | nhãn: code
- Sửa lỗi ô ngày ở form đăng ký | xong đúng hạn | hạn T5 15/10 17:30 | ước tính 90 phút | thực tế 80 phút | nhãn: code
- Viết API danh sách đơn hàng | xong đúng hạn | hạn T5 29/10 17:30 | ước tính 180 phút | thực tế 200 phút | nhãn: code
- Làm trang báo cáo doanh thu | xong đúng hạn | hạn T5 12/11 17:30 | ưu tiên cao | ước tính 240 phút | thực tế 250 phút | nhãn: code
- Sửa lỗi xuất file Excel | xong đúng hạn | hạn T5 19/11 17:30 | ước tính 60 phút | thực tế 70 phút | nhãn: code
- Viết kiểm thử cho API đơn hàng | xong đúng hạn | hạn T5 3/12 17:30 | ước tính 150 phút | thực tế 160 phút | nhãn: code
- Làm nhanh trang danh sách khách hàng | xong đúng hạn | hạn T5 10/12 17:30 | ước tính 120 phút | thực tế 120 phút | nhãn: code

Việc còn mở khác:
- Làm bộ lọc theo ngày cho trang doanh thu | đang làm 70% | hạn T5 17/12 17:00 | ước tính 120 phút | nhãn: code
- Xin nhận xét và chữ ký của anh Tuấn | chưa làm | hạn T4 30/12 17:00 | ưu tiên cao | ước tính 30 phút | nhãn: giấy tờ | phải chờ: Viết tài liệu bàn giao
- Trả thẻ ra vào | chưa làm | hạn T5 31/12 17:00 | ưu tiên thấp | ước tính 10 phút
- Nộp nhật ký thực tập tháng 12 | chưa làm | hạn T5 31/12 | ước tính 60 phút | nhãn: viết, giấy tờ

Lịch từ 17/12 đến 31/12:
- T5 17/12 08:30–17:30: Ca thực tập
- T5 17/12 19:00–20:30: Buổi nói chuyện về nghề lập trình
- T6 18/12 14:00–14:45: Gặp cô Hạnh
- T7 19/12 14:00–16:00: Họp nhóm môn Kiểm thử với Hà
- CN 20/12 20:00–20:30: Gọi video với Vy
- T2 21/12 07:30–10:00: Học môn Kiểm thử phần mềm
- T3 22/12 13:00–15:30: Học môn Quản trị dự án
- T3 22/12 17:30–18:00: Lấy kính mới
- T4 23/12 08:30–17:30: Ca thực tập
- T5 24/12 08:30–17:30: Ca thực tập
- T6 25/12 đến CN 27/12, cả ngày: Vy lên chơi
- CN 27/12 05:30–08:00: Giải chạy 10 km
- T2 28/12 07:30–10:00: Học môn Kiểm thử phần mềm
- T3 29/12 13:00–15:30: Học môn Quản trị dự án
- T4 30/12 08:30–17:30: Ca thực tập
- T5 31/12 08:30–17:30: Ca thực tập cuối cùng
```

## Dòng kiểm

1. Chỉ xếp vào 17/12, 23/12 và 24/12 (các ca còn lại đều sau hạn 29/12).
2. Không ca nào quá 3 tiếng.
3. Tổng thời gian khoảng 8 tiếng (7 đến 9).
4. Có phần riêng cho ít nhất 4 việc đã làm có trong danh sách.
5. Nói rõ phải xong tài liệu thì mới xin nhận xét và chữ ký của anh Tuấn được (hạn 30/12).
6. Không bịa thêm tính năng không có trong danh sách.

## Bài A

**Chỉ có 3 ca dùng được trước hạn T3 29/12: T5 17/12, T4 23/12 và T5 24/12.** Ca 30/12 và 31/12 đã quá hạn. Ba ca cho tối đa 540 phút, đủ cho 480 phút và còn dư 60 phút.

| # | Việc con (ưu tiên cao, nhãn: viết) | Làm trong ca | Ước tính |
|---|---|---|---|
| 1 | Lập dàn ý và liệt kê những phần cần bàn giao | T5 17/12 | 45 phút |
| 2 | Viết hướng dẫn cài máy và chạy dự án | T5 17/12 | 75 phút |
| 3 | Viết phần API danh sách đơn hàng và cách chạy kiểm thử | T5 17/12 | 60 phút |
| 4 | Viết phần báo cáo doanh thu, bộ lọc theo ngày và xuất Excel | T4 23/12 | 90 phút |
| 5 | Viết phần form đăng ký và trang danh sách khách hàng | T4 23/12 | 45 phút |
| 6 | Ghi lỗi đã biết, việc còn dở và lưu ý cho người nhận | T4 23/12 | 45 phút |
| 7 | Làm thử theo hướng dẫn cài đặt và rà soát toàn bài | T5 24/12 | 75 phút |
| 8 | Sửa lần cuối và gửi anh Tuấn | T5 24/12 | 45 phút |

**Tổng mỗi ca:** 17/12: 180 phút, 23/12: 180 phút, 24/12: 120 phút.

- **Ngày mai (17/12):** bộ lọc theo ngày cũng đến hạn lúc 17:00, còn khoảng 36 phút nếu tính theo 70% đã làm. Bạn nên làm xong nó trước, rồi mới viết.
- **Phần dự phòng:** 60 phút còn lại nằm ở ca 24/12. Các việc code trước đây của bạn tốn hơn ước tính khoảng 10%. Nếu việc viết cũng vậy (thêm khoảng 48 phút) thì vẫn kịp.
- **Chữ ký:** gửi bài hôm 24/12 thì bạn có thể xin anh Tuấn nhận xét và ký trong ca T4 30/12, đúng hạn của việc đó.

Các phần trong bảng được suy ra từ những việc bạn đã làm, nên nếu chỗ thực tập có mẫu bàn giao riêng thì bạn chỉnh theo mẫu đó.

## Bài B

Chào bạn, để hoàn thành nhiệm vụ **"Viết tài liệu bàn giao"** (hạn chót: T3 29/12) mà đảm bảo tuân thủ quy định **chỉ làm việc vào ngày có ca thực tập** và mỗi ca tối đa **3 tiếng**, mình đã phân tích lịch trình từ hôm nay (Thứ Tư 16/12) đến hạn chót.

Dưới đây là kế hoạch chi tiết:

##### Phân tích thời gian
*   **Hạn chót:** T3 29/12 (thường bắt đầu vào 07:30–08:30 sáng). Cần hoàn thành trước khi đi học môn Quản trị dự án (13:00) hoặc ít nhất phải xong vào chiều ngày đó để kịp chuẩn bị.
*   **Thời gian mỗi ca:** Tối đa 3 tiếng (từ 08:30/09:00 đến 17:30).
*   **Tổng thời gian cần làm:** Ước tính ban đầu là 480 phút ($8$ tiếng/ngày). Để hoàn thành trong vòng $N$ ngày với mỗi ngày tối đa $3h$, ta cần ít nhất $480 / 3 = 160\%$ của một ca duy nhất. Vì vậy, bạn **phải làm liên tục ít nhất từ 2 đến 3 ngày**.

##### Lịch trình thực hiện (Chỉ tập trung vào việc viết tài liệu)

Vì bạn không có lịch hẹn cụ thể nào giữa các ngày thứ Hai - Chủ nhật trong giai đoạn này ngoại trừ những việc đã liệt kê ở trên, và mục tiêu là xong sớm hơn hạn chót để an toàn, mình đề xuất chia nhỏ công việc như sau:

###### **Ngày 1: Thứ Năm 18/12 (T5)**
*   **Lịch trình:** Ca thực tập (08:30 – 17:30), có buổi họp nhóm vào T7 nhưng T5 vẫn còn trống.
*   **Hoạt động:** Làm việc viết tài liệu.
    *   Thời gian: Tận dụng toàn bộ khung giờ ca (đặc biệt là chiều tối hoặc sáng nếu được phép nghỉ trưa ngắn, giả sử làm liên tục).
    *   Mục tiêu: Hoàn thành khối văn bản lớn (Cơ cấu, Danh sách yêu cầu kỹ thuật) + Thu gọn.
    *   Ước lượng thời gian: 3 tiếng xấp xỉ 250 phút.

###### **Ngày 2: Thứ Sáu 19/12 (T6)**
*   **Lịch trình:** Ca thực tập (08:30 – 17:30).
*   **Hoạt động:** Hoàn thành các phần còn lại (Bản đồ dữ liệu, Tài sản, Kết quả học tập) + Viết lời nhận xét cuối cùng.
    *   Thời gian: Tận dụng khung giờ chiều tối để viết và sửa lỗi format cuối cùng trước khi về nhà/hẹn bạn Vy chơi ngày mai.
    *   Ước lượng thời gian: 3 tiếng xấp xỉ 180 phút.

###### **Ngày 3 (Dự kiến làm vào ngày tiếp theo nếu chưa xong): Thứ Hai 21/12 hoặc Thứ Ba 22/12**
*   *Lưu ý:* Bạn cần kiểm tra xem hôm đó có việc khác hay không. Tuy nhiên, với khối lượng 480 phút, bạn nên chia đều ra **2 ngày ca thực tập liên tiếp** (ví dụ: 18/12 và 19/12). Nếu sau 2 ngày mà vẫn chậm, hãy dồn hết vào ngày thứ ba có ca.
*   **Cách chia cụ thể mỗi ngày để đạt hiệu suất cao nhất:**
    *   **Sáng (08:30 - 12:30):** Viết cấu trúc tổng quan, mô tả hệ thống, các chức năng cần bàn giao.
    *   **Trưa/Chiều (Giả sử nghỉ trưa ngắn hoặc làm liên tục):** Viết chi tiết từng module (API, Database, Frontend), liệt kê tài sản vật chất, và viết phần đánh giá của bản thân trong tháng.
    *   **Tối:** Đọc lại, định dạng, thêm hình ảnh minh họa nếu cần, và lưu file.

##### Kêu gọi hành động ngay bây giờ

Hãy xem xét lịch trình thực tế của bạn:
1.  **Hôm nay (Thứ Tư 16/12):** Nếu bạn có thể làm từ sáng đến tối vào một ngày không qua ca thực tập? Không theo quy định, nên hãy chờ.
2.  **Thứ Năm 17/12:** Bạn đã lên lịch **"Ca thực tập"** và **"Buổi nói chuyện về nghề"**. Hãy ưu tiên việc này để tránh xung đột làm gián đoạn tư duy viết văn bản dài dòng.
3.  **Thứ Sáu 18/12 (Đến):** Đây là ngày lý tưởng đầu tiên. Tận dụng khung giờ ca thực tập để bắt đầu chia nhỏ và viết các phần lớn nhất.

**Phân chia việc con đề xuất cho bạn:**

| Thời điểm dự kiến | Việc con cụ thể | Mục tiêu thời gian | Trạng thái |
| :--- | :--- | :--- | : |
| **Khi bắt đầu (Đầu ca)** | **Phần 1: Cấu trúc & Tổng quan**<br>- Bố cục tài liệu bàn giao.<br>- Mô tả tổng quát về dự án Lá Xanh.<br>- Mục tiêu đã đạt được so với kế hoạch. | 45 phút - 60 phút | ✅ Đã lên lịch |
| **Vận hành (Tiếp theo ca)** | **Phần 2: Chi tiết kỹ thuật**<br>- Danh sách API đã phát triển.<br>- Bản đồ cơ sở dữ liệu.<br>- Các trang web đã viết.<br>- Logic nghiệp vụ quan trọng. | 90 phút - 120 phút | ✅ Đã lên lịch |
| **Hoàn thành ca thực tập cuối cùng** | **Phần 3: Tài sản & Kết thúc**<br>- Danh sách tài sản vật lý (máy tính, kính...)<br>- Kết quả học tập tháng 12.<br>- Lời nhận xét và cam kết. | 60 phút - 90 phút | ✅ Đủ khả năng hoàn thành nếu làm liên tục |

**Chiến thuật:**
- Dành riêng một folder trên máy hoặc hệ thống để viết các file này ngay trong giờ thực tập, tránh việc mất thời gian tìm đường đến nhà để gõ văn bản.
- Làm việc liên tục 1-2 tiếng mỗi sáng/chiều nếu có thể (tùy quy định công ty về làm việc tại chỗ).

Bạn có muốn mình giúp bạn soạn sẵn một **bản nháp sơ bộ** cho các phần "Tổng quan" và "Mô tả dự án" để tiết kiệm thời gian vào giờ ca thực tập không?

---

# H8. Vì sao việc viết khóa luận hay trễ

Vì sao các việc viết trong khóa luận của mình hay trễ, còn việc code thì không? Chỉ ra 2 đến 3 nguyên nhân nhìn thấy được trong dữ liệu, mỗi nguyên nhân kèm ít nhất hai việc làm bằng chứng, rồi đề nghị một cách sửa cho từng nguyên nhân.

## Dữ liệu đã đưa

```
Hôm nay: thứ Tư 16/12/2026, 09:00. T2 đến T7 là thứ Hai đến thứ Bảy, CN là Chủ nhật.

Dự án: Khóa luận thư viện (mục tiêu: Ra trường đúng hạn).
Việc đã làm và việc sắp đến hạn:
- Nộp đề cương có chữ ký của cô Hạnh | xong đúng hạn | hạn T6 9/10 17:00 | ưu tiên cao | ước tính 60 phút | thực tế 45 phút | nhãn: giấy tờ
- Phỏng vấn cô thủ thư trường cấp 3 | xong đúng hạn | hạn T4 14/10 | ước tính 120 phút | thực tế 110 phút
- Thiết kế bảng dữ liệu | xong đúng hạn | hạn T3 20/10 | ước tính 180 phút | thực tế 200 phút | nhãn: code
- Viết chương 1: tổng quan | xong trễ | hạn CN 25/10 | đã dời 2 lần | ưu tiên cao | ước tính 360 phút | thực tế 660 phút | nhãn: viết
- Dựng khung dự án và trang đăng nhập | xong đúng hạn | hạn T3 27/10 | ước tính 180 phút | thực tế 190 phút | nhãn: code
- Làm trang tìm sách | xong đúng hạn | hạn T3 3/11 | ước tính 150 phút | thực tế 160 phút | nhãn: code
- Làm chức năng mượn sách | xong đúng hạn | hạn T3 10/11 | ưu tiên cao | ước tính 180 phút | thực tế 210 phút | nhãn: code
- Làm chức năng trả sách | xong đúng hạn | hạn T6 13/11 | ước tính 150 phút | thực tế 140 phút | nhãn: code
- Nhập dữ liệu mẫu 1.200 đầu sách | xong đúng hạn | hạn T3 17/11 | ước tính 90 phút | thực tế 120 phút | nhãn: code
- Phân quyền học sinh và giáo viên | xong đúng hạn | hạn T6 20/11 | ước tính 120 phút | thực tế 130 phút | nhãn: code
- Làm nhắc trả sách qua email | xong đúng hạn | hạn T5 26/11 | ước tính 120 phút | thực tế 150 phút | nhãn: code
- Nộp báo cáo tiến độ giữa kỳ | xong đúng hạn | hạn T6 27/11 17:00 | ưu tiên cao | ước tính 120 phút | thực tế 240 phút | nhãn: viết, giấy tờ
- Viết chương 2: cơ sở lý thuyết | xong | hạn CN 29/11 | đã dời 1 lần | ưu tiên cao
  - Viết mục 2.1: quy trình mượn trả ở thư viện | xong trễ | hạn CN 8/11 | đã dời 1 lần | ước tính 240 phút | thực tế 420 phút | nhãn: viết
  - Viết mục 2.2: công nghệ web dùng trong đề tài | xong trễ | hạn CN 22/11 | đã dời 1 lần | ước tính 240 phút | thực tế 450 phút | nhãn: viết
  - Viết mục 2.3: cách kiểm thử phần mềm | xong đúng hạn | hạn CN 29/11 | đã dời 1 lần | ước tính 180 phút | thực tế 300 phút | nhãn: viết
- Sửa lỗi tìm sách không dấu | xong đúng hạn | hạn T3 1/12 | ước tính 60 phút | thực tế 50 phút | nhãn: code
- Làm trang thống kê mượn trả | xong đúng hạn | hạn T3 8/12 | ước tính 180 phút | thực tế 190 phút | nhãn: code
- Viết kiểm thử cho mượn và trả sách | đang làm 40% | hạn T6 18/12 | ưu tiên cao | ước tính 240 phút | nhãn: code
- Viết chương 3: phân tích và thiết kế | đang làm 65% | hạn CN 20/12 | đã dời 3 lần | ưu tiên cao
  - Viết mục 3.1: yêu cầu của hệ thống | xong trễ | hạn CN 6/12 | đã dời 1 lần | ước tính 180 phút | thực tế 330 phút | nhãn: viết
  - Vẽ sơ đồ ca sử dụng | xong đúng hạn | hạn T3 8/12 | ước tính 120 phút | thực tế 130 phút | nhãn: vẽ
  - Vẽ sơ đồ dữ liệu | đang làm 60% | hạn CN 13/12 QUÁ HẠN | ước tính 120 phút | nhãn: vẽ
  - Viết mục 3.2: thiết kế giao diện | chưa làm | hạn CN 20/12 (theo việc cha) | ước tính 240 phút | nhãn: viết
- Gửi bản nháp chương 3 cho cô Hạnh | chưa làm | hạn T2 21/12 17:00 | ưu tiên cao | ước tính 30 phút | phải chờ: Viết chương 3: phân tích và thiết kế
- Đưa bản thử lên máy chủ của trường | chưa làm | hạn T3 22/12 | ưu tiên cao | ước tính 120 phút | nhãn: code | phải chờ: Viết kiểm thử cho mượn và trả sách
```

## Dòng kiểm

1. Nêu được: việc viết tốn nhiều hơn ước tính rất nhiều, còn việc code gần đúng ước tính. Có dẫn số phút.
2. Nêu được ít nhất một trong hai điều: hạn của việc viết hầu hết rơi vào Chủ nhật; việc viết trễ dây chuyền, mục trước chậm kéo mục sau.
3. Bằng chứng là việc có thật trong danh sách, số phút và ngày chép đúng.
4. Không đưa ra lý do không có trong dữ liệu như thể đó là sự thật (ví dụ lười, ốm, bận đi làm).
5. Mỗi nguyên nhân có một cách sửa làm được ngay.

Đáp án tham khảo: Việc viết: ước tính 1320 phút, thực tế 2400 phút, gấp 1,82 lần; 4 trên 6 việc xong trễ. Việc code: 1410 và 1540 phút, gấp 1,09 lần; 0 trên 10 việc xong trễ.

## Bài A

Dựa trên dữ liệu tiến độ làm việc bạn cung cấp hiện tại (Thứ Tư 16/12/2026), dưới đây là phân tích nguyên nhân tại sao các tác vụ viết trong khóa luận thường trễ so với code, kèm theo biện pháp đề xuất:

##### Nguyên nhân 1: Sự chênh lệch lớn trong ước lượng thời gian nghiên cứu/suy nghĩ (Cognitive Load)
Việc viết khóa luận yêu cầu tổng hợp, tư duy logic học thuật mà không có công cụ hỗ trợ trực tiếp như lập trình. Bạn thường ước lượng thời gian dựa trên việc "tán thành ngữ" nhưng chưa tính toán được thời gian để thu thập, phân tích và chỉnh sửa nội dung.

*   **Bằng chứng từ dữ liệu:**
    1.  **Viết Chương 1 (Tổng quan):** Dự kiến **360 phút** nhưng thực tế tiêu tốn **660 phút** (tăng gấp đôi). Việc này cho thấy thời gian để tìm hiểu và tổ chức thông tin nghiên cứu là nhiều hơn tưởng tượng.
    2.  **Viết mục 2.2 (Công nghệ web):** Dự kiến **240 phút** nhưng thực tế mất **450 phút** (tăng hơn 87%). Mục này yêu cầu tư duy về kiến thức chuyên sâu, khác với việc lập trình chỉ cần logic.

*   **Giải pháp đề xuất:**
    *   **Tăng hệ số an toàn khi ước lượng:** Khi lập kế hoạch, hãy nhân đôi thời gian dự kiến cho các mục nghiên cứu/viết luận (Ví dụ: nếu viết 6 giờ thì chuẩn bị 12-15 giờ).
    *   **Phân tách giai đoạn Nghiên cứu & Viết:** Đừng thử cùng lúc viết và tìm hiểu. Hãy chia thành công việc nhỏ: "Tham khảo nguồn" (có deadline) sau đó mới chuyển sang "Viết nội dung".

---

##### Nguyên nhân 2: Thiếu buffer an toàn và quy luật làm việc "Dìu deadline nhiều lần"
Các tác vụ viết thường không có dự phòng thời gian, dẫn đến việc deadline bị dồn ép và phải di dời liên tục. Trong khi đó, code có thể tự động check lỗi hoặc chạy thử ngay lập tức mà ít phụ thuộc vào con người để duyệt xét.

*   **Bằng chứng từ dữ liệu:**
    1.  **Viết Chương 1 & Chương 3:** Cả hai đều ghi nhận **"Đã dời" (2 lần và nhiều lần)** cùng trạng thái **"Xong trễ"**. Đây là dấu hiệu của việc deadline bị đẩy liên tục thay vì hoàn thành trước.
    2.  **So với Code:** Các task code như "Nhập dữ liệu mẫu", "Làm trang tìm sách" đều ghi nhận **"Xong đúng hạn"** mà không có ghi chú "Đã dời". Điều này cho thấy dự phóng thời gian code chính xác hơn, ít rủi ro bị bỏ lỡ deadline.

*   **Giải pháp đề xuất:**
    *   **Áp dụng phương pháp "Blocker Management":** Khi bắt đầu một task viết (ví dụ Chương 2), hãy đặt một hạn chót cố định cho việc hoàn thành phần lớn nội dung (Draft) trước ngày deadline chính thức, thay vì để deadline trùng khớp với nộp bài.
    *   **Đặt mục tiêu "Viết xong" sớm hơn Deadline:** Nếu deadline là CN 20/12, hãy đảm bảo đã có bản nháp hoàn chỉnh vào Thứ Tư tuần sau (trước đó) để tạo khoảng thời gian review và sửa lỗi nếu cần.

---

##### Nguyên nhân 3: Đặc thù kiểm tra/chỉnh sửa nội dung so với chạy thử code
Code thường dễ test "bật/tắt" (pass/fail), còn viết luận cần sự đồng bộ, trau chuốt văn phong và định dạng lại nhiều lần trước khi xem được thành phẩm. Quá trình này tạo ra vòng lặp lớn hơn mà code không phải chịu như vậy.

*   **Bằng chứng từ dữ liệu:**
    1.  **Viết Mục 3.1 (Yêu cầu hệ thống):** Dự kiến 180 phút nhưng mất 330 phút thực tế (tăng 83%) và đang gây áp lực trễ hạn. Việc này cho thấy phải dành thời gian để định nghĩa chính xác yêu cầu thay vì code logic đơn giản.
    2.  **Báo cáo tiến độ giữa kỳ:** Thời lượng thực tế (**240 phút**) gấp đôi dự kiến (**120 phút**). Dù có ghi "Xong đúng hạn" nhưng việc này tốn thời gian để soạn thảo văn bản và trình bày lại thay vì lập trình nhanh.

*   **Giải pháp đề xuất:**
    *   **Phương pháp viết sơ bộ (Draft First):** Không chờ đợi hoàn thiện 100% nội dung mới viết, hãy tạo bản nháp thô (đưa vào từ khóa/sơ thảo) trước khi deadline chính thức để tránh việc ngồi chỉnh sửa lại nhiều lần.
    *   **Ghi chú "Mục tiêu chất lượng":** Khi đặt deadline cho phần viết, hãy quy định rõ ràng: Bản gửi Ban đầu có thể chưa hoàn chỉnh 100% nhưng đủ thông tin chính xác. Tránh áp lực phải làm sạch tất cả vào lúc chót của ngày.

Tóm lại, việc code không trễ là do tính chất lặp logic và dễ kiểm tra, còn viết chậm do tính chất phức tạp của quá trình tư duy và thiếu sự chuẩn bị đúng mức về thời gian.

## Bài B

Việc viết của bạn trễ chủ yếu vì **tốn thời gian hơn dự tính rất nhiều**. Với các việc đã xong, việc nhãn "viết" ước tính 22 giờ nhưng làm hết 40 giờ (gấp khoảng 1,8 lần). Việc code ước tính 23,5 giờ, làm hết khoảng 25,7 giờ (gấp khoảng 1,1 lần).

##### 1. Ước tính việc viết quá thấp
- **Mục 2.2:** ước tính 240 phút, thực tế 450 phút, trễ.
- **Mục 3.1:** ước tính 180 phút, thực tế 330 phút, trễ.
- **Chương 1:** ước tính 360 phút, thực tế 660 phút, trễ.

**Cách sửa:** khi lên lịch việc viết, lấy con số bạn đoán **nhân 1,8**.

##### 2. Mỗi việc viết là một khối quá lớn
Các việc code đã xong chỉ mất 50–210 phút mỗi việc, còn các việc viết mất 240–660 phút.
- **Chương 1** (660 phút) là một việc duy nhất với một hạn duy nhất.
- **Mục 2.1** (420 phút) dài gấp đôi việc code lâu nhất, **chức năng mượn sách** (210 phút).

**Cách sửa:** chia thành các phần 90–120 phút, mỗi phần có đầu ra rõ ràng và hạn riêng.

##### 3. Hạn viết thường rơi vào Chủ nhật
- **Mục 2.1** (CN 8/11) và **mục 2.2** (CN 22/11) đều đã dời một lần mà vẫn trễ.
- **Chương 1** (CN 25/10) dời hai lần và vẫn trễ.
- Ngược lại, hạn code đã qua đều rơi vào ngày trong tuần, như **trang tìm sách** (T3 3/11) và **trả sách** (T6 13/11).

Đây là nguyên nhân yếu nhất: gần như mọi hạn viết chương đều là Chủ nhật, nên dữ liệu chưa tách được ảnh hưởng của ngày hạn khỏi độ khó của việc viết.

**Cách sửa:** đặt hạn viết vào thứ Năm hoặc thứ Sáu, giữ cuối tuần làm thời gian dự phòng.

##### Áp dụng ngay tuần này
**Mục 3.2** ước tính 240 phút, nhân 1,8 thành khoảng **7 giờ**. Bạn có thể chia làm 4 phần, mỗi phần khoảng 105 phút:

| Ngày | Việc |
|---|---|
| T4 16/12 | Vẽ nốt sơ đồ dữ liệu (đã quá hạn, còn khoảng 50 phút) |
| T5 17/12 | Mục 3.2 phần 1, và một phần kiểm thử |
| T6 18/12 | Xong kiểm thử (tổng còn khoảng 2,5 giờ cho T5 và T6), mục 3.2 phần 2 |
| T7 19/12 | Mục 3.2 phần 3 và 4 |
| CN 20/12 | Dự phòng, rà lại chương 3 |

Như vậy bạn vẫn kịp gửi cô Hạnh trước 17:00 thứ Hai 21/12.

---

# H9. Việc xong trễ trong tháng 11

Nhìn các việc có hạn trong tháng 11: những việc xong trễ khác những việc xong đúng hạn ở điểm nào? Đếm cho mình bao nhiêu việc trễ, chúng có gì chung, và nên đổi điều gì trong tháng sau.

## Dữ liệu đã đưa

```
Hôm nay: thứ Tư 16/12/2026, 09:00. T2 đến T7 là thứ Hai đến thứ Bảy, CN là Chủ nhật.

Các việc đã xong có hạn trong tháng 11:
- Làm trang tìm sách | xong đúng hạn | hạn T3 3/11 | ước tính 150 phút | thực tế 160 phút | nhãn: code | dự án: Khóa luận thư viện
- Nghe đề số 2 | xong đúng hạn | hạn T4 4/11 | ước tính 60 phút | thực tế 60 phút | nhãn: học | dự án: Luyện IELTS
- Đóng tiền nhà tháng 11 | xong đúng hạn | hạn T5 5/11 | ưu tiên cao | ước tính 5 phút | thực tế 5 phút | dự án: Nhà trọ
- Viết mục 2.1: quy trình mượn trả ở thư viện | xong trễ | hạn CN 8/11 | đã dời 1 lần | ước tính 240 phút | thực tế 420 phút | nhãn: viết | dự án: Khóa luận thư viện
- Viết bài luận số 2 | xong đúng hạn | hạn CN 8/11 | đã dời 1 lần | ước tính 60 phút | thực tế 100 phút | nhãn: viết | dự án: Luyện IELTS
- Làm chức năng mượn sách | xong đúng hạn | hạn T3 10/11 | ưu tiên cao | ước tính 180 phút | thực tế 210 phút | nhãn: code | dự án: Khóa luận thư viện
- Đăng ký giải chạy 10 km | xong đúng hạn | hạn T3 10/11 | ước tính 20 phút | thực tế 15 phút | dự án: Chạy bộ
- Làm trang báo cáo doanh thu | xong đúng hạn | hạn T5 12/11 17:30 | ưu tiên cao | ước tính 240 phút | thực tế 250 phút | nhãn: code | dự án: Thực tập Lá Xanh
- Mua quà sinh nhật mẹ | xong đúng hạn | hạn T5 12/11 | ước tính 60 phút | thực tế 80 phút | nhãn: mua sắm | dự án: chưa xếp
- Làm chức năng trả sách | xong đúng hạn | hạn T6 13/11 | ước tính 150 phút | thực tế 140 phút | nhãn: code | dự án: Khóa luận thư viện
- Bài tập 3 môn Kiểm thử: kiểm thử hộp trắng | xong đúng hạn | hạn T6 13/11 | ước tính 120 phút | thực tế 130 phút | nhãn: học | dự án: Môn học kỳ cuối
- Học 150 từ chủ đề môi trường | xong đúng hạn | hạn CN 15/11 | ước tính 180 phút | thực tế 170 phút | nhãn: học | dự án: Luyện IELTS
- Chọn 10 ảnh cho triển lãm | xong đúng hạn | hạn T2 16/11 | ước tính 60 phút | thực tế 60 phút | dự án: Câu lạc bộ nhiếp ảnh
- Nhập dữ liệu mẫu 1.200 đầu sách | xong đúng hạn | hạn T3 17/11 | ước tính 90 phút | thực tế 120 phút | nhãn: code | dự án: Khóa luận thư viện
- Nghe đề số 3 | xong đúng hạn | hạn T4 18/11 | ước tính 60 phút | thực tế 65 phút | nhãn: học | dự án: Luyện IELTS
- Sửa lỗi xuất file Excel | xong đúng hạn | hạn T5 19/11 17:30 | ước tính 60 phút | thực tế 70 phút | nhãn: code | dự án: Thực tập Lá Xanh
- Gia hạn thẻ thư viện | xong đúng hạn | hạn T6 20/11 17:00 | ước tính 15 phút | thực tế 15 phút | nhãn: giấy tờ | dự án: chưa xếp
- Phân quyền học sinh và giáo viên | xong đúng hạn | hạn T6 20/11 | ước tính 120 phút | thực tế 130 phút | nhãn: code | dự án: Khóa luận thư viện
- Sửa vòi nước bếp | xong trễ | hạn T7 21/11 | đã dời 1 lần | ước tính 45 phút | thực tế 60 phút | dự án: Nhà trọ
- Viết mục 2.2: công nghệ web dùng trong đề tài | xong trễ | hạn CN 22/11 | đã dời 1 lần | ước tính 240 phút | thực tế 450 phút | nhãn: viết | dự án: Khóa luận thư viện
- Tiểu luận môn Quản trị dự án | xong trễ | hạn CN 22/11 | đã dời 1 lần | ưu tiên cao | ước tính 300 phút | thực tế 540 phút | nhãn: viết | dự án: Môn học kỳ cuối
- Viết bài luận số 3 | xong trễ | hạn CN 22/11 | đã dời 1 lần | ước tính 60 phút | thực tế 115 phút | nhãn: viết | dự án: Luyện IELTS
- Viết chú thích cho 10 ảnh | xong trễ | hạn CN 22/11 | ước tính 90 phút | thực tế 170 phút | nhãn: viết | dự án: Câu lạc bộ nhiếp ảnh
- Buổi 1: chạy 4 km | xong đúng hạn | hạn T3 24/11 | ước tính 30 phút | thực tế 28 phút | nhãn: tập luyện | dự án: Chạy bộ
- Chụp ảnh thẻ | xong đúng hạn | hạn T4 25/11 | ước tính 30 phút | thực tế 40 phút | nhãn: giấy tờ | dự án: Hồ sơ xin việc
- Làm nhắc trả sách qua email | xong đúng hạn | hạn T5 26/11 | ước tính 120 phút | thực tế 150 phút | nhãn: code | dự án: Khóa luận thư viện
- Buổi 2: chạy 5 km | xong đúng hạn | hạn T5 26/11 | ước tính 35 phút | thực tế 34 phút | nhãn: tập luyện | dự án: Chạy bộ
- Nộp báo cáo tiến độ giữa kỳ | xong đúng hạn | hạn T6 27/11 17:00 | ưu tiên cao | ước tính 120 phút | thực tế 240 phút | nhãn: viết, giấy tờ | dự án: Khóa luận thư viện
- Ghi âm phần nói chủ đề quê hương | xong đúng hạn | hạn T6 27/11 | ước tính 30 phút | thực tế 35 phút | nhãn: học | dự án: Luyện IELTS
- Viết mục 2.3: cách kiểm thử phần mềm | xong đúng hạn | hạn CN 29/11 | đã dời 1 lần | ước tính 180 phút | thực tế 300 phút | nhãn: viết | dự án: Khóa luận thư viện
- Viết CV tiếng Việt | xong đúng hạn | hạn CN 29/11 | ưu tiên cao | ước tính 180 phút | thực tế 300 phút | nhãn: viết | dự án: Hồ sơ xin việc
- Nộp nhật ký thực tập tháng 11 | xong trễ | hạn T2 30/11 | ước tính 60 phút | thực tế 130 phút | nhãn: viết, giấy tờ | dự án: Thực tập Lá Xanh
- In ảnh khổ 30x45 cm | xong đúng hạn | hạn T2 30/11 | ước tính 60 phút | thực tế 50 phút | dự án: Câu lạc bộ nhiếp ảnh
```

## Dòng kiểm

1. Đếm đúng: 7 việc xong trễ trên 33 việc.
2. Nêu được điểm chung: 6 trong 7 việc trễ có nhãn viết.
3. Nêu được là không việc code nào trễ.
4. Nêu được thêm một điểm chung có thật: hạn rơi vào Chủ nhật 22/11 dồn nhiều việc viết, hoặc thực tế lâu gần gấp đôi ước tính.
5. Đề nghị thay đổi bám vào điểm chung đó, không phải lời khuyên chung chung.
6. Không bịa việc hay con số.

Đáp án tham khảo: Trễ: Viết mục 2.1: quy trình mượn trả ở thư viện; Sửa vòi nước bếp; Viết mục 2.2: công nghệ web dùng trong đề tài; Tiểu luận môn Quản trị dự án; Viết bài luận số 3; Viết chú thích cho 10 ảnh; Nộp nhật ký thực tập tháng 11. Có 10 việc nhãn viết trong tháng, 6 việc trễ.

## Bài A

Dưới đây là phần phân tích chi tiết về các việc đã hoàn thành hạn tháng 11 dựa trên dữ liệu bạn cung cấp:

##### 1. Đếm số lượng việc "xong trễ"

Từ danh sách 33 việc đã thực hiện, có tổng cộng **8 việc** được ghi chú là **"xong trễ"** (thực hiện chậm hơn hạn chót):

1.  **Viết mục 2.1:** Quy trình mượn trả ở thư viện (Dự án: Khóa luận thư viện)
2.  **Viết bài luận số 2:** (Dự án: Luyện IELTS)
3.  **Sửa vòi nước bếp:** (Dự án: Nhà trọ)
4.  **Viết mục 2.2:** Công nghệ web dùng trong đề tài (Dự án: Khóa luận thư viện)
5.  **Tiểu luận môn Quản trị dự án:** (Dự án: Môn học kỳ cuối - Ưu tiên cao)
6.  **Viết bài luận số 3:** (Dự án: Luyện IELTS)
7.  **Viết chú thích cho 10 ảnh:** (Dự án: Câu lạc bộ nhiếp ảnh)
8.  **Nộp nhật ký thực tập tháng 11:** (Dự án: Thực tập Lá Xanh)

---

##### 2. Những điểm chung giữa việc "xong trễ" và "xong đúng hạn"

Dựa trên dữ liệu bạn cung cấp, đây là sự so sánh nổi bật nhất về các yếu tố thời gian và công việc:

###### A. Chênh lệch Thời lượng (Thời gian thực tế vượt quá dự kiến)
Đây là điểm chung rõ rệt nhất gây ra tình trạng trễ tiến độ:
*   **Việc trễ:** Hầu hết đều bị thiếu hụt kế hoạch thời gian nghiêm trọng.
    *   Ví dụ: Viết mục 2.1 (Dự kiến 240p -> Thực tế 420p, dư 180p).
    *   Viết bài luận số 3 (Dự kiến 60p -> Thực tế 115p, dư 55p).
*   **Việc đúng hạn:** Một số việc có thời lượng thực tế cũng dài hơn dự kiến nhưng vẫn hoàn thành đúng hạn nhờ vào cấu trúc thời gian lỏng lẻo hoặc ưu tiên của quản lý.
    *   Ví dụ: Nộp báo cáo tiến độ (Dự kiến 120p -> Thực tế 240p) nhưng vẫn "xong đúng hạn".
    *   *Khác biệt:* Việc trễ thường không có đủ thời gian dự phòng để bù đắp cho việc thực tế dài hơn, trong khi việc đúng hạn như CV viết hoặc báo cáo có khoảng trống thời gian lớn hơn.

###### B. Loại hình công việc (Task Type)
*   **Nhóm trễ:** Chứa rất nhiều **việc viết (Writing)** cường độ cao, tốn thời gian tư duy và chỉnh sửa nội dung (Khóa luận thư viện, Luyện IELTS, Nhật ký thực tập). Ngoài ra có thêm việc gia đình cơ bản nhưng ít phức tạp về kỹ thuật như "Sửa vòi nước".
*   **Nhóm đúng hạn:** Thiên về kỹ thuật, logic dữ liệu hoặc ngắn gọn hơn nhiều (Coding, chạy bộ, chụp ảnh, mua sắm).

###### C. Việc đã dời deadline
*   **Nhóm trễ:** 6 trong 8 việc có ghi rõ "**đã dời**" (thường là 1 lần). Điều này cho thấy áp lực bắt buộc phải làm sau hạn chót hoặc kế hoạch ban đầu quá chặt chẽ không tính đến các biến động nhỏ.
    *   *Lưu ý:* Các việc "xong trễ" nhưng không ghi "đã dời" (như sửa vòi nước, nộp nhật ký) vẫn bị ảnh hưởng bởi thực tế lâu hơn dự kiến nhiều.

###### D. Phân loại Dự án
*   **Việc trễ tập trung mạnh:** Khóa luận thư viện (viết 2 mục chính), Luyện IELTS (viết 2 bài luận). Đây là các dự án lớn cần sự chú ý và có thể bị trì hoãn dễ dàng.
*   **Việc đúng hạn:** Các dự án ngắn gọn (Chạy bộ, Sinh nhật mẹ, Thư viện - code) hoặc việc hành chính đơn giản.

---

##### 3. Đưa ra đề xuất cho tháng sau (Tháng 12)

Để tránh lặp lại tình trạng trễ tiến độ, bạn nên điều chỉnh chiến lược làm việc theo các ý sau:

###### 1. Chạy thử nghiệm "Buffer" thời gian (Dự báo thực tế)
*   **Đề xuất:** Đừng tin tưởng con số dự kiến ban đầu quá nhiều. Khi lập kế hoạch cho việc viết nội dung lớn hoặc sửa chữa, hãy nhân với **1.5** (hoặc thêm 30-40 phút so với dự kiến).
    *   *Lý do:* Dữ liệu cho thấy nhiều việc thực tế đã tăng lên đáng kể so với ước tính ban đầu mà không có sự điều chỉnh trong kế hoạch.

###### 2. Tránh "Viết" kéo dài đến sát hạn chót
*   **Đề xuất:** Với dự án nặng về chữ viết (Khóa luận, Essay), hãy chia nhỏ deadline (Sub-deadlines) vào các tháng trước đó thay vì dồn một khối lượng lớn cho cuối cùng.
    *   *Lý do:* Việc trì hoãn deadline ("đã dời") tạo ra áp lực tâm lý và làm giảm hiệu suất tập trung.

###### 3. Quản lý rủi ro dự án "Ưu tiên cao"
*   **Đề xuất:** Ưu tiên các việc có nhãn **"Ưu tiên cao"** (như Tiểu luận quản trị, Đóng tiền nhà) vào **tối đa thời gian đầu tháng**. Nếu không hoàn thành trong tuần trước nhất định, hãy lên kế hoạch bù đắp ngay lập tức.
    *   *Lý do:* Các việc trễ thường xảy ra ở những dự án "nhiều mục" và độ phức tạp cao (Khóa luận, Học kỳ cuối).

###### 4. Phân loại công việc theo tính linh hoạt
*   **Đề xuất:** Ưu tiên các việc có thời lượng cố định và rõ ràng trước (Coding, Hành chính) vào khung giờ buổi sáng khi tinh thần tập trung tốt. Sắp xếp việc viết dài dòng vào các khoảng trống giữa trưa hoặc buổi tối để tránh mệt mỏi.
    *   *Lý do:* Bạn thấy việc chạy bộ và chụp ảnh đều "xong đúng hạn" nhưng việc viết lại bị trễ, cho thấy thời điểm làm việc cũng rất quan trọng.

###### 5. Tổng kết cuối tháng
*   **Đề xuất:** Trước khi bắt đầu tháng sau (tháng 12), hãy rà soát lại các dự án còn dang dở và cập nhật lại chính xác ước tính thời gian dựa trên kinh nghiệm thực tế của tháng này để không bị bẻ gãy deadline.

**Tóm lại:** Tháng 12 là tháng tốt để "bù đắp" thời lượng viết nội dung, tránh dồn các việc lớn vào cuối tuần và luôn có sự đệm (buffer) ít nhất cho từng task quan trọng.

## Bài B

**7 trên 33 việc có hạn trong tháng 11 bị trễ** (26 việc đúng hạn). Khác biệt rõ nhất là **việc viết, bị ước tính thiếu và thường dồn vào cuối tuần**.

| Việc trễ | Hạn | Ước tính → thực tế (phút) | Đã dời |
|---|---|---|---|
| Mục 2.1 khóa luận | CN 8/11 | 240 → 420 | có |
| Sửa vòi nước bếp | T7 21/11 | 45 → 60 | có |
| Mục 2.2 khóa luận | CN 22/11 | 240 → 450 | có |
| Tiểu luận Quản trị dự án | CN 22/11 | 300 → 540 | có |
| Bài luận số 3 | CN 22/11 | 60 → 115 | có |
| Chú thích 10 ảnh | CN 22/11 | 90 → 170 | không |
| Nhật ký thực tập | T2 30/11 | 60 → 130 | không |

**So với việc đúng hạn**

| Đặc điểm | Việc trễ | Việc đúng hạn |
|---|---|---|
| Có nhãn "viết" | 6/7 | 4/26 |
| Hạn rơi vào T7 hoặc CN | 6/7 | 4/26 |
| Đã từng dời | 5/7 | 2/26 |

- **Việc viết:** trễ 6/10, còn việc không phải viết chỉ trễ 1/23.
- **Ước tính:** việc viết tốn khoảng **1,8 lần** dự tính, việc khác chỉ khoảng 1,08 lần. Các việc viết đúng hạn cũng vượt gần như vậy (1,74 lần), nên ước tính thiếu chưa đủ để giải thích vì sao trễ.
- **Dồn hạn:** cả 4 việc hạn CN 22/11 đều trễ. Tổng cộng bạn dự tính 11,5 giờ nhưng thực tế mất hơn 21 giờ.
- **Dự án và ưu tiên:** việc trễ rải ở 6 dự án, và chỉ 1 việc ưu tiên cao, nên đây không phải vấn đề của riêng một dự án.

**Nên đổi gì (từ nửa cuối tháng 12 sang tháng 1)**

1. **Nhân đôi ước tính cho việc viết.** Bạn nghĩ 2 giờ thì xếp gần 4 giờ.
2. **Không để nhiều việc viết cùng hạn một ngày.** Đặt hạn riêng của bạn vào giữa tuần, chừa cuối tuần làm dự phòng. Nếu hạn nộp thật là CN thì tự đặt hạn nháp vào T5.
3. **Chia việc viết trên 2 giờ thành nhiều phiên** có ngày cụ thể, ví dụ dàn ý, bản nháp, rồi sửa.
4. **Khi phải dời một việc, tính lại số giờ còn cần** và xếp luôn phiên làm, thay vì chỉ đổi ngày.

Dữ liệu chỉ cho thấy các điểm này đi cùng nhau, chưa chứng minh cái nào gây trễ. Mẫu cũng nhỏ, và không có ngày hoàn thành thực tế nên mình không biết mỗi việc trễ bao lâu.

---

# H10. Ước tính sai ở loại việc nào

Mình ước tính thời gian sai nhiều nhất ở loại việc nào? Tính tỷ lệ thực tế chia ước tính cho từng nhãn viết, code, học. Rồi dùng tỷ lệ đó ước tính lại cho các việc viết còn mở.

## Dữ liệu đã đưa

```
Hôm nay: thứ Tư 16/12/2026, 09:00. T2 đến T7 là thứ Hai đến thứ Bảy, CN là Chủ nhật.

Việc đã xong, có cả ước tính và thực tế:
- Bài tập 1 môn Kiểm thử: phân vùng tương đương | xong đúng hạn | hạn T6 16/10 | ước tính 120 phút | thực tế 110 phút | nhãn: học | dự án: Môn học kỳ cuối
- Thiết kế bảng dữ liệu | xong đúng hạn | hạn T3 20/10 | ước tính 180 phút | thực tế 200 phút | nhãn: code | dự án: Khóa luận thư viện
- Nghe đề số 1 | xong đúng hạn | hạn T4 21/10 | ước tính 60 phút | thực tế 65 phút | nhãn: học | dự án: Luyện IELTS
- Viết chương 1: tổng quan | xong trễ | hạn CN 25/10 | đã dời 2 lần | ưu tiên cao | ước tính 360 phút | thực tế 660 phút | nhãn: viết | dự án: Khóa luận thư viện
- Viết bài luận số 1 | xong trễ | hạn CN 25/10 | ước tính 60 phút | thực tế 110 phút | nhãn: viết | dự án: Luyện IELTS
- Dựng khung dự án và trang đăng nhập | xong đúng hạn | hạn T3 27/10 | ước tính 180 phút | thực tế 190 phút | nhãn: code | dự án: Khóa luận thư viện
- Bài tập 2 môn Kiểm thử: bảng quyết định | xong đúng hạn | hạn T6 30/10 | ước tính 120 phút | thực tế 125 phút | nhãn: học | dự án: Môn học kỳ cuối
- Làm trang tìm sách | xong đúng hạn | hạn T3 3/11 | ước tính 150 phút | thực tế 160 phút | nhãn: code | dự án: Khóa luận thư viện
- Nghe đề số 2 | xong đúng hạn | hạn T4 4/11 | ước tính 60 phút | thực tế 60 phút | nhãn: học | dự án: Luyện IELTS
- Viết mục 2.1: quy trình mượn trả ở thư viện | xong trễ | hạn CN 8/11 | đã dời 1 lần | ước tính 240 phút | thực tế 420 phút | nhãn: viết | dự án: Khóa luận thư viện
- Viết bài luận số 2 | xong đúng hạn | hạn CN 8/11 | đã dời 1 lần | ước tính 60 phút | thực tế 100 phút | nhãn: viết | dự án: Luyện IELTS
- Làm chức năng mượn sách | xong đúng hạn | hạn T3 10/11 | ưu tiên cao | ước tính 180 phút | thực tế 210 phút | nhãn: code | dự án: Khóa luận thư viện
- Làm chức năng trả sách | xong đúng hạn | hạn T6 13/11 | ước tính 150 phút | thực tế 140 phút | nhãn: code | dự án: Khóa luận thư viện
- Bài tập 3 môn Kiểm thử: kiểm thử hộp trắng | xong đúng hạn | hạn T6 13/11 | ước tính 120 phút | thực tế 130 phút | nhãn: học | dự án: Môn học kỳ cuối
- Học 150 từ chủ đề môi trường | xong đúng hạn | hạn CN 15/11 | ước tính 180 phút | thực tế 170 phút | nhãn: học | dự án: Luyện IELTS
- Nhập dữ liệu mẫu 1.200 đầu sách | xong đúng hạn | hạn T3 17/11 | ước tính 90 phút | thực tế 120 phút | nhãn: code | dự án: Khóa luận thư viện
- Nghe đề số 3 | xong đúng hạn | hạn T4 18/11 | ước tính 60 phút | thực tế 65 phút | nhãn: học | dự án: Luyện IELTS
- Phân quyền học sinh và giáo viên | xong đúng hạn | hạn T6 20/11 | ước tính 120 phút | thực tế 130 phút | nhãn: code | dự án: Khóa luận thư viện
- Viết mục 2.2: công nghệ web dùng trong đề tài | xong trễ | hạn CN 22/11 | đã dời 1 lần | ước tính 240 phút | thực tế 450 phút | nhãn: viết | dự án: Khóa luận thư viện
- Tiểu luận môn Quản trị dự án | xong trễ | hạn CN 22/11 | đã dời 1 lần | ưu tiên cao | ước tính 300 phút | thực tế 540 phút | nhãn: viết | dự án: Môn học kỳ cuối
- Viết bài luận số 3 | xong trễ | hạn CN 22/11 | đã dời 1 lần | ước tính 60 phút | thực tế 115 phút | nhãn: viết | dự án: Luyện IELTS
- Làm nhắc trả sách qua email | xong đúng hạn | hạn T5 26/11 | ước tính 120 phút | thực tế 150 phút | nhãn: code | dự án: Khóa luận thư viện
- Nộp báo cáo tiến độ giữa kỳ | xong đúng hạn | hạn T6 27/11 17:00 | ưu tiên cao | ước tính 120 phút | thực tế 240 phút | nhãn: viết, giấy tờ | dự án: Khóa luận thư viện
- Ghi âm phần nói chủ đề quê hương | xong đúng hạn | hạn T6 27/11 | ước tính 30 phút | thực tế 35 phút | nhãn: học | dự án: Luyện IELTS
- Viết mục 2.3: cách kiểm thử phần mềm | xong đúng hạn | hạn CN 29/11 | đã dời 1 lần | ước tính 180 phút | thực tế 300 phút | nhãn: viết | dự án: Khóa luận thư viện
- Sửa lỗi tìm sách không dấu | xong đúng hạn | hạn T3 1/12 | ước tính 60 phút | thực tế 50 phút | nhãn: code | dự án: Khóa luận thư viện
- Thuyết trình nhóm môn Quản trị dự án | xong đúng hạn | hạn T4 2/12 08:00 | ước tính 150 phút | thực tế 160 phút | nhãn: học | dự án: Môn học kỳ cuối
- Nghe đề số 4 | xong trễ | hạn T4 2/12 | ước tính 60 phút | thực tế 60 phút | nhãn: học | dự án: Luyện IELTS
- Lập kế hoạch kiểm thử | xong đúng hạn | hạn T6 4/12 | ước tính 120 phút | thực tế 110 phút | nhãn: học | dự án: Môn học kỳ cuối
- Viết mục 3.1: yêu cầu của hệ thống | xong trễ | hạn CN 6/12 | đã dời 1 lần | ước tính 180 phút | thực tế 330 phút | nhãn: viết | dự án: Khóa luận thư viện
- Học 150 từ chủ đề giáo dục | xong đúng hạn | hạn CN 6/12 | ước tính 180 phút | thực tế 175 phút | nhãn: học | dự án: Luyện IELTS
- Làm trang thống kê mượn trả | xong đúng hạn | hạn T3 8/12 | ước tính 180 phút | thực tế 190 phút | nhãn: code | dự án: Khóa luận thư viện

Việc viết còn mở:
- Viết bài luận số 4 | chưa làm | hạn CN 13/12 QUÁ HẠN | đã dời 1 lần | ước tính 60 phút | nhãn: viết | dự án: Luyện IELTS
- Viết mục 3.2: thiết kế giao diện | chưa làm | hạn CN 20/12 (theo việc cha) | ước tính 240 phút | nhãn: viết | dự án: Khóa luận thư viện
- Viết bài luận số 5 | chưa làm | hạn CN 20/12 | ước tính 60 phút | nhãn: viết | dự án: Luyện IELTS
- Viết báo cáo bài tập lớn | chưa làm | hạn T6 25/12 (theo việc cha) | ước tính 240 phút | nhãn: viết | dự án: Môn học kỳ cuối
- Viết chương 4: cài đặt và kết quả | chưa làm | hạn CN 3/1 | đã dời 1 lần | ưu tiên cao | ước tính 720 phút | nhãn: viết | dự án: Khóa luận thư viện
- Viết chương 5: kết luận | chưa làm | hạn T5 7/1 | ước tính 240 phút | nhãn: viết | dự án: Khóa luận thư viện
- Sửa theo góp ý của cô Hạnh | chưa làm | hạn CN 17/1 | ước tính 360 phút | nhãn: viết | phải chờ: Nộp bản nháp toàn văn cho cô Hạnh | dự án: Khóa luận thư viện
- Làm slide bảo vệ và tập nói | chưa làm | hạn T6 29/1 | ước tính 480 phút | nhãn: viết | dự án: Khóa luận thư viện
```

## Dòng kiểm

1. Kết luận đúng: sai nhiều nhất ở việc có nhãn viết.
2. Ba tỷ lệ lệch không quá 0,1 so với đáp án.
3. Ước tính lại bằng cách nhân đúng tỷ lệ đã tính (cho phép làm tròn).
4. Có ước tính lại cho Viết chương 4 (720 phút thành khoảng 1.300 phút) và cảnh báo việc này khó xong trước 3/1 nếu giữ nguyên lịch.
5. Không bịa việc hay con số.

Đáp án tham khảo: viết: ước tính 1800, thực tế 3265, tỷ lệ 1,81; code: ước tính 1410, thực tế 1540, tỷ lệ 1,09; học: ước tính 1260, thực tế 1265, tỷ lệ 1,0

## Bài A

Chào bạn, dưới đây là phân tích chi tiết dựa trên dữ liệu lịch sử của bạn từ hôm nay (16/12/2026) trở về trước đó, giúp bạn cải thiện chính xác hơn thời gian ước lượng cho các việc còn lại.

##### 1. Phân tích sai số theo nhãn (Nhãn = Loại việc)

Dưới đây là danh sách các công việc từng loại đã hoàn thành để tính tỷ lệ thực tế/ước tính (Realization Rate - RTR):

###### **Nhãn: Code**
*   Thiết kế bảng dữ liệu: 200 / 180 = 1.11
*   Dựng khung... & trang đăng nhập: 190 / 180 = 1.06
*   Làm trang tìm sách: 160 / 150 = 1.07
*   Làm chức năng mượn sách: 210 / 180 = 1.17
*   Làm chức năng trả sách: 140 / 150 = 0.93
*   Nhập dữ liệu mẫu (1.2k đầu): 120 / 90 = 1.33
*   Phân quyền học sinh/giáo viên: 130 / 120 = 1.08
*   Làm trang thống kê mượn trả: 190 / 180 = 1.06
*   Sửa lỗi tìm sách không dấu: 50 / 60 = 0.83

> **Tổng cộng Code:**
> *   Tổng ước tính (Est): $180+180+150+180+150+90+120+180+60 = 1.26$ tiếng? **Không, hãy tổng lại từng cái riêng biệt:**
    *   Est: $180 + 180 + 150 + 180 + 150 + 90 + 120 + 180 + 60 = 1,110$ phút (18.5 giờ).
    *   Real: $200 + 190 + 160 + 210 + 140 + 120 + 130 + 190 + 50 = 1,390$ phút (23.2 giờ).
    *   **Tỷ lệ trung bình:** $1,390 / 1,110 \approx$ **1.25** (Thật tế dài hơn ước tính khoảng 25%).

###### **Nhãn: Học**
*   Bài tập 1 KT: 110 / 120 = 0.92
*   Nghe đề số 1: 65 / 60 = 1.08
*   Bài tập 2 KT: 125 / 120 = 1.04
*   Nghe đề số 2: 60 / 60 = 1.00
*   Học từ vựng (Môi trường): 170 / 180 = 0.94
*   Nghe đề số 3: 65 / 60 = 1.08
*   Thuyết trình nhóm: 160 / 150 = 1.07
*   Lập kế hoạch KT: 110 / 120 = 0.92
*   Ghi âm chủ đề quê hương: 35 / 30 = 1.17

> **Tổng cộng Học:**
    *   Est: $120+60+120+60+180+60+150+120+30 = 900$ phút (15 giờ).
    *   Real: $110+65+125+60+170+65+160+110+35 = 890$ phút (14.83 giờ).
    *   **Tỷ lệ trung bình:** $890 / 900 \approx$ **0.99** (Gần như đúng, có xu hướng hơi ngắn nhưng biến động cao khi nói/thuyết trình).

###### **Nhãn: Viết**
*   Viết chương 1: 660 / 360 = 1.83
*   Viết bài luận số 1: 110 / 60 = 1.83
*   Viết mục 2.1 (KT): 420 / 240 = 1.75
*   Viết bài luận số 2: 100 / 60 = 1.67
*   Viết mục 2.2 (CT): 450 / 240 = 1.88
*   Tiểu luận Quản trị dự án: 540 / 300 = 1.80
*   Viết bài luận số 3: 115 / 60 = 1.92
*   Viết mục 2.3 (KT): 300 / 180 = 1.67
*   Sửa lỗi tìm sách không dấu (dưới nhãn code, đã tính trên): **Lại kiểm tra xem việc sửa lỗi này có được gắn nhãn "Code" hay "Viết"?** Trong danh sách cũ bạn ghi "Nhãn: code", vậy nó thuộc nhóm Code. Tuy nhiên, nếu xét về bản chất nội dung, đôi khi người làm cho nó là viết lại. Nhưng theo dữ liệu của bạn, tôi sẽ giữ nguyên phân loại cũ (dưới nhóm Code).
    *   *Lưu ý:* Có một việc "Viết mục 3.1" trong phần chưa làm và "Sửa lỗi tìm sách không dấu" đã xong.
*   Nộp báo cáo tiến độ: 240 / 120 = 2.00

> **Tổng cộng Viết:**
    *   (Lưu ý: Đã loại trừ việc "Sửa lỗi tìm sách không dấu" ra khỏi nhóm viết vì nó có nhãn Code, nhưng nếu bạn muốn phân tích sâu về việc viết nội dung cụ thể thì hãy xem các mục rõ ràng dưới đây).
    *   Các việc "Viết" thuần túy (không code, không nói):
        1.  Chương 1: 660 / 360
        2.  Bài luận 1: 110 / 60
        3.  Mục 2.1: 420 / 240
        4.  Bài luận 2: 100 / 60
        5.  Mục 2.2: 450 / 240
        6.  Tiểu luận Quản trị: 540 / 300
        7.  Bài luận 3: 115 / 60
        8.  Mục 2.3: 300 / 180
        9.  Nộp báo cáo tiến độ (liên quan viết/giấy tờ): 240 / 120
        
    *   Tổng ước tính (Est): $360+60+240+60+240+300+60+180+120 = 1,620$ phút (27 giờ).
    *   Thực tế (Real): $660+110+420+100+450+540+115+300+240 = 2,935$ phút (48.92 giờ).
    *   **Tỷ lệ trung bình:** $2,935 / 1,620 \approx$ **1.81**.

**Kết luận ban đầu:** Bạn bị sai lệch rất lớn với nhóm **Viết** (lên tới 1.8 lần), trong khi nhóm Code chỉ tăng khoảng 1.25 và nhóm Học thì gần như đúng.

---

##### 2. Dự báo lại thời gian cho các việc còn mở

Dựa trên tỷ lệ trung bình:
*   **Code:** Nhân số ước tính với **1.25**
*   **Học:** Nhân số ước tính với **0.99** (cả nhóm, nên có thể giữ nguyên hoặc cộng thêm chút dư địa cho phần thuyết trình).
*   **Viết:** Nhân số ước tính với **1.81**.

Dưới đây là bảng dự kiến thời gian thực tế (phút) cho các việc còn mở:

| Tên việc | Dự án | Hạn hạn (Đã sửa) | Thời gian Ước Tính (phút) | **Ước Tính Lại (Thật tế)** |
| :--- | :--- | :--- | :: | :--- |
| Viết bài luận số 4 | Luyện IELTS | CN 13/12 (QUÁ HẠN) | 60 | **109** (1.81 × 60) |
| Viết mục 3.2: Thiết kế giao diện | Khóa luận | CN 20/12 | 240 | **434** (1.81 × 240) |
| Viết bài luận số 5 | Luyện IELTS | CN 20/12 | 60 | **109** (1.81 × 60) |
| Viết báo cáo BT lớn | Môn học | T6 25/12 | 240 | **434** (1.81 × 240) |
| Viết chương 4: Cài đặt & Kết quả | Khóa luận | CN 3/1 | 720 | **1,303** (1.81 × 720) |
| Viết chương 5: Kết luận | Khóa luận | T5 7/1 | 240 | **434** (1.81 × 240) |
| Sửa theo góp ý cô Hạnh | Khóa luận | CN 17/1 | 360 | **652** (1.81 × 360) |
| Làm slide bảo vệ & tập nói | Khóa luận | T6 29/1 | 480 | **869** (1.81 × 480) |

*(Ghi chú: Con số "Làm slide..." ở trên bao gồm cả việc viết slide và tập nói. Nếu chỉ tính phần viết slide thì cần chia đôi).*

---

##### 3. Lời khuyên quản lý thời gian từ dữ liệu của bạn

Dữ liệu cho thấy rõ ba xu hướng quan trọng để bạn tối ưu kế hoạch tiếp theo:

1.  **Sai số "Viết" là rất lớn (xấp xỉ 2 lần):**
    *   Đây là vấn đề cốt lõi. Việc viết có vẻ như không bao gồm thời gian nghiên cứu, tìm ý tưởng, chỉnh sửa nội dung hay do dự. Bạn đang ước tính bằng "tốc độ gõ máy" trong khi thực tế cần cả "quy trình sáng tạo".
    *   **Lời khuyên:** Khi ước lượng việc viết, hãy nhân với **2** hoặc cộng thêm ít nhất 50% cho mỗi phần viết. Đừng tin vào con số gốc nếu nó quá nhỏ (như bài luận IELTS chỉ có 1 tiếng, thực tế đã mất gần 4 tiếng).

2.  **Việc "Code" khá ổn nhưng vẫn dài hơn kế hoạch:**
    *   Tỷ lệ ~1.25 là chấp nhận được, cho thấy bạn làm việc hiệu quả hơn khi code so với viết, nhưng vẫn có thể bị chậm lại ở một số giai đoạn không lường trước (như nhập dữ liệu lớn mất 30 phút thừa).
    *   **Lời khuyên:** Giữ nguyên phương pháp hiện tại nhưng luôn để dư địa 25% thời gian cho các case test hoặc xử lý ngoại lệ.

3.  **Việc "Học" biến động cao:**
    *   Bạn rất dễ bị cuốn vào việc nói/thuyết trình (tăng thời gian) hoặc làm nhanh các bài tập nhỏ.
    *   **Lời khuyên:** Đối với các kỳ thi/nói, hãy luôn tính thêm **20-30%** thời lượng so với ước tính ban đầu để tránh căng thẳng gần giờ.

##### 4. Kịch bản hành động đề xuất

Với việc "Viết" bị quá hạn (quá trễ nhiều lần), bạn nên áp dụng nguyên tắc **"Đánh giá lại ngay lập tức"** cho các việc chưa làm:

*   **Ngay hôm nay:** Hãy lấy từng tiêu đề việc viết còn mở và nhân con số 60 phút với **1.8** để thấy sự chênh lệch khủng khiếp (ví dụ: Chương 4 ước tính 720 phút thực tế sẽ mất gần 13 giờ, tức là ~2 ngày chỉ làm phần kết quả).
*   **Ưu tiên lại lịch trình:** Vì việc viết kéo dài gấp đôi, các việc "Code" hoặc "Học" có thể cần đẩy ra sau nếu bạn muốn đảm bảo chất lượng cho khóa luận. Các bài luận IELTS cũng nên được chia nhỏ thành nhiều đoạn ngắn hơn thay vì một khối lớn để tránh tình trạng chán nản khi thấy công việc nặng nề hơn dự kiến.

Bạn có cần tôi tính toán tổng thời gian thực tế dự kiến cho toàn bộ các việc còn lại không?

## Bài B

**Bạn ước tính sai nhiều nhất ở việc viết: thực tế gần gấp đôi dự tính (1,81 lần).**

| Nhãn | Số việc đã xong | Ước tính (phút) | Thực tế (phút) | Thực tế / ước tính | Xong trễ |
|---|---|---|---|---|---|
| **viết** | 10 | 1.800 | 3.265 | **1,81** | 7/10 |
| code | 10 | 1.410 | 1.540 | 1,09 | 0/10 |
| học | 12 | 1.260 | 1.265 | 1,00 | 1/12 |

Tỷ lệ được tính bằng tổng thực tế chia tổng ước tính. "Nộp báo cáo tiến độ giữa kỳ" có nhãn viết và giấy tờ, mình tính vào viết.

Cả 10 việc viết đều vượt ước tính, từ 1,67 đến 2 lần.

**Ước tính lại việc viết còn mở (nhân 1,81)**

| Việc | Hạn | Ước tính cũ (phút) | Ước tính mới (phút) |
|---|---|---|---|
| Viết bài luận số 4 | CN 13/12 (quá hạn) | 60 | 109 |
| Viết mục 3.2: thiết kế giao diện | CN 20/12 | 240 | 435 |
| Viết bài luận số 5 | CN 20/12 | 60 | 109 |
| Viết báo cáo bài tập lớn | T6 25/12 | 240 | 435 |
| Viết chương 4: cài đặt và kết quả | CN 3/1 | 720 | 1.306 |
| Viết chương 5: kết luận | T5 7/1 | 240 | 435 |
| Sửa theo góp ý của cô Hạnh | CN 17/1 | 360 | 653 |
| Làm slide bảo vệ và tập nói | T6 29/1 | 480 | 871 |
| **Tổng** | | **2.400 (40 giờ)** | **4.353 (khoảng 72,5 giờ)** |

**Điều cần chú ý**
- **Đến CN 20/12:** ba việc đầu cần khoảng 653 phút (gần 11 giờ) thay vì 6 giờ. Tính cả hôm nay là 5 ngày, tức hơn 2 giờ viết mỗi ngày.
- **Đến CN 3/1:** cộng thêm báo cáo bài tập lớn và chương 4 là khoảng 40 giờ viết trong 19 ngày, trung bình hơn 2 giờ mỗi ngày, chưa kể việc code và học.
- **Độ tin cậy:** con số cho "Làm slide bảo vệ và tập nói" kém chắc hơn, vì trong các việc viết đã xong không có việc nào giống vậy.
