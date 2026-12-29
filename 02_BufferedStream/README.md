# Bài 2 — Kỹ thuật luồng đệm (`02_BufferedStream`)

So sánh tốc độ sao chép tệp nhị phân lớn (mặc định `8 MiB`, hỗ trợ truyền tham số `32 MiB`) đọc từng byte giữa không có `BufferedInputStream` và có `BufferedInputStream` (`8 KiB`):
- **`buffered.UnbufferedCopy`**: chương trình độc lập sao chép bằng `FileInputStream.read()` từng byte (đầu ra dùng `BufferedOutputStream` 8 KiB).
- **`buffered.BufferedCopy`**: chương trình độc lập sao chép bằng `BufferedInputStream(8192).read()` từng byte (đầu ra dùng `BufferedOutputStream` 8 KiB).
- **`buffered.Main`**: sinh `data/source.bin`, kiểm tra `Files.mismatch()`, đo 3 lượt luân phiên sau 1 lượt làm nóng, in **biểu đồ tốc độ I/O trên console**, xuất `results/benchmark.csv` và `results/io-throughput.png`.
- **`buffered.ChartGenerator`**: vẽ biểu đồ cột PNG tiếng Việt bằng Java 2D.

## Cấu trúc thư mục

```text
02_BufferedStream/
├── build.xml
├── manifest.mf
├── nbproject/
└── src/
    └── buffered/
        ├── Main.java                 # (Chính) Điều phối benchmark 8/32 MiB, in biểu đồ console & xuất CSV/PNG
        ├── UnbufferedCopy.java       # Sao chép độc lập không dùng BufferedInputStream
        ├── BufferedCopy.java         # Sao chép độc lập có dùng BufferedInputStream (8 KiB)
        ├── ChartGenerator.java       # Vẽ biểu đồ PNG thông lượng I/O (MiB/s)
        ├── BufferedByteDemo.java     # Demo phụ 512 KB
        └── BufferedCharacterDemo.java # Demo phụ đọc/ghi từng dòng UTF-8
```

## Cách chạy

### Trên Apache NetBeans
- Mở project `02_BufferedStream`.
- Bấm **`F6` (Run Project)** để chạy `buffered.Main` (`8 MiB`), hoặc cấu hình Arguments = `32` để đo `32 MiB`.
- Có thể chuột phải vào `UnbufferedCopy.java` hoặc `BufferedCopy.java` → **Run File** (`Shift + F6`) sau khi `Main` đã tạo `data/source.bin`.

### Bằng dòng lệnh (CLI)
```powershell
cd 02_BufferedStream
javac --release 17 -encoding UTF-8 -d build\classes src\buffered\*.java
java "-Dfile.encoding=UTF-8" -cp build\classes buffered.Main 8
java "-Dfile.encoding=UTF-8" -cp build\classes buffered.Main 32
```
