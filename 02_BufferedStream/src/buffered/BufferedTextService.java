package buffered;

import buffered.BufferedByteService.BenchmarkResult;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Module 02 - Ky thuat luong dem (Buffered Stream).
 * Dich vu minh hoa va benchmark BufferedReader / BufferedWriter
 * so voi InputStreamReader / OutputStreamWriter khong co bo dem.
 */
public class BufferedTextService {

    /**
     * Ket qua loc tep log theo tu khoa bang BufferedReader / BufferedWriter.
     */
    public static class TextFilterResult {
        public final long totalLines;
        public final long matchedLines;
        public final double elapsedMs;
        public final Path outputPath;

        public TextFilterResult(long totalLines, long matchedLines, double elapsedMs, Path outputPath) {
            this.totalLines = totalLines;
            this.matchedLines = matchedLines;
            this.elapsedMs = elapsedMs;
            this.outputPath = outputPath;
        }
    }

    private BufferedTextService() {
    }

    /**
     * Tao tep log tieng Viet UTF-8 gom lineCount dong voi cac muc INFO / WARN / ERROR.
     */
    public static void generateSampleLogFile(Path path, int lineCount) throws IOException {
        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(path.toFile()), StandardCharsets.UTF_8),
                8192)) {
            for (int i = 1; i <= lineCount; i++) {
                String level;
                String msg;
                if (i % 10 == 0) {
                    level = "ERROR";
                    msg = "Mất kết nối tới máy chủ cơ sở dữ liệu khi xử lý gói tin #" + i;
                } else if (i % 4 == 0) {
                    level = "WARN";
                    msg = "Độ trễ mạng cao vượt ngưỡng cảnh báo ở phiên #" + i;
                } else {
                    level = "INFO";
                    msg = "Xử lý yêu cầu khách hàng thành công — dữ liệu tiếng Việt UTF-8 #" + i;
                }
                writer.write(String.format("2026-12-23 09:%02d:%02d [%s] %s",
                        (i / 60) % 60, i % 60, level, msg));
                writer.newLine();
            }
            writer.flush();
        }
    }

    /**
     * Sao chep tep van ban tung ky tu mot khong co bo dem (InputStreamReader / OutputStreamWriter).
     */
    public static BenchmarkResult copyUnbufferedCharByChar(Path src, Path dst) throws IOException {
        if (dst.getParent() != null) {
            Files.createDirectories(dst.getParent());
        }
        long startNs = System.nanoTime();
        try (InputStreamReader reader = new InputStreamReader(
                new FileInputStream(src.toFile()), StandardCharsets.UTF_8);
             OutputStreamWriter writer = new OutputStreamWriter(
                new FileOutputStream(dst.toFile()), StandardCharsets.UTF_8)) {
            int c;
            while ((c = reader.read()) != -1) {
                writer.write(c);
            }
        }
        double elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0;
        long size = Files.size(src);
        boolean verified = BufferedByteService.filesIdentical(src, dst);
        return new BenchmarkResult("Unbuffered Reader/Writer (char-by-char)", size, 0, elapsedMs, verified);
    }

    /**
     * Sao chep tep van ban theo tung dong bang BufferedReader / BufferedWriter.
     */
    public static BenchmarkResult copyBufferedLineByLine(Path src, Path dst, int bufferSize)
            throws IOException {
        if (dst.getParent() != null) {
            Files.createDirectories(dst.getParent());
        }
        long startNs = System.nanoTime();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(src.toFile()), StandardCharsets.UTF_8),
                bufferSize);
             BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(dst.toFile()), StandardCharsets.UTF_8),
                bufferSize)) {
            String line;
            while ((line = reader.readLine()) != null) {
                writer.write(line);
                writer.newLine();
            }
            writer.flush();
        }
        double elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0;
        long size = Files.size(src);
        boolean verified = countLines(src) == countLines(dst);
        String name = String.format("BufferedReader/Writer %d KB (readLine)",
                Math.max(1, bufferSize / 1024));
        return new BenchmarkResult(name, size, bufferSize, elapsedMs, verified);
    }

    /**
     * Doc tep log bang BufferedReader va ghi ra cac dong chua tu khoa bang BufferedWriter.
     */
    public static TextFilterResult filterLinesByKeyword(Path src, Path dst, String keyword)
            throws IOException {
        if (dst.getParent() != null) {
            Files.createDirectories(dst.getParent());
        }
        String needle = keyword.toLowerCase();
        long totalLines = 0;
        long matchedLines = 0;
        long startNs = System.nanoTime();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(src.toFile()), StandardCharsets.UTF_8));
             BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(dst.toFile()), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                totalLines++;
                if (line.toLowerCase().contains(needle)) {
                    matchedLines++;
                    writer.write(String.format("[Line %05d] %s", totalLines, line));
                    writer.newLine();
                }
            }
            writer.flush();
        }

        double elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0;
        return new TextFilterResult(totalLines, matchedLines, elapsedMs, dst);
    }

    /**
     * Dem tong so dong cua tep van ban bang BufferedReader.
     */
    public static long countLines(Path file) throws IOException {
        long lines = 0;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file.toFile()), StandardCharsets.UTF_8))) {
            while (reader.readLine() != null) {
                lines++;
            }
        }
        return lines;
    }
}
