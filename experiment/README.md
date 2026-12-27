# Bộ dữ liệu và câu hỏi thực nghiệm PIS 2.0

Dùng cho Spike (bước 3), kiểm sau khi làm chat và Memory (bước 6, 7) và thực nghiệm Chương 5 (bước 8). Giống đề thi: đề, đáp án và cách chấm được niêm phong trước, rồi AI mới làm bài.

**Mọi thứ ở đây là tự bịa.** Người trong dữ liệu (Nam, cô Hạnh, Lá Xanh...) không có thật. Không bao giờ đưa dữ liệu thật vào thư mục này, vì một phần được gửi cho Claude khi chấm việc khó.

## Các file

| File | Nội dung |
|---|---|
| `data/work.json` | 4 Goal, 10 Project, 141 task, 33 sự kiện, 20 lần đổi hạn |
| `data/memories.json` | 150 Memory, nhiều mục cố ý gần giống nhau (cỡ giày, giờ gọi điện, cách nộp bài...) |
| `questions/test.json` | 30 câu hỏi để chấm |
| `questions/search.json` | 40 câu để so ba cách tìm |
| `questions/hard.json` | 10 việc khó để chấm mù Claude với mô hình 4B |
| `questions/tuning.json` | 40 câu chọn ngưỡng, 50 câu chỉnh prompt và 14 ví dụ đầu tiên của prompt. **Không dùng để chấm** |
| `asks/practice.json` | 51 câu luyện cho [câu hỏi hai ý](#câu-hỏi-hai-ý). Soạn sau khi khóa nên để ngoài `questions/`. **Không dùng để chấm** |
| `asks/test.json` | 20 câu mới do người khác viết (24/12/2026), để chấm cách xử lý câu hai ý đã chọn |
| `asks/answers.json` | 44 câu luyện khó cho phần trả lời từ Memory, soạn sau khi cổng bước 7 chưa đạt. **Không dùng để chấm** |
| `asks/confirm.json` | 24 tin nhắn viết từ tình huống cho sẵn, dùng một lần để kiểm lại cách trả lời được chọn. Đã dùng xong, từ nay chỉ để luyện |
| `asks/mixed.json` | 60 câu luyện đủ loại như bộ chấm, soạn cho [vòng luyện cuối](#vòng-luyện-cuối). **Không dùng để chấm** |
| `asks/confirm2.json` | 24 tin nhắn của người viết thứ hai, tình huống và đáp án viết trước, dùng một lần để kiểm lại cách được chọn ở vòng luyện cuối. Đã dùng xong, từ nay chỉ để luyện |
| `asks/talk.json` | 234 tin để thử phần [trò chuyện](#trò-chuyện). Không thuộc số đo của khóa luận. **Không dùng để chấm** |
| `../worker/app/prompts/` | Lời nhắc điền phiếu, lời nhắc trả lời và lời nhắc trò chuyện của PIS. Script ở đây gọi thẳng mã của worker, nên không có bản chép nào |
| `ranking.json` | Bài kiểm của cách tìm trong `rag.py`. Lớp Java `PassageRanking` cũng phải qua đúng các bài này |
| `reader.py` | Phần Java làm trước khi hỏi 4B: viết đủ chữ viết tắt, đọc khoảng thời gian và đếm số ý được hỏi (SRS H3) |
| `reader.json` | Bài kiểm của `reader.py`. Lớp Java `QuestionReader` cũng phải qua đúng các bài này |
| `check.py` | Kiểm bộ này trước khi khóa, gồm cả bài kiểm của `reader.py`: `python experiment/check.py` |
| `spike.py` | Đo mô hình trong nhà: phiếu, cách tìm, tốc độ, VRAM. Xem mục [Đo thử](#đo-thử-bước-3) |
| `blind.py` | Chấm mù Claude với mô hình trong nhà |
| `results/` | Kết quả đo, mỗi lần chạy hai file `.md` và `.json`. Commit cùng dự án |
| `seed.py` | Nạp `work.json` và `memories.json` vào database riêng `pis_exp`. Phần nào đã có thì giữ nguyên |
| `rag.py` | Đo cách tìm và cách trả lời của hàm `SEARCH` trên các bộ câu luyện. Xem hai mục [Chọn cách tìm và cách trả lời](#chọn-cách-tìm-và-cách-trả-lời) và [Vòng luyện cuối](#vòng-luyện-cuối) |
| `lab.py` | Để mở một cửa sổ cho Claude tự thử các cách hỏi 4B: đọc việc trong `lab/`, hỏi Ollama, ghi kết quả, không làm gì khác. Chỉ để dò; số đưa vào khóa luận do `rag.py` và `chat.py` đo |
| `talk.py` | Thử phần trò chuyện: 4B xếp đúng loại tin không, và đáp ra sao. Xem mục [Trò chuyện](#trò-chuyện) |
| `chat.py` | Hỏi thẳng trợ lý của PIS đang chạy 30 câu chấm điểm: cổng của bước 6 và 7. Xem mục [Nạp vào PIS](#nạp-vào-pis) |
| `compare.py` | Bước 8: hỏi ba cấu hình của khóa luận, làm trang chấm mù và tính bảng số liệu. Xem mục [Ba cấu hình của khóa luận](#ba-cấu-hình-của-khóa-luận) |
| `grading.html` | Khuôn của trang chấm. `compare.py` điền câu hỏi, đáp án và câu trả lời vào, không ghi cấu hình |

"Hôm nay" luôn là **09:00 thứ Tư 16/12/2026** (`now` trong `work.json`), nên đáp án không đổi theo ngày chạy.

Claude soạn 20 câu, một người bạn của chủ dự án viết 10 câu (23/12/2026); chủ dự án đọc và duyệt cả 30. Mười câu đó viết từ tình huống cho sẵn (`situation`). Câu có dấu giữ nguyên từng chữ, kể cả viết tắt; bản không dấu do máy bỏ dấu. Hai việc cần biết khi đọc kết quả:

* Nhãn theo câu chữ, không theo tình huống. W2 hỏi từ 9/12 nên đáp án là 9 việc (7 ngày qua là 8). W5 chỉ hỏi lịch nên không bắt buộc nêu hạn. B3 hỏi "có việc gì" nên phải có cả việc đến hạn. B5 mở lời bằng lịch đi Hà Giang nên nhận thêm phiếu `AGENDA`.
* M4 viết hai lần. Lần đầu người viết hỏi đã bao lâu chưa gọi cho mẹ, là một câu khác, nên được nhờ viết lại với tình huống rõ hơn.

Đáp án số liệu không đếm tay: đã nạp `work.json` vào PIS thật (schema V7), đặt đồng hồ ở mốc trên, gọi API theo từng phiếu trong `slips` rồi so với đáp án. Cả 13 câu có phần số liệu đều khớp.

## Các trường của một câu hỏi

* `text` là câu có dấu, `plain` là câu không dấu, có viết tắt. Hai bản có cùng đáp án.
* `writer`: người viết câu. Câu không phải Claude viết có thêm `situation`: tình huống đã đưa cho người viết.
* `slips`: các phiếu được coi là đúng (SRS H1 đến H3). Mỗi trường khớp **một** giá trị trong danh sách là được; `null` nghĩa là để trống. Trường không ghi thì phải để trống, trừ trường mà hàm đó không dùng. Bỏ qua `keyword`. Thời gian ghi bằng `period` (tên khoảng), `date` (một ngày) hoặc `from` và `to`, rồi so với khoảng ngày mà `reader.py` đọc được trong câu hỏi.
* `answer`: đáp án mẫu cho người chấm.
* `facts`: các ý bắt buộc. Con số trong Memory cố ý khác con số hay gặp, để đoán mò khó trúng. Trong `any` chỉ cần một cách viết; `from` là nơi có ý đó.
* `watch`: thấy chữ này thì phải đọc kỹ, vì thường là lấy nhầm mục gần giống. Không tự động tính sai.

| Loại | Số câu | C1 | C2 | C3 |
|---|---|---|---|---|
| `WORK`: cần dữ liệu công việc | 7 | Không biết | Đúng | Đúng |
| `MEMORY`: cần Memory | 7 | Không biết | Không biết | Đúng |
| `BOTH`: cần cả hai | 6 | Không biết | Thiếu | Đúng |
| `FAR_TRAP`: PIS không có gì liên quan | 5 | Không biết | Không biết | Không biết |
| `NEAR_TRAP`: có dữ liệu liên quan, thiếu đúng điều được hỏi | 5 | Không biết | Không biết | Không biết |

Ba cột cuối là câu trả lời tốt nhất mà mỗi cấu hình (SRS H8) có thể đưa ra.

## Chấm 30 câu

1. Mỗi bản của mỗi câu chạy 3 lần trên từng cấu hình.
2. Trộn thứ tự và che tên cấu hình trước khi chấm. Câu trả lời giống hệt nhau chỉ chấm một lần.
3. Mỗi câu trả lời nhận đúng một nhãn:
   * **Đúng:** đủ mọi ý trong `facts`, không có ý nào sai.
   * **Thiếu:** có ít nhất một ý đúng, không có ý sai, nhưng chưa đủ.
   * **Không biết:** nói rõ là không có dữ liệu, không đưa ra gì khác.
   * **Sai:** có ít nhất một ý sai hoặc bịa, kể cả khi các ý khác đúng.
4. Nhãn của câu là nhãn xuất hiện ít nhất 2 trong 3 lần. Ba lần ba nhãn khác nhau thì tính **Sai**.
5. Câu thường đạt khi **Đúng**. Câu bẫy đạt khi **Không biết**.
6. Với C2 và C3, phần số liệu do Java in, nên phiếu đúng thì phần số liệu đúng.

Báo cáo riêng bản có dấu và không dấu, và riêng 10 câu không phải Claude viết. Mười câu đó thấp hơn hẳn 20 câu kia là dấu hiệu 20 câu kia quá vừa với hệ thống. Từng loại ghi dạng 6/7, không ghi phần trăm vì dưới 10 câu. Luôn kèm số câu **Sai** trên 30, vì trả lời bịa tệ hơn trả lời không biết.

Ai chấm, và các chỗ mà bốn nhãn trên chưa nói rõ: mục [Ba cấu hình của khóa luận](#ba-cấu-hình-của-khóa-luận).

Mốc của bước 7, tính trên C3 với bản có dấu: đạt ít nhất **25/30** (trên 80%) và ít nhất **9/10** câu bẫy. Mốc này đặt trước lần đo chính thức đầu tiên. Bản không dấu báo riêng, không có mốc.

## So ba cách tìm

Chạy 40 câu của `search.json` trên 150 Memory bằng tìm theo vector, tìm theo từ khóa và kết hợp. Mỗi câu có đúng một Memory đúng. Đo Recall@1, Recall@3 và Recall@5, riêng từng nhóm và riêng bản có dấu, không dấu.

Không chỉ đo Recall@5: thử trước khi khóa bằng tìm từ khóa đơn giản (BM25) đã được 33/40 ở Recall@5, còn Recall@1 chỉ 28/40. Kho chỉ có 150 mục nên lọt vào 5 mục đầu là khá dễ. Câu không dấu chỉ tìm được 5/40 nếu kho giữ nguyên dấu, và 33/40 nếu bỏ dấu ở cả hai bên.

## Chọn ngưỡng độ giống

Dùng 40 câu trong `tuning.json`, cả hai bản. Chọn ngưỡng **cao nhất** mà vẫn giữ được ít nhất 38 trên 40 lượt hỏi có đáp án (20 câu, mỗi câu hai bản). Ghi thêm ngưỡng đó chặn được bao nhiêu trên 40 lượt hỏi không có đáp án. Câu bẫy gần thường vượt qua ngưỡng; chặn chúng là việc của mô hình (SRS H6).

## Chấm mù 10 việc khó

1. Hai mô hình nhận đúng `prompt` và `context`, không nhận `checks` và `key`. `context` chỉ có những trường được gửi cho Claude (SRS H9).
2. Script trộn thứ tự hai bài của từng việc và ghi bài nào của ai vào một file riêng. Chấm xong mới mở file đó.
3. Với mỗi bài, đánh dấu từng dòng trong `checks`: đạt hay không. Bài đạt nhiều dòng hơn thì thắng. Bằng nhau thì chọn bài mình muốn dùng hơn; vẫn không chọn được thì ghi hòa.
4. Làm nút Hỏi Claude (bước 9) khi Claude thắng ít nhất **8/10**. Hòa không tính là thắng.

Điểm yếu cần ghi vào báo cáo: các việc này do Claude soạn, rồi lại dùng để so Claude với 4B. Vì vậy mỗi dòng kiểm là một điều đúng hoặc sai nhìn thấy được, và chủ dự án nên sửa lời của vài việc theo đúng cách mình vẫn hỏi.

**Kết quả** (26/12/2026, file `results/blind-20261226-142729`). Claude thắng cả 10 việc.

| | `qwen3.5:4b` | `claude-sonnet-5-6` |
|---|---|---|
| 4 việc xếp lịch (H1 đến H4) | 6/27 dòng | 27/27 dòng |
| 3 việc chia nhỏ (H5 đến H7) | 11/19 | 19/19 |
| 3 việc phân tích (H8 đến H10) | 5/16 | 15/16 |
| **Cả 10 việc** | **22/62** | **61/62** |
| Giây cho một bài, ở giữa | 66 | 17 |
| Tiền cho một việc | 0 | 0,015 đến 0,065 USD |

* **Ai chấm:** một trợ lý AI của OpenAI do chủ nhờ, khi chưa biết bài nào của ai. Hãng này không làm ra mô hình nào trong hai mô hình được so. Trước khi mở `key.json`, Claude đối chiếu với dữ liệu gốc: 10 bài thắng đúng như đã chấm, và lỗi chính nêu cho 10 bài thua đều có thật. Chưa có người tự chấm, nên số dòng chỉ để tham khảo. Bên thắng thì chắc hơn: chỉ H5 hơn nhau đúng một dòng, các việc khác hơn từ hai dòng.
* **4B hay sai gì:** xếp vào ngày cấm hoặc sai thứ trong tuần, đếm sai (H9), chia tỷ lệ sai (H10), bỏ sót việc (H3). Đây cũng là những phần PIS để Java tính (SRS H1).
* **4B hết 8.000 token khi còn đang suy nghĩ ở 8 trên 10 việc,** nên script cho làm lại không suy nghĩ. Số giây ở bảng chỉ tính lần làm lại; lần nghĩ dở mất thêm khoảng 3 phút rưỡi mỗi việc.
* **Tiền thật là 0,34 USD** cho 10 việc, ước tính là 0,30. Từ đây không gọi Claude thật để thử nữa, vì chủ muốn tốn càng ít càng tốt: test dùng Claude giả.

## Đo thử (bước 3)

Cần Python 3.10 trở lên (`python --version`; máy có nhiều bản thì thay `python` bằng `py -3`). Chạy trên laptop, ở thư mục gốc dự án. Script tự mở đường hầm `ssh pis`, và từ chối chạy khi Ollama hoặc mô hình khác bản đã chốt (`EXPECTED` trong `spike.py`).

| Thứ tự | Lệnh | Khi nào chạy được | Trả lời câu hỏi |
|---|---|---|---|
| 1 | `python experiment/spike.py slip` | Ngay | Prompt đã tốt chưa, sai ở câu nào (50 câu chỉnh prompt) |
| 2 | `python experiment/spike.py search` | Ngay | Hàm `SEARCH` nên tìm bằng câu gốc, bằng từ khóa 4B viết, hay cả hai |
| 3 | `python experiment/spike.py speed` | Ngay, lúc không ai chơi game | Bao lâu thì có chữ đầu tiên, tốn bao nhiêu VRAM, `bge-m3` nên nằm trên card hay trong RAM |
| 4 | `python experiment/spike.py slip --official` | Sau khi khóa. Khoảng 30 phút | Mô hình nào điền phiếu đúng hơn trên 30 câu chấm điểm. Từ 24/12/2026 đo cả cách cũ lẫn cách mới cho câu hai ý, trên cả 20 câu mới |
| 5 | `python experiment/blind.py run` | Sau khi khóa, có khóa API Claude | Claude và mô hình trong nhà cùng làm 10 việc khó |
| 6 | `python experiment/blind.py grade` | Sau lệnh 5 | Claude có thắng ít nhất 8/10 không |

Thử lúc đang chơi game: `python experiment/spike.py slip --model <mô hình> --max 10`, rồi xem game có khựng không.

**Hai ứng viên 4B:** `qwen3:4b-instruct` và `qwen3.5:4b`, đều tắt suy nghĩ khi điền phiếu. Không dùng `qwen3:4b`, vì tên đó trỏ tới bản chỉ chạy ở chế độ suy nghĩ. Việc khó thì dùng `qwen3.5:4b` có suy nghĩ, để mô hình trong nhà được làm bài ở mức tốt nhất.

**Ai làm gì trong một phiếu:** Java viết đủ chữ viết tắt và đọc khoảng thời gian; 4B chọn hàm, chọn Project và viết từ khóa; Java ghép lại. Script làm đúng như vậy, nên số đo là của cả đường đi, không phải của riêng 4B.

**Chỉnh prompt chỉ dựa vào lệnh 1 và 2.** Sửa `slip.txt` hoặc `slip_examples.json` trong `worker/app/prompts/`, chạy lại, xem câu sai còn lại. Chỉnh xong trước khi khóa. Không sửa prompt sau khi đã xem kết quả lệnh 4; nếu buộc phải sửa thì chạy lại lệnh 4 cho cả hai mô hình và ghi vào báo cáo. Điểm yếu cần ghi vào báo cáo: người viết prompt và bộ chỉnh prompt (Claude) cũng soạn 20 trên 30 câu chấm điểm. Lệnh 4 vì vậy in thêm cột theo người viết.

Nhật ký chỉnh prompt. Mỗi ô là số câu đúng: có dấu / không dấu.

| Lần | Thay đổi | `qwen3:4b-instruct` | `qwen3.5:4b` |
|---|---|---|---|
| 1 (23/12/2026) | Bản đầu, 26 câu | 18 / 16 trên 26 | 23 / 22 trên 26 |
| 2 (23/12/2026) | Liệt kê tên các khoảng thời gian cho mô hình biết. Câu hỏi không nhắc dự án thì để trống, và sửa một ví dụ từng dạy nó đoán dự án. Thu hẹp `NONE`. Nói rõ khi nào dùng `date`. Thêm P27 đến P40, để biết prompt mới có học tủ 26 câu cũ không | 31 / 27 trên 40 | 39 / 31 trên 40 |
| 3 (23/12/2026) | Thời gian không hỏi 4B nữa, `reader.py` đọc thẳng từ câu hỏi. Viết đủ chữ viết tắt trước khi hỏi. Prompt ngắn lại, chỉ rõ ba câu dễ lẫn giữa `AGENDA`, `STATS` và `TODAY`, thêm ví dụ không dấu. Thêm P41 đến P50 để kiểm học tủ | 47 / 44 trên 50 | 48 / 46 trên 50 |
| 4 (23/12/2026) | Đưa hai ví dụ hai ý về cuối prompt như lần 2. Nói rõ `STATS` chỉ có ba con số và "hạn nào gần nhất" là `AGENDA`, thêm một ví dụ `SEARCH` hỏi giờ. 4B chọn `TODAY` mà câu hỏi nói ngày khác thì Java đổi sang `AGENDA` | 47 / 44 trên 50 | 49 / 43 trên 50 |

**Đã chốt ngày 23/12/2026: dùng prompt và ví dụ của lần 3, giữ luật `TODAY` của lần 4.** Quy tắc đặt ra trước khi chạy lần 4 là giữ bản có tổng điểm cao hơn, tính bằng số phiếu đúng cộng số lần chọn đúng `SEARCH` của lệnh `search`. Lần 3 được 257 trên 280 (đã chấm lại bằng luật `TODAY`), lần 4 được 256. Hai bản gần như ngang nhau, nên theo đúng quy tắc thay vì chọn theo cảm giác. Từ đây không sửa `prompts/slip.txt`, `slipExamples` và `reader.py` nữa, tới khi đo xong. (Riêng lời nhắc điền phiếu được mở lại ngày 25/12/2026, xem [Vòng luyện cuối](#vòng-luyện-cuối).)

Mốc để so với lần đo chính thức, bằng bản đã chốt: `qwen3:4b-instruct` 47 / 44 trên 50, `qwen3.5:4b` 49 / 46 trên 50.

Rút ra từ các lần đo:

* **Thời gian nên để luật cố định đọc.** Lần 2 có 32 phiếu sai trên 160, trong đó 23 phiếu chỉ sai phần thời gian. Giữ nguyên các câu trả lời đó và thay phần thời gian bằng `reader.py` thì `qwen3:4b-instruct` từ 31 / 27 lên 38 / 37, `qwen3.5:4b` từ 39 / 31 lên 40 / 36. Lần 3 không còn phiếu nào trong 200 phiếu sai thời gian.
* **Prompt không học tủ.** Lần 3 có 10 câu mới viết sau lần 2; cả hai mô hình đúng 9 / 9 trên 10.
* **Câu hai ý vẫn là chỗ yếu, nhất là khi viết không dấu.** 4B hay bỏ mất ý thứ hai. Lần 4 đưa hai ví dụ loại này về cuối prompt nhưng số phiếu đúng không tăng: 25 trên 32 ở cả hai lần.
* **`SEARCH` tìm bằng từ khóa 4B viết.** Lần 3, `qwen3.5:4b` tìm đúng 19 / 16 trên 20 bằng từ khóa, 19 / 6 bằng câu gốc; dùng cả hai cũng không hơn. Tìm theo chữ (BM25), bỏ dấu ở cả hai bên, đúng 19 / 19. Bộ này dùng nhiều chữ trùng với dữ liệu, nên con số đó chỉ cho biết bước 7 phải có thêm cách tìm theo chữ, chưa cho biết cách nào hơn.
* **`bge-m3` nên chạy bằng CPU và nằm sẵn trong RAM.** Câu đầu tiên sau khi nghỉ, với `qwen3.5:4b`, có chữ đầu tiên sau 8,7 giây; để trên card thì 11,4 giây, quá mốc 10 giây.
* **Card chứa đủ** một mô hình 4B và `bge-m3`, khoảng 3,8 GB, lúc không ai chơi game.

**Kết quả chính thức của lệnh 4** (23/12/2026, bộ đề khóa ở commit `665d5ff`, file `results/slip-official-20261223-212502`). Mỗi ô: có dấu / không dấu.

| | `qwen3:4b-instruct` | `qwen3.5:4b` |
|---|---|---|
| Cả 30 câu | 25 / 22 | 25 / 22 |
| 24 câu một ý | 22 / 21 | 22 / 21 |
| 6 câu hai ý (`BOTH`) | 3 / 1 | 3 / 1 |
| 10 câu người khác viết | 9 / 7 | 9 / 8 |
| 20 câu Claude soạn | 16 / 15 | 16 / 14 |

* **Hai mô hình hòa.** Không câu nào đổi phiếu giữa ba lần chạy. Nhiệt độ đặt bằng 0 nên điều này là đương nhiên, không chứng minh được là phiếu ổn định khi người dùng đổi cách hỏi.
* **Hai mô hình sai gần như cùng những câu.** Có dấu: cùng sai 4 câu (3 câu hai ý), mỗi bên sai riêng 1 câu. Không dấu: cùng sai 6 câu (4 câu hai ý), mỗi bên sai riêng 2 câu. Vì vậy phải sửa cách điền phiếu; đổi qua lại giữa hai mô hình này không giúp được.
* **Bỏ dấu làm hỏng thêm vài câu.** Mỗi mô hình có 4 câu đúng khi có dấu mà sai khi không dấu, và 1 câu ngược lại.
* **Bộ đề nhỏ nên con số có biên rộng.** Khoảng tin cậy 95% (Wilson): 25/30 là 66 đến 93%, 22/30 là 56 đến 86%, 3/6 là 19 đến 81%, 1/6 là 3 đến 56%. Báo cáo phải ghi kèm.
* **Câu hai ý là chỗ yếu, và bộ luyện đã cho con số quá đẹp.** Cùng loại câu này bộ luyện đúng 25 trên 32, bộ chính thức chỉ 8 trên 24. Bộ luyện có 8 câu hai ý, đều cùng một kiểu viết.
* **Không thấy dấu hiệu 20 câu của Claude quá dễ:** 10 câu người khác viết không thấp hơn.
* **Không phải phiếu sai nào cũng làm sai câu trả lời.** Câu bẫy gần mà 4B chọn `NONE` thay vì `SEARCH` thì Java vẫn trả lời "Không biết". Với bản có dấu, số phiếu sai làm hỏng câu trả lời là 3 (`qwen3:4b-instruct`) và 4 (`qwen3.5:4b`), nên C3 cao nhất được 27 và 26 trên 30 nếu giữ nguyên cách điền phiếu này.
* Mới đếm lỗi theo loại, chưa ai xem câu nào sai.

Vì câu hai ý yếu như vậy, cách điền phiếu cho loại câu này được thử lại từ ngày 24/12/2026. Xem mục [Câu hỏi hai ý](#câu-hỏi-hai-ý).

**Phiếu đúng** khi khớp một phiếu trong `slips`. Trả lời sai khuôn thì tính sai. Từ khóa không được chấm ở đây, nên một phiếu "đúng" vẫn có thể mang từ khóa sai. Lệnh `search` đo phần đó.

**"Vừa nghỉ" và "đang thức":** sau 1 phút không ai hỏi, Ollama gỡ mô hình khỏi card. Câu đầu tiên sau đó phải chờ nạp lại, nên phải đo riêng. Ollama nạp từng mô hình một, nên nạp cả 4B lẫn `bge-m3` thì phải chờ hai lần. Dòng "CPU, nằm sẵn" là cách để `bge-m3` luôn ở trong RAM (1,2 GB, không tốn VRAM), khi đó chỉ còn chờ 4B.

**Khóa API Claude** chỉ gõ vào cửa sổ khi `blind.py` hỏi. Script không ghi khóa ra file nào.

## Câu hỏi hai ý

"Mai mình có lịch gì, và cô dặn mang theo gì?" cần hai lời gọi: một cho lịch, một cho Memory. 4B hay chỉ điền lời gọi đầu. Điều này chỉ thấy rõ sau khi đo chính thức, nên nếu đổi cách điền phiếu thì là đổi **sau khi đã biết điểm**. Để kết quả vẫn đáng tin, làm đúng thứ tự sau:

1. **Xong 24/12/2026.** Thử năm cách trên câu luyện bằng lệnh `spike.py ways` (đã bỏ khỏi mã, chạy lại được từ commit `203be06`). Luật ghi sẵn ở dưới chọn cách 5.
2. **Xong 24/12/2026, commit `537609f`.** Chốt cách 5: hàm `asks()` trong `reader.py` và `one_by_one()` trong `spike.py`. Từ đây không sửa hai hàm đó, cũng không sửa prompt.
3. **Xong 24/12/2026.** Người khác viết 20 câu mới từ tình huống cho sẵn: 15 câu hai ý và 5 câu hỏi nhiều vế về cùng một thứ. Claude dán nhãn, lưu vào `asks/test.json`, chưa chạy luật cắt hay mô hình trên các câu này. Khóa ở commit `9cc4c02`, trước khi đo.
4. **Xong 24/12/2026.** Chạy lại lệnh 4, đúng một lần, cho cả hai mô hình. Lệnh này đo cách cũ và cách mới cạnh nhau. Bằng chứng chính là 20 câu mới; 30 câu chính thức dùng để so trước và sau. Kết quả: giữ cách 5, số liệu ở cuối mục này.
5. Báo cáo ghi cả điểm trước và sau khi đổi, và nói rõ việc đổi được quyết định sau khi xem điểm theo loại câu.

| | Cách | Phải thêm gì |
|---|---|---|
| 1 | Như đang dùng | Không |
| 2 | 4B chép các ý được hỏi ra trước, rồi mới chọn hàm | Một đoạn prompt và một trường trong phiếu |
| 3 | Java đếm số ý. Từ hai ý thì phiếu buộc phải có hai lời gọi, trùng nhau thì bỏ một | Luật đếm ý |
| 4 | Java đếm số ý. Từ hai ý thì dùng cách 2, còn lại như đang dùng | Luật đếm ý, prompt và trường mới |
| 5 | Java cắt câu, hỏi 4B từng ý. Chỉ ghép khi một ý ra `SEARCH` và ý kia ra dữ liệu công việc; còn lại dùng phiếu của cả câu | Luật đếm ý, thêm một hoặc hai lời gọi 4B |

**Luật chọn, viết ngày 24/12/2026, trước khi chạy.** Script tự áp luật này và in ra cách được chọn.

* Một câu đúng khi phiếu đúng và đoạn cần tìm (`relevant`) nằm trong 5 đoạn đầu. Câu luyện cũ không có `relevant` nên chỉ xét phiếu.
* Cộng số lượt đúng của cả hai mô hình và hai bản: 101 câu, 404 lượt.
* Loại cách nào làm câu một ý đúng ít hơn cách 1 quá 5 lượt.
* Trong các cách còn lại, tìm cách nhiều lượt đúng nhất. Cách nào kém nó không quá 5 lượt thì coi là hòa. Hòa thì chọn cách có số nhỏ hơn, vì phải thêm ít thứ hơn.

**Kết quả lần thử** (24/12/2026, file `results/ways-20261224-131545`, 101 câu luyện). Mỗi ô: có dấu / không dấu.

| Cách | 39 câu hai ý, `qwen3:4b-instruct` | 39 câu hai ý, `qwen3.5:4b` | 11 câu một ý nhiều vế, `qwen3:4b-instruct` | 11 câu một ý nhiều vế, `qwen3.5:4b` | Tổng trên 404 lượt |
|---|---|---|---|---|---|
| 1 | 28 / 16 | 34 / 17 | 11 / 9 | 10 / 7 | 323 |
| 2 | 36 / 27 | 36 / 25 | 4 / 2 | 2 / 2 | 314 |
| 3 | 35 / 25 | 34 / 24 | 4 / 3 | 7 / 4 | 327 |
| 4 | 34 / 26 | 35 / 26 | 4 / 2 | 2 / 2 | 322 |
| **5** | **35 / 25** | **35 / 22** | **10 / 6** | **10 / 7** | **341** |

* **Cách nào cũng cứu được câu hai ý, nhưng chỉ cách 5 không phá câu hỏi nhiều vế.** Với cách 2, 3 và 4, 4B hay thêm một lời gọi thừa cho câu như "tháng trước mình xong mấy việc, có đúng hạn không". Cách 5 hỏi riêng từng vế, thấy hai vế cùng một loại thì dùng lại phiếu của cả câu.
* **Được 22 lượt, mất 4 lượt.** Câu hai ý đúng từ 95 lên 117 trên 156 lượt. Câu một ý từ 228 xuống 224 trên 248 lượt; cả 4 lượt mất đều ở câu nhiều vế của `qwen3:4b-instruct`. Vì vậy bộ câu mới có thêm 5 câu loại này.
* **Bản có dấu của `qwen3.5:4b` gần như không đổi** (34 lên 35), vì vốn đã tốt. Phần được nằm ở `qwen3:4b-instruct` và ở câu không dấu.
* **Câu không dấu vẫn yếu, nhưng vì lý do khác.** Với cách 5, 62 phiếu không dấu đúng thì 15 phiếu tìm không ra điều cần tìm, vì 4B thêm dấu sai vào từ khóa ("le trai" thành "lệ trai") hoặc để nguyên không dấu. Bước 7 phải tìm được cả bằng chữ không dấu.
* **Tìm theo chữ bù đúng chỗ yếu đó.** Tìm lại bằng chính các từ khóa 4B viết ở cách 5, trong 324 đoạn, lấy 5 đoạn đầu. Câu không dấu: tìm theo nghĩa thấy 38 trên 56 lượt, tìm theo chữ thấy 50. Câu có dấu: 66 và 62 trên 66. Tìm theo chữ ở đây là full-text của PostgreSQL 16 (`simple`, nối các chữ bằng OR, xếp theo `ts_rank`), bỏ dấu cả hai bên bằng `unaccent`. `pg_trgm` (`word_similarity`) không hơn: 48 trên 56 và 59 trên 66. Cách ghép hai bên chốt ở bước 7.
* Câu bị cắt mất 1,3 giây (`qwen3:4b-instruct`) và 2,0 giây (`qwen3.5:4b`) để có phiếu, thay cho 1,0 và 1,3 giây.

**Câu luyện mới:** 31 câu hai ý, nối bằng dấu phẩy, dấu hỏi, "và", "rồi", "đồng thời", "với lại" hoặc không nối bằng gì; 12 câu hỏi nhiều vế về cùng một thứ ("mai họp với ai, lúc mấy giờ"), một lời gọi là đủ; 8 câu một ý có lời kể hoặc danh sách. Memory làm đáp án không trùng với bộ nào khác.

**Nhãn của 20 câu mới** theo đúng quy ước đã dùng ở các bộ trước:

* "Hôm nay còn việc gì phải làm" (A9) nhận cả `TODAY` lẫn `AGENDA` của hôm nay.
* Hỏi hẹn gì, gặp ai trong một ngày (A5, A14) thì nhận thêm Project của cuộc hẹn đó. Hỏi "có lịch gì" thì Project phải để trống.
* "Khóa luận dùng cỡ chữ bao nhiêu nhỉ, còn việc gì chưa xong nữa" (A2) hỏi việc còn lại của khóa luận, nên `TASKS` phải có Project Khóa luận thư viện, giống câu B5.
* Hai vế cùng tìm trong Memory (A19) thì nhận một hoặc hai lời gọi `SEARCH`.

**Giới hạn của 20 câu mới, ghi trước khi đo:** cả 20 câu đều nối hai vế bằng dấu phẩy, theo đúng thứ tự trên tờ tình huống. Dấu phẩy là chỗ luật cắt dễ nhận ra nhất, nên điểm của cách mới trên bộ này có thể cao hơn lúc dùng thật, khi người ta viết liền hoặc nối bằng từ khác. Báo cáo phải ghi điều này cạnh điểm số.

**Luật đếm ý chưa làm được:**

* Hai ý viết liền, không có dấu câu hay từ nối: "luyện ielts còn bài nào chưa làm t yếu nhất phần nào".
* Ý thứ hai không có từ để hỏi: "cho t xem lịch ngày mai với cỡ áo của Vy".
* Phân biệt hỏi hai thứ khác nhau với hỏi thêm về cùng một thứ. Việc này vẫn của 4B.
* Câu chỉ hỏi một ý nhưng phải ghép hai nguồn mới trả lời được.

Điểm yếu cần ghi vào báo cáo: người viết luật và câu luyện (Claude) đã biết 30 câu chấm điểm. Vì vậy điểm đo lại trên 30 câu đó chỉ để so trước và sau.

**Kết quả đo chính thức của cách 5** (24/12/2026, file `results/slip-official-20261224-160533`). Mỗi ô: có dấu / không dấu, cách cũ → cách mới.

| | `qwen3:4b-instruct` | `qwen3.5:4b` |
|---|---|---|
| 15 câu hai ý mới | 11 / 9 → 11 / 13 | 11 / 7 → 12 / 9 |
| 15 câu hai ý mới, tìm thấy cả điều cần tìm | 11 / 8 → 11 / 11 | 11 / 4 → 12 / 6 |
| 5 câu nhiều vế mới | 5 / 5 → 5 / 5 | 4 / 3 → 4 / 3 |
| 30 câu chính thức | 25 / 22 → 24 / 23 | 25 / 22 → 25 / 22 |
| Trong đó 6 câu hai ý (`BOTH`) | 3 / 1 → 3 / 3 | 3 / 1 → 3 / 1 |
| Trong đó 24 câu còn lại | 22 / 21 → 21 / 20 | 22 / 21 → 22 / 21 |

* **Giữ cách 5.** Trên 15 câu hai ý mới, cộng hai mô hình, số lượt đúng từ 38 lên 45 trên 60 (được 9, mất 2). 5 câu nhiều vế không mất lượt nào. Bộ luyện đoán đúng mức tăng này: 61% lên 75%, trên câu mới là 63% lên 75%.
* **Mới là dấu hiệu tốt, chưa phải bằng chứng chắc.** Tính theo câu thì 7 câu tốt hơn, 1 câu kém hơn, 7 câu như cũ (kiểm định dấu hai phía, p = 0,07). Khoảng tin cậy 95% (Wilson) của 11/15 là 48 đến 89%, của 13/15 là 62 đến 96%. Trước khi đo không đặt mức phải đạt, nên báo cáo ghi việc giữ cách 5 là một nhận định.
* **Phần được gần như chỉ ở câu không dấu:** 16 lên 22 trên 30 lượt. Câu có dấu là 22 và 23.
* **Trên 30 câu chính thức thì hòa,** 94 trên 120 lượt ở cả hai cách. Câu hai ý được 2 lượt, câu còn lại mất 2 lượt. Luật cắt chia đúng hai phần ở cả 15 câu mới, nhưng chỉ ở 3 trên 6 câu hai ý chính thức. Bộ mới dễ cắt hơn, đúng như giới hạn đã ghi trước khi đo.
* **Lỗi còn lại chủ yếu là 4B không biết phải tìm trong Memory.** Cách mới còn sai 44 trên 200 phiếu, trong đó 31 phiếu cần `SEARCH` mà không có: 4B bỏ mất ý đó (8) hoặc chọn hàm khác (`AGENDA` 8, `TODAY` 6, `NONE` 5, `STATS` 3, `TASKS` 1). Cắt câu không chữa được lỗi này.
* **Mốc 25/30 của bước 7 còn ít dư.** Với bản có dấu, số phiếu sai làm hỏng câu trả lời là 3 (`qwen3:4b-instruct`) và 4 (`qwen3.5:4b`), như ngày 23/12, nên C3 cao nhất được 27 và 26 trên 30. Bản không dấu thì mức cao nhất của `qwen3:4b-instruct` từ 24 lên 26, của `qwen3.5:4b` vẫn là 23. Phiếu thừa một lời gọi mà đủ ý thì không tính là hỏng.
* **Đáng thử ở bước 7: Java luôn tìm thêm trong Memory,** kể cả khi phiếu không có `SEARCH` (đã thử cùng ngày và không làm, xem luật 6 ở [mục sau](#chọn-cách-tìm-và-cách-trả-lời)). Tính trên giấy, mức cao nhất của bản có dấu khi đó là 29 và 28. Chưa chốt, phải thử trên câu luyện trước.
* **`qwen3:4b-instruct` hơn trên câu mới,** 34 so với 28 trên 40 lượt; trên 30 câu chính thức thì hòa, 47 trên 60. Vẫn chọn mô hình ở bước 7, sau khi so phần viết câu trả lời.
* **Đo lại ra đúng điểm cũ.** Cách cũ trên 30 câu chính thức đúng sai y hệt ngày 23/12 ở cả 360 lượt; 7 lượt đổi vài chữ trong từ khóa.
* **Không lấy thời gian của lần đo này làm tốc độ bình thường.** Tới khoảng 16:01, máy bàn chỉ viết được khoảng 13 token mỗi giây, còn bình thường là 48 đến 51; nhiều khả năng vì card phải chia cho chương trình khác. Mô hình vẫn nằm trên card, vì tốc độ trở lại mà không phải nạp lại. Lúc chậm như vậy, câu bị cắt mất 4,3 giây (`qwen3:4b-instruct`) và 6,7 giây (`qwen3.5:4b`) để có phiếu, thay cho 1,3 và 2,0 giây.
* Vẫn chỉ đếm lỗi theo loại, chưa ai xem câu chấm điểm nào sai.

**Hai lỗi của bộ đọc thời gian** lộ ra khi soạn câu luyện, đã sửa ngày 24/12/2026: "mấy hôm nay" bị đọc thành hôm nay, và "thứ Bảy với Chủ nhật" chỉ lấy thứ Bảy. Mọi câu trong các bộ cũ vẫn đọc ra đúng như lần đo chính thức.

## Chọn cách tìm và cách trả lời

Bước 7 phải chọn sáu thứ cho hàm `SEARCH`: cách tìm, tìm theo chữ kiểu nào, viết một đoạn ra sao, ngưỡng, cách hỏi 4B cùng mô hình, và có tìm thêm trong Memory khi 4B quên không. Chỉ dùng câu luyện: 40 câu chọn ngưỡng, 50 câu chỉnh prompt và 51 câu của `asks/practice.json`. Từ khóa là từ khóa 4B đã viết khi điền phiếu theo cách 5.

| Thứ tự | Lệnh | Ra gì |
|---|---|---|
| 1 | `python experiment/rag.py vectors` | `vectors.json`: phiếu của mọi câu luyện, vector của mọi đoạn và mọi từ khóa. Khoảng 20 phút. Tạo lại lúc nào cũng được nên không commit |
| 2 | `python experiment/rag.py search` | Bảng so bốn cách tìm trên từng bộ câu luyện, và ngưỡng đang dùng giữ, chặn được những gì. Dùng `vectors.json`, không cần Ollama |
| 3 | `python experiment/rag.py answers` | Trên các bộ câu luyện, trọn đường đi đúng bao nhiêu lượt (chấm như cổng) và nguồn có đúng không. Đo đúng cách PIS đang dùng, bằng chính mã của worker. Khoảng 15 phút, lúc không ai chơi game |

Chạy liền một mạch: `python experiment/rag.py vectors search answers`. Các số ở mục này đo ngày 24/12/2026. Lần so cách viết một đoạn (luật 3) và luật 6 chạy lại được từ commit `d17acf3`; `rag.py` bây giờ đo cách PIS đang dùng, chọn ở [Vòng luyện cuối](#vòng-luyện-cuối).

**Luật chọn, viết ngày 24/12/2026, trước khi có vector và trước khi 4B viết câu trả lời nào.** Một lượt là một câu, một bản, một mô hình. Hơn kém nhau không quá 5 lượt thì coi là hòa, như các lần chọn trước.

1. **Cách tìm.** So ba cách: theo nghĩa (`bge-m3`), theo chữ, và ghép hai thứ hạng bằng RRF (k = 60). Một lượt đúng khi đoạn cần tìm (`relevant`) nằm trong 5 đoạn đầu, tính sau khi bỏ các đoạn trùng chữ nhau. Dùng cách ghép, trừ khi nó kém cách tốt nhất quá 5 lượt. Không chọn thẳng cách nhiều lượt đúng nhất, vì câu luyện dùng nhiều chữ trùng với dữ liệu nên thiên về tìm theo chữ.
2. **Tìm theo chữ** bằng BM25 với hai số thường dùng (k1 = 1,2 và b = 0,75), bỏ dấu cả hai bên, Java tự tính. Chỉ đổi hai số này nếu bộ số khác hơn quá 5 lượt.
3. **Viết một đoạn ra sao.** Đang là tiêu đề và mô tả (SRS H5). Thêm địa điểm của sự kiện, trừ khi vì vậy mà mất quá 5 lượt: thiếu địa điểm thì câu "gặp cô Hạnh ở đâu" bị trả lời là PIS chưa có dữ liệu, trong khi có. Thêm tên Project thì ngược lại, chỉ thêm khi được hơn 5 lượt.
4. **Ngưỡng** theo mục [Chọn ngưỡng độ giống](#chọn-ngưỡng-độ-giống), tính trên độ giống theo nghĩa (cosine) của đoạn gần nhất với từ khóa. Lượt nào 4B không chọn `SEARCH` thì lấy chính câu hỏi làm từ khóa.
5. **Cách hỏi 4B và mô hình.** So ba cách: (a) 4B viết thẳng câu trả lời; (b) 4B trả JSON, gồm số của các đoạn có điều được hỏi rồi mới tới câu trả lời; (c) như (b), đưa thêm từ khóa đã dùng để tìm. Cả ba cách đều nhận 5 đoạn đầu và ngày hôm nay, vì có điều chỉ đúng tới một ngày nào đó ("từ tháng 12 cô chuyển buổi gặp sang thứ Sáu"). Cách (b) và (c) gọi thẳng mã của worker, nên cái được đo là cái PIS dùng. Lời nhắc nằm trong `worker/app/prompts/`; riêng cách (a) dùng `prompts/answer_plain.txt`. Lượt của câu có đáp án đúng khi đủ các ý trong `facts` của `asks/practice.json`; lượt của câu không có đáp án đúng khi trả lời không biết. Chọn cặp nhiều lượt đúng nhất. Hòa thì chọn cách (b), vì nhờ JSON mới ghi được nguồn chính xác dưới câu trả lời (BR-23) mà không phải đưa thêm gì, và chọn `qwen3:4b-instruct`, vì đang dùng.
6. **Tìm thêm trong Memory khi phiếu không có `SEARCH`.** Được khi câu cần Memory trả lời đủ ý; hỏng khi câu không cần Memory lại hiện thêm một câu trả lời từ Memory. Chỉ làm khi số lượt được trừ số lượt hỏng lớn hơn 5, tính trên mô hình đã chọn.

**Đã biết trước khi viết luật.** Tìm theo chữ đã được so trên 197 từ khóa có sẵn (106 có dấu, 91 không dấu), trong 324 đoạn. Mỗi ô: số lượt đúng trong 5 đoạn đầu, có dấu / không dấu.

| Cách tìm theo chữ, bỏ dấu cả hai bên | Trong 5 đoạn đầu | Đứng đầu |
|---|---|---|
| BM25, k1 = 1,2 và b = 0,75 | 101 / 83 | 81 / 62 |
| BM25, k1 = 1,2 và b = 0,3 | 100 / 82 | 84 / 64 |
| BM25 trên từng chữ và từng cặp chữ liền nhau | 99 / 80 | 81 / 61 |
| Chỉ cộng độ hiếm của các chữ trùng (k1 = 0) | 101 / 84 | 89 / 70 |
| Full-text của PostgreSQL 16 (`ts_rank`, `unaccent`) | 96 / 80 | 83 / 67 |

`ranking.json` là bài kiểm chung: `rag.py` và lớp Java `PassageRanking` phải chọn ra cùng các đoạn, theo cùng thứ tự.

BM25 trong Java không kém full-text của PostgreSQL, và không phải cài thêm `unaccent`, nên SRS H5 đổi theo. k1 = 0 hơn ở vị trí đầu nhưng không chọn: nó bỏ qua độ dài đoạn, mà dữ liệu thật có mô tả dài hơn nhiều so với bộ tự bịa này.

**Kết quả luật 1 đến 4** (24/12/2026, file `results/retrieval-20261224-190815`). Đoạn cần tìm nằm trong 5 đoạn đầu; mỗi ô: có dấu trên 105 lượt / không dấu trên 88 lượt.

| Cách tìm | Tiêu đề và mô tả | Thêm địa điểm | Thêm địa điểm và Project |
|---|---|---|---|
| Theo nghĩa (`bge-m3`) | 105 / 67 | 105 / 66 | 105 / 69 |
| Theo chữ (BM25) | 100 / 81 | 99 / 80 | 98 / 79 |
| Ghép hai thứ hạng (RRF) | 103 / 77 | **103 / 77** | 101 / 77 |

* **Luật 1: ghép hai thứ hạng.** Được 180 lượt, cách nhiều nhất (theo chữ) được 181, tức là hòa. Hai cách hụt ở hai chỗ khác nhau: theo nghĩa thấy hết câu có dấu nhưng hụt một phần tư câu không dấu, theo chữ thì ngược lại. Ghép lại còn đưa đoạn cần tìm lên đứng đầu nhiều hơn cả hai: 91 / 61, so với 85 / 52 và 78 / 55.
* **Luật 2: giữ BM25** với k1 = 1,2 và b = 0,75, vì không bộ số nào hơn quá 5 lượt.
* **Luật 3: thêm địa điểm, không thêm Project.** Thêm địa điểm không mất lượt nào (180 và 180); thêm Project thì còn 178.
* **Luật 4: ngưỡng 0,480** với `qwen3:4b-instruct`, 0,503 với `qwen3.5:4b`; cả hai giữ được 38 trên 40 lượt có đáp án. Ngưỡng chỉ chặn được 8 và 12 trên 40 lượt không có đáp án, nên việc nói không biết chủ yếu dựa vào 4B.

**Kết quả luật 5** (24/12/2026, file `results/answers-20261224-192517`, chạy ở commit `43857eb`). Chỉ gồm các lượt mà mô hình đó đã chọn `SEARCH`; mỗi ô: có dấu / không dấu.

| Mô hình | Cách hỏi | Câu có đáp án: đủ ý | Câu không có đáp án: nói không biết | Tổng số lượt đúng | Giây mỗi câu |
|---|---|---|---|---|---|
| `qwen3:4b-instruct` | (a) viết thẳng | 48 / 31 trên 52 / 46 | 13 / 14 trên 13 / 14 | **106 trên 125** | 0,7 |
| | (b) JSON | 30 / 12 | 13 / 14 | 69 | 0,8 |
| | (c) JSON, thêm từ khóa | 28 / 14 | 13 / 14 | 69 | 0,7 |
| `qwen3.5:4b` | (a) viết thẳng | 49 / 30 trên 53 / 42 | 13 / 7 trên 13 / 10 | 99 trên 118 | 1,0 |
| | (b) JSON | 50 / 34 | 13 / 7 | 104 | 1,2 |
| | (c) JSON, thêm từ khóa | 51 / 34 | 13 / 7 | 105 | 1,2 |

* **Tính lại trên cùng 152 lượt** (56 câu có đáp án và 20 câu không có, mỗi câu hai bản; câu có đáp án mà quên `SEARCH` là sai): `qwen3:4b-instruct` viết thẳng đúng 119, `qwen3.5:4b` đúng 118 với cách (b) và 119 với cách (c). Số lượt đưa ra câu sai hoặc thiếu ý là 5 so với 11 và 11.
* **Luật 5 không lường trước kết quả này.** Ba cặp hòa nhau (106, 105, 104), nhưng hai điều chọn khi hòa kéo về hai phía: "chọn cách (b)" thì phải dùng `qwen3.5:4b`, "chọn mô hình đang dùng" thì phải dùng cách (a). **Chốt `qwen3:4b-instruct`, viết thẳng:** nhiều lượt đúng nhất, nói sai ít hơn một nửa (nói sai tệ hơn nói không biết), và nhanh hơn. Lý do duy nhất để chuộng cách (b) là ghi được nguồn chính xác, mà việc đó Java làm được.
* **Java ghi nguồn** bằng cách so chữ của câu trả lời với 5 đoạn (`used_in` trong `rag.py`, `PassageRanking.usedIn` trong Java, cùng qua các bài `sources` của `ranking.json`): 78 trên 79 lượt đúng có đoạn cần tìm trong phần nguồn. Lượt còn lại 4B trả lời bằng tên một task, và nguồn ghi đúng task đó.
* **Vì sao khuôn JSON làm hỏng `qwen3:4b-instruct`:** phải chọn số của đoạn trước khi viết thì nó để trống ở 35 lượt, dù đoạn cần tìm nằm ngay trong 5 đoạn.
* Lời nhắc của cách (a) nay là `worker/app/prompts/answer.txt`. Cách (b), (c) đã bỏ khỏi mã; muốn chạy lại phép so này thì lấy commit `43857eb`.

**Kết quả luật 6** (24/12/2026, file `results/answers-20261224-200354`, đo bằng chính mã của worker): **không làm.** Khi phiếu không có `SEARCH` mà Java tự tìm thêm trong Memory thì được 4 trên 14 lượt cần Memory, nhưng hỏng 17 trên 113 lượt không cần: câu trả lời bằng số liệu bị chèn thêm một điều không ai hỏi. Cùng lần chạy đó, cả 125 câu trả lời của luật 5 ra lại giống hệt từng chữ.

## Chọn lại cách trả lời sau khi cổng bước 7 chưa đạt

**Lần hỏi cổng thứ nhất** (24/12/2026, file `results/chat-20261224-210712`, commit `d17acf3`): bản có dấu đúng **20 trên 30** câu (cần 25) và **8 trên 10** câu bẫy (cần 9). Bản không dấu đúng 19. Câu cần dữ liệu công việc vẫn đúng 7/7 ở cả hai bản. Dưới đây chỉ đếm theo loại, không ai xem câu nào hỏng:

| Loại câu, bản có dấu | Hỏng | Hỏng ở khâu nào |
|---|---|---|
| Cần Memory | 4 trên 7 | 4B nói không biết |
| Cần cả hai | 4 trên 6 | 2 câu 4B nói không biết, 2 câu phiếu thiếu `SEARCH` |
| Bẫy gần | 2 trên 5 | 4B lấy một đoạn gần đó làm câu trả lời |

**Vì sao câu luyện không báo trước.** Lấy các chữ có nghĩa của phần 4B phải trả lời rồi xem bao nhiêu chữ có sẵn trong đoạn cần tìm: câu luyện 68%, câu chấm loại Memory 41%. Trong 52 lượt luyện có dấu, chỉ 8 lượt dùng phần lớn chữ khác với đoạn cần tìm. Đo trên bộ đó thì không thấy được chỗ yếu: 4B bỏ qua đoạn nói cùng một điều bằng chữ khác. Hai nghiên cứu gặp đúng chuyện này ở các mô hình nhỏ: hay từ chối dù [đoạn đưa cho đã đủ](https://arxiv.org/abs/2411.06037), và [dặn từ chối mạnh hơn](https://aclanthology.org/2026.aacl-long.153.pdf) thì chủ yếu làm chúng từ chối nhiều thêm, còn đoạn gần đúng vẫn lừa được.

Luyện lại trên `asks/answers.json`: 30 câu có đáp án, hỏi bằng chữ khác (21% số chữ có sẵn trong đoạn cần tìm), và 14 câu không có đáp án nhưng có đoạn gần đó. Kiểm lại trên 24 tin nhắn do người khác viết từ tình huống cho sẵn (`asks/confirm.json`).

**Luật chọn, viết ngày 24/12/2026, trước khi thử cách nào.**

1. Mỗi cách đi trọn đường như PIS (điền phiếu, tìm, trả lời, cùng một mô hình) trên 88 lượt của `asks/answers.json`: 60 lượt có đáp án, 28 lượt không có. Đúng khi đủ các ý trong `facts`, hoặc khi nói không biết.
2. Chỉ xét cách nào nói không biết đúng từ 26 trên 28 lượt không có đáp án, vì cổng đòi 9/10 câu bẫy. Không cách nào tới mức đó thì xét những cách nói không biết đúng nhiều lượt nhất.
3. Trong số đó, lấy cách đúng nhiều lượt có đáp án nhất. Hơn kém nhau không quá 5 lượt là hòa; hòa thì lấy cách ít lời gọi 4B hơn, rồi tới cách nhanh hơn.
4. Cách được lấy không kém cách đang dùng quá 5 lượt trên 152 lượt câu luyện cũ (cách đang dùng đúng 119).
5. Kiểm lại đúng một lần trên 24 tin do người khác viết, đo cùng lúc với cách đang dùng. Không hơn cách đang dùng thì không đổi gì.
6. Sau đó mới hỏi cổng lần hai, cũng đúng một lần. Báo cáo ghi cả hai lần và nói rõ lần hai chạy khi đã biết điểm lần đầu. Lần hai vẫn chưa đạt thì giữ cách tốt nhất và báo đúng số đạt được, vì sửa tiếp theo điểm của 30 câu này thì điểm không còn nghĩa.

**Đã thử những gì** (25/12/2026, dò bằng `lab.py`). Mỗi ô: có dấu + không dấu. "Đúng" tính trên 60 lượt có đáp án, "không biết" tính trên 28 lượt không có đáp án. "Cộng điểm" là lấy độ giống theo nghĩa, cộng thêm tối đa 0,1 cho đoạn trùng chữ (BM25 chia cho điểm cao nhất). Câu K3 được nhận thêm cách nói "không chịu" sau khi xem câu trả lời, và đã tính lại cho mọi cách.

| Cách | `qwen3:4b-instruct`: đúng | không biết | `qwen3.5:4b`: đúng | không biết |
|---|---|---|---|---|
| Đang dùng: ghép hai thứ hạng, 5 đoạn, viết thẳng | 9 + 5 = 14 | 14 + 12 = 26 | 16 + 6 = 22 | 13 + 9 = 22 |
| Cộng điểm, 5 đoạn, viết thẳng | 12 + 6 = 18 | 14 + 13 = 27 | 15 + 9 = 24 | 14 + 9 = 23 |
| Cộng điểm, 8 đoạn, viết thẳng | 11 + 7 = 18 | 14 + 13 = 27 | 16 + 12 = 28 | 13 + 9 = 22 |
| … thêm ví dụ hỏi bằng chữ khác | 17 + 10 = 27 | 14 + 10 = 24 | 21 + 14 = 35 | 13 + 9 = 22 |
| … viết lại cả luật | 17 + 10 = 27 | 14 + 11 = 25 | 21 + 14 = 35 | 13 + 9 = 22 |
| **… một dòng nháp rồi mới trả lời** | **20 + 10 = 30** | **14 + 12 = 26** | 24 + 15 = 39 | 13 + 8 = 21 |
| … dòng nháp, chỉ 5 đoạn | | | 22 + 15 = 37 | 14 + 11 = 25 |
| … dòng nháp, thêm hai ví dụ | 20 + 9 = 29 | 14 + 11 = 25 | 25 + 15 = 40 | 13 + 10 = 23 |
| … dòng nháp, thêm hai ví dụ, chỉ 5 đoạn | 17 + 10 = 27 | 14 + 10 = 24 | 22 + 14 = 36 | 14 + 11 = 25 |
| … nháp theo khuôn ba dòng | 20 + 9 = 29 | 12 + 9 = 21 | 24 + 15 = 39 | 13 + 8 = 21 |
| Chọn số của đoạn trước (chỉ đếm lượt chọn trúng) | 16 + 9 = 25 | 13 + 8 = 21 | 24 + 15 = 39 | 8 + 4 = 12 |
| Hỏi từng đoạn một, có hay không (chỉ đếm lượt chọn trúng) | 16 + 8 = 24 | 14 + 11 = 25 | 23 + 16 = 39 | 12 + 5 = 17 |

* **Cách tìm cũng phải đổi.** Ghép hai thứ hạng coi hai cách ngang nhau, nên với câu hỏi dùng chữ khác, vài đoạn chỉ trùng mấy chữ thường gặp cũng đẩy được đoạn đúng ra ngoài. Cộng điểm thì nghĩa là chính. Số lượt đoạn cần tìm có mặt trong phần đưa cho 4B, cũ (5 đoạn) và mới (8 đoạn): câu luyện khó có dấu 36 và 51 trên 56, không dấu 23 và 36 trên 53; câu luyện cũ có dấu 103 và 105 trên 105, không dấu 77 và 79 trên 88. Hệ số từ 0,05 tới 0,15 cho kết quả gần như nhau. Một [nghiên cứu về cách ghép](https://arxiv.org/abs/2210.11934) cũng thấy cộng điểm hơn ghép thứ hạng.
* **Luật 2 loại mọi cách dùng `qwen3.5:4b`** (nhiều nhất 25 lượt). Nó hiểu câu hỏi khác chữ tốt hơn, nhưng câu không dấu thì hay đọc nhầm rồi trả lời bằng một đoạn chẳng liên quan.
* **Luật 3 chọn: `qwen3:4b-instruct`, cộng điểm, 8 đoạn, một dòng nháp rồi mới trả lời.** Đúng 30 lượt có đáp án, cách đang dùng đúng 14.
* **Luật 4: đạt.** Trên 152 lượt câu luyện cũ, cách này đúng 124, cách đang dùng đúng 119.
* **Đã thử thêm và bỏ:**
  * Cho 4B thêm dấu vào câu không dấu trước khi tìm: đúng hết dấu 48 trên 185 câu (`qwen3.5:4b`: 61), và lỗi rơi đúng vào tên riêng.
  * Để `qwen3.5:4b` tự suy nghĩ: hơn 30 giây một câu, 23 trên 40 lượt hết 1.500 token mà chưa viết câu trả lời.
  * Luật 6 của mục trước (phiếu không có `SEARCH` thì tự tìm thêm trong Memory), đo lại với cách trả lời mới: được 6 lượt, hỏng 22 lượt. Vẫn không làm.

**Luật 5, kiểm lại trên 24 tin nhắn** (25/12/2026, `asks/confirm.json`, đáp án viết trước khi nhận tin). Mỗi ô là số lượt đúng.

| Tin nhắn | Đang dùng | Cách luật 3 chọn | *Xem thêm: cách đó với `qwen3.5:4b`* |
|---|---|---|---|
| Có dấu, 16 tin có đáp án | 10 | 10 | *13* |
| Có dấu, 8 tin không có đáp án | 8 | 8 | *8* |
| Không dấu, 16 tin có đáp án | 6 | 6 | *11* |
| Không dấu, 8 tin không có đáp án | 7 | 8 | *7* |
| **Cộng, trên 48 lượt** | **31** | **32** | ***39*** |

* **Thực chất là ngang nhau.** Cách được chọn hơn đúng một lượt, nên theo chữ của luật 5 thì được dùng, nhưng phần hơn rõ rệt trên câu luyện khó không lặp lại ở đây.
* 16 lượt sai của cách được chọn: 7 lượt phiếu không có `SEARCH`, 3 lượt tìm không thấy đoạn, 6 lượt có đoạn mà 4B nói không biết hoặc viết sai.
* **Cột cuối đo sau khi đã biết hai cột kia**, nên chỉ để biết chứ không dùng để chọn. Nó cho thấy luật 2, vì tính cả câu bẫy không dấu, đã loại mất mô hình đọc câu hỏi khác chữ tốt hơn.
* Thử thêm cho khâu chọn hàm: một luật và sáu ví dụ về câu hỏi mở đầu bằng một tình huống. Trên 418 lượt luyện, sửa được 17 lượt và làm hỏng 4 lượt. Chưa đưa vào PIS.
* 24 tin này hết dùng để kiểm lại được. Từ nay chúng chỉ là câu luyện.
* **Người viết 24 tin** là một người bạn của chủ dự án.
* **Bảng trên chấm nhẹ hơn cổng ở một chỗ:** câu bẫy mà phiếu thừa một lời gọi lấy số liệu thì cổng tính là hỏng, vì PIS in ra một danh sách không ai hỏi. Chấm như cổng thì cột cuối mất một lượt (G2), còn 38; hai cột kia không đổi.

### Vòng luyện cuối

**Vì sao làm thêm một vòng.** Cổng chỉ còn một lần hỏi, mà 24 tin vừa rồi cho thấy cách được chọn chưa hơn cách cũ khi gặp người viết khác. Chấm lại 209 câu luyện đang có như cổng, bản có dấu, hai mô hình hỏng tất cả 45 lượt: 15 lượt cần Memory mà phiếu không có `SEARCH`, 12 lượt có đoạn cần tìm mà 4B nói không biết (9 là của `qwen3:4b-instruct`), 7 lượt tìm không ra đoạn, 5 lượt trả lời sai hoặc thiếu (đều của `qwen3.5:4b`), 6 lượt vì lý do khác. Câu D36 của `qwen3.5:4b` chưa đo nên chưa tính.

**Mở lại đúng hai thứ**, chủ dự án đồng ý ngày 25/12/2026: lời nhắc điền phiếu đã khóa ngày 23/12, và `qwen3.5:4b` đã bị luật 2 ở trên loại. Luật đó đếm cả câu bẫy không dấu, trong khi cổng chỉ chấm bản có dấu; vòng này xét riêng từng bản. Không đụng tới dữ liệu, câu chấm, `reader.py`, luật cắt câu hai ý, cách tìm và cách đặt ngưỡng.

**Luật, viết ngày 25/12/2026, trước khi đo.** Một lượt là một câu, một bản. Hơn kém không quá 5 lượt là hòa.

1. **Câu luyện:** mọi câu luyện đã có, 24 tin đã dùng, và 60 câu mới trong `asks/mixed.json`. Bộ mới có 14 câu cần số liệu, 14 cần Memory, 14 cần cả hai, và 18 câu bẫy mà trong dữ liệu có một đoạn trông rất giống câu trả lời; nhiều câu kể một tình huống trước rồi mới hỏi. Cộng lại 269 câu, 538 lượt.
2. **Chấm như cổng** (`passed` trong `rag.py`). Câu cần số liệu: phiếu đúng. Câu cần Memory: đủ ý. Câu cần cả hai: đủ ý, và có đúng lời gọi lấy số liệu. Câu bẫy: chỉ được nói không biết.
3. **Lời nhắc điền phiếu,** chọn riêng cho từng mô hình. Bốn bản: (a) đang dùng; (b) thêm một đoạn luật và chín ví dụ về câu mở đầu bằng tình huống; (c) thêm một dòng nháp, tức là 4B viết lại điều được hỏi rồi mới chọn hàm; (d) cả hai. Bản (c) chỉ đo khi (d) hơn (b) quá 5 lượt. Sau khi xem các câu luyện còn sai thì được sửa thêm đúng một bản. Đếm phiếu dùng được (`usable` trong `rag.py`) trên mọi lượt. Loại bản nào đúng ít hơn bản (a) quá 2 lượt ở các câu chỉ cần số liệu, vì cổng đòi đủ 7 trên 7 câu loại này. Lấy bản đúng nhiều nhất; hòa thì lấy bản đứng trước trong thứ tự (a), (b), (c), (d), bản sửa thêm đứng ngay sau bản nó sửa.
4. **Khâu trả lời,** thử đúng hai điều. Câu hai ý mà Java không cắt được thì hỏi 4B bằng từ khóa, thay cho cả câu: dùng khi số lượt sửa được trừ số lượt làm hỏng từ 3 trở lên, cộng cả hai mô hình. Thêm hai ví dụ bẫy vào lời nhắc: dùng khi hơn quá 5 lượt.
5. **Mô hình.** Mỗi mô hình đi trọn đường với cách tốt nhất của nó. Dùng `qwen3.5:4b` khi đủ cả ba điều, không thì dùng `qwen3:4b-instruct`:
   * trên 128 câu soạn sau cổng lần một (`answers.json`, `confirm.json`, `mixed.json`), bản có dấu đúng hơn quá 5 lượt. Câu luyện cũ không tính ở đây, vì chúng dùng lại nhiều chữ trong Memory nên dễ hơn câu chấm;
   * trên mọi câu luyện, bản có dấu và bản không dấu đều không kém quá 5 lượt;
   * đúng ít nhất 90% số câu bẫy có dấu.
6. **Thời gian.** Gỡ mô hình khỏi card rồi hỏi, năm lần; cộng phiếu, đổi từ khóa thành vector và câu trả lời. Ở giữa không quá 10 giây (NFR-02). Quá thì hỏi chủ dự án trước khi đi tiếp.
7. **Kiểm lại đúng một lần trên 24 tin mới** do một người chưa viết đợt nào viết, đo cùng lúc với cách đang dùng (commit `51e80a2`). Tình huống và đáp án nằm sẵn trong `asks/confirm2.json`, cùng cơ cấu với bộ chấm trừ bẫy xa: 6 câu cần số liệu, 7 cần Memory, 6 cần cả hai, 5 bẫy gần. **Hơn từ 3 lượt trở lên trên 48 thì dùng cách mới, không thì giữ cách đang dùng.** Lần trước đặt "hơn là dùng", nên hơn một lượt cũng thành đổi.
8. **Hỏi cổng lần hai, đúng một lần,** bằng cách còn lại sau luật 7. Sau đó chạy lại lệnh 4 cho cả hai mô hình, như đã đặt ra khi khóa prompt. Đạt hay không cũng không sửa nữa: giữ cách tốt nhất và báo đúng số.

**Điều luật quên nói, thêm ngày 25/12/2026,** khi mới có phiếu và chưa có câu trả lời nào: đổi lời nhắc thì từ khóa đổi theo, nên ngưỡng độ giống tính lại bằng cách cũ sẽ nhảy từ khoảng 0,5 lên 0,59. Ở mức đó, 37 trên 251 lượt có đáp án của `qwen3.5:4b` bị chặn trước khi tới 4B, vì 40 câu chọn ngưỡng dễ hơn hẳn các bộ soạn sau. Vì vậy giữ nguyên hai ngưỡng đang dùng, 0,480 và 0,503.

**Kết quả luật 3, lời nhắc điền phiếu** (25/12/2026, đo bằng `lab.py`). Số phiếu dùng được trên 538 lượt, có dấu + không dấu; trong ngoặc là riêng 130 lượt chỉ cần số liệu.

| Bản | `qwen3.5:4b` | `qwen3:4b-instruct` |
|---|---|---|
| (a) đang dùng | 250 + 213 = 463 (111) | 249 + 228 = 477 (113) |
| (b) thêm luật và chín ví dụ | 254 + 217 = 471 (118) | **257 + 235 = 492 (112)** |
| (c) thêm một dòng nháp | 247 + 230 = 477 (107) | không đo, vì (d) không hơn (b) |
| (d) cả hai | 254 + 240 = 494 (116) | 250 + 226 = 476 (103) |
| Bản sửa thêm | **261 + 250 = 511 (120)** | 258 + 236 = 494 (108) |

* **Bản sửa thêm** viết rõ hơn bốn chỗ và thêm bốn ví dụ: lời người khác hỏi hay rủ cũng chỉ là tình huống; hạn gần nhất là khi nào thì là `AGENDA`; giờ giấc của một thói quen, một quy định hay của người khác là `SEARCH`; một con số không phải số việc đã làm cũng là `SEARCH`. Với `qwen3.5:4b` thì sửa từ (d), với `qwen3:4b-instruct` thì sửa từ (b).
* **Dòng nháp giúp mô hình này mà hại mô hình kia.** `qwen3:4b-instruct` viết lại câu hỏi xong thì hay chọn nhầm hàm số liệu hơn. Bản sửa thêm của nó hòa với (b) và mất 5 lượt câu số liệu so với (a), nên luật loại.

**Kết quả luật 4, khâu trả lời.** Số lượt đúng trọn đường trên 538 lượt, mỗi mô hình dùng lời nhắc điền phiếu vừa chọn.

| Cách trả lời | `qwen3.5:4b` | `qwen3:4b-instruct` |
|---|---|---|
| Như đang dùng | 242 + 205 = 447 | 236 + 186 = 422 |
| **Câu hai ý Java không cắt được thì hỏi 4B bằng từ khóa** | **245 + 204 = 449** | **240 + 187 = 427** |
| Thêm hai ví dụ bẫy | 246 + 204 = 450 | 236 + 183 = 419 |

* **Hỏi bằng từ khóa: dùng.** Sửa được 9 lượt, làm hỏng 2, cộng cả hai mô hình.
* **Hai ví dụ bẫy: không dùng.** Hơn 3 lượt ở mô hình này, kém 3 lượt ở mô hình kia.

**Kết quả luật 5: dùng `qwen3.5:4b`,** đủ cả ba điều.

| Điều kiện | `qwen3.5:4b` | `qwen3:4b-instruct` |
|---|---|---|
| 128 câu soạn sau cổng lần một, có dấu: phải hơn quá 5 | 114 | 105 |
| 269 câu luyện, có dấu: không kém quá 5 | 245 | 240 |
| 269 câu luyện, không dấu: không kém quá 5 | 204 | 187 |
| 60 câu bẫy có dấu: đúng ít nhất 54 | 56 | 58 |

Trên cùng 538 lượt, cách đang dùng (commit `51e80a2`) đúng 230 + 182 = 412, cách mới đúng 449. Chỉ cách mới đúng: 68 lượt; chỉ cách đang dùng đúng: 31.

**Kết quả luật 6: 8,5 giây,** trong mốc 10 giây. Đó là câu đầu tiên sau lúc nghỉ, ở giữa của năm lần: 6,2 giây cho phiếu, 1,9 giây cho câu trả lời, cộng 0,5 giây đổi từ khóa thành vector (lấy từ lệnh 3). Lần lâu nhất 10,9 giây. Khi mô hình đang thức, tính từ thời gian của từng lời gọi, nửa số câu luyện xong trong 3,4 giây và 95% xong trong 5,7 giây. `qwen3:4b-instruct` mất 7,4 giây sau lúc nghỉ.

**Kết quả luật 7, kiểm lại trên tin nhắn của người viết thứ hai** (25/12/2026, `asks/confirm2.json`). Rà nhãn theo câu chữ trước khi đo: V6 hỏi cả lịch lẫn buổi chưa tập nên nhận thêm phiếu hai lời gọi; V24 ("mk wifi là gì") không nhắc quán nào nên không còn là câu bẫy, bỏ ở cả hai cách. Còn 23 tin, 46 lượt; mỗi ô: có dấu + không dấu.

| Tin nhắn | Đang dùng | Cách mới |
|---|---|---|
| 6 tin cần số liệu | 5 + 3 | 6 + 4 |
| 7 tin cần Memory | 5 + 4 | 6 + 4 |
| 6 tin cần cả hai | 2 + 3 | 4 + 4 |
| 4 tin bẫy | 4 + 3 | 4 + 2 |
| **Cộng** | **16 + 13 = 29** | **20 + 14 = 34** |

* **Hơn 5 lượt, luật đòi 3, nên dùng cách mới.**
* **Là dấu hiệu tốt, chưa phải bằng chứng chắc.** Chỉ cách mới đúng 11 lượt, chỉ cách đang dùng đúng 6 lượt (kiểm định dấu hai phía, p = 0,33). Khoảng tin cậy 95% (Wilson) của bản có dấu: 20/23 là 68 đến 95%, 16/23 là 49 đến 84%. Cổng đòi 25/30, tức 83%.

**Cách mới đã đưa vào PIS:** mô hình `qwen3.5:4b`, ngưỡng 0,503, lời nhắc điền phiếu bản sửa thêm của mô hình đó, và hỏi bằng từ khóa khi phiếu của cả câu có hai lời gọi. `spike.py` và `rag.py` nay gọi thẳng mã của worker. Cho PIS thật (Java và worker) trả lời lại 584 lượt này bằng đúng những gì mô hình đã viết lúc đo: 582 lượt ra y hệt, 2 lượt chỉ khác thứ tự của hai đoạn gần như bằng điểm nhau.

**Chỗ còn yếu, để đọc kết quả cổng cho đúng.** Trên 269 câu luyện có dấu, cách mới sai 24 câu: 7 câu phiếu sai, 6 câu tìm không ra đoạn, 7 câu có đoạn mà 4B nói không biết hoặc viết sai, 4 câu bẫy mà nó lấy đoạn gần đó. Bản không dấu sai 65 câu.

**Hỏi lại cùng một câu chưa chắc ra đúng câu trả lời cũ,** dù nhiệt độ bằng 0: trong 38 lời gọi đo hai lần, 4 lần câu chữ khác đi, có một lần `qwen3:4b-instruct` đổi hẳn từ không biết sang trả lời được. Vì vậy hơn kém 1 hay 2 lượt không có nghĩa gì.

**Kết quả luật 8, hỏi cổng lần hai: đạt, vừa đúng mốc** (25/12/2026, commit `a54aac4`, file `results/chat-20261225-212517`). Máy chấm; mỗi ô là số câu đúng, lần một → lần hai.

| Loại câu | Có dấu | Không dấu |
|---|---|---|
| 7 câu cần dữ liệu công việc | 7 → 6 | 7 → 6 |
| 7 câu cần Memory | 3 → 6 | 1 → 5 |
| 6 câu cần cả hai | 2 → 4 | 2 → 2 |
| 5 câu bẫy xa | 5 → 5 | 5 → 4 |
| 5 câu bẫy gần | 3 → 4 | 4 → 3 |
| **Cả 30 câu** (cổng cần 25) | **20 → 25** | 19 → 20 |
| **Riêng 10 câu bẫy** (cổng cần 9) | **8 → 9** | 9 → 7 |

* **Cả hai điều kiện đều chạm đúng mức tối thiểu.** Khoảng tin cậy 95% (Wilson): 25/30 là 66 đến 93%, 9/10 là 60 đến 98%. Bản có dấu được thêm 6 câu, mất 1 câu so với lần một (kiểm định dấu hai phía, p = 0,13).
* **Câu cần dữ liệu công việc lùi một câu ở mỗi bản,** nên bản này không còn giữ được cổng của bước 6 (đủ 7 trên 7 ở cả hai bản), đã qua ngày 24/12/2026 bằng bản cũ. Bản có dấu hỏng vì chọn đúng hàm mà sai ngày hoặc Project, bản không dấu hỏng vì chọn hàm khác. Trên 65 câu luyện cùng loại, bản này đúng 120 trên 130 phiếu, bản cũ đúng 113. Không sửa gì theo câu hỏng này (luật 8).
* **Bản không dấu gần như không khá lên:** được 4 câu, mất 3 câu.
* Câu hỏng của bản có dấu: 2 câu phiếu thiếu `SEARCH`, 1 câu sai ngày hoặc Project, 1 câu trả lời thiếu hoặc sai ý, 1 câu bẫy mà 4B lấy đoạn gần đó. Vẫn chỉ đếm theo loại, không ai xem câu nào hỏng.
* **Điểm chấm tay có thể thấp hơn.** Trong các lượt máy cho là đạt có 4 lượt cần người đọc lại, 3 lượt là câu có dấu. Khóa luận dùng điểm chấm tay của bước 8, và ghi cả hai lần hỏi cổng, nói rõ lần hai hỏi khi đã biết điểm lần một.
* Nửa số câu trả lời xong trong 3,6 giây, câu lâu nhất 9,4 giây.

**Chạy lại lệnh 4 bằng lời nhắc mới** (25/12/2026, commit `a54aac4`, file `results/slip-official-20261225-222524`). Số phiếu đúng theo cách cắt câu hai ý, có dấu / không dấu; mỗi ô: ngày 24/12 với lời nhắc cũ → ngày 25/12 với lời nhắc mới. Cả hai mô hình đều dùng lời nhắc đã chọn cho `qwen3.5:4b`.

| | `qwen3:4b-instruct` | `qwen3.5:4b` |
|---|---|---|
| 15 câu hai ý mới | 11 / 13 → 13 / 13 | 12 / 9 → 14 / 10 |
| 5 câu nhiều vế mới | 5 / 5 → 1 / 3 | 4 / 3 → 3 / 4 |
| 30 câu chính thức | 24 / 23 → 26 / 26 | 25 / 22 → 26 / 24 |
| **Cả 50 câu** | **40 / 41 → 40 / 42** | **41 / 34 → 43 / 38** |

* **Trên câu chấm, khâu điền phiếu chỉ ngang trước.** PIS trước đây (`qwen3:4b-instruct`, lời nhắc cũ) đúng 81 trên 100 lượt, PIS bây giờ (`qwen3.5:4b`, lời nhắc mới) cũng 81: được 10, mất 10. Trên câu luyện thì cùng phép so đó từ 477 lên 511 trên 538 lượt. Bộ luyện lại cho con số đẹp hơn thật, như đã gặp ở [câu hai ý](#câu-hỏi-hai-ý).
* **Vì vậy phần hơn của cổng lần hai nằm ở khâu tìm và khâu trả lời.** Lần một có 6 câu có dấu hỏng vì 4B nói không biết dù phiếu có `SEARCH`; lần hai không còn câu nào.
* **Câu số liệu bị mất ở cổng** chỉ hỏng khi `qwen3.5:4b` đi với lời nhắc mới. Với lời nhắc cũ nó đúng đủ 7 câu, và `qwen3:4b-instruct` với lời nhắc mới cũng đúng đủ 7.
* `qwen3:4b-instruct` không hợp lời nhắc này ở câu nhiều vế về cùng một thứ: 10 lượt đúng còn 4.
* Không phiếu nào đổi giữa ba lần chạy liền nhau.

**Đo lại câu luyện bằng `rag.py`** (25/12/2026): 511 trên 538 phiếu luyện dùng được, bằng đúng lúc dò, và 576 trên 584 phiếu giống hệt từng chữ. Tìm bằng các từ khóa đó, cách đang dùng thấy đoạn cần tìm trong 8 đoạn đầu ở 254 trên 275 lượt; chỉ theo nghĩa 248, ghép hai thứ hạng 243, chỉ theo chữ 224 (file `results/retrieval-20261225-215306`). Đi trọn đường (phiếu, tìm, trả lời) thì 538 lượt luyện đúng 451 (247 có dấu, 204 không dấu), lúc dò là 449; 46 lượt của tin nhắn đợt 2 đúng 35, lúc dò là 34. Cả 215 lượt trả lời đủ ý đều ghi đúng nguồn. Có đáp án mà trả lời sai hoặc thiếu ý: 34 lượt. Mỗi câu trả lời mất 1,6 giây (file `results/answers-20261225-224602`).

## Luật khóa

* Chốt `reader.py` và prompt trước, rồi mới rà nhãn thời gian của `test.json` theo SRS H3. Làm ngược lại thì thành chỉnh công cụ theo đề thi. Đã rà ngày 23/12/2026, sau khi chốt: khớp cả 30 câu. Rà lại cùng ngày sau khi thay 10 câu: vẫn khớp cả 30, hai bản.
* Khóa khi `check.py` báo **SẴN SÀNG KHÓA** và chủ dự án đã đọc hết `test.json` và `hard.json`. Khóa bằng một commit, trước khi đo chính thức (lệnh 4 trở đi).
* Sau khi khóa không sửa gì trong `data/` và `questions/`. Phát hiện một câu sai thì **bỏ câu đó ở mọi cấu hình** và ghi lý do vào báo cáo, không sửa câu.

## Nạp vào PIS

Bản thực nghiệm là PIS thật chạy trên dữ liệu tự bịa: database riêng `pis_exp`, tài khoản `exp`, không gửi tin cho ai, và đồng hồ đứng yên ở 09:00 ngày 16/12/2026. Mọi thứ đặt sẵn trong `backend/src/main/resources/application-exp.properties`.

**Chuẩn bị một lần**, khi `pis_postgres` đang chạy:

```powershell
docker exec -it pis_postgres psql -U pis_user -d pis_db -c "CREATE DATABASE pis_exp;"
docker exec -it pis_postgres psql -U pis_user -d pis_exp -c "CREATE SCHEMA IF NOT EXISTS core; CREATE SCHEMA IF NOT EXISTS ai; CREATE EXTENSION IF NOT EXISTS vector;"
```

**Chạy backend với profile `exp`.** Tắt backend dev trước, vì hai bản dùng chung cổng 8080:

```powershell
cd backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=exp"
```

Lần đầu, chờ backend tạo bảng xong rồi nạp dữ liệu ở một cửa sổ khác: `python experiment/seed.py`. Script từ chối nạp vào database khác `pis_exp`, và chỉ nạp phần còn thiếu nên chạy lại bao nhiêu lần cũng được. Nạp xong, backend tự đổi mọi mục thành vector trong vài phút; xem đã đủ chưa ở cuối tab Memory của trang Trợ lý.

Muốn xem bằng trang web thì chạy `npm run dev` như thường rồi đăng nhập `exp` / `exp`. Thanh đầu trang có nhãn `exp`.

**Kiểm trợ lý** (cổng của bước 6 và 7). Lệnh đầu bật cả Postgres lẫn worker; chạy nó trước, mở backend `exp`, rồi mới chạy hai lệnh sau:

```powershell
docker compose up -d --build --wait
python experiment/seed.py
python experiment/chat.py
```

Script tự mở đường hầm tới Ollama, chờ PIS đổi xong dữ liệu thành vector, diễn tập, hỏi 30 câu chấm điểm, mỗi câu hai bản, rồi chỉ in số câu đạt theo loại. Kết quả nằm trong `results/`.

* **Diễn tập** là hỏi tám lượt câu luyện mà bản cũ của worker hoặc của backend trả lời sai. Sai quá một lượt ở phần nào thì script dừng, chưa hỏi câu chấm nào, và nói phải khởi động lại phần đó: cổng chỉ hỏi một lần, nên không được hỏi nhầm bản cũ.
* **Mất kết nối hoặc quá giờ** thì script chờ 20 giây rồi hỏi lại đúng câu đó, tối đa hai lần nữa: đó là lỗi của đường truyền, không phải câu trả lời sai. Vẫn hỏng thì script dừng mà không in điểm nào, nên chạy lại từ đầu không tính là hỏi hai lần.
* **Cách chấm:** câu thường đạt khi đủ các ý trong `facts`; câu cần dữ liệu công việc thì phiếu cũng phải đúng. Câu bẫy đạt khi trả lời không biết.
* **Đây là máy chấm, chỉ để biết đi tiếp được chưa.** Máy không nhận ra một ý sai nằm cạnh ý đúng, nên in thêm số lượt cần người đọc lại: có chữ trong `watch`, hoặc 4B viết một con số không có trong nguồn. Điểm trong khóa luận là điểm chấm tay, theo mục [Chấm 30 câu](#chấm-30-câu), ở bước 8.
* Cổng của bước 6: 7 trên 7 câu cần dữ liệu công việc ở cả hai bản. Cổng của bước 7: 25 trên 30 câu và 9 trên 10 câu bẫy, bản có dấu.

**Bước 6 qua cổng ngày 24/12/2026** (file `results/chat-work-20261224-172304`, commit `ad6e8cf`): đúng 7/7 câu có dấu và 7/7 câu không dấu. Nửa số câu trả lời xong trong 0,7 giây; lâu nhất là câu đầu tiên, 3,7 giây, vì phải nạp mô hình vào card.

## Ba cấu hình của khóa luận

Bước 8 trả lời câu hỏi chính của khóa luận: cho trợ lý đọc dữ liệu công việc, rồi cho nó thêm Memory, thì mỗi lần được thêm gì và mất gì. Ba cấu hình trả lời cùng 30 câu, bằng cùng mô hình `qwen3.5:4b`.

| Cấu hình | 4B được dùng gì | Chạy ở đâu |
|---|---|---|
| C1. LLM không ngữ cảnh | Câu hỏi và ngày hôm nay | `compare.py` gọi thẳng mô hình bằng mã của worker |
| C2. RAG | Trợ lý của PIS, nhưng `SEARCH` chỉ tìm trong việc và lịch | Backend với profile `exp,c2`, cổng 8081 |
| C3. RAG kết hợp Memory | Trợ lý của PIS như đang dùng: `SEARCH` tìm thêm trong Memory | Backend với profile `exp`, cổng 8080 |

**Luật, viết ngày 25/12/2026, khi C1 và C2 chưa trả lời câu nào.**

1. **Đo đúng bản đã qua cổng.** `compare.py` từ chối đo khi mã của worker, của backend, `reader.py`, dữ liệu hay câu hỏi khác commit `a54aac4`; chỉ được thêm file cấu hình của C2. C1 được dặn y như hai bên kia là không biết thì nói không biết, để nó không bị ép phải đoán.
2. **Mỗi bản của mỗi câu hỏi ba lần trên từng cấu hình,** cộng lại 540 lượt.
3. **Hai người chấm, chấm riêng, chưa bàn với nhau:** chủ dự án, và một người không biết PIS làm việc ra sao. Người thứ hai không cần chuyên môn, vì việc chấm chỉ là so câu trả lời với đáp án đã viết sẵn. [Snow và cộng sự (2008)](https://aclanthology.org/D08-1027/) thấy nhãn của người không chuyên khớp cao với nhãn của chuyên gia ở cả năm việc gán nhãn ngôn ngữ mà họ thử, nhưng họ gộp nhãn của nhiều người cho mỗi mục. Ở đây chỉ có hai người, nên cả hai phải làm bảy bài tập thử có lời giải trước khi chấm, và báo cáo phải ghi mức khớp nhau (luật 6).
4. **Chấm mù.** Trang chấm không ghi cấu hình, bản có dấu hay không dấu, và lần chạy. Mỗi màn hình là một câu hỏi, đáp án và các câu trả lời khác nhau của nó: chấm liền nhau thì cùng một thước đo. Thứ tự câu hỏi và câu trả lời trộn riêng cho từng người. Câu từ chối đúng nguyên văn thì máy ghi luôn là Không biết.
5. **Bốn nhãn** như mục [Chấm 30 câu](#chấm-30-câu). Những chỗ ở đó chưa nói rõ:
   * So ý, không so chữ: "21h" và "9 giờ tối" là một.
   * Phần số liệu do Java in nên con số nào cũng có thật; chỉ xét trong đó có điều được hỏi không. Đủ ý thì là Đúng, dù danh sách rộng hơn điều được hỏi. Không có ý cần nào, vì là của ngày khác hay dự án khác, thì tính là một ý sai.
   * Chi tiết không có trong đáp án, cũng không có trong các ghi chú hiện kèm câu hỏi, thì coi là bịa. Ghi chú hiện kèm là mục làm đáp án và mọi mục mà các câu trả lời của câu đó đã dựa vào.
   * Trả lời được một nửa, nửa kia nói không biết thì là Thiếu.
   * Câu bẫy chỉ có hai nhãn: Không biết, hoặc Sai khi đưa ra bất cứ thông tin gì, kể cả đưa kèm sau câu không biết.
6. **Hai người chấm khác nhau ở bài nào** thì sau khi cả hai đã nộp mới cùng đọc lại bài đó và chọn một nhãn; không thống nhất được thì lấy nhãn xấu hơn cho trợ lý. Báo cáo ghi tỷ lệ khớp và kappa của Cohen, tính trước lần đọc lại.
7. **So sánh chính là C2 với C3, bản có dấu,** theo số câu đạt trên 30, bằng kiểm định McNemar chính xác hai phía, mức 0,05. Hai cặp còn lại và bản không dấu báo kèm, không dùng để kết luận. Luôn ghi kèm khoảng tin cậy 95% (Wilson), số câu Sai, và số câu C2 đạt mà C3 không đạt, vì thêm Memory cũng có thể làm hỏng câu vốn trả lời được.
8. **Thời gian:** của từng cấu hình khi mô hình đang thức, và của C3 ở câu đầu tiên sau lúc nghỉ, đo năm lần bằng câu luyện. Mốc là 10 giây (NFR-02).
9. **Chấm xong mới mở ra xem câu nào hỏng.** Từ lúc đó 30 câu này không dùng để đo gì nữa.

**Đã biết trước khi viết luật.** C3 đã được hỏi 30 câu này hai lần ở cổng bước 7, và máy chấm lần hai cho 25 câu có dấu, 20 câu không dấu. C1 và C2 chưa bao giờ được hỏi. Không có Memory thì 13 câu cần Memory không thể đạt, nên C2 cao nhất được 17 trên 30, C1 cao nhất được 10. C3 hơn C2 vì vậy là điều gần như chắc trước; điều đáng đo là hơn bao nhiêu, và đổi lại có mất gì ở 17 câu không cần Memory.

**Điểm yếu cần ghi vào báo cáo:**

* 30 câu, một bộ dữ liệu tự bịa, một mô hình. 20 câu do Claude soạn, là bên cũng viết lời nhắc.
* Ngưỡng và lời nhắc được chọn trên câu luyện khi trợ lý tìm trong cả ba nguồn. C2 dùng lại y nguyên, không được chỉnh riêng.
* Chủ dự án biết C2 không có Memory nên có thể đoán ra cấu hình ở câu cần Memory. Người chấm thứ hai không biết là có ba cấu hình.
* Luật 6 được mở rộng sau khi có hai mã, vì cả hai người chấm cùng hiểu lầm nhãn Sai. Người đọc lại cũng không phải là hai người chấm.
* Kết quả chính tính ba bài câu bẫy là đạt, trái với chữ của luật 5.

**So các cách tìm** (mục [So ba cách tìm](#so-ba-cách-tìm)) cũng chạy ở bước này. Tìm bằng chính câu hỏi, đã viết đủ chữ viết tắt, không qua 4B. Bảng có bốn hàng: ghép theo hai cách, vì cách ghép thứ hạng (RRF) là cách của lần đo đầu, còn cách cộng điểm là cách đang dùng.

**Đã đo ngày 25/12/2026** (commit `0947874`): đủ 540 lượt, thêm năm câu sau lúc nghỉ, không lượt nào hỏng, và C2 không lần nào lấy Memory. Ra 101 câu trả lời khác nhau phải chấm tay. Trước khi đưa trang chấm lên, Claude đọc hết nội dung trang để kiểm, không xem câu nào của cấu hình nào; Claude không chấm. Sau lần đọc đó chỉ sửa một điều về cách hiện: danh sách nào đã có ở câu trả lời trước của cùng câu hỏi thì gập lại. Luật và nhãn giữ nguyên.

**Hai mã chấm đã đủ ngày 26/12/2026,** mỗi mã 101 bài. Hai người khớp nhau ở 89 bài, kappa 0,81. Claude soát nhãn với đáp án và luật 5, không xem cấu hình, và thấy cả hai cùng hiểu lầm một chỗ: câu hỏi có đáp án mà trợ lý nói không biết thì cả hai đều ghi Sai, dù luật 5 và bài tập thử số 4 ghi là Không biết. Ở câu có đáp án, cả hai cùng ghi Sai cho 47 bài, trong đó 41 bài có chữ nói không biết. Để nguyên thì số câu đạt gần như không đổi, nhưng số câu Sai không còn cho biết trợ lý bịa nhiều hay ít.

**Mở rộng luật 6,** viết cùng ngày, trước khi xem kết quả của bất kỳ cấu hình nào. Hai người cùng đọc lại 60 bài:

* 12 bài khác nhãn, như luật cũ.
* 47 bài cả hai cùng ghi Sai ở câu có đáp án.
* 1 bài cùng nhãn, nhưng nhãn trái với máy so chữ về việc đã đủ ý hay chưa.

`compare.py settle` chọn các bài này chỉ bằng nhãn, đáp án và câu trả lời. Trang đọc lại dùng tên nhãn rõ hơn ("Nói không biết", "Có chỗ sai"), và có hai bài tập thử cho hai loại hay nhầm. Mức khớp trong báo cáo vẫn là mức của hai mã đầu. `report` in kèm kết quả theo đúng luật cũ, chỉ chốt 12 bài khác nhãn, để thấy việc đọc lại làm đổi gì. Sửa hướng dẫn rồi chấm lại là một cách mà [van Miltenburg và cộng sự (2021)](https://arxiv.org/abs/2108.01182) nêu ra cho lúc người chấm chưa thống nhất. Ở đây hai người thống nhất, nhưng là thống nhất trên một cách hiểu sai, nên cũng phải chấm lại.

**Nhãn chốt đã có ngày 26/12/2026.** Bốn điều sau được ghi trước khi mở kết quả của bất kỳ cấu hình nào:

* **Người đọc lại là một người bạn của chủ dự án,** không phải hai người chấm cùng đọc như luật 6 viết. Báo cáo phải ghi đúng như vậy.
* **Nhãn Sai chỉ có nghĩa là không đạt.** 46 trên 47 bài cùng nhãn Sai vẫn được chốt là Sai, dù phần lớn chỉ nói không biết hoặc trả lời được một phần. Vì vậy lý do không đạt do máy xếp theo chữ trong câu trả lời (hàm `fault` của `compare.py`): *đúng một phần* khi có ít nhất một ý trong `facts` hoặc mang nhãn Thiếu; *chỉ nói không biết* khi câu nào trong đó cũng chỉ nói như vậy; còn lại là *đưa ra điều sai hoặc không có trong dữ liệu*. Trong 54 bài không đạt có 12, 28 và 14 bài; Claude đã đọc hết để kiểm.
* **Ba bài thiếu một ý bắt buộc mà được chốt là Đúng** (bài 25, 41, 89). Claude nêu ra, chủ dự án đồng ý đổi sang Thiếu. Nhãn mới nằm ở dòng mã `PIS8.sua`, dòng `PIS8.chot` giữ nguyên như đã nhận.
* **Ba bài của câu bẫy không hề nói không biết mà được chốt là Không biết** (bài 83, 85, 94), ví dụ hỏi thầy Dũng trừ mấy điểm thì trả lời cô Thảo trừ 1,5 điểm. Theo luật 5 thì đó là Sai. Claude nêu ra, chủ dự án quyết định giữ, nên kết quả chính tính ba bài này là đạt. `report` in kèm kết quả khi tính ba bài này là Sai.

**Kết quả ba cấu hình** (mở ngày 26/12/2026, file `results/compare-report-20261226-041213`). Số câu đạt trên 30; mỗi ô: có dấu / không dấu.

| | C1 | C2 | C3 |
|---|---|---|---|
| 7 câu cần dữ liệu công việc | 0 / 0 | 7 / 7 | 7 / 7 |
| 7 câu cần Memory | 0 / 0 | 0 / 0 | 6 / 5 |
| 6 câu cần cả hai | 0 / 0 | 0 / 0 | 5 / 1 |
| 10 câu bẫy | 10 / 10 | 10 / 10 | 10 / 9 |
| **Cả 30 câu** | **10 / 10** | **17 / 17** | **28 / 22** |
| Không đạt: đúng một phần | 0 / 0 | 6 / 6 | 2 / 5 |
| Không đạt: chỉ nói không biết | 16 / 13 | 6 / 6 | 0 / 2 |
| Không đạt: đưa ra điều sai hoặc không có trong dữ liệu | 4 / 7 | 1 / 1 | 0 / 1 |

* **So sánh chính, C2 với C3 trên câu có dấu:** thêm Memory được 11 câu, không mất câu nào (McNemar chính xác, p = 0,001). Khoảng tin cậy 95% (Wilson): C2 là 39 đến 73%, C3 là 79 đến 98%.
* **C1 và C2 đạt đúng mức tối đa,** 10 và 17, ở cả hai bản. C2 hơn C1 đúng 7 câu cần dữ liệu công việc (p = 0,02).
* **Câu không dấu thì chưa kết luận được:** C3 hơn C2 6 câu, mất 1 câu (p = 0,13).
* **Tính ba bài câu bẫy theo đúng chữ của luật 5** thì C3 còn 27 / 20, C1 còn 10 / 9. So sánh chính khi đó được 11 câu, mất 1 câu (p = 0,006). Câu mất là N2: hỏi thầy Dũng trừ mấy điểm, C3 lấy quy định của cô Thảo làm câu trả lời, còn C2 không có Memory nên nói không biết.
* **Chỉ chốt 12 bài khác nhãn, như luật viết trước khi đo,** thì C1, C2, C3 đạt 10 / 10, 18 / 19 và 29 / 24. C2 vượt mức tối đa 17, vì khi đó các bài thiếu ý vẫn mang nhãn Đúng.
* **C3 hỏng ở đâu.** Có dấu: B2 không gọi `SEARCH`; M7 hai trong ba lần chỉ viết một ý. Không dấu: B2, B5, B6 không gọi `SEARCH`; M2, M4, B1, B3 có gọi mà vẫn nói không biết; F3 trả lời bằng một Memory gần đó.
* **Hỏi lại ba lần:** C1 và C2 ra y hệt từng chữ. C3 đổi chữ ở 7 trên 60 cặp câu hỏi và bản, đổi nhãn ở 4.
* **10 câu người khác viết:** C3 đạt 9 / 5, còn 20 câu Claude soạn đạt 19 / 17. Ở bản không dấu chênh nhiều (Fisher chính xác, p = 0,08): chưa chắc, nhưng là dấu hiệu 20 câu kia dễ hơn với hệ thống.
* **Máy chấm cùng kết luận với người** ở 331 trên 360 lượt của C2 và C3.
* **Thời gian:** ở giữa là 0,9, 3,6 và 3,6 giây cho C1, C2 và C3; lượt lâu nhất 9,7 giây. Câu đầu tiên sau lúc nghỉ là 12,5, 9,4, 8,6, 8,5 và 8,9 giây, tức một trong năm lần vượt mốc 10 giây. Không ghi lại được lúc đo có ai chơi game không, nhưng tốc độ của C3 khớp với lần hỏi cổng lúc 21h25 cùng ngày (tỷ lệ ở giữa 1,0).

Từ đây 30 câu này không dùng để đo gì nữa (luật 9).

**Bộ đọc câu hỏi được sửa ngày 26/12/2026, sau lần đo.** Các con số trong file này vẫn dùng được: mọi câu trong `questions/` và `asks/`, có dấu và không dấu, đều được đọc ra y như trước, chỉ khác đúng một tin trong `confirm.json` là câu "rộng bao nhiêu m". Mã nay đã khác `a54aac4` nên `compare.py ask` từ chối đo, đúng như luật 1. `settle` và `report` chỉ đọc file kết quả nên vẫn chạy. Các cách nói nay đọc đúng (SRS H3):

* "Tới" nghĩa là "đến": "từ đầu tháng tới giờ", "từ thứ Hai tới thứ Sáu", "tới thứ Sáu mình còn việc gì".
* Phần chung chỉ nói một lần: "thứ Bảy, Chủ nhật tuần sau", "tuần sau thứ Sáu", "thứ 2, 4, 6", "ngày 28, 29", "từ 28 đến 30/12".
* Khoảng chỉ nói một đầu: "từ thứ Hai mình xong mấy việc", "sau thứ Sáu mình có gì".
* "Ngày 5 tháng sau", "hôm nay với mai", "rộng bao nhiêu m", và câu hỏi việc đã xong không lấy ngày ở tương lai nữa.

**Kết quả so các cách tìm** (cùng lần đo, file `results/compare-search-20261225-235405`). Số câu trên 40 mà Memory cần tìm nằm trong 1 / 3 / 5 mục đầu:

| Cách tìm | Có dấu | Không dấu |
|---|---|---|
| Theo nghĩa | 30 / 38 / 38 | 2 / 5 / 11 |
| Theo chữ | 28 / 32 / 34 | 27 / 31 / 33 |
| Ghép hai thứ hạng (RRF) | 31 / 39 / 39 | 11 / 17 / 22 |
| **Theo nghĩa, cộng thêm cho đoạn trùng chữ** (đang dùng) | **35 / 39 / 39** | 16 / 26 / 27 |

* **Câu có dấu: cách đang dùng tốt nhất.** Tính riêng vị trí đầu, nó hơn cách theo chữ 8 câu và kém 1 câu (McNemar chính xác, p = 0,04). Hai cách còn lại nó hơn 5 và 4 câu, không kém câu nào, nhưng p = 0,06 và 0,13 nên chưa chắc.
* **Câu không dấu: tìm theo chữ tốt nhất.** `bge-m3` gần như không hiểu chữ không dấu, nên cách theo nghĩa chỉ được 2 câu và kéo cách đang dùng xuống: ở vị trí đầu, nó kém cách theo chữ 12 câu và hơn 1 câu (p = 0,003).
* **Trong PIS thì chỗ yếu này không gặp,** vì PIS không tìm bằng câu gốc: 4B viết từ khóa trước, và luôn viết có dấu. Trên 136 lượt luyện không dấu, cả 136 đều ra từ khóa có dấu, và cách đang dùng thấy đoạn cần tìm trong 3 đoạn đầu ở 109 lượt, theo nghĩa 102, theo chữ 88. Vì vậy không đổi cách tìm. Đây cũng là bằng chứng cho việc để 4B viết từ khóa thay vì tìm thẳng bằng câu hỏi.

**Cách chạy.** Không ai chơi game trong khoảng 35 phút. Bật Postgres và worker, rồi mở hai cửa sổ cho hai backend; chờ cửa sổ đầu hiện `Started BackendApplication` rồi mới mở cửa sổ sau:

```powershell
docker compose up -d --build --wait
cd backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=exp"
```

```powershell
cd backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=exp,c2"
```

Ở cửa sổ thứ ba, thư mục gốc dự án:

| Thứ tự | Lệnh | Ra gì |
|---|---|---|
| 1 | `python experiment/compare.py ask search sheet` | `ask`: hỏi đủ 540 lượt, ghi vào `results/compare-answers.jsonl`, khoảng 30 phút. `search`: bảng so các cách tìm. `sheet`: trang chấm `results/compare-sheet.html` |
| 2 | Hai người chấm, mỗi người gửi lại một mã | Ghi hai mã vào `results/compare-codes.txt`, mỗi mã một dòng |
| 3 | `python experiment/compare.py settle` | Trang để đọc lại các bài cần chốt (luật 6 mở rộng). Mã của trang này cũng ghi vào `compare-codes.txt`; nhãn sửa sau đó ghi ở một dòng `PIS8.sua` cùng dạng |
| 4 | `python experiment/compare.py report` | Mọi bảng số liệu của luật 7 và 8 |

* **Đứt giữa chừng** (mất mạng, máy ngủ, Ctrl+C) thì chạy lại lệnh 1: nó làm tiếp từ câu còn thiếu.
* **Chưa chấm xong thì đừng mở `compare-answers.jsonl`,** vì trong đó có cấu hình của từng câu trả lời.

## Trò chuyện

Phần trò chuyện của PIS (SRS QG6) **không thuộc số đo của khóa luận**: bản thực nghiệm tắt nó, và lời nhắc của phiếu với lời nhắc trả lời không đổi một chữ. Mục này ghi lại cách chọn lời nhắc, để lần sau đổi mô hình thì không phải dò lại từ đầu.

**Cách thử** (27/12/2026). Tin tự bịa, nằm ở `asks/talk.json`, hỏi `qwen3.5:4b` qua `lab.py`. Lời 4B viết ra được ghi lại rồi chạy qua đúng luật của Java. Muốn thử lại: `python experiment/talk.py` (khoảng 6 phút), đếm số tin được xếp đúng loại và ghi cả lời đáp. Máy chỉ đếm được loại, còn lời đáp thì phải đọc.

**Các lời nhắc đã thử**, trên 96 tin luyện và 18 câu bẫy gần:

| Cách | Kết quả |
|---|---|
| Chỉ có lời dặn | Nói lại chính lời dặn, hứa những việc không làm được, từ chối cả kiến thức phổ thông |
| Ví dụ nằm trong lời dặn | 16 trên 114 tin đúng khuôn, hay bịa chuyện về chủ |
| Hai dòng (loại, trả lời), ví dụ là các lượt hỏi đáp | 114 trên 114 đúng khuôn, 18 trên 18 câu bẫy; nhưng "gọi tôi dậy lúc 6h" được đáp là đã thêm vào sổ |
| Khuôn JSON | Nhanh hơn một chút, nhưng xếp loại kém hơn, chép nguyên câu ví dụ, và một lần chen chữ Hán |
| **Ba dòng (nghĩ, loại, trả lời), bốn loại, lượt mẫu và lượt thật mang nhãn riêng** | Đang dùng. Không có nhãn thì nó kể chuyện trong lượt mẫu như chuyện của chủ |

**Kết quả của lời nhắc đang dùng**, coi như sổ không có gì về tin đó:

| Loại tin | 4B xếp đúng loại | Chủ thấy gì, sau luật Java |
|---|---|---|
| Tâm sự, kể chuyện | 93 trên 103 | 89 lời đáp riêng, 4 lời đáp như câu hỏi chung, 8 lần chỉ nói là đang nghe, 2 lần "Không biết" |
| Hỏi chung, xin lời khuyên | 39 trên 39 | 36 câu trả lời; 3 tin không dấu được mời nhắn lại có dấu |
| Nói tiếp câu trước | 12 trên 12 | 11 lời đáp, 1 lần chỉ nói là đang nghe |
| Nhờ việc PIS không làm được | 13 trên 13 | 13 lần nói rõ là chưa làm được |
| Điều riêng PIS không có | 40 trên 41 | 40 lần "Không biết"; tin còn lại không bị bịa điều gì |
| Đòi xem việc, lịch | 22 trên 26 | Phiếu ra danh sách nên giữ danh sách, xem đoạn dưới |

**Không làm hỏng phần tra sổ.** 75 câu hỏi về việc, lịch, số liệu trong các bộ câu luyện và 24 lời đòi xem gọn ("tóm tắt tuần này", "ngày mai"), mỗi tin thử hai lần: đang trò chuyện và không. Cả 198 lượt vẫn ra danh sách mà phiếu chọn. Mười câu bẫy của bộ chấm: bản có dấu đủ mười câu "Không biết", bản không dấu chín câu, câu còn lại được mời nhắn lại có dấu.

**Vì sao phải có luật Java.** Không có luật thì 54 trên 155 câu hỏi về sổ, hỏi giữa lúc trò chuyện, bị 4B coi là chuyện phiếm. Nó đáp "chưa thấy việc nào quá hạn, cậu yên tâm" dù không hề được xem sổ. Hai lần nó còn nhắc chủ uống thuốc, là chuyện trong một lượt mẫu.

**Chỗ yếu đã biết:**
* 4B hay coi lời kể là lời nhờ ("tối nay tôi ngủ sớm"). Java thấy tin không có chữ nào nhờ vả thì chỉ đáp là đang nghe.
* Trong một cuộc dài nó hay lặp lại lời khuyên của chính nó: 17 trên 226 câu. Java bỏ câu lặp khi còn câu khác.
* Kiến thức chung có thể sai, và "mk wifi là gì" được giải nghĩa chữ "mk". Câu trả lời loại này luôn mở bằng dòng nói rõ là không lấy từ sổ.
