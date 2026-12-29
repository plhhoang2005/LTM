# Bài 1 — Byte Stream & Character Stream (`01_ByteCharacterStream`)

Minh họa và đo hiệu năng hai nhóm luồng cơ bản trong `java.io` trên tệp UTF-8 lớn (`9.800.000` byte / `8.200.000` đơn vị mã `char`):
- **Byte Stream** (`FileInputStream` / `FileOutputStream`): đọc/ghi theo mảng `8.192` byte nhị phân.
- **Character Stream** (`FileReader` / `FileWriter` với `StandardCharsets.UTF_8`): đọc/ghi theo mảng `8.192` ký tự Unicode.

## Cấu trúc thư mục

```text
01_ByteCharacterStream/
├── build.xml
├── manifest.mf
├── nbproject/
└── src/
    └── stream/
        ├── Main.java                 # (Chính) Tạo data/input.txt (9,8 MB), kiểm tra khớp byte & đo 5 lượt luân phiên
        ├── ByteStreamDemo.java       # Demo phụ: sao chép tệp nhị phân nhỏ 256 bytes
        └── CharacterStreamDemo.java  # Demo phụ: đọc/ghi văn bản tiếng Việt UTF-8 bằng InputStreamReader/OutputStreamWriter
```

## Cách chạy

### Trên Apache NetBeans
- Mở project `01_ByteCharacterStream`.
- Bấm **`F6` (Run Project)** để chạy mặc định `stream.Main` (hoặc chuột phải vào `Main.java` → **Run File** `Shift + F6`).

### Bằng dòng lệnh (CLI)
```powershell
cd 01_ByteCharacterStream
javac --release 17 -encoding UTF-8 -d build\classes src\stream\*.java
java "-Dfile.encoding=UTF-8" -cp build\classes stream.Main
```
