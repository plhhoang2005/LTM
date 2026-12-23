# CHƯƠNG 6. KIẾN TRÚC JAVA RMI (`06_JavaRMI`)

## 1. Cơ sở lý thuyết

**Java RMI (Remote Method Invocation)** là cơ chế gọi phương thức từ xa thuần Java (nằm trong gói `java.rmi`), cho phép một đối tượng chạy trong máy ảo Java (JVM) này gọi trực tiếp phương thức của một đối tượng đang tồn tại trên một JVM khác (trên cùng máy hoặc qua mạng TCP/IP) tương tự như gọi phương thức cục bộ.

Java RMI che giấu tầng truyền thông Socket cấp thấp bằng các lớp trừu tượng:
- **Remote Reference Layer & Transport Layer (JRMP - Java Remote Method Protocol)** chạy trên nền TCP/IP.
- **Serialization / Marshalling**: Tự động tuần tự hóa tham số truyền đi và giải tuần tự hóa giá trị trả về (hoặc ngoại lệ ném ra từ Server).

## 2. Nguyên lý hoạt động & Vai trò của Stub, Skeleton, Registry

Sơ đồ kiến trúc tổng quát của Java RMI:

```text
                        (1) rebind("LTMRemoteService", stub)
   +---------------+  <---------------------------------------  +--------------------+
   |  RMI Registry |                                            |     RMIServer      |
   |  (Cổng 1099)  |  --------------------------------------->  | RemoteServiceImpl  |
   +---------------+    (2) lookup() trả về Dynamic Stub        +--------------------+
           ^                                                              ^
           | (2) lookup("LTMRemoteService")                               | (4) Thực thi
           |                                                              |     phương thức
   +---------------+     (3) Gọi hàm qua Stub -> TCP/JRMP       +--------------------+
   |   RMIClient   | =========================================> | RMI Runtime Server |
   | [Dynamic Stub]| <========================================= | (UnicastServerRef) |
   +---------------+     (5) Trả kết quả / Ngoại lệ             +--------------------+
```

### Vai trò của 3 thành phần cốt lõi
1. **RMI Registry (`rmiregistry`)**:
   - Là dịch vụ danh bạ (naming service) chạy mặc định trên cổng TCP `1099`.
   - **Server** dùng `rebind(name, remoteObject)` để đăng ký **Stub** của đối tượng từ xa với một tên logic (ví dụ `"LTMRemoteService"`).
   - **Client** dùng `lookup(name)` để tra cứu và tải về **Stub** tương ứng mà không cần tự mở Socket TCP thủ công.
2. **Stub (Đại diện phía Client — Client-side Proxy)**:
   - Là đối tượng đại diện (proxy) cho đối tượng từ xa nằm tại JVM của Client.
   - Khi Client gọi một phương thức trên Stub (ví dụ `service.sayHello(...)`), Stub thực hiện:
     1. Khởi tạo kết nối tới JVM Server thông qua thông tin `LiveRef` (IP + Port + ObjID).
     2. Đóng gói (marshalling) tên phương thức và các tham số truyền vào.
     3. Gửi yêu cầu qua giao thức JRMP/TCP và chờ phản hồi.
     4. Giải gói (unmarshalling) kết quả trả về hoặc ném lại ngoại lệ nếu phía Server phát sinh lỗi.
   - Từ Java 5+, Stub được sinh **động (Dynamic Proxy: `jdk.proxy2.$Proxy...`)** lúc chạy mà không cần công cụ `rmic`.
3. **Skeleton (Thành phần phía Server — Góc nhìn lịch sử & hiện đại)**:
   - **Trong Java RMI cổ điển (JDK 1.1)**: Skeleton (`*_Skel.class` sinh bởi `rmic`) nằm phía Server, nhận yêu cầu từ Stub, giải gói tham số (unmarshalling), gọi phương thức thật trên đối tượng cài đặt (`RemoteServiceImpl`), đóng gói kết quả và gửi ngược về Stub.
   - **Trong Java RMI hiện đại (từ Java 2 / JDK 1.2 đến Java 17+)**: Lớp Skeleton tĩnh đã được **loại bỏ** (công cụ `rmic` cũng bị gỡ bỏ từ JDK 15). Thay vào đó, **RMI Runtime của JVM** (cụ thể là `UnicastServerRef` dùng Java Reflection) trực tiếp đảm nhiệm toàn bộ vai trò giải gói và điều phối lời gọi tới `RemoteServiceImpl`. Vì vậy chương trình demo hiện đại **không cần tự tạo lớp Skeleton giả**.

