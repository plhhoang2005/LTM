# CHƯƠNG 1. BYTE STREAM VÀ CHARACTER STREAM (`01_ByteCharacterStream`)

## 1. Cơ sở lý thuyết

Trong gói `java.io`, Java chia hệ thống luồng nhập/xuất (I/O Stream) thành hai nhánh chính dựa trên đơn vị dữ liệu truyền tải:

- **Byte Stream (`InputStream` / `OutputStream`)**: Đọc/ghi dữ liệu thô theo từng **byte (8-bit, `0x00..0xFF`)**. Phù hợp với dữ liệu nhị phân như hình ảnh, âm thanh, video, tệp nén, gói tin mạng hoặc bản ghi kiểu nguyên thủy (`DataInputStream` / `DataOutputStream`).
- **Character Stream (`Reader` / `Writer`)**: Đọc/ghi dữ liệu văn bản theo từng **ký tự Unicode (16-bit `char`)** thông qua bộ giải mã/mã hóa bảng mã (`Charset` như UTF-8, UTF-16BE). Phù hợp với văn bản đa ngôn ngữ (tiếng Việt có dấu, ký hiệu đặc biệt).

So sánh nhanh Byte Stream và Character Stream:

| Tiêu chí | Byte Stream (`InputStream`/`OutputStream`) | Character Stream (`Reader`/`Writer`) |
|---|---|---|
| Đơn vị xử lý | Byte (`8-bit`, `0..255`) | Ký tự Unicode (`16-bit char`) |
| Lớp trừu tượng gốc | `java.io.InputStream`, `java.io.OutputStream` | `java.io.Reader`, `java.io.Writer` |
| Xử lý bảng mã (`Charset`) | Không tự động mã hóa/giải mã | Tự động chuyển đổi byte ↔ ký tự theo `Charset` |
| Dữ liệu phù hợp | Tệp nhị phân (ảnh, `.bin`, `.zip`), kiểu nguyên thủy | Tệp văn bản (`.txt`, `.csv`, `.json`, `.log`) UTF-8 |
| Rủi ro nếu dùng sai | Đọc văn bản UTF-8 rồi ép `(char) b` gây lỗi **mojibake** | Sao chép nhị phân qua UTF-8 biến byte lỗi thành `U+FFFD` (`EF BF BD`), làm hỏng tệp |

## 2. Nguyên lý hoạt động

```text
+-----------------------+    8-bit raw byte (0x00..0xFF)    +-------------------------+
|    Tệp nhị phân       | <-------------------------------> |   FileInputStream /     |
|  (LTM1 + 0x00..0xFF)  |                                   |   FileOutputStream      |
+-----------------------+                                   +-------------------------+

+-----------------------+   bytes   +---------------------+  16-bit char  +-----------+
|  Tệp văn bản UTF-8    | <-------> |  InputStreamReader  | <-----------> | Chương    |
| ("Xin chào Việt Nam") |           | OutputStreamWriter  |  (Charset)    | trình Java|
+-----------------------+           +---------------------+               +-----------+
```

1. **Byte Stream** truyền thẳng từng byte từ tệp vào chương trình mà không qua bước giải mã, đảm bảo tệp nhị phân đích có mã băm **SHA-256** trùng khớp 100% với tệp gốc.
2. **Character Stream** (`InputStreamReader` / `OutputStreamWriter`) đóng vai trò cầu nối giữa luồng byte và ký tự, tự động giải mã chuỗi byte nhiều byte của UTF-8 (ví dụ `C3 A0` → `à`, `E1 BB 87` → `ệ`) thành ký tự Unicode chuẩn xác và hỗ trợ chuyển đổi qua lại giữa các bảng mã (`UTF-8` ↔ `UTF-16BE`).
3. **Data Stream** (`DataOutputStream` / `DataInputStream`) bọc ngoài luồng byte để tuần tự hóa trực tiếp các kiểu nguyên thủy Java (`int` 4 byte, `double` 8 byte, `boolean` 1 byte, chuỗi modified UTF-8).

## 3. Các lớp và phương thức liên quan

- **`java.io.FileInputStream` / `java.io.FileOutputStream`**:
  - `read()`: Đọc 1 byte (`0..255`), trả về `-1` khi hết tệp.
  - `read(byte[] b)`: Đọc tối đa `b.length` byte vào mảng đệm.
  - `write(int b)` / `write(byte[] b, int off, int len)`: Ghi 1 byte hoặc một đoạn mảng byte.
- **`java.io.DataInputStream` / `java.io.DataOutputStream`**:
  - `writeInt(int)` / `readInt()`, `writeDouble(double)` / `readDouble()`, `writeBoolean(boolean)` / `readBoolean()`, `writeUTF(String)` / `readUTF()`.
