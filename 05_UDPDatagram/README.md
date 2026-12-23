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
  - Lắng nghe trên cổng UDP mặc định `9876` (có thể truyền cổng khác qua tham số dòng lệnh).
  - Tự động liệt kê các địa chỉ IPv4 LAN của máy để thuận tiện khi demo giữa 2 máy tính.
  - Reset `receivePacket.setLength(buffer.length)` trước mỗi lần `receive()` để tránh lỗi cắt cụt gói tin.
  - Ghi đồng thời log ra Console và tệp `results/server.log`.
- **`client.UDPClient`**:
  - Hỗ trợ 2 chế độ: **Chế độ 1 (Auto Ping–Pong)** gửi liên tiếp các gói `PING #1 .. #N`, đo RTT từng gói và xuất thống kê (Sent/Received/Loss/Min/Avg/Max RTT); **Chế độ 2 (Interactive)** cho phép nhập trực tiếp `PING` hoặc chuỗi bất kỳ từ bàn phím.
  - Xử lý ngoại lệ `SocketTimeoutException` khi Server chưa chạy hoặc gói tin bị mất.
  - Ghi đồng thời log ra Console và tệp `results/client.log`.

## 6. Hướng dẫn thực thi và demo

### Cách 1: Chạy trực tiếp trên Apache NetBeans IDE
1. Mở project `05_UDPDatagram` trong NetBeans (**File → Open Project...**).
2. Chuột phải vào `src/server/UDPServer.java` → chọn **Run File** (`Shift + F6`).
3. Mở Command Prompt / PowerShell để kiểm tra cổng UDP đang mở bằng lệnh `netstat`:
   ```powershell
   netstat -ano -p udp | findstr :9876
   ```
4. Chuột phải vào `src/client/UDPClient.java` → chọn **Run File** (`Shift + F6`), nhập IP Server (`127.0.0.1` nếu chạy trên 1 máy, hoặc IP LAN của máy Server nếu chạy trên 2 máy), chọn chế độ **1** (Auto Ping) hoặc **2** (Tương tác).

### Cách 2: Chạy qua dòng lệnh (CLI)
```powershell
cd 05_UDPDatagram
mkdir build\classes -Force
javac --release 17 -encoding UTF-8 -d build\classes src\server\UDPServer.java src\client\UDPClient.java

# Cửa sổ 1: Khởi động UDP Server (cổng 9876)
java -cp build\classes server.UDPServer 9876

# Cửa sổ 2: Kiểm tra cổng UDP đang lắng nghe bằng netstat
netstat -ano -p udp | findstr :9876

# Cửa sổ 3: Chạy UDP Client (chế độ tự động 5 gói PING)
java -cp build\classes client.UDPClient --host 127.0.0.1 --port 9876 --auto 5
```

### Kịch bản kiểm thử giữa hai máy tính (LAN)
1. **Máy A (Server)**:
   - Chạy `UDPServer`, ghi nhận địa chỉ LAN hiển thị trên console (ví dụ `192.168.1.10`).
   - Mở cổng UDP `9876` trên Windows Defender Firewall (PowerShell chạy với quyền Administrator):
     ```powershell
     New-NetFirewallRule -DisplayName "LTM UDP 9876" -Direction Inbound -Protocol UDP -LocalPort 9876 -Action Allow
     ```
   - Chạy `netstat -ano -p udp | findstr :9876` và chụp ảnh minh chứng.
2. **Máy B (Client)** (cùng mạng Wi-Fi/LAN với Máy A):
   - Chạy `UDPClient`, nhập IP của Máy A (`192.168.1.10`) và cổng `9876`.
   - Thực hiện gửi `PING` và quan sát gói `PONG` phản hồi cùng thời gian RTT trên cả 2 máy.

## 7. Kết quả thực nghiệm và nhận xét

### 7.1. Kết quả kiểm thử tự động (`results/test_results.txt`)
Toàn bộ **6/6 kịch bản kiểm thử** đều đạt (`PASS`):