### Mô hình 4 tầng kiến trúc Java RMI (Java RMI Layers)
Theo giáo trình (Bài 10), kiến trúc RMI gồm 4 tầng tương ứng ở hai phía JVM:

```text
  [Client JVM]                                        [Server JVM]
  +------------------------+                          +------------------------+
  | 1. Client Object       |                          | 1. Remote Object (Impl)|
  +------------------------+                          +------------------------+
  | 2. Stub (Client Proxy) |                          | 2. Skeleton / Runtime  |
  +------------------------+                          +------------------------+
  | 3. Remote Reference    |                          | 3. Remote Reference    |
  |    Layer (UnicastRef)  |                          |    Layer (ServerRef)   |
  +------------------------+                          +------------------------+
  | 4. Transport Layer     | <====== TCP / JRMP ====> | 4. Transport Layer     |
  +------------------------+                          +------------------------+
```

### Hệ thống phân cấp lớp trong mô hình đối tượng phân tán Java RMI
```text
  java.rmi.Remote (Interface)          java.io.IOException
         ^                                     ^
         | (extends)                           | (extends)
  remote.RemoteService                 java.rmi.RemoteException
         ^
         | (implements)
  server.RemoteServiceImpl --- (extends) ---> UnicastRemoteObject
                                                     |
                                                     v (extends)
                                               RemoteServer
                                                     |
                                                     v (extends)
                                               RemoteObject
```

## 3. Các lớp và phương thức liên quan

- **`java.rmi.Remote`**: Giao diện đánh dấu (marker interface) cho mọi đối tượng có thể gọi từ xa.
- **`java.rmi.RemoteException`**: Ngoại lệ kiểm tra (checked exception) bắt buộc cho mọi phương thức từ xa để báo lỗi mạng/truyền thông.
- **`java.rmi.server.UnicastRemoteObject`**: Lớp cơ sở giúp tự động xuất bản (export) đối tượng cài đặt trên một cổng TCP và tạo Stub tương ứng.
- **`java.rmi.server.RemoteObject.toStub(Remote)`**: Lấy tham chiếu Stub của đối tượng đã export.
- **`java.rmi.server.RemoteServer.getClientHost()`**: Lấy địa chỉ IP của Client đang gọi phương thức từ xa.
- **`java.rmi.registry.LocateRegistry`**:
  - `LocateRegistry.getRegistry(host, port)`: Kết nối tới `rmiregistry` đang chạy.
  - `LocateRegistry.createRegistry(port)`: Khởi tạo RMI Registry nhúng ngay trong tiến trình JVM.
- **`java.rmi.registry.Registry`**:
  - `rebind(String name, Remote obj)`: Đăng ký (hoặc ghi đè) dịch vụ vào Registry.
  - `lookup(String name)`: Tra cứu và nhận về Stub phía Client.
  - `list()`: Liệt kê toàn bộ tên dịch vụ hiện có trên Registry.
  - `unbind(String name)`: Gỡ đăng ký dịch vụ khi tắt Server.

## 4. Phân tích, thiết kế chương trình

Cấu trúc mã nguồn dự án NetBeans (`06_JavaRMI`):

```text
06_JavaRMI/
├── nbproject/                    # Cấu hình Apache NetBeans (Java with Ant)
├── build.xml                     # Kịch bản build Apache Ant
├── manifest.mf
├── src/
│   ├── remote/
│   │   └── RemoteService.java    # Remote Interface khai báo 4 phương thức từ xa
│   ├── server/
│   │   ├── RemoteServiceImpl.java # Cài đặt logic dịch vụ + ghi log từng lời gọi RMI
│   │   └── RMIServer.java        # Export đối tượng, kết nối Registry, rebind dịch vụ
│   └── client/
│       └── RMIClient.java        # Lookup Stub, kiểm chứng Dynamic Proxy, gọi các hàm từ xa
├── test/
│   └── RMIIntegrationTest.java   # Kiểm thử tự động 6 kịch bản RMI
└── results/
    ├── registry.log              # Nhật ký khởi động & kiểm tra cổng rmiregistry (1099)
    ├── server.log                # Log phía RMIServer & RemoteServiceImpl
    ├── client.log                # Log phía RMIClient (Stub info + độ trễ từng lời gọi)
    └── test_results.txt          # Kết quả kiểm thử tự động
```

