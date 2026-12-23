package app;

import buffered.BufferedByteService;
import buffered.BufferedByteService.BenchmarkResult;
import buffered.BufferedByteService.FlushDemoResult;
import buffered.BufferedByteService.MarkResetResult;
import buffered.BufferedTextService;
import buffered.BufferedTextService.TextFilterResult;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Module 02 - Ky thuat luong dem (Buffered Stream).
 * Chuong trinh demo Console va benchmark ho tro Menu tuong tac va che do --auto.
 */
public class BufferedStreamApp {

    private static final Path WORK_DIR = Paths.get("build", "demo_data");
    private static final Path LOG_PATH = Paths.get("results", "demo_output.log");
    private static final Path REPORT_PATH = Paths.get("results", "benchmark_report.txt");
    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final BufferedWriter logWriter;
    private final StringBuilder reportBuilder = new StringBuilder();

    public BufferedStreamApp(Path logPath) throws IOException {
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
                // Bo qua loi ghi log
            }
        }
    }

    private void logReport(String message) {
        log(message);
        reportBuilder.append(message).append(System.lineSeparator());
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

    private void demoByteBenchmark512KB() throws IOException {
        logReport("");
        logReport("=== [1] BENCHMARK BYTE STREAM (TEP NHI PHAN 512 KB) ===");
        Path src = WORK_DIR.resolve("bench_512kb.bin");
        int size = 512 * 1024;
        BufferedByteService.generateBinaryFile(src, size);

        // Warmup JVM ngan truoc khi do
        BufferedByteService.copyBufferedWithArray(src, WORK_DIR.resolve("warmup.bin"), 8192, 8192);

        BenchmarkResult rUnbuf = BufferedByteService.copyUnbufferedByteByByte(
                src, WORK_DIR.resolve("out_512kb_unbuf.bin"));
        BenchmarkResult rBufByte = BufferedByteService.copyBufferedByteByByte(
                src, WORK_DIR.resolve("out_512kb_buf_byte.bin"), 8192);
        BenchmarkResult rBufArr = BufferedByteService.copyBufferedWithArray(
                src, WORK_DIR.resolve("out_512kb_buf_arr.bin"), 8192, 8192);

        logReport(String.format("%-40s | %10s | %12s | %8s | %s",
                "Phuong phap", "Time (ms)", "Toc do (MB/s)", "Speedup", "Kiem chung"));
        logReport("-----------------------------------------------------------------------------------------");
        printBenchRow(rUnbuf, rUnbuf.elapsedMs);
        printBenchRow(rBufByte, rUnbuf.elapsedMs);
        printBenchRow(rBufArr, rUnbuf.elapsedMs);
    }

    private void demoBufferSizeSweep5MB() throws IOException {
        logReport("");
        logReport("=== [2] KHAO SAT KICH THUOC BUFFER (TEP NHI PHAN 5 MB) ===");
        Path src = WORK_DIR.resolve("bench_5mb.bin");
        int size = 5 * 1024 * 1024;
        BufferedByteService.generateBinaryFile(src, size);

        int[] bufferSizes = new int[]{1024, 4096, 8192, 65536};
        List<BenchmarkResult> results = new ArrayList<>();
        for (int bufSize : bufferSizes) {
            Path dst = WORK_DIR.resolve("out_5mb_buf_" + bufSize + ".bin");
            results.add(BufferedByteService.copyBufferedByteByByte(src, dst, bufSize));
        }

        double baselineMs = results.get(0).elapsedMs;
        logReport(String.format("%-40s | %10s | %12s | %8s | %s",
                "Cau hinh Buffer (byte-by-byte)", "Time (ms)", "Toc do (MB/s)", "So 1 KB", "Kiem chung"));
        logReport("-----------------------------------------------------------------------------------------");
        for (BenchmarkResult r : results) {
            printBenchRow(r, baselineMs);
        }
    }

    private void demoCharacterBenchmark() throws IOException {
        logReport("");
        logReport("=== [3] BENCHMARK CHARACTER STREAM (10.000 DONG LOG TIENG VIET UTF-8) ===");
        Path src = WORK_DIR.resolve("sample_10k_lines.log");
        BufferedTextService.generateSampleLogFile(src, 10_000);
        logReport(String.format("Kich thuoc tep log: %d bytes (10.000 dong UTF-8)", Files.size(src)));

        BenchmarkResult rUnbuf = BufferedTextService.copyUnbufferedCharByChar(
                src, WORK_DIR.resolve("out_10k_unbuf.log"));
        BenchmarkResult rBuf = BufferedTextService.copyBufferedLineByLine(
                src, WORK_DIR.resolve("out_10k_buf.log"), 8192);

        logReport(String.format("%-40s | %10s | %12s | %8s | %s",
                "Phuong phap", "Time (ms)", "Toc do (MB/s)", "Speedup", "Kiem chung"));
        logReport("-----------------------------------------------------------------------------------------");
        printBenchRow(rUnbuf, rUnbuf.elapsedMs);
        printBenchRow(rBuf, rUnbuf.elapsedMs);
    }

    private void demoFilterFlushAndMarkReset() throws IOException {
        log("");
        log("=== [4] DEMO LOC LOG, flush() VA mark()/reset() ===");

        // 4A: Loc log ERROR bang BufferedReader / BufferedWriter
        Path logSrc = WORK_DIR.resolve("sample_10k_lines.log");
        if (!Files.exists(logSrc)) {
            BufferedTextService.generateSampleLogFile(logSrc, 10_000);
        }
        Path filteredOut = WORK_DIR.resolve("filtered_errors.log");
        TextFilterResult filter = BufferedTextService.filterLinesByKeyword(logSrc, filteredOut, "ERROR");
        log(String.format("Loc tu khoa 'ERROR': %d / %d dong khop | Thoi gian: %.3f ms",
                filter.matchedLines, filter.totalLines, filter.elapsedMs));
        log("3 dong ERROR dau tien:");
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(filteredOut.toFile()), StandardCharsets.UTF_8))) {
            for (int i = 0; i < 3; i++) {
                String line = br.readLine();
                if (line != null) {
                    log("  > " + line);
                }
            }
        }

        // 4B: Demo flush() trong BufferedOutputStream
        Path flushFile = WORK_DIR.resolve("flush_demo.bin");
        byte[] payload = "Du lieu duoc luu tam trong RAM buffer truoc khi flush()!".getBytes(StandardCharsets.UTF_8);
        FlushDemoResult flushResult = BufferedByteService.demonstrateFlushBehavior(flushFile, payload);
        log(String.format("Demo flush(): Truoc flush=%d bytes (nam trong RAM) | Sau flush=%d bytes | Ky vong=%d bytes",
                flushResult.sizeBeforeFlush, flushResult.sizeAfterFlush, flushResult.expectedBytes));

        // 4C: Demo mark() & reset() trong BufferedInputStream
        MarkResetResult markResult = BufferedByteService.demonstrateMarkAndReset(flushFile, 12);
        log("Demo mark()/reset() (12 bytes dau):");
        log("  markSupported() = " + markResult.markSupported);
        log("  Lan doc 1 (hex) = " + markResult.firstReadHex);
        log("  Lan doc 2 (hex) = " + markResult.secondReadHex);
        log("  Khop nhau       = " + markResult.matched);
    }

    private void printBenchRow(BenchmarkResult r, double baselineMs) {
        double speedup = r.elapsedMs > 0 ? baselineMs / r.elapsedMs : 0.0;
        logReport(String.format("%-40s | %10.3f | %12.2f | %7.2fx | %s",
                r.methodName, r.elapsedMs, r.throughputMBps, speedup, r.verified ? "OK" : "FAIL"));
    }

    private void saveReportFile() throws IOException {
        if (REPORT_PATH.getParent() != null) {
            Files.createDirectories(REPORT_PATH.getParent());
        }
        try (BufferedWriter writer = Files.newBufferedWriter(
                REPORT_PATH, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            writer.write(reportBuilder.toString());
        }
    }

    private void runAll() throws IOException {
        reportBuilder.setLength(0);
        logReport("=========================================================================================");
        logReport("  MODULE 02: KY THUAT LUONG DEM (BUFFERED STREAM) - BAO CAO BENCHMARK");
        logReport("  Thoi gian: " + LocalDateTime.now().format(TIME_FMT));
        logReport("=========================================================================================");
        demoByteBenchmark512KB();
        demoBufferSizeSweep5MB();
        demoCharacterBenchmark();
        demoFilterFlushAndMarkReset();
        saveReportFile();
        log("");
        log("Da xuat bao cao benchmark tai: " + REPORT_PATH.toAbsolutePath());
        log("Da xuat log day du tai       : " + LOG_PATH.toAbsolutePath());
    }

    private void runMenu() {
        try (Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {
            while (true) {
                System.out.println();
                System.out.println("============================================================");
                System.out.println("  MENU - MODULE 02: KY THUAT LUONG DEM (BUFFERED STREAM)");
                System.out.println("============================================================");
                System.out.println("  [1] Benchmark Byte Stream (512 KB): Unbuffered vs Buffered");
                System.out.println("  [2] Khao sat kich thuoc Buffer (5 MB): 1KB, 4KB, 8KB, 64KB");
                System.out.println("  [3] Benchmark Character Stream (10.000 dong log UTF-8)");
                System.out.println("  [4] Demo loc log ERROR, flush(), va mark()/reset()");
                System.out.println("  [5] Chay toan bo & xuat benchmark_report.txt + demo_output.log");
                System.out.println("  [0] Thoat");
                System.out.print("Chon chuc nang (0-5): ");

                if (!scanner.hasNextLine()) {
                    break;
                }
                String choice = scanner.nextLine().trim();
                try {
                    switch (choice) {
                        case "1" -> demoByteBenchmark512KB();
                        case "2" -> demoBufferSizeSweep5MB();
                        case "3" -> demoCharacterBenchmark();
                        case "4" -> demoFilterFlushAndMarkReset();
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

        BufferedStreamApp app = new BufferedStreamApp(LOG_PATH);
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
