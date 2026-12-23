# CHƯƠNG 2. KỸ THUẬT LUỒNG ĐỆM (`02_BufferedStream`)

## 1. Cơ sở lý thuyết

Khi sử dụng trực tiếp các luồng không có bộ đệm (**Unbuffered Stream**) như `FileInputStream`/`FileOutputStream` hoặc `InputStreamReader`/`OutputStreamWriter` theo từng byte/ký tự, mỗi lời gọi `read()` hoặc `write()` có thể kích hoạt một **lời gọi hệ thống (system call)** xuống hệ điều hành và thiết bị lưu trữ, gây chi phí chuyển ngữ cảnh (context switch) rất lớn.

**Luồng đệm (Buffered Stream)** áp dụng mẫu thiết kế **Decorator** để bọc ngoài luồng cơ sở và cung cấp một vùng nhớ đệm (**buffer**) trên RAM (mặc định **`8192 bytes` / `8 KB`** trong JDK):
- **Khi đọc (`BufferedInputStream` / `BufferedReader`)**: Đọc một lần cả khối dữ liệu lớn từ đĩa vào RAM buffer; các lệnh `read()` kế tiếp lấy dữ liệu trực tiếp từ RAM cho tới khi bộ đệm cạn.
- **Khi ghi (`BufferedOutputStream` / `BufferedWriter`)**: Gom nhiều lần `write()` vào RAM buffer; chỉ ghi xuống đĩa khi bộ đệm đầy, khi gọi **`flush()`** tường minh hoặc khi **`close()`** luồng.

## 2. Nguyên lý hoạt động

```text
Unbuffered:
  [Chương trình Java] --- read()/write() (1 byte) ---> [OS Kernel / Syscall] ---> [Đĩa]
                             (524.288 lần cho 512 KB)

Buffered (RAM buffer 8 KB):
  [Chương trình Java] --- read()/write() ---> [RAM Buffer 8 KB] --- (64 lần) ---> [Đĩa]
                                                flush() / đầy
```

- **Giảm số lượng system call**: Với tệp `512 KB` (`524.288 bytes`), dùng bộ đệm `8 KB` giảm số lần tương tác I/O vật lý từ ~`524.288` xuống chỉ còn **`64` lần**.
- **Cơ chế `flush()`**: Dữ liệu nhỏ hơn kích thước buffer vẫn nằm trong RAM cho tới khi `flush()` (hoặc `close()`) được gọi — rất quan trọng trong giao tiếp mạng để đảm bảo thông điệp đi ngay.
- **Cơ chế `mark(readlimit)` và `reset()`**: `BufferedInputStream` hỗ trợ đánh dấu vị trí hiện tại trong bộ đệm và tua lại để đọc lại đoạn header mà không cần mở lại tệp.

## 3. Các lớp và phương thức liên quan

- **`java.io.BufferedInputStream`**:
  - `new BufferedInputStream(InputStream in, int size)`: Bọc luồng byte đầu vào với kích thước đệm `size`.
  - `markSupported()`, `mark(int readlimit)`, `reset()`: Đánh dấu và quay lại vị trí cũ trong bộ đệm.
- **`java.io.BufferedOutputStream`**:
  - `new BufferedOutputStream(OutputStream out, int size)`: Bọc luồng byte đầu ra với kích thước đệm `size`.
  - `flush()`: Đẩy toàn bộ dữ liệu đang chờ trong RAM buffer xuống luồng đích.
- **`java.io.BufferedReader`**:
  - `new BufferedReader(Reader in, int sz)`: Bọc luồng đọc ký tự.
  - `readLine()`: Đọc trọn một dòng văn bản (tự xử lý `\n`, `\r\n`), trả về `null` khi hết tệp.
- **`java.io.BufferedWriter`**:
  - `new BufferedWriter(Writer out, int sz)`: Bọc luồng ghi ký tự.
  - `newLine()`: Ghi ký tự xuống dòng tương thích hệ điều hành hiện tại.

## 4. Phân tích, thiết kế chương trình

Cấu trúc dự án Apache NetBeans (`02_BufferedStream`):

