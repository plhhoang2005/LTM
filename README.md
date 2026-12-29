# Đồ Án Cuối Kỳ — Lập Trình Mạng (LTM)

Dự án tổng hợp gồm **6 project Java Application độc lập** xây dựng trên **Apache NetBeans IDE (Java with Ant)**, tương ứng với 6 nội dung trọng tâm của môn Lập trình mạng.

## Cấu trúc thư mục dự án

```text
LTM/
├── 01_ByteCharacterStream/      # Module 01: Byte Stream & Character Stream
├── 02_BufferedStream/           # Module 02: Kỹ thuật luồng đệm (Buffered Stream)
├── 03_MultithreadedServer/      # Module 03: Multithreaded TCP Server
├── 04_ClientServerSocket/       # Module 04: Client/Server & TCP Socket
├── 05_UDPDatagram/              # Module 05: UDP & Datagram (Ping–Pong + netstat)
├── 06_JavaRMI/                  # Module 06: Kiến trúc Java RMI (Registry, Server, Client)
├── .gitignore
└── README.md
```

## Môi trường phát triển

| Thành phần | Lựa chọn |
|---|---|
| IDE | Apache NetBeans (Java with Ant) |
| JDK | Java 17 LTS (tương thích Java 17+) |
| Build Tool | Apache Ant |
| Giao diện demo | Console |
| Quản lý mã nguồn | Git / GitHub |

## Các module hiện đã triển khai

| Module | Thư mục | File chạy chính | Tài liệu chi tiết |
|---|---|---|---|
| Module 01 — Byte & Character Stream | `01_ByteCharacterStream/` | `stream.Main` *(phụ: `ByteStreamDemo`, `CharacterStreamDemo`)* | [01_ByteCharacterStream/README.md](01_ByteCharacterStream/README.md) |
| Module 02 — Buffered Stream | `02_BufferedStream/` | `buffered.Main`, `buffered.UnbufferedCopy`, `buffered.BufferedCopy`, `buffered.ChartGenerator` | [02_BufferedStream/README.md](02_BufferedStream/README.md) |
| Module 03 — Multithreaded TCP Server | `03_MultithreadedServer/` | `server.TCPServer`, `client.TCPClient`, `demo.ConcurrentClientDemo` | [03_MultithreadedServer/README.md](03_MultithreadedServer/README.md) |
| Module 04 — Client/Server & TCP Socket | `04_ClientServerSocket/` | `server.TCPServer`, `client.TCPClient` | [04_ClientServerSocket/README.md](04_ClientServerSocket/README.md) |
| Module 05 — UDP & Datagram | `05_UDPDatagram/` | `server.UDPServer`, `client.UDPClient` | [05_UDPDatagram/README.md](05_UDPDatagram/README.md) |
| Module 06 — Java RMI | `06_JavaRMI/` | `rmiregistry`, `server.RMIServer`, `client.RMIClient` | [06_JavaRMI/README.md](06_JavaRMI/README.md) |

## Cách mở bằng Apache NetBeans IDE

1. Mở **Apache NetBeans IDE**.
2. Chọn **File → Open Project...** (`Ctrl + Shift + O`).
3. Điều hướng tới thư mục `LTM/`, chọn cả 6 project (`01_ByteCharacterStream`, `02_BufferedStream`, `03_MultithreadedServer`, `04_ClientServerSocket`, `05_UDPDatagram`, `06_JavaRMI`) rồi nhấn **Open Project**.
4. Nhấn chuột phải vào từng file main (`ByteStreamDemo.java`, `CharacterStreamDemo.java`, `BufferedByteDemo.java`, `BufferedCharacterDemo.java`, `TCPServer.java`, `TCPClient.java`, `ConcurrentClientDemo.java`, `UDPServer.java`, `UDPClient.java`, `RMIServer.java`, `RMIClient.java`) chọn **Run File** (`Shift + F6`) theo hướng dẫn trong `README.md` của từng module.