- **`java.io.InputStreamReader` / `java.io.OutputStreamWriter`**:
  - `new InputStreamReader(InputStream in, Charset cs)`: Tạo luồng đọc ký tự theo bảng mã chỉ định.
  - `new OutputStreamWriter(OutputStream out, Charset cs)`: Tạo luồng ghi ký tự theo bảng mã chỉ định.
- **`java.nio.charset.StandardCharsets`**: Hằng số bảng mã chuẩn (`UTF_8`, `UTF_16BE`).
- **`java.security.MessageDigest`**: Tính mã băm `SHA-256` để kiểm chứng tính toàn vẹn nhị phân.

## 4. Phân tích, thiết kế chương trình

Cấu trúc dự án Apache NetBeans (`01_ByteCharacterStream`):

```text
01_ByteCharacterStream/
├── nbproject/                         # Cấu hình Apache NetBeans (Java with Ant)
├── build.xml                          # Kịch bản build Apache Ant
├── manifest.mf
├── src/
│   ├── bytestream/
│   │   └── ByteStreamService.java     # Xử lý nhị phân, Hex Dump, DataStream, SHA-256, demo mojibake
│   ├── charstream/
│   │   └── CharacterStreamService.java# Xử lý văn bản UTF-8, thống kê, chuyển đổi mã hóa, demo hỏng nhị phân
│   └── app/
│       └── ByteCharacterStreamApp.java# Menu Console tương tác & chế độ chạy tự động (--auto)
├── test/
│   └── ByteCharacterStreamTest.java   # Kiểm thử tự động 7 kịch bản (không cần thư viện ngoài)
└── results/
    ├── demo_output.log                # Log thực nghiệm đầy đủ của chương trình demo
    └── test_results.txt               # Kết quả kiểm thử tự động (7/7 PASS)
```

## 5. Cài đặt chương trình

- **`bytestream.ByteStreamService`**:
  - `createSampleBinaryFile(Path, int)`: Tạo tệp nhị phân có header `LTM1` kèm đủ dãy giá trị `0x00..0xFF` lặp lại.
  - `copyFileByteByByte(Path, Path)` và `copyFileWithBuffer(Path, Path, int)`: Sao chép tệp, đo thời gian bằng `System.nanoTime()` và kiểm chứng SHA-256 nguồn/đích.
  - `readHexPreview(Path, int)`: Định dạng bảng Hex Dump (offset + 16 hex bytes + ASCII).
  - `writePrimitives(Path, PrimitiveRecord)` / `readPrimitives(Path)`: Ghi/đọc bản ghi sinh viên (`int`, `double`, `boolean`, `UTF`).
  - `readCorruptedUtf8AsRawBytes(Path)`: Minh họa lỗi **mojibake** khi ép kiểu `(char) b`.
- **`charstream.CharacterStreamService`**:
  - `writeTextFile(Path, String, Charset)` / `readTextFile(Path, Charset)`: Ghi/đọc văn bản Unicode bằng `OutputStreamWriter` / `InputStreamReader`.
  - `copyTextFile(Path, Path, Charset, Charset)`: Chuyển đổi bảng mã (`UTF-8` ↔ `UTF-16BE`).
  - `analyzeTextFile(Path, Charset)`: Đếm ký tự, số từ, số dòng và kích thước byte UTF-8.
  - `copyBinaryWronglyWithCharStream(Path, Path)`: Minh họa hỏng tệp nhị phân khi copy qua UTF-8.
- **`app.ByteCharacterStreamApp`**:
  - Lưu dữ liệu tạm trong `build/demo_data/` (được `.gitignore` bỏ qua).
  - Hỗ trợ tham số `--auto` để chạy toàn bộ 4 kịch bản và ghi log ra `results/demo_output.log`, hoặc chạy menu tương tác `[1]..[5]`.

## 6. Hướng dẫn thực thi và demo

### Cách 1: Chạy trực tiếp trên Apache NetBeans IDE
1. Mở project `01_ByteCharacterStream` trong NetBeans (**File → Open Project...**).
2. Chuột phải vào `src/app/ByteCharacterStreamApp.java` → chọn **Run File** (`Shift + F6`).
3. Chọn các chức năng từ `1` đến `5` trên menu Console (hoặc `5` để chạy toàn bộ và xuất `results/demo_output.log`).
4. Để chạy kiểm thử tự động: chuột phải vào `test/ByteCharacterStreamTest.java` → chọn **Run File** (`Shift + F6`).