```text
02_BufferedStream/
├── nbproject/                         # Cấu hình Apache NetBeans (Java with Ant)
├── build.xml                          # Kịch bản build Apache Ant
├── manifest.mf
├── src/
│   ├── buffered/
│   │   ├── BufferedByteService.java   # Benchmark Unbuffered vs Buffered, khảo sát buffer, flush(), mark()/reset()
│   │   └── BufferedTextService.java   # Benchmark BufferedReader/Writer, tạo & lọc file log UTF-8
│   └── app/
│       └── BufferedStreamApp.java     # Menu Console tương tác & chế độ benchmark tự động (--auto)
├── test/
│   └── BufferedStreamTest.java        # Kiểm thử tự động 7 kịch bản (không cần thư viện ngoài)
└── results/
    ├── benchmark_report.txt           # Báo cáo bảng số liệu benchmark thực tế
    ├── demo_output.log                # Log thực nghiệm đầy đủ (kèm lọc log, flush, mark/reset)
    └── test_results.txt               # Kết quả kiểm thử tự động (7/7 PASS)
```

## 5. Cài đặt chương trình

- **`buffered.BufferedByteService`**:
  - `generateBinaryFile(Path, int)`: Tạo tệp nhị phân dữ liệu tất định bằng `BufferedOutputStream`.
  - `copyUnbufferedByteByByte(Path, Path)`, `copyBufferedByteByByte(Path, Path, int)`, `copyBufferedWithArray(Path, Path, int, int)`: Đo thời gian (`ms`), thông lượng (`MB/s`) và kiểm chứng toàn vẹn byte-by-byte.
  - `demonstrateFlushBehavior(Path, byte[])`: Kiểm tra `Files.size(file)` trước và sau `bos.flush()`.
  - `demonstrateMarkAndReset(Path, int)`: Đọc 2 lần cùng đoạn byte đầu nhờ `mark()`/`reset()`.
- **`buffered.BufferedTextService`**:
  - `generateSampleLogFile(Path, int)`: Sinh tệp log tiếng Việt UTF-8 gồm các mức `INFO`, `WARN`, `ERROR`.
  - `copyUnbufferedCharByChar(Path, Path)` vs `copyBufferedLineByLine(Path, Path, int)`: So sánh hiệu năng đọc/ghi văn bản.
  - `filterLinesByKeyword(Path, Path, String)`: Lọc các dòng log theo từ khóa và đánh dấu số dòng gốc.
- **`app.BufferedStreamApp`**:
  - Dữ liệu benchmark tạm được lưu trong `build/demo_data/` (bị `.gitignore` loại bỏ khi commit).
  - Hỗ trợ `--auto` (xuất `results/benchmark_report.txt` & `results/demo_output.log`) và menu Console tương tác `[1]..[5]`.

## 6. Hướng dẫn thực thi và demo

### Cách 1: Chạy trực tiếp trên Apache NetBeans IDE
1. Mở project `02_BufferedStream` trong NetBeans (**File → Open Project...**).
2. Chuột phải vào `src/app/BufferedStreamApp.java` → chọn **Run File** (`Shift + F6`).
3. Chọn các mục từ `1` đến `5` trên menu Console (chọn `5` để chạy toàn bộ benchmark và xuất báo cáo).
4. Để chạy kiểm thử tự động: chuột phải vào `test/BufferedStreamTest.java` → chọn **Run File** (`Shift + F6`).

### Cách 2: Chạy qua dòng lệnh (PowerShell / CLI)
```powershell
cd 02_BufferedStream
New-Item -ItemType Directory -Force build\classes, build\test\classes | Out-Null

# Biên dịch mã nguồn và kiểm thử (tương thích Java 17+)
javac --release 17 -encoding UTF-8 -d build\classes src\buffered\*.java src\app\*.java
javac --release 17 -encoding UTF-8 -cp build\classes -d build\test\classes test\BufferedStreamTest.java

# Chạy toàn bộ benchmark & demo tự động
java "-Dfile.encoding=UTF-8" -cp build\classes app.BufferedStreamApp --auto

# Chạy bộ kiểm thử tự động 7 test cases
java "-Dfile.encoding=UTF-8" -cp "build\classes;build\test\classes" BufferedStreamTest
```

## 7. Kết quả thực nghiệm và nhận xét

### 7.1. Kết quả kiểm thử tự động (`results/test_results.txt`)
Toàn bộ **7/7 kịch bản kiểm thử** đều đạt (`PASS`):

