# Bài 1 — Byte Stream & Character Stream (`01_ByteCharacterStream`)

Minh họa ngắn gọn hai nhóm luồng cơ bản trong `java.io`:
- **Byte Stream** (`FileInputStream` / `FileOutputStream`): xử lý dữ liệu nhị phân theo từng byte (`8-bit`).
- **Character Stream** (`InputStreamReader` / `OutputStreamWriter` với `UTF-8`): xử lý văn bản Unicode / tiếng Việt có dấu.

## Cấu trúc thư mục

```text
01_ByteCharacterStream/
├── build.xml
├── manifest.mf
├── nbproject/
└── src/
    └── stream/
        ├── ByteStreamDemo.java       # Ghi và copy tệp nhị phân 256 bytes bằng FileInputStream/FileOutputStream
        └── CharacterStreamDemo.java  # Ghi, copy và đọc văn bản tiếng Việt UTF-8 bằng InputStreamReader/OutputStreamWriter
```

## Cách chạy

### Trên Apache NetBeans
- Mở project `01_ByteCharacterStream`.
- Chuột phải vào `ByteStreamDemo.java` hoặc `CharacterStreamDemo.java` → chọn **Run File** (`Shift + F6`).
- Hoặc bấm **`F6` (Run Project)** để chạy mặc định `stream.ByteStreamDemo`.

### Bằng dòng lệnh (CLI)
```powershell
cd 01_ByteCharacterStream
javac --release 17 -encoding UTF-8 -d build\classes src\stream\*.java
java "-Dfile.encoding=UTF-8" -cp build\classes stream.ByteStreamDemo
java "-Dfile.encoding=UTF-8" -cp build\classes stream.CharacterStreamDemo
```

## Kết quả mẫu
- `ByteStreamDemo`: sao chép `build\sample.bin` → `build\sample_copy.bin` (`256 bytes`, khớp 100%).
- `CharacterStreamDemo`: ghi/copy/đọc `build\text_utf8.txt` → `build\text_utf8_copy.txt` (`113` ký tự UTF-8, khớp 100%).
