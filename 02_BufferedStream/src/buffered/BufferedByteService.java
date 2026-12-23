package buffered;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * Module 02 - Ky thuat luong dem (Buffered Stream).
 * Dich vu minh hoa va do hieu nang BufferedInputStream / BufferedOutputStream
 * so voi FileInputStream / FileOutputStream khong co bo dem.
 */
public class BufferedByteService {

    /**
     * Ket qua do hieu nang sao chep tep.
     */
    public static class BenchmarkResult {
        public final String methodName;
        public final long fileSizeBytes;
        public final int bufferSizeBytes;
        public final double elapsedMs;
        public final double throughputMBps;
        public final boolean verified;

        public BenchmarkResult(String methodName, long fileSizeBytes, int bufferSizeBytes,
                               double elapsedMs, boolean verified) {
            this.methodName = methodName;
            this.fileSizeBytes = fileSizeBytes;
            this.bufferSizeBytes = bufferSizeBytes;
            this.elapsedMs = elapsedMs;
            double sizeMB = fileSizeBytes / (1024.0 * 1024.0);
            double elapsedSec = elapsedMs / 1000.0;
            this.throughputMBps = elapsedSec > 0 ? sizeMB / elapsedSec : 0.0;
            this.verified = verified;
        }
    }

    /**
     * Ket qua minh hoa hanh vi cua flush() trong BufferedOutputStream.
     */
    public static class FlushDemoResult {
        public final long sizeBeforeFlush;
        public final long sizeAfterFlush;
        public final int expectedBytes;

        public FlushDemoResult(long sizeBeforeFlush, long sizeAfterFlush, int expectedBytes) {
            this.sizeBeforeFlush = sizeBeforeFlush;
            this.sizeAfterFlush = sizeAfterFlush;
            this.expectedBytes = expectedBytes;
        }
    }

    /**
     * Ket qua minh hoa mark() va reset() trong BufferedInputStream.
     */
    public static class MarkResetResult {
        public final boolean markSupported;
        public final String firstReadHex;
        public final String secondReadHex;
        public final boolean matched;

        public MarkResetResult(boolean markSupported, String firstReadHex, String secondReadHex) {
            this.markSupported = markSupported;
            this.firstReadHex = firstReadHex;
            this.secondReadHex = secondReadHex;
            this.matched = markSupported && firstReadHex.equals(secondReadHex);
        }
    }

    private BufferedByteService() {
    }

