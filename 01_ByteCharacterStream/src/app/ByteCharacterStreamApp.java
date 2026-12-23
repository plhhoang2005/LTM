package app;

import bytestream.ByteStreamService;
import bytestream.ByteStreamService.CopyReport;
import bytestream.ByteStreamService.PrimitiveRecord;
import charstream.CharacterStreamService;
import charstream.CharacterStreamService.TextStats;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Scanner;

/**
 * Module 01 - Byte Stream & Character Stream.
 * Chuong trinh demo Console ho tro che do Menu tuong tac va che do tu dong (--auto).
 */
public class ByteCharacterStreamApp {

    private static final Path WORK_DIR = Paths.get("build", "demo_data");
    private static final Path LOG_PATH = Paths.get("results", "demo_output.log");
    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final String SAMPLE_VIETNAMESE_TEXT =
            "Xin chào Lập trình mạng (Java I/O Streams)!\n"
            + "Dòng 2: Tiếng Việt có dấu: ă, â, đ, ê, ô, ơ, ư — ĐH Công nghệ.\n"
            + "Dòng 3: Byte Stream phù hợp dữ liệu nhị phân; Character Stream phù hợp Unicode UTF-8.\n"
            + "Dòng 4: Kiểm chứng chuyển đổi bảng mã UTF-8 → UTF-16BE → UTF-8 (100% nguyên vẹn).\n";

    private final BufferedWriter logWriter;

    public ByteCharacterStreamApp(Path logPath) throws IOException {
        Files.createDirectories(WORK_DIR);
        if (logPath != null && logPath.getParent() != null) {
            Files.createDirectories(logPath.getParent());
        }
        this.logWriter = logPath == null ? null : Files.newBufferedWriter(
                logPath,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING
        );
    }

    private void log(String message) {
        System.out.println(message);
        if (logWriter != null) {
            try {
                logWriter.write(message);
                logWriter.newLine();
                logWriter.flush();
            } catch (IOException ignored) {
                // Bo qua loi ghi log neu dong stream
            }
        }
    }

    private void closeLog() {
        if (logWriter != null) {
            try {
                logWriter.close();
            } catch (IOException ignored) {
                // Bo qua khi dong
            }
        }
    }

    private void demoByteStream() throws IOException {
        log("");
        log("=== [1] DEMO BYTE STREAM (FileInputStream / FileOutputStream) ===");
        Path binSrc = WORK_DIR.resolve("sample_64kb.bin");
        Path binCopySingle = WORK_DIR.resolve("sample_copy_single.bin");
        Path binCopyChunk = WORK_DIR.resolve("sample_copy_chunk.bin");

        int fileSize = 64 * 1024;
        ByteStreamService.createSampleBinaryFile(binSrc, fileSize);
        log("Da tao tep nhi phan mau: " + binSrc + " (" + fileSize + " bytes, header 'LTM1' + 0x00..0xFF)");
        log("Hex Dump 64 byte dau tien:");
        log(ByteStreamService.readHexPreview(binSrc, 64).stripTrailing());

        CopyReport rSingle = ByteStreamService.copyFileByteByByte(binSrc, binCopySingle);
        CopyReport rChunk = ByteStreamService.copyFileWithBuffer(binSrc, binCopyChunk, 4096);

        log(String.format("Phuong phap 1: %s | Bytes=%d | Thoi gian=%.3f ms | SHA-256 khop=%s",
                rSingle.method, rSingle.totalBytes, rSingle.elapsedMs, rSingle.identical));
        log(String.format("Phuong phap 2: %s | Bytes=%d | Thoi gian=%.3f ms | SHA-256 khop=%s",
                rChunk.method, rChunk.totalBytes, rChunk.elapsedMs, rChunk.identical));
        log("SHA-256 goc : " + rSingle.sha256Source);
        log("SHA-256 dich: " + rChunk.sha256Dest);
        if (rChunk.elapsedMs > 0) {
            log(String.format("Tang toc nho mang byte[4096] so voi tung byte: %.2fx",
                    rSingle.elapsedMs / rChunk.elapsedMs));
        }
    }

