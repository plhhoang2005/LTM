# CHƯƠNG 5. UDP VÀ DATAGRAM (`05_UDPDatagram`)

## 1. Cơ sở lý thuyết

**UDP (User Datagram Protocol)** là giao thức tầng Giao vận (Transport Layer) hoạt động theo mô hình **phi kết nối (connectionless)** và **không đảm bảo độ tin cậy (unreliable / best-effort delivery)** trong bộ giao thức TCP/IP (RFC 768).

So sánh nhanh UDP và TCP:

| Tiêu chí | UDP (`DatagramSocket`) | TCP (`Socket` / `ServerSocket`) |
|---|---|---|
| Thiết lập kết nối | Không (phi kết nối) | Có (bắt tay 3 bước - 3-way handshake) |
| Đơn vị truyền | Gói tin độc lập (`DatagramPacket`) | Luồng byte liên tục (`Stream`) |
| Độ tin cậy & thứ tự | Không đảm bảo (có thể mất/lặp/lộn thứ tự) | Đảm bảo gửi lại, đúng thứ tự |
| Chi phí tiêu đề (Header) | Nhỏ (8 bytes) | Lớn hơn (tối thiểu 20 bytes) |
| Tốc độ & độ trễ | Rất nhanh, độ trễ thấp | Chậm hơn do kiểm soát luồng/tắc nghẽn |
| Ứng dụng tiêu biểu | DNS, VoIP, Video Streaming, Game Online, Ping–Pong | HTTP/HTTPS, FTP, SSH, Email |

### Mở rộng theo giáo trình (Bài 09): Unicast, Broadcast và UDP Multicast
- **Unicast** *(mô hình sử dụng trong bài demo Ping–Pong)*: Gửi gói tin từ 1 điểm đến đúng 1 điểm đích xác định qua `DatagramSocket`.
- **Broadcast**: Gửi gói tin đến tất cả các máy trong cùng mạng cục bộ/subnet (ví dụ `255.255.255.255`), bị giới hạn bởi router.
- **Multicast**: Gửi gói tin đến một **nhóm** máy đã đăng ký lắng nghe thông qua địa chỉ IPv4 **Lớp D** (`224.0.0.0` – `239.255.255.255`, giao thức IGMP — RFC 1112). Trong Java, lớp **`java.net.MulticastSocket`** (kế thừa từ `DatagramSocket`) bổ sung các phương thức `joinGroup()`, `leaveGroup()`, `setTimeToLive(int ttl)` để truyền thông nhóm hiệu quả (hội nghị truyền hình, streaming, nhóm game).

## 2. Nguyên lý hoạt động

Trong mô hình UDP Ping–Pong:

```text
+--------------------+         DatagramPacket ("PING #1")         +--------------------+
|     UDPClient      | -----------------------------------------> |     UDPServer      |
| (Cổng tạm ephemeral)|                                            |  (Cổng UDP: 9876)  |
|  setSoTimeout(3s)  | <----------------------------------------- |  receive() -> send |
+--------------------+     DatagramPacket ("PONG #1 | Time")      +--------------------+
```

1. **UDPServer** mở một `DatagramSocket` gắn cố định vào cổng UDP (mặc định `9876`) và gọi `receive(packet)` để chờ gói tin đến.
2. **UDPClient** tạo một `DatagramSocket` (hệ điều hành tự cấp phát cổng tạm thời), đóng gói dữ liệu chuỗi `"PING #i"` cùng địa chỉ IP và cổng của Server vào `DatagramPacket`, rồi gọi `send(packet)`.
3. Khi nhận được gói tin, **UDPServer** trích xuất địa chỉ IP và cổng nguồn của Client trực tiếp từ `receivePacket.getAddress()` và `receivePacket.getPort()`, tạo chuỗi phản hồi `"PONG #i | ServerTime=..."` và gửi ngược lại.
4. **UDPClient** đo thời gian khứ hồi **RTT (Round-Trip Time)** bằng `System.nanoTime()`. Nếu quá thời gian chờ (`setSoTimeout`), `SocketTimeoutException` được ném ra để ghi nhận gói tin bị mất hoặc Server không phản hồi.