    /**
     * Tao tep nhi phan tat dinh co kich thuoc chi dinh bang BufferedOutputStream.
     */
    public static void generateBinaryFile(Path path, int sizeBytes) throws IOException {
        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }
        byte[] chunk = new byte[8192];
        int remaining = sizeBytes;
        int offset = 0;
        try (BufferedOutputStream bos = new BufferedOutputStream(
                new FileOutputStream(path.toFile()), 8192)) {
            while (remaining > 0) {
                int len = Math.min(chunk.length, remaining);
                for (int i = 0; i < len; i++) {
                    chunk[i] = (byte) ((offset + i) * 31 + 17);
                }
                bos.write(chunk, 0, len);
                remaining -= len;
                offset += len;
            }
            bos.flush();
        }
    }

    /**
     * Sao chep tep tung byte mot khong dung bo dem (moi byte goi I/O xuong OS).
     */
    public static BenchmarkResult copyUnbufferedByteByByte(Path src, Path dst) throws IOException {
        if (dst.getParent() != null) {
            Files.createDirectories(dst.getParent());
        }
        long startNs = System.nanoTime();
        try (FileInputStream fis = new FileInputStream(src.toFile());
             FileOutputStream fos = new FileOutputStream(dst.toFile())) {
            int b;
            while ((b = fis.read()) != -1) {
                fos.write(b);
            }
        }
        double elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0;
        long size = Files.size(src);
        boolean verified = filesIdentical(src, dst);
        return new BenchmarkResult("Unbuffered (byte-by-byte)", size, 0, elapsedMs, verified);
    }

    /**
     * Sao chep tep tung byte mot nhung boc qua BufferedInputStream / BufferedOutputStream.
     */
    public static BenchmarkResult copyBufferedByteByByte(Path src, Path dst, int bufferSize)
            throws IOException {
        if (dst.getParent() != null) {
            Files.createDirectories(dst.getParent());
        }
        long startNs = System.nanoTime();
        try (BufferedInputStream bis = new BufferedInputStream(
                new FileInputStream(src.toFile()), bufferSize);
             BufferedOutputStream bos = new BufferedOutputStream(
                new FileOutputStream(dst.toFile()), bufferSize)) {
            int b;
            while ((b = bis.read()) != -1) {
                bos.write(b);
            }
            bos.flush();
        }
        double elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0;
        long size = Files.size(src);
        boolean verified = filesIdentical(src, dst);
        String name = String.format("Buffered %d KB (byte-by-byte)", Math.max(1, bufferSize / 1024));
        return new BenchmarkResult(name, size, bufferSize, elapsedMs, verified);
    }

    /**
     * Sao chep tep bang BufferedInputStream / BufferedOutputStream ket hop mang byte[].
     */
    public static BenchmarkResult copyBufferedWithArray(Path src, Path dst, int bufferSize, int chunkSize)
            throws IOException {
        if (dst.getParent() != null) {
            Files.createDirectories(dst.getParent());
        }
        byte[] chunk = new byte[chunkSize];
        long startNs = System.nanoTime();
        try (BufferedInputStream bis = new BufferedInputStream(
                new FileInputStream(src.toFile()), bufferSize);
             BufferedOutputStream bos = new BufferedOutputStream(
                new FileOutputStream(dst.toFile()), bufferSize)) {
            int bytesRead;
            while ((bytesRead = bis.read(chunk)) != -1) {
                bos.write(chunk, 0, bytesRead);
            }
            bos.flush();
        }
        double elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0;
        long size = Files.size(src);
        boolean verified = filesIdentical(src, dst);
        String name = String.format("Buffered %d KB + byte[%d]",
                Math.max(1, bufferSize / 1024), chunkSize);
        return new BenchmarkResult(name, size, bufferSize, elapsedMs, verified);
    }

    /**
     * Minh hoa tac dung cua flush(): du lieu nho hon 8 KB con nam trong bo dem RAM
     * cho toi khi goi flush() (hoac close()).
     */
    public static FlushDemoResult demonstrateFlushBehavior(Path file, byte[] payload) throws IOException {
        if (file.getParent() != null) {
            Files.createDirectories(file.getParent());
        }
        Files.deleteIfExists(file);
        long sizeBeforeFlush;
        long sizeAfterFlush;

        try (BufferedOutputStream bos = new BufferedOutputStream(
                new FileOutputStream(file.toFile()), 8192)) {
            bos.write(payload);
            // Kiem tra kich thuoc tep TREN DIA truoc khi flush() hoac close()
            sizeBeforeFlush = Files.exists(file) ? Files.size(file) : 0L;
            bos.flush();
            sizeAfterFlush = Files.size(file);
        }
        return new FlushDemoResult(sizeBeforeFlush, sizeAfterFlush, payload.length);
    }

    /**
     * Minh hoa co che mark() va reset() cua BufferedInputStream de doc lai cung mot doan byte.
     */
    public static MarkResetResult demonstrateMarkAndReset(Path file, int bytesToPeek) throws IOException {
        try (BufferedInputStream bis = new BufferedInputStream(new FileInputStream(file.toFile()), 8192)) {
            boolean supported = bis.markSupported();
            if (!supported) {
                return new MarkResetResult(false, "", "");
            }
            bis.mark(bytesToPeek + 16);
            byte[] first = bis.readNBytes(bytesToPeek);
            bis.reset();
            byte[] second = bis.readNBytes(bytesToPeek);
            return new MarkResetResult(true, toHex(first), toHex(second));
        }
    }

    /**
     * So sanh hai tep tung khoi byte de dam bao tinh toan ven 100%.
     */
    public static boolean filesIdentical(Path p1, Path p2) throws IOException {
        if (Files.size(p1) != Files.size(p2)) {
            return false;
        }
        byte[] buf1 = new byte[8192];
        byte[] buf2 = new byte[8192];
        try (BufferedInputStream in1 = new BufferedInputStream(new FileInputStream(p1.toFile()));
             BufferedInputStream in2 = new BufferedInputStream(new FileInputStream(p2.toFile()))) {
            while (true) {
                int r1 = in1.read(buf1);
                int r2 = in2.read(buf2);
                if (r1 != r2) {
                    return false;
                }
                if (r1 == -1) {
                    return true;
                }
                if (!Arrays.equals(buf1, 0, r1, buf2, 0, r2)) {
                    return false;
                }
            }
        }
    }

    private static String toHex(byte[] data) {
        StringBuilder sb = new StringBuilder(data.length * 3);
        for (int i = 0; i < data.length; i++) {
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(String.format("%02X", data[i] & 0xFF));
        }
        return sb.toString();
    }
}