Các phương thức từ xa trong `remote.RemoteService`:
1. `sayHello(String clientName)`: Chào hỏi và xác nhận kết nối RMI.
2. `calculate(double a, double b, String operator)`: Tính toán `+`, `-`, `*`, `/` từ xa; kiểm chứng truyền ngoại lệ `IllegalArgumentException` khi chia cho 0.
3. `reverseAndStats(String input)`: Đảo ngược chuỗi và thống kê số ký tự, số từ trên Server.
4. `getServerInfo()`: Trả về thông tin máy chủ, phiên bản Java, thời gian hoạt động và bộ đếm tổng số lượt gọi RMI.

## 5. Cài đặt chương trình

- Tách biệt rõ ràng 3 package: `remote` (interface dùng chung), `server` (cài đặt và đăng ký dịch vụ), `client` (tra cứu và gọi từ xa).
- `RMIServer` tự động phát hiện tiến trình `rmiregistry` độc lập đang chạy trên cổng `1099`; đồng thời hỗ trợ chế độ tự khởi tạo Registry nhúng khi chạy nhanh trực tiếp bằng `Shift + F6` trên NetBeans (có cờ `--external-only` để bắt buộc dùng `rmiregistry` độc lập khi demo).
- `RMIClient` in chi tiết lớp thực thi của **Stub** (`Proxy.isProxyClass == true` và `LiveRef`) để chứng minh trực quan vai trò của Stub trong báo cáo.

## 6. Hướng dẫn thực thi và demo

### Cách 1: Demo chuẩn 3 thành phần (`rmiregistry` → `RMIServer` → `RMIClient`)
```powershell
cd 06_JavaRMI
mkdir build\classes -Force
javac --release 17 -encoding UTF-8 -d build\classes src\remote\RemoteService.java src\server\RemoteServiceImpl.java src\server\RMIServer.java src\client\RMIClient.java

# Cửa sổ 1: Khởi động RMI Registry độc lập (QUAN TRỌNG: chạy từ thư mục build\classes)
cd build\classes
rmiregistry 1099

# Cửa sổ 2 (tại thư mục 06_JavaRMI): Khởi động RMI Server
java -cp build\classes server.RMIServer --port 1099 --external-only

# Cửa sổ 3 (tại thư mục 06_JavaRMI): Chạy RMI Client (chế độ tự động hoặc tương tác)
java -cp build\classes client.RMIClient --host 127.0.0.1 --port 1099 --auto
```

### Cách 2: Chạy nhanh trên Apache NetBeans IDE
1. Mở project `06_JavaRMI` trong NetBeans (**File → Open Project...**).
2. Chuột phải vào `src/server/RMIServer.java` → chọn **Run File** (`Shift + F6`).
   *(Nếu chưa mở `rmiregistry` ngoài, `RMIServer` sẽ tự khởi tạo Registry nhúng tại cổng 1099).*
3. Chuột phải vào `src/client/RMIClient.java` → chọn **Run File** (`Shift + F6`), chọn chức năng `1..4` trên menu console để gọi phương thức từ xa.

### Kịch bản chạy giữa hai máy tính qua mạng LAN
- **Máy Server**: Chạy `rmiregistry 1099`, sau đó chạy `RMIServer` với IP LAN của máy Server:
  ```powershell
  java -Djava.rmi.server.hostname=192.168.1.10 -cp build\classes server.RMIServer --host 192.168.1.10 --port 1099
  ```
- **Máy Client**: Chạy `RMIClient` truyền IP của Máy Server:
  ```powershell
  java -cp build\classes client.RMIClient --host 192.168.1.10 --port 1099
  ```

## 7. Kết quả thực nghiệm và nhận xét

### 7.1. Kết quả kiểm thử tự động (`results/test_results.txt`)
Toàn bộ **6/6 kịch bản kiểm thử** đều đạt (`PASS`):

| Mã TC | Kịch bản kiểm thử | Kết quả |
|---|---|---|
| TC01 | `registry.lookup()` trả về Dynamic Stub Proxy (`Proxy.isProxyClass == true`) | PASS (`jdk.proxy1.$Proxy0`) |
| TC02 | Gọi từ xa `sayHello("NhomLTM")` | PASS (Nhận phản hồi + đếm `Luot goi #1`) |
| TC03 | Gọi từ xa `calculate()` với 4 phép toán `+`, `-`, `*`, `/` | PASS (`20.0`, `11.0`, `42.0`, `5.0`) |
| TC04 | Truyền ngoại lệ `IllegalArgumentException` khi chia cho 0 qua RMI | PASS (Bắt đúng ngoại lệ phía Client) |
| TC05 | Gọi từ xa `reverseAndStats("Java RMI")` | PASS (`"IMR avaJ"`, 8 ký tự, 2 từ) |
| TC06 | Gọi từ xa `getServerInfo()` và kiểm tra bộ đếm trạng thái Server | PASS (`Tong luot goi RMI=8`) |