### Cách 2: Chạy qua dòng lệnh (PowerShell / CLI)
```powershell
cd 01_ByteCharacterStream
New-Item -ItemType Directory -Force build\classes, build\test\classes | Out-Null

# Biên dịch mã nguồn và kiểm thử (tương thích Java 17+)
javac --release 17 -encoding UTF-8 -d build\classes src\bytestream\*.java src\charstream\*.java src\app\*.java
javac --release 17 -encoding UTF-8 -cp build\classes -d build\test\classes test\ByteCharacterStreamTest.java

# Chạy demo tự động toàn bộ 4 kịch bản
java "-Dfile.encoding=UTF-8" -cp build\classes app.ByteCharacterStreamApp --auto

# Chạy bộ kiểm thử tự động 7 test cases
java "-Dfile.encoding=UTF-8" -cp "build\classes;build\test\classes" ByteCharacterStreamTest
```

## 7. Kết quả thực nghiệm và nhận xét

### 7.1. Kết quả kiểm thử tự động (`results/test_results.txt`)
Toàn bộ **7/7 kịch bản kiểm thử** đều đạt (`PASS`):

| Mã TC | Kịch bản kiểm thử | Kết quả |
|---|---|---|
| TC01 | Byte Stream copy từng byte tệp nhị phân 16 KB (`0x00..0xFF`) | PASS (`16384 B`, `59.423 ms`, SHA-256 `9d11628e78d9...`) |
| TC02 | Byte Stream copy theo mảng `byte[4096]` tệp 16 KB | PASS (`16384 B`, `0.468 ms`, SHA-256 `9d11628e78d9...`) |
| TC03 | Character Stream UTF-8 ghi/đọc tiếng Việt & ký tự Unicode | PASS (`69` ký tự, `99` bytes khớp 100%) |
| TC04 | Chuyển đổi bảng mã `UTF-8 → UTF-16BE → UTF-8` | PASS (`99 B → 138 B → 99 B`, nguyên vẹn) |
| TC05 | Minh họa lỗi mojibake khi đọc UTF-8 bằng `(char) b` | PASS (`RawLen=99 != CharLen=69`) |
| TC06 | Minh họa hỏng tệp nhị phân khi copy bằng Character Stream UTF-8 | PASS (`16384 B` → `32760 B`, sai khác SHA-256) |
| TC07 | `DataOutputStream` / `DataInputStream` ghi & đọc kiểu nguyên thủy | PASS (`studentId=22110099, gpa=3.95, active=true, 'Trần Thị Ngọc Ánh'`) |

### 7.2. Kết quả chạy thực nghiệm (`results/demo_output.log`)

| Kịch bản | Kết quả đo thực tế |
|---|---|
| Copy nhị phân 64 KB (`byte-by-byte`) | `191.382 ms` \| SHA-256 khớp (`4266210b...`) |
| Copy nhị phân 64 KB (`byte[4096]`) | `0.879 ms` \| SHA-256 khớp (**nhanh hơn 217.65x**) |
| Văn bản tiếng Việt (4 dòng, 275 ký tự, 57 từ) | `UTF-8 = 336 B` → `UTF-16BE = 550 B` → `UTF-8 = 336 B` (nguyên vẹn 100%) |
| `DataOutputStream` bản ghi sinh viên | `34 bytes` (`4 int + 8 double + 1 boolean + modified UTF-8`) |
| Đọc `"Xin chào Việt Nam!"` bằng Byte Stream ép `(char) b` | Ra `"Xin chÃ o Viá»‡t Nam!"` (lỗi **mojibake**) |
| Copy tệp nhị phân `1024 B` bằng Character Stream UTF-8 | Phình lên **`2040 bytes`**, SHA-256 sai khác hoàn toàn (`c4e247d2...` → `a8818f3b...`) |

### 7.3. Nhận xét
1. **Đúng luồng đúng dữ liệu**: Luôn dùng **Byte Stream** cho tệp nhị phân và dữ liệu mạng thô; luôn dùng **Character Stream** kèm `Charset` tường minh (ưu tiên `StandardCharsets.UTF_8`) cho dữ liệu văn bản để tránh phụ thuộc bảng mã mặc định của hệ điều hành.
2. **Hiệu năng mảng đệm `byte[]`**: Ngay cả khi chỉ dùng `FileInputStream`/`FileOutputStream`, việc gom nhóm thành mảng `byte[4096]` đã nhanh hơn **217.65 lần** so với đọc/ghi từng byte do giảm mạnh số lần gọi hệ thống (`syscall`).
3. **Tính toàn vẹn khi chuyển mã**: `InputStreamReader` và `OutputStreamWriter` giúp chuyển đổi giữa các bảng mã (`UTF-8` ↔ `UTF-16BE`) an toàn mà không mất dấu tiếng Việt, là nền tảng để tiếp cận **Buffered Stream** ở Module 02.