| Mã TC | Kịch bản kiểm thử | Kết quả |
|---|---|---|
| TC01 | Unbuffered & Buffered copy tệp `256 KB` giống hệt nhau | PASS (`262144 B`, `Identical=true`) |
| TC02 | Buffered `8 KB` nhanh hơn Unbuffered (> 5x) | PASS (`757.71 ms` → `10.86 ms`, **Speedup `69.79x`**) |
| TC03 | Các kích thước buffer `1 KB`, `8 KB`, `64 KB` toàn vẹn 100% | PASS (`9.84 ms`, `10.86 ms`, `9.95 ms`) |
| TC04 | `BufferedInputStream.mark()` & `reset()` hoạt động chính xác | PASS (`markSupported=true`, `matched=true`) |
| TC05 | `BufferedOutputStream.flush()` đẩy dữ liệu từ RAM xuống đĩa | PASS (`Before=0 B`, `After=49 B`, `Expected=49 B`) |
| TC06 | `BufferedReader`/`BufferedWriter` sao chép `2000` dòng UTF-8 | PASS (`2000/2000` dòng, `15.537 ms`) |
| TC07 | Lọc log `ERROR` bằng `BufferedReader`/`BufferedWriter` | PASS (`200/2000` dòng khớp, `10.202 ms`) |

### 7.2. Bảng số liệu Benchmark thực tế (`results/benchmark_report.txt`)

**A. Benchmark Byte Stream — tệp nhị phân `512 KB`:**

| Phương pháp | Thời gian (ms) | Tốc độ (MB/s) | Speedup | Kiểm chứng |
|---|---:|---:|---:|:---:|
| `Unbuffered (byte-by-byte)` | 1448.009 | 0.35 | 1.00x | OK |
| `Buffered 8 KB (byte-by-byte)` | 20.439 | 24.46 | **70.85x** | OK |
| `Buffered 8 KB + byte[8192]` | 1.299 | 384.97 | **1114.88x** | OK |

**B. Khảo sát kích thước Buffer — tệp nhị phân `5 MB`:**

| Cấu hình Buffer (byte-by-byte) | Thời gian (ms) | Tốc độ (MB/s) | So với 1 KB | Kiểm chứng |
|---|---:|---:|---:|:---:|
| `Buffered 1 KB` | 181.965 | 27.48 | 1.00x | OK |
| `Buffered 4 KB` | 103.774 | 48.18 | 1.75x | OK |
| `Buffered 8 KB` | 99.237 | 50.38 | 1.83x | OK |
| `Buffered 64 KB` | 95.004 | 52.63 | 1.92x | OK |

**C. Benchmark Character Stream — `10.000` dòng log tiếng Việt UTF-8 (`1.126.894 bytes`):**

| Phương pháp | Thời gian (ms) | Tốc độ (MB/s) | Speedup | Kiểm chứng |
|---|---:|---:|---:|:---:|
| `Unbuffered Reader/Writer (char-by-char)` | 113.044 | 9.51 | 1.00x | OK |
| `BufferedReader/Writer 8 KB (readLine)` | 21.708 | 49.51 | **5.21x** | OK |

**D. Kết quả demo `flush()`, `mark()/reset()` và lọc log:**
- **Lọc từ khóa `'ERROR'`**: Trích xuất chính xác `1000 / 10000` dòng trong **`23.812 ms`**.
- **Demo `flush()`**: Trước `flush()` tệp trên đĩa là **`0 bytes`** (dữ liệu nằm trong RAM buffer); sau `flush()` đạt đúng **`56 bytes`**.
- **Demo `mark()/reset()`** (12 bytes đầu): `markSupported() = true`, cả hai lần đọc đều trả về `44 75 20 6C 69 65 75 20 64 75 6F 63`.

### 7.3. Nhận xét
1. **Tăng tốc vượt trội nhờ giảm syscall**: Chỉ riêng việc bọc `BufferedInputStream`/`BufferedOutputStream` (`8 KB`) quanh vòng lặp đọc/ghi từng byte đã giúp tăng tốc **70.85x** (`1448 ms` → `20.4 ms`); khi kết hợp thêm mảng `byte[8192]`, thông lượng đạt **384.97 MB/s** (**1114.88x** so với unbuffered).
2. **Điểm cân bằng kích thước buffer**: Tăng buffer từ `1 KB` lên `8 KB` cải thiện rất mạnh (**1.83x**), nhưng từ `8 KB` lên `64 KB` mức tăng bắt đầu bão hòa (**1.92x** so với `1 KB`). Do đó buffer mặc định `8 KB` – `16 KB` là lựa chọn tối ưu giữa tốc độ và bộ nhớ RAM.
3. **Vai trò của `flush()`**: Khi dùng luồng đệm cho socket hoặc ghi log thời gian thực, cần gọi `flush()` đúng thời điểm để tránh dữ liệu bị giữ lại trong RAM buffer.