### 7.2. Minh chứng khởi động `rmiregistry` (`results/registry.log`)
```text
Thu muc chay (classpath): build\classes
Cong TCP: 1099
PID cua rmiregistry.exe: 15512
Trang thai kiem tra bang netstat -ano -p tcp | findstr :1099:
--------------------------------------------------
  Proto  Local Address          Foreign Address        State           PID
  TCP    0.0.0.0:1099           0.0.0.0:0              LISTENING       15512
```

### 7.3. Minh chứng thứ tự `Stub → Skeleton (RMI Runtime) → Server` (`results/client.log` & `results/server.log`)
Khi `RMIClient` tra cứu dịch vụ `"LTMRemoteService"` trên Registry:
- **Stub nhận được phía Client**:
  - `Runtime Class`: `jdk.proxy1.$Proxy0` (`Is Dynamic Proxy: true`)
  - `Stub Detail`: `Proxy[RemoteService, RemoteObjectInvocationHandler[UnicastRef [liveRef: [endpoint:[127.0.0.1:59220](remote), objID:...]]]]`
- **Thứ tự thực thi ghi nhận trên log thực tế**:
  1. **`[1. STUB]` (Client)**: Đóng gói (marshalling) lời gọi phương thức và tham số, gửi qua TCP/JRMP tới endpoint của Server.
  2. **`[2. SKELETON / RMI RUNTIME]` (Server JVM)**: Luồng `RMI TCP Connection(2)-127.0.0.1` của RMI Runtime (`UnicastServerRef` — thay thế vai trò Skeleton tĩnh từ Java 2+) tiếp nhận yêu cầu, giải gói (unmarshalling) tham số và điều phối vào đối tượng thực thi.
  3. **`[3. SERVER - RemoteServiceImpl]` (Server)**: Thực thi nghiệp vụ, ghi log thời gian xử lý và trả kết quả (hoặc ngoại lệ) ngược lại qua RMI Runtime → Stub → Client.

| Lượt gọi | Phương thức từ xa | Thời gian tại Server (ms) | Tổng RTT phía Client (ms) | Kết quả |
|---:|---|---:|---:|---|
| 1 | `sayHello("NhomLTM_DeLe")` | 39.632 | 53.000 | Thành công (`Luot goi #1`) |
| 2 | `calculate(25.5, 14.5, "+")` | 0.225 | 25.409 | `40.00` |
| 3 | `calculate(12.0, 8.0, "*")` | 0.178 | 1.971 | `96.00` |
| 4 | `reverseAndStats("Lap trinh mang Java RMI")` | 1.282 | 3.985 | `"IMR avaJ gnam hnirt paL"` (23 ký tự, 5 từ) |
| 5 | `calculate(10.0, 0.0, "/")` | 0.163 | 24.881 | Truyền `IllegalArgumentException` về Client |
| 6 | `getServerInfo()` | 0.613 | 3.554 | `Tong luot goi RMI=6` |

### 7.4. Nhận xét
1. **Minh bạch vị trí (Location Transparency)**: Phía `RMIClient` chỉ cần làm việc với interface `remote.RemoteService` nhận từ `registry.lookup()`, hoàn toàn không phải lập trình Socket TCP hay xử lý đóng gói byte thủ công.
2. **Xác thực kiến trúc Stub – Skeleton – Registry**:
   - **Registry** đóng vai trò môi giới tên dịch vụ trên cổng TCP `1099`, nhưng sau khi `lookup()` hoàn tất, lưu lượng gọi hàm chạy trực tiếp giữa **Stub** (Client) và cổng JRMP của **Server** (`127.0.0.1:59220`).
   - **Stub** là `Dynamic Proxy` sinh tự động, chứa `LiveRef` trỏ về đúng `endpoint` và `objID` của đối tượng trên Server.
   - **Skeleton** trong kiến trúc Java RMI cổ điển được đảm nhiệm hoàn toàn bởi **RMI Runtime (`UnicastServerRef`)** trong Java 17+, giữ nguyên luồng xử lý logic `Stub → Skeleton (RMI Runtime) → Server` mà không cần sinh file `*_Skel.class`.
3. **Truyền ngoại lệ qua mạng**: Khi `calculate(10.0, 0.0, "/")` ném `IllegalArgumentException` tại Server, RMI tự động tuần tự hóa ngoại lệ và ném lại đúng kiểu ngoại lệ đó tại Client.