    private void demoCharacterStream() throws IOException {
        log("");
        log("=== [2] DEMO CHARACTER STREAM (InputStreamReader / OutputStreamWriter) ===");
        Path utf8File = WORK_DIR.resolve("vietnamese_utf8.txt");
        Path utf16File = WORK_DIR.resolve("vietnamese_utf16be.txt");
        Path utf8Restored = WORK_DIR.resolve("vietnamese_restored_utf8.txt");

        CharacterStreamService.writeTextFile(utf8File, SAMPLE_VIETNAMESE_TEXT, StandardCharsets.UTF_8);
        String readBack = CharacterStreamService.readTextFile(utf8File, StandardCharsets.UTF_8);
        TextStats stats = CharacterStreamService.analyzeTextFile(utf8File, StandardCharsets.UTF_8);

        log("Noi dung doc lai bang UTF-8 (khop 100% = " + SAMPLE_VIETNAMESE_TEXT.equals(readBack) + "):");
        for (String line : readBack.split("\\R")) {
            log("  > " + line);
        }
        log(String.format("Thong ke: %d ky tu | %d tu | %d dong | %d bytes (UTF-8) | %.3f ms",
                stats.charCount, stats.wordCount, stats.lineCount, stats.utf8ByteCount, stats.elapsedMs));

        long chars1 = CharacterStreamService.copyTextFile(
                utf8File, utf16File, StandardCharsets.UTF_8, StandardCharsets.UTF_16BE);
        long chars2 = CharacterStreamService.copyTextFile(
                utf16File, utf8Restored, StandardCharsets.UTF_16BE, StandardCharsets.UTF_8);
        String restored = CharacterStreamService.readTextFile(utf8Restored, StandardCharsets.UTF_8);

        log(String.format("Kich thuoc tep UTF-8     : %d bytes", Files.size(utf8File)));
        log(String.format("Kich thuoc tep UTF-16BE  : %d bytes (da chuyen %d ky tu)", Files.size(utf16File), chars1));
        log(String.format("Kich thuoc tep khoi phuc : %d bytes (da chuyen %d ky tu)", Files.size(utf8Restored), chars2));
        log("Chuyen doi vong UTF-8 -> UTF-16BE -> UTF-8 nguyen ven: "
                + SAMPLE_VIETNAMESE_TEXT.equals(restored));
    }

    private void demoDataStreams() throws IOException {
        log("");
        log("=== [3] DEMO DataOutputStream / DataInputStream (KIEU NGUYEN THUY) ===");
        Path dataFile = WORK_DIR.resolve("student_record.dat");
        PrimitiveRecord original = new PrimitiveRecord(22110045, 3.82, true, "Nguyễn Minh Khôi");

        ByteStreamService.writePrimitives(dataFile, original);
        PrimitiveRecord loaded = ByteStreamService.readPrimitives(dataFile);

        log("Du lieu ghi ra : " + original);
        log("Kich thuoc tep : " + Files.size(dataFile) + " bytes (4 int + 8 double + 1 boolean + modified UTF-8)");
        log("Hex Dump tep   :");
        log(ByteStreamService.readHexPreview(dataFile, (int) Files.size(dataFile)).stripTrailing());
        log("Du lieu doc lai: " + loaded);
        log("Khop chinh xac : " + original.equals(loaded));
    }