## 3. Các lớp và phương thức liên quan

- **`java.net.DatagramSocket`**: Đại diện cho điểm cuối (socket) gửi và nhận các gói tin UDP.
  - `new DatagramSocket(int port)`: Mở socket lắng nghe tại cổng chỉ định (phía Server).
  - `new DatagramSocket()`: Mở socket với cổng khả dụng bất kỳ (phía Client).
  - `send(DatagramPacket p)`: Gửi gói tin UDP đi.
  - `receive(DatagramPacket p)`: Chặn (block) cho đến khi nhận được gói tin UDP.
  - `setSoTimeout(int timeout)`: Thiết lập thời gian chờ tối đa (ms) cho `receive()`.
  - `close()`: Đóng socket và giải phóng cổng.
- **`java.net.DatagramPacket`**: Đại diện cho một gói tin UDP (datagram) chứa mảng byte dữ liệu, độ dài, địa chỉ IP đích/nguồn và cổng.
  - `new DatagramPacket(byte[] buf, int length)`: Tạo gói tin rỗng để nhận dữ liệu.
  - `new DatagramPacket(byte[] buf, int length, InetAddress address, int port)`: Tạo gói tin để gửi tới đích.
  - `getData()`, `getLength()`, `getAddress()`, `getPort()`, `setLength(int)`.
- **`java.net.InetAddress`**: Biểu diễn địa chỉ IP (`InetAddress.getByName(host)`).
- **`java.net.SocketTimeoutException`**: Ngoại lệ xảy ra khi vượt quá `soTimeout`.

## 4. Phân tích, thiết kế chương trình

Cấu trúc mã nguồn dự án NetBeans (`05_UDPDatagram`):

```text
05_UDPDatagram/
├── nbproject/                 # Cấu hình Apache NetBeans (Java with Ant)
├── build.xml                  # Kịch bản build Apache Ant
├── manifest.mf
├── src/
│   ├── server/
│   │   └── UDPServer.java     # Lắng nghe cổng UDP 9876, nhận PING và phản hồi PONG
│   └── client/
│       └── UDPClient.java     # Gửi PING (tự động hoặc tương tác), đo RTT, thống kê mất gói
├── test/
│   └── UDPIntegrationTest.java # Kiểm thử tự động 6 kịch bản (Ping-Pong, Echo, Timeout, Shutdown)
└── results/
    ├── server.log             # Log thực nghiệm phía UDPServer
    ├── client.log             # Log thực nghiệm phía UDPClient (RTT & thống kê)
    ├── netstat_udp.txt        # Minh chứng kiểm tra cổng UDP 9876 bằng lệnh netstat
    └── test_results.txt       # Kết quả kiểm thử tự động
```

## 5. Cài đặt chương trình

- **`server.UDPServer`**:
  - Ưu tiên IPv4 (`java.net.preferIPv4Stack=true`) và mở `DatagramSocket(9876)` lắng nghe trên `0.0.0.0:9876`.
  - Hiển thị IP máy chủ và lệnh `netstat -ano -p udp | findstr :9876`.
  - Nhận `"Ping"` → phản hồi chính xác `"Pong"`; với chuỗi tùy ý phản hồi `"Pong: <nội dung>"`.
- **`client.UDPClient`**:
  - Nhập IP Server (`127.0.0.1` khi chạy 1 máy hoặc IP LAN khi chạy 2 máy), đặt `setSoTimeout(3000)`.
  - Đóng gói chuỗi gửi bằng `DatagramPacket`, đo thời gian khứ hồi RTT (ms) và xử lý `SocketTimeoutException`.

## 6. Hướng dẫn thực thi và demo

### Cách 1: Chạy trực tiếp trên Apache NetBeans IDE
1. Mở project `05_UDPDatagram` trong NetBeans (**File → Open Project...**).
2. Chuột phải vào `src/server/UDPServer.java` → chọn **Run File** (`Shift + F6`).
3. Mở Command Prompt / PowerShell kiểm tra cổng UDP bằng lệnh `netstat`:
   ```powershell
   netstat -ano -p udp | findstr :9876
   ```
