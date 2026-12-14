# Đăng ký học bằng Java và RabbitMQ

## Cấu trúc thư mục và tệp

```text
.
├── src/main/java/vn/edu/pubsub/
│   ├── DangKyUI.java          Nhập đăng ký và xem kết quả của ba subscriber
│   ├── DangKy.java            Phát sự kiện đăng ký và gửi lại sự kiện đã lưu
│   ├── EmailService.java      In xác nhận gửi email
│   ├── HocPhiService.java     Tính tổng học phí theo sinh viên
│   ├── ThoiKhoaBieuService.java  Liệt kê các môn đã đăng ký
│   ├── ThongKeService.java    Đếm sinh viên của từng môn (câu 4)
│   ├── RegistrationEvent.java  Mã sự kiện, mã sinh viên, mã môn và số tín chỉ
│   ├── Broker.java            Kết nối RabbitMQ, tạo và gắn queue vào exchange
│   ├── Subscriber.java        Nhận sự kiện và xác nhận sau khi xử lý
│   └── SubscriberStore.java   Lưu đăng ký vào SQLite, loại sự kiện trùng
├── docs/
│   ├── anh/                   Ảnh minh chứng cho 5 câu hỏi
│   └── chup-anh.md            Hướng dẫn chạy và chụp minh chứng
├── compose.yaml               Cấu hình RabbitMQ
├── pom.xml                    Khai báo thư viện cho Maven và IDE
├── build.cmd                  Tải thư viện và biên dịch Java
├── run.cmd                    Chạy từng chương trình bằng PowerShell
├── .gitignore                 Loại dữ liệu cục bộ và tệp biên dịch khỏi Git
└── README.md                  Cấu trúc và trả lời 5 câu hỏi
```

## Câu 1. Đăng ký một môn, cả ba chương trình có nhận được thông báo không?

Có. Exchange `fanout` gửi một bản sao đến mỗi hàng đợi riêng. Với đăng ký KTPM của sinh viên 24020001, cả ba chương trình đều nhận mã tin bắt đầu bằng `0bc18f4a`. Email in xác nhận, Học phí cộng 3.000.000 đồng và Thời khóa biểu thêm KTPM.

![Cả ba chương trình nhận cùng mã tin 0bc18f4a](docs/anh/Q1.png)

## Câu 2. Nếu cả ba chương trình cùng đọc một hàng đợi thì sao? Vì sao?

RabbitMQ giao mỗi tin trong hàng đợi chung cho một consumer tại một thời điểm. Trong lần thử này, Email nhận MON1 và MON4, Học phí nhận MON2 và MON5, còn Thời khóa biểu nhận MON3 và MON6. Vì vậy, Học phí chỉ tính 6.000.000 đồng cho 2 trong 6 môn.

![Ba consumer cùng đọc dangky.demo2.shared và chia nhau 6 tin](docs/anh/Q2.png)

## Câu 3. Tắt Học phí, đăng ký 5 môn rồi bật lại có nhận đủ không? Nếu mất thì sửa thế nào?

Có. Khi Học phí tắt, hàng đợi có 0 consumer và 5 tin chờ. Khi bật lại, Học phí nhận đủ 5 tin, cộng thêm 15.000.000 đồng vào số tiền đã có, đưa tổng lên 30.000.000 đồng. Để tránh mất tin, cần tạo và gắn hàng đợi trước khi gửi, không tự xóa hàng đợi khi ngắt kết nối và chỉ xác nhận sau khi lưu kết quả.

![Khi Học phí tắt, RabbitMQ giữ 5 tin trong hàng đợi](docs/anh/Q3_before.png)

![Khi bật lại, Học phí nhận MON1 đến MON5 và tổng đạt 30.000.000 đồng](docs/anh/Q3_after.png)

## Câu 4. Thêm chương trình Thống kê sĩ số có phải sửa Đăng ký không?

Không. Đăng ký chỉ gửi tin đến exchange `dangky.java`. Thống kê tạo hàng đợi riêng `dangky.java.thongke` và gắn vào exchange này. Ảnh cho thấy cả 4 hàng đợi đã liên kết và Thống kê nhận cả hai mã tin, ghi nhận sĩ số CSDL là 2.

![Bốn hàng đợi liên kết với exchange và kết quả thống kê môn CSDL](docs/anh/Q4.png)

## Câu 5. Gửi cùng một thông báo hai lần có bị cộng học phí hai lần không? Sửa thế nào?

Không. Học phí dùng `event_id` làm khóa chính trong SQLite nên mỗi mã tin chỉ được lưu một lần. Khi gửi lại tin `ef097b47…` bằng `resend`, chương trình báo “Bỏ qua tin trùng” và tổng học phí của sinh viên 24020006 vẫn là 3.000.000 đồng.

![Hai lần gửi có cùng mã tin, học phí môn JAVA chỉ được cộng một lần](docs/anh/Q5.png)
