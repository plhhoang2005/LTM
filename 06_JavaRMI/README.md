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
1. `sayHello(String name)`: Chào hỏi từ xa, xác nhận gọi dịch vụ thành công.
2. `add(int a, int b)`: Tính tổng hai số nguyên trên Server (tương tự ví dụ Bài 10).

## 5. Cài đặt chương trình

- Tách biệt rõ ràng 3 package: `remote` (`RemoteService`), `server` (`RemoteServiceImpl`, `RMIServer`), `client` (`RMIClient`).
- `RMIServer` tự kết nối tới tiến trình `rmiregistry 1099` độc lập, hoặc tự tạo Registry nhúng (`LocateRegistry.createRegistry(1099)`) khi chạy trực tiếp trên NetBeans, sau đó đăng ký dịch vụ với tên `"MyService"`.
- `RMIClient` tra cứu `"MyService"`, in tên lớp Dynamic Stub (`jdk.proxy1.$Proxy0`) và hiển thị rõ thứ tự xử lý **`[1. Stub] → [2. Skeleton / RMI Runtime] → [3. Server]`**.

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
java -cp build\classes server.RMIServer

# Cửa sổ 3 (tại thư mục 06_JavaRMI): Chạy RMI Client
java -cp build\classes client.RMIClient
```

### Cách 2: Chạy nhanh trên Apache NetBeans IDE
1. Mở project `06_JavaRMI` trong NetBeans (**File → Open Project...**).
2. Chuột phải vào `src/server/RMIServer.java` → chọn **Run File** (`Shift + F6`).
3. Chuột phải vào `src/client/RMIClient.java` → chọn **Run File** (`Shift + F6`), nhập 2 số nguyên `a`, `b` và xem kết quả gọi từ xa.

## 7. Kết quả thực nghiệm và nhận xét

### 7.1. Kết quả kiểm thử tự động (`results/test_results.txt`)
Toàn bộ **3/3 kịch bản kiểm thử** đều đạt (`PASS`):
- `TC01`: `registry.lookup("MyService")` trả về Dynamic Stub `jdk.proxy1.$Proxy0` (`PASS`).
- `TC02`: Gọi từ xa `sayHello("NhomLTM")` thành công (`PASS`).
- `TC03`: Gọi từ xa `add(15, 25)` trả về `40` (`PASS`).

### 7.2. Minh chứng khởi động `rmiregistry` (`results/registry.log`)
```text
Thu muc chay (classpath): build\classes
Cong TCP: 1099
PID cua rmiregistry.exe: 15512
--------------------------------------------------
  Proto  Local Address          Foreign Address        State           PID
  TCP    0.0.0.0:1099           0.0.0.0:0              LISTENING       15512
```

### 7.3. Minh chứng thứ tự `Stub → Skeleton (RMI Runtime) → Server` (`results/client.log` & `results/server.log`)
```text
# Phía Client:
[REGISTRY] Lookup thanh cong dich vu "MyService"
[1. STUB ] Doi tuong nhan duoc la Dynamic Stub: jdk.proxy1.$Proxy0
Thu tu xu ly RMI: [1. Stub] -> [2. Skeleton / RMI Runtime] -> [3. Server]
[1. STUB ] Dang dong goi & gui loi goi: sayHello("NhomLTM")...
[KET QUA ] Xin chao NhomLTM! Phan hoi tu Java RMI Server.
[1. STUB ] Dang dong goi & gui loi goi: add(15, 25)...
[KET QUA ] 15 + 25 = 40

# Phía Server:
[REGISTRY] Da ket noi toi rmiregistry doc lap tai cong 1099
[READY ] RMI Server da dang ky "MyService" thanh cong!
[2. SKELETON / RMI Runtime] Nhan yeu cau sayHello() -> giai goi tham so & chuyen den Server
[3. SERVER - RemoteServiceImpl] Thuc thi sayHello("NhomLTM") -> Tra ve Stub
[2. SKELETON / RMI Runtime] Nhan yeu cau add() -> giai goi tham so & chuyen den Server
[3. SERVER - RemoteServiceImpl] Thuc thi add(15, 25) = 40 -> Tra ve Stub
```

### 7.4. Nhận xét
1. **Minh bạch vị trí**: Client gọi `stub.sayHello(...)` và `stub.add(a, b)` như gọi hàm cục bộ mà không cần lập trình Socket TCP thủ công.
2. **Đúng kiến trúc Stub – Skeleton – Registry**: Registry môi giới tên `"MyService"` trên cổng `1099`; Client nhận Dynamic Stub (`jdk.proxy1.$Proxy0`); phía Server, RMI Runtime (`UnicastServerRef`) đảm nhiệm vai trò Skeleton hiện đại để giải gói và điều phối vào `RemoteServiceImpl`.
