import buffered.BufferedByteService;
import buffered.BufferedByteService.BenchmarkResult;
import buffered.BufferedByteService.FlushDemoResult;
import buffered.BufferedByteService.MarkResetResult;
import buffered.BufferedTextService;
import buffered.BufferedTextService.TextFilterResult;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Kiem thu tu dong cho Module 02 - Ky thuat luong dem (Buffered Stream).
 * Khong phu thuoc thu vien ngoai de chay truc tiep trong Apache NetBeans (Java with Ant).
 */
public class BufferedStreamTest {

    private static int passed = 0;
    private static int failed = 0;
    private static final StringBuilder report = new StringBuilder();

    private static void assertTrue(String testName, boolean condition, String detail) {
        if (condition) {
            passed++;
            String line = String.format("[PASS] %-46s | %s", testName, detail);
            System.out.println(line);
            report.append(line).append(System.lineSeparator());
        } else {
            failed++;
            String line = String.format("[FAIL] %-46s | %s", testName, detail);
            System.err.println(line);
            report.append(line).append(System.lineSeparator());
        }
    }

    public static void main(String[] args) throws Exception {
        Path testDir = Paths.get("build", "test_data");
        Files.createDirectories(testDir);

        String header = "=== KET QUA KIEM THU TU DONG - MODULE 02 (BUFFERED STREAM) ==="
                + System.lineSeparator()
                + "Thoi gian: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                + System.lineSeparator()
                + "-----------------------------------------------------------------------";
        System.out.println(header);
        report.append(header).append(System.lineSeparator());

        // TC01: Unbuffered and Buffered byte-by-byte copy produce identical 256 KB files
        Path src256k = testDir.resolve("test_256k.bin");
        Path dstUnbuf = testDir.resolve("test_256k_unbuf.bin");
        Path dstBuf8k = testDir.resolve("test_256k_buf8k.bin");
        BufferedByteService.generateBinaryFile(src256k, 256 * 1024);

        BenchmarkResult rUnbuf = BufferedByteService.copyUnbufferedByteByByte(src256k, dstUnbuf);
        BenchmarkResult rBuf8k = BufferedByteService.copyBufferedByteByByte(src256k, dstBuf8k, 8192);
        boolean exactMatch = BufferedByteService.filesIdentical(dstUnbuf, dstBuf8k);
        assertTrue("TC01: Unbuffered & Buffered copy khop 100%",
                rUnbuf.verified && rBuf8k.verified && exactMatch,
                String.format("Size=%d B, Identical=%s", Files.size(src256k), exactMatch));

        // TC02: Buffered (8 KB) significantly faster than Unbuffered (> 5x speedup)
        double speedup = rBuf8k.elapsedMs > 0 ? rUnbuf.elapsedMs / rBuf8k.elapsedMs : 0.0;
        assertTrue("TC02: Buffered nhanh hon Unbuffered (> 5x)",
                speedup > 5.0,
                String.format("Unbuf=%.2f ms, Buf8K=%.2f ms, Speedup=%.2fx",
                        rUnbuf.elapsedMs, rBuf8k.elapsedMs, speedup));

        // TC03: Various buffer sizes (1 KB, 8 KB, 64 KB) preserve 100% integrity
        BenchmarkResult r1k = BufferedByteService.copyBufferedByteByByte(
                src256k, testDir.resolve("test_256k_1k.bin"), 1024);
        BenchmarkResult r64k = BufferedByteService.copyBufferedByteByByte(
                src256k, testDir.resolve("test_256k_64k.bin"), 65536);
        assertTrue("TC03: Buffer 1KB, 8KB, 64KB toan ven 100%",
                r1k.verified && rBuf8k.verified && r64k.verified,
                String.format("1KB=%.2f ms, 8KB=%.2f ms, 64KB=%.2f ms",
                        r1k.elapsedMs, rBuf8k.elapsedMs, r64k.elapsedMs));

        // TC04: BufferedInputStream mark() and reset()
        MarkResetResult markRes = BufferedByteService.demonstrateMarkAndReset(src256k, 16);
        assertTrue("TC04: BufferedInputStream mark() & reset()",
                markRes.markSupported && markRes.matched,
                "markSupported=" + markRes.markSupported + ", matched=" + markRes.matched);

        // TC05: BufferedOutputStream flush() writes buffered RAM data to disk
        Path flushFile = testDir.resolve("test_flush.bin");
        byte[] payload = "Kiem tra hanh vi flush() cua BufferedOutputStream".getBytes(StandardCharsets.UTF_8);
        FlushDemoResult flushRes = BufferedByteService.demonstrateFlushBehavior(flushFile, payload);
        assertTrue("TC05: BufferedOutputStream flush() day du lieu",
                flushRes.sizeBeforeFlush == 0L && flushRes.sizeAfterFlush == flushRes.expectedBytes,
                String.format("Before=%d B, After=%d B, Expected=%d B",
                        flushRes.sizeBeforeFlush, flushRes.sizeAfterFlush, flushRes.expectedBytes));

        // TC06: BufferedReader / BufferedWriter copy 2000 Vietnamese UTF-8 lines
        Path logSrc = testDir.resolve("test_2000.log");
        Path logDst = testDir.resolve("test_2000_copy.log");
        BufferedTextService.generateSampleLogFile(logSrc, 2000);
        BenchmarkResult rText = BufferedTextService.copyBufferedLineByLine(logSrc, logDst, 8192);
        long srcLines = BufferedTextService.countLines(logSrc);
        long dstLines = BufferedTextService.countLines(logDst);
        String firstSrc = Files.readAllLines(logSrc, StandardCharsets.UTF_8).get(0);
        String firstDst = Files.readAllLines(logDst, StandardCharsets.UTF_8).get(0);
        assertTrue("TC06: BufferedReader/Writer 2000 dong UTF-8",
                rText.verified && srcLines == 2000 && dstLines == 2000 && firstSrc.equals(firstDst),
                String.format("Lines=%d/%d, Time=%.3f ms", dstLines, srcLines, rText.elapsedMs));

        // TC07: Filter log lines containing keyword "ERROR" (every 10th line => 200 matches)
        Path filtered = testDir.resolve("test_2000_errors.log");
        TextFilterResult filterRes = BufferedTextService.filterLinesByKeyword(logSrc, filtered, "ERROR");
        long filteredCount = BufferedTextService.countLines(filtered);
        assertTrue("TC07: Loc log ERROR bang BufferedReader/Writer",
                filterRes.totalLines == 2000 && filterRes.matchedLines == 200 && filteredCount == 200,
                String.format("Matched=%d/%d, FileLines=%d, Time=%.3f ms",
                        filterRes.matchedLines, filterRes.totalLines, filteredCount, filterRes.elapsedMs));

        String summary = "-----------------------------------------------------------------------"
                + System.lineSeparator()
                + String.format("TONG KET: %d PASS / %d FAIL (Tong: %d test cases)",
                passed, failed, passed + failed);
        System.out.println(summary);
        report.append(summary).append(System.lineSeparator());

        Path outPath = Paths.get("results", "test_results.txt");
        Files.createDirectories(outPath.getParent());
        try (BufferedWriter writer = Files.newBufferedWriter(
                outPath, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            writer.write(report.toString());
        }

        if (failed > 0) {
            System.exit(1);
        }
    }
}