    private void demoComparisonPitfalls() throws IOException {
        log("");
        log("=== [4] SO SANH TRUC QUAN: BYTE STREAM VS CHARACTER STREAM ===");
        Path utf8Sample = WORK_DIR.resolve("compare_utf8.txt");
        String shortVn = "Xin chào Việt Nam!";
        CharacterStreamService.writeTextFile(utf8Sample, shortVn, StandardCharsets.UTF_8);

        String properText = CharacterStreamService.readTextFile(utf8Sample, StandardCharsets.UTF_8);
        String corruptedText = ByteStreamService.readCorruptedUtf8AsRawBytes(utf8Sample);
        log("Tinh huong A - Doc van ban tieng Viet UTF-8:");
        log("  Dung Character Stream (UTF-8)        : \"" + properText + "\"");
        log("  Dung sai Byte Stream ep (char) byte  : \"" + corruptedText + "\"");
        log("  Giong nhau?                          : " + properText.equals(corruptedText)
                + " (loi mojibake vi ky tu tieng Viet chiem nhieu byte UTF-8)");

        Path binSrc = WORK_DIR.resolve("compare_bin_src.bin");
        Path binWrong = WORK_DIR.resolve("compare_bin_wrong.bin");
        Path binRight = WORK_DIR.resolve("compare_bin_right.bin");
        ByteStreamService.createSampleBinaryFile(binSrc, 1024);

        CopyReport rightReport = ByteStreamService.copyFileWithBuffer(binSrc, binRight, 1024);
        CharacterStreamService.copyBinaryWronglyWithCharStream(binSrc, binWrong);
        String wrongSha = ByteStreamService.computeSha256(binWrong);

        log("Tinh huong B - Sao chep tep nhi phan 1024 bytes (chua du 0x00..0xFF):");
        log(String.format("  Tep goc                                : %d bytes | SHA-256=%s",
                Files.size(binSrc), rightReport.sha256Source));
        log(String.format("  Copy DUNG bang Byte Stream             : %d bytes | SHA-256=%s | Khop=%s",
                Files.size(binRight), rightReport.sha256Dest, rightReport.identical));
        log(String.format("  Copy SAI bang Character Stream (UTF-8) : %d bytes | SHA-256=%s | Khop=%s",
                Files.size(binWrong), wrongSha, rightReport.sha256Source.equals(wrongSha)));
        log("  Nguyen nhan: byte khong hop le trong UTF-8 bi thay bang ky tu U+FFFD (EF BF BD).");
    }

    private void runAll() throws IOException {
        log("=================================================================");
        log("  MODULE 01: BYTE STREAM & CHARACTER STREAM (JAVA I/O STREAMS)");
        log("  Thoi gian: " + LocalDateTime.now().format(TIME_FMT));
        log("=================================================================");
        demoByteStream();
        demoCharacterStream();
        demoDataStreams();
        demoComparisonPitfalls();
        log("");
        log("Da xuat log day du tai: " + LOG_PATH.toAbsolutePath());
    }

    private void runMenu() {
        try (Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {
            while (true) {
                System.out.println();
                System.out.println("============================================================");
                System.out.println("  MENU - MODULE 01: BYTE STREAM & CHARACTER STREAM");
                System.out.println("============================================================");
                System.out.println("  [1] Demo Byte Stream (64 KB binary, Hex Dump, SHA-256)");
                System.out.println("  [2] Demo Character Stream (UTF-8, UTF-16BE, thong ke)");
                System.out.println("  [3] Demo DataOutputStream / DataInputStream");
                System.out.println("  [4] So sanh truc quan Byte Stream vs Character Stream");
                System.out.println("  [5] Chay toan bo kich ban & xuat results/demo_output.log");
                System.out.println("  [0] Thoat");
                System.out.print("Chon chuc nang (0-5): ");

                if (!scanner.hasNextLine()) {
                    break;
                }
                String choice = scanner.nextLine().trim();
                try {
                    switch (choice) {
                        case "1" -> demoByteStream();
                        case "2" -> demoCharacterStream();
                        case "3" -> demoDataStreams();
                        case "4" -> demoComparisonPitfalls();
                        case "5" -> runAll();
                        case "0" -> {
                            System.out.println("Da thoat chuong trinh.");
                            return;
                        }
                        default -> System.out.println("Lua chon khong hop le, vui long nhap tu 0 den 5.");
                    }
                } catch (IOException e) {
                    System.err.println("[ERROR] Loi I/O: " + e.getMessage());
                }
            }
        }
    }

    public static void main(String[] args) throws IOException {
        boolean autoMode = false;
        for (String arg : args) {
            if ("--auto".equalsIgnoreCase(arg)) {
                autoMode = true;
                break;
            }
        }

        ByteCharacterStreamApp app = new ByteCharacterStreamApp(LOG_PATH);
        try {
            if (autoMode) {
                app.runAll();
            } else {
                app.runMenu();
            }
        } finally {
            app.closeLog();
        }
    }
}