| Mã TC | Kịch bản kiểm thử | Kết quả |
|---|---|---|
| TC01 | Gửi chuỗi `"Ping"` → nhận chính xác `"Pong"` | PASS (RTT = 22.958 ms ở gói đầu tiên) |
| TC02 | Gửi chuỗi có đánh số `"Ping #1"` → nhận `"Pong #1 \| ServerTime=..."` | PASS (RTT = 1.403 ms) |
| TC03 | Gửi thông điệp tùy chỉnh (`"Xin chao Lap trinh mang UDP!"`) | PASS (Echo chính xác 100%) |
| TC04 | Gửi 5 gói `Ping #1..#5` liên tiếp | PASS (5/5 gói, tỷ lệ mất gói 0%) |
| TC05 | Gửi tới cổng UDP không hoạt động (`19999`) với `soTimeout = 500 ms` | PASS (Bắt `SocketTimeoutException` sau 501.8 ms) |
| TC06 | Gửi lệnh `SHUTDOWN` đóng Server an toàn | PASS (`PONG_SHUTDOWN_ACK`) |

### 7.2. Kết quả chạy thực tế Ping → Pong (`results/server.log` & `results/client.log`)

| STT | Gói Client gửi | Phản hồi từ Server | Kích thước (bytes) | RTT (ms) |
|---:|---|---|---:|---:|
| 1 | `"Ping"` | `"Pong"` | 4 → 4 | 23.288 |
| 2 | `"Ping #2"` | `"Pong #2 \| ServerTime=08:03:26.502"` | 7 → 33 | 1.769 |
| 3 | `"Ping #3"` | `"Pong #3 \| ServerTime=08:03:26.806"` | 7 → 33 | 1.233 |
| 4 | `"Ping #4"` | `"Pong #4 \| ServerTime=08:03:27.109"` | 7 → 33 | 2.032 |
| 5 | `"Ping #5"` | `"Pong #5 \| ServerTime=08:03:27.414"` | 7 → 33 | 1.079 |

- **Thống kê tổng hợp**: Đã gửi `5` gói | Đã nhận `5` gói | Mất gói `0 (0.0%)` | RTT: `Min = 1.079 ms`, `Avg = 5.880 ms`, `Max = 23.288 ms`.

### 7.3. Minh chứng kiểm tra cổng UDP bằng `netstat` (`results/netstat_udp.txt`)
```text
Lenh: netstat -ano -p udp | findstr :9876
PID cua UDPServer (java.exe): 18364
--------------------------------------------------
  Proto  Local Address          Foreign Address        State           PID
  UDP    0.0.0.0:9876           *:*                                    18364
```

### 7.4. Nhận xét
1. **Độ trễ rất thấp**: Sau gói đầu tiên (khởi tạo JIT/socket ~21.7 ms), các gói UDP kế tiếp chỉ mất **~0.96 – 1.71 ms** do không có chi phí bắt tay 3 bước như TCP.
2. **Đặc tính phi kết nối qua `netstat`**: Cột `Foreign Address` hiển thị `*:*` và cột `State` bỏ trống (khác với trạng thái `LISTENING` của TCP), chứng minh trực quan UDP không duy trì trạng thái kết nối.
3. **Bắt buộc cấu hình Timeout ở tầng ứng dụng**: Vì UDP không thông báo lỗi kết nối từ chối như TCP, việc thiết lập `socket.setSoTimeout(3000)` và bắt `SocketTimeoutException` là cần thiết để Client không bị treo vô hạn khi gói tin bị thất lạc hoặc Server tắt.
4. **Hỗ trợ giao tiếp hai máy tính**: `UDPServer` tự động bind trên `0.0.0.0:9876` (IPv4) và hiển thị sẵn IP LAN (`10.12.70.3`), giúp demo hai máy qua mạng LAN/Wi-Fi nhanh chóng sau khi mở cổng UDP 9876 trên Firewall.