4. Chuột phải vào `src/client/UDPClient.java` → chọn **Run File** (`Shift + F6`), nhấn Enter dùng `127.0.0.1` (hoặc nhập IP LAN máy Server), nhấn Enter để gửi `"Ping"` và xem phản hồi `"Pong"`.

### Cách 2: Chạy qua dòng lệnh (CLI)
```powershell
cd 05_UDPDatagram
mkdir build\classes -Force
javac --release 17 -encoding UTF-8 -d build\classes src\server\UDPServer.java src\client\UDPClient.java

# Cửa sổ 1: Khởi động UDP Server (cổng 9876)
java -cp build\classes server.UDPServer

# Cửa sổ 2: Kiểm tra cổng UDP đang lắng nghe bằng netstat
netstat -ano -p udp | findstr :9876

# Cửa sổ 3: Chạy UDP Client gửi "Ping"
java -cp build\classes client.UDPClient 127.0.0.1 Ping
```

### Kịch bản kiểm thử giữa hai máy tính (LAN)
1. **Máy A (Server)**:
   - Chạy `UDPServer`, ghi nhận địa chỉ IP hiển thị trên console.
   - Mở cổng UDP `9876` trên Windows Defender Firewall (PowerShell chạy với quyền Administrator):
     ```powershell
     New-NetFirewallRule -DisplayName "LTM UDP 9876" -Direction Inbound -Protocol UDP -LocalPort 9876 -Action Allow
     ```
   - Chạy `netstat -ano -p udp | findstr :9876` và chụp ảnh minh chứng.
2. **Máy B (Client)** (cùng mạng Wi-Fi/LAN với Máy A):
   - Chạy `UDPClient`, nhập IP LAN của Máy A rồi gửi `"Ping"` và quan sát phản hồi `"Pong"` kèm RTT trên cả 2 máy.

## 7. Kết quả thực nghiệm và nhận xét

### 7.1. Kết quả kiểm thử tự động (`results/test_results.txt`)
Toàn bộ **3/3 kịch bản kiểm thử** đều đạt (`PASS`):
- `TC01`: Gửi `"Ping"` → nhận chính xác `"Pong"` (`PASS`).
- `TC02`: Gửi `"Xin chao UDP"` → nhận `"Pong: Xin chao UDP"` (`PASS`).
- `TC03`: Gửi tới cổng UDP không tồn tại (`19999`) → bắt đúng `SocketTimeoutException` (`PASS`).

### 7.2. Kết quả chạy thực tế Ping → Pong (`results/server.log` & `results/client.log`)
```text
# Phía Client:
[GUI ] -> "Ping"
[NHAN] <- "Pong" (RTT = 13.57 ms)

# Phía Server:
=== UDP SERVER DANG LANG NGHE TAI CONG 9876 ===
Dia chi IP may nay: 10.12.70.3
[NHAN] Tu 127.0.0.1:60359 -> "Ping"
[GUI ] Den 127.0.0.1:60359 -> "Pong"
```

### 7.3. Minh chứng kiểm tra cổng UDP bằng `netstat` (`results/netstat_udp.txt`)
```text
Lenh: netstat -ano -p udp | findstr :9876
PID cua UDPServer (java.exe): 18364
--------------------------------------------------
  Proto  Local Address          Foreign Address        State           PID
  UDP    0.0.0.0:9876           *:*                                    18364
```

### 7.4. Nhận xét
1. **Độ trễ thấp**: Gói `"Ping"` → `"Pong"` hoàn tất trong `13.57 ms` ngay ở lần gọi đầu tiên do không có bước bắt tay 3 bước như TCP.
2. **Đặc tính phi kết nối qua `netstat`**: Cột `Foreign Address` là `*:*` và cột `State` trống, chứng minh trực quan UDP không duy trì trạng thái kết nối.
3. **Bắt buộc có Timeout**: Thiết lập `setSoTimeout(3000)` giúp Client không bị treo vô hạn khi gói tin UDP bị thất lạc hoặc Server tắt.
