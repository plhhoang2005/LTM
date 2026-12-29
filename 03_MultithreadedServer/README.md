# 03_MultithreadedServer
Java 17, NetBeans (Java with Ant), không cần thư viện ngoài.

## Demo
Mở thư mục project trong NetBeans. Chạy server.TCPServer trước, sau đó Run File client.TCPClient. Cổng mặc định 5000. Nhập chuỗi và Enter. Chạy demo.ConcurrentClientDemo để gửi từ ba client đồng thời; server dùng pool 4 worker và hàng đợi 16.
Có thể dùng terminal: ant compile; java -cp build/classes server.TCPServer; ở terminal khác java -cp build/classes client.TCPClient 127.0.0.1 5000.
Đổi IP client sang IP máy server khi demo LAN, cho phép cổng qua firewall nếu cần.

## Kiểm thử
Chạy ant test. Test tự khởi động server trên cổng tạm, kiểm tra chuỗi ASCII, tiếng Việt, chuỗi rỗng, và ba kết nối đồng thời. Kết quả thực tế cần ghi sau khi chạy.
Giao thức UTF-8, mỗi thông điệp kết thúc bằng newline. Không có TLS; chỉ dùng trong môi trường học tập.
