package buffered;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Random;

/**
 * Bai 2 - Dieu phoi phep do BufferedInputStream vs FileInputStream (mac dinh 8 MiB).
 * Xuat log CSV, bieu do ASCII tren console va anh PNG thong luong I/O.
 */
public class Main {

    static final int MIB = 1024 * 1024;
    static final Path SRC = Path.of("data/source.bin");

    static void generate(int mib) throws IOException {
        Files.createDirectories(SRC.getParent());
        byte[] block = new byte[MIB];
        Random r = new Random(104);
        try (OutputStream out = Files.newOutputStream(SRC)) {
            for (int i = 0; i < mib; i++) {
                r.nextBytes(block);
                out.write(block);
            }
        }
    }

    static void printConsoleChart(double noBufferTp, double bufferedTp) {
        double max = Math.max(noBufferTp, bufferedTp);
        int width = 40;
        int lenA = Math.max(1, (int) Math.round(width * noBufferTp / max));
        int lenB = Math.max(1, (int) Math.round(width * bufferedTp / max));
        System.out.println("\n=== BIEU DO THONG LUONG I/O (MiB/s) ===");
        System.out.printf(Locale.US, "Khong dem : |%s| %.2f MiB/s%n", "#".repeat(lenA), noBufferTp);
        System.out.printf(Locale.US, "Co dem    : |%s| %.2f MiB/s%n", "#".repeat(lenB), bufferedTp);
    }

    public static void main(String[] args) throws IOException {
        int size = args.length == 0 ? 8 : Integer.parseInt(args[0]);
        if (size <= 0) {
            throw new IllegalArgumentException("size must be > 0");
        }

        generate(size);
        Path a = Path.of("data/no_buffer.bin");
        Path b = Path.of("data/with_buffer.bin");

        // Lam nong JVM truoc khi do
        UnbufferedCopy.copy(SRC, a);
        BufferedCopy.copy(SRC, b);

        StringBuilder csv = new StringBuilder("run,unbuffered_ms,buffered_ms\n");
        double sumA = 0, sumB = 0;
        for (int i = 1; i <= 3; i++) {
            double x, y;
            if (i % 2 == 1) {
                x = UnbufferedCopy.copy(SRC, a);
                y = BufferedCopy.copy(SRC, b);
            } else {
                y = BufferedCopy.copy(SRC, b);
                x = UnbufferedCopy.copy(SRC, a);
            }
            if (Files.mismatch(SRC, a) != -1 || Files.mismatch(SRC, b) != -1) {
                throw new IOException("File mismatch");
            }
            csv.append(String.format(Locale.US, "%d,%.3f,%.3f%n", i, x, y));
            sumA += x;
            sumB += y;
        }

        double avgA = sumA / 3.0;
        double avgB = sumB / 3.0;
        double tpA = size / (avgA / 1000.0);
        double tpB = size / (avgB / 1000.0);

        System.out.print(csv);
        System.out.printf(Locale.US,
                "size=%d bytes; match=true; avg_unbuf=%.3f ms; avg_buf=%.3f ms; speedup=%.2fx%n",
                Files.size(SRC), avgA, avgB, avgA / avgB);
        printConsoleChart(tpA, tpB);

        Files.createDirectories(Path.of("results"));
        Files.writeString(Path.of("results/benchmark.csv"), csv);
        Path chartPath = Path.of("results/io-throughput.png");
        ChartGenerator.save(tpA, tpB, size, chartPath);
        System.out.println("Saved results/benchmark.csv and " + chartPath);
    }
}
