# Bài 2 — Kỹ thuật luồng đệm (`02_BufferedStream`)

Minh họa ngắn gọn cách dùng bộ đệm RAM (`8 KB` mặc định) để giảm số lần gọi I/O xuống hệ điều hành:
- **Buffered Byte Stream** (`BufferedInputStream` / `BufferedOutputStream`): so sánh tốc độ copy tệp `512 KB` từng byte giữa không đệm và có đệm.
- **Buffered Character Stream** (`BufferedReader` / `BufferedWriter`): đọc từng dòng văn bản bằng `readLine()` và ghi bằng `newLine()`.

## Cấu trúc thư mục

```text
02_BufferedStream/
├── build.xml
├── manifest.mf
├── nbproject/
└── src/
    └── buffered/
        ├── BufferedByteDemo.java       # So sánh tốc độ copy tệp 512 KB không đệm vs có đệm 8 KB
        └── BufferedCharacterDemo.java  # Ghi 5 dòng UTF-8, đọc readLine() và đánh số dòng
```

## Cách chạy

### Trên Apache NetBeans
- Mở project `02_BufferedStream`.
- Chuột phải vào `BufferedByteDemo.java` hoặc `BufferedCharacterDemo.java` → chọn **Run File** (`Shift + F6`).
- Hoặc bấm **`F6` (Run Project)** để chạy mặc định `buffered.BufferedByteDemo`.

### Bằng dòng lệnh (CLI)
```powershell
cd 02_BufferedStream
javac --release 17 -encoding UTF-8 -d build\classes src\buffered\*.java
java "-Dfile.encoding=UTF-8" -cp build\classes buffered.BufferedByteDemo
java "-Dfile.encoding=UTF-8" -cp build\classes buffered.BufferedCharacterDemo
```

## Kết quả mẫu
- `BufferedByteDemo` (tệp `512 KB` / `524288 bytes`):
  - Không đệm (`FileInputStream`/`FileOutputStream`): `1453.315 ms`
  - Có đệm (`Buffered 8 KB`): `18.875 ms` (**nhanh hơn ~77.00x**)
- `BufferedCharacterDemo`: đọc 5 dòng tiếng Việt UTF-8 và ghi bản đánh số ra `build\notes_numbered.txt`.
