# Chạy và chụp 5 câu bằng PowerShell

Chạy theo thứ tự **1 → 3 → 4 → 5 → 2** để giữ nguyên các terminal cho đến khi chuyển sang hàng đợi chung. Mã sinh viên gồm 8 chữ số theo mẫu 2402xxxx. Mỗi tín chỉ có giá 1.000.000 đồng.

## Chuẩn bị

Mở 4 terminal PowerShell mới tại thư mục chứa `run.cmd`. Dừng các subscriber cũ nếu đang chạy. Tại terminal 4, chạy

```powershell
docker start ktpm-pubsub-bonus
.\build.cmd
docker exec ktpm-pubsub-bonus rabbitmq-diagnostics -q ping
```

Chờ lệnh ping thành công. Mỗi terminal dưới đây chạy một lệnh, chờ đủ ba dòng **Đang nghe** rồi mới gửi.

| Terminal | Lệnh |
|---|---|
| 1 | `.\run.cmd email` |
| 2 | `.\run.cmd hocphi` |
| 3 | `.\run.cmd tkb` |
| 4 | Nhập các lệnh đăng ký và kiểm tra RabbitMQ |

Dùng Win + Shift + S chụp vùng terminal, lưu ảnh vào `docs/anh/`. Mỗi lệnh `new` tạo mã tin mới. Nếu thử lại, đổi bốn số cuối của MSV để không cộng dồn học phí. Dữ liệu sĩ số lưu theo môn nên khi thử lại câu 4 với sinh viên khác, hãy chọn mã môn mới.

## Câu 1 — Một tin đến cả ba chương trình

Terminal 4

```powershell
.\run.cmd dangky new 24020001 KTPM 3
docker exec ktpm-pubsub-bonus rabbitmqctl list_bindings source_name destination_name | Select-String '^source_name|^dangky\.java\s'
```

Chụp `cau-1.png` gồm cả 4 ô, giữ rõ cùng một mã tin ở bên gửi và ba bên nhận, học phí 3.000.000 đ và môn KTPM. Lệnh thứ hai liệt kê các queue gắn vào exchange. Nếu từng chạy Thống kê trước đó, binding của nó có thể vẫn còn.

## Câu 3 — Năm tin chờ khi Học phí tắt

Dừng terminal 2 bằng Ctrl + C, chọn Y nếu được hỏi. Chờ trở về dấu nhắc. Tại terminal 4, kiểm tra dòng hocphi có 0 consumer và 0 tin chờ trước khi gửi.

```powershell
docker exec ktpm-pubsub-bonus rabbitmqctl list_queues name consumers messages_ready messages_unacknowledged | Select-String '^name|^dangky\.java\.hocphi\s'
```

Nếu có tin cũ, bật Học phí để xử lý hết rồi dừng lại. Chạy vòng lặp dưới đây một lần ở terminal 4.

```powershell
1..5 | ForEach-Object { .\run.cmd dangky new 24020003 "MON$_" 3 }
docker exec ktpm-pubsub-bonus rabbitmqctl list_queues name consumers messages_ready messages_unacknowledged | Select-String '^name|^dangky\.java\.hocphi\s'
```

Chụp `cau-3a.png` khi thấy **consumers = 0, messages_ready = 5, messages_unacknowledged = 0**. Sau đó ở terminal 2 chạy

```powershell
.\run.cmd hocphi
```

Chụp `cau-3b.png` gồm 5 môn MON1 đến MON5, tổng tăng từ 3.000.000 lên 15.000.000 đ.

## Câu 4 — Thêm Thống kê

Mở terminal 5 tại cùng thư mục, chạy

```powershell
.\run.cmd thongke
```

Chờ Đang nghe, rồi ở terminal 4 chạy

```powershell
.\run.cmd dangky new 24020004 CSDL 3
.\run.cmd dangky new 24020005 CSDL 3
docker exec ktpm-pubsub-bonus rabbitmqctl list_bindings source_name destination_name | Select-String '^source_name|^dangky\.java\s'
```

Chụp `cau-4.png` gồm terminal 4 và 5. Giữ rõ hai lệnh đăng ký, binding `dangky.java.thongke` và sĩ số CSDL tăng từ 1 lên 2.

## Câu 5 — Gửi lại cùng mã tin

Tại terminal 4 chạy

```powershell
.\run.cmd dangky new 24020006 JAVA 3
```

Chờ terminal 2 in tổng 3.000.000 đ. Dừng terminal 2 bằng Ctrl + C rồi chạy lại `.\run.cmd hocphi` trong chính ô đó. Giữ dòng kết quả cũ trên màn hình. Khi thấy Đang nghe, tại terminal 4 chạy

```powershell
.\run.cmd dangky resend
```

Chụp `cau-5.png` gồm terminal 4 và 2. Hai lần gửi phải cùng mã tin, lần sau in **Bỏ qua tin trùng**, tổng vẫn là 3.000.000 đ. Không gọi `new` khác trước `resend` vì sẽ ghi đè thông báo gần nhất.

## Câu 2 — Ba chương trình đọc chung một queue

Dừng các subscriber bằng Ctrl + C. Trong **từng terminal từ 1 đến 4**, chạy cùng lệnh

```powershell
$env:EXCHANGE = 'dangky.demo2'
```

| Terminal | Lệnh |
|---|---|
| 1 | `.\run.cmd email shared` |
| 2 | `.\run.cmd hocphi shared` |
| 3 | `.\run.cmd tkb shared` |

Chờ cả ba hiện `Đang nghe dangky.demo2.shared`. Tại terminal 4 chạy

```powershell
1..6 | ForEach-Object { .\run.cmd dangky new 24020002 "MON$_" 3 }
docker exec ktpm-pubsub-bonus rabbitmqctl list_queues name consumers messages_ready | Select-String '^name|^dangky\.demo2\.shared\s'
```

Chụp `cau-2.png` gồm 3 ô nhận và dòng queue chung có **3 consumer**. Đếm tổng 6 mã tin trên ba ô nhận. Nếu Học phí nhận 2 môn thì tổng là 6.000.000 đ. Phân phối thực tế có thể khác, hãy ghi số quan sát được vào README. Đóng các terminal sau khi thử để trở về exchange mặc định.

## Đưa ảnh vào README

Lưu đủ 6 ảnh với đúng tên trên. Bỏ `<!--` và `-->` quanh từng dòng ảnh tương ứng trong README.md. Xem trước bằng Ctrl + Shift + V trong VS Code.
