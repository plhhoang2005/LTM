package stream;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;

/**
 * Bai 1 - So sanh luong byte (FileInputStream/FileOutputStream)
 * va luong ky tu (FileReader/FileWriter voi UTF-8) tren tep .txt lon.
 */
public class Main {

    static final int BLOCK = 8192;
    static final Path INPUT = Path.of("data/input.txt");

    static long readBytes() throws IOException {
        long total = 0;
        try (FileInputStream in = new FileInputStream(INPUT.toFile())) {
            byte[] b = new byte[BLOCK];
            int n;
            while ((n = in.read(b)) != -1) {
                total += n;
            }
        }
        return total;
    }

    static long readChars() throws IOException {
        long total = 0;
        try (FileReader in = new FileReader(INPUT.toFile(), StandardCharsets.UTF_8)) {
            char[] c = new char[BLOCK];
            int n;
            while ((n = in.read(c)) != -1) {
                total += n;
            }
        }
        return total;
    }

    static void copy() throws IOException {
        try (FileInputStream in = new FileInputStream(INPUT.toFile());
             FileOutputStream out = new FileOutputStream("data/output_byte.txt")) {
            byte[] b = new byte[BLOCK];
            int n;
            while ((n = in.read(b)) != -1) {
                out.write(b, 0, n);
            }
        }
        try (FileReader in = new FileReader(INPUT.toFile(), StandardCharsets.UTF_8);
             FileWriter out = new FileWriter("data/output_character.txt", StandardCharsets.UTF_8)) {
            char[] c = new char[BLOCK];
            int n;
            while ((n = in.read(c)) != -1) {
                out.write(c, 0, n);
            }
        }
    }

    static double median(double[] values) {
        double[] copy = values.clone();
        Arrays.sort(copy);
        int mid = copy.length / 2;
        return copy.length % 2 == 1 ? copy[mid] : (copy[mid - 1] + copy[mid]) / 2.0;
    }

    public static void main(String[] args) throws IOException {
        Files.createDirectories(INPUT.getParent());
        Files.writeString(
                INPUT,
                "Lập trình mạng Java - Xin chào Việt Nam!\n".repeat(200000),
                StandardCharsets.UTF_8
        );

        copy();
        long bytes = Files.size(INPUT);
        long chars = readChars();
        boolean byteMatch = Files.mismatch(INPUT, Path.of("data/output_byte.txt")) == -1;
        boolean charMatch = Files.mismatch(INPUT, Path.of("data/output_character.txt")) == -1;
        System.out.printf("bytes=%d chars=%d byteMatch=%b charMatch=%b%n",
                bytes, chars, byteMatch, charMatch);

        // Lam nong JVM truoc khi do
        for (int i = 0; i < 3; i++) {
            readBytes();
            readChars();
        }

        double[] byteMs = new double[5];
        double[] charMs = new double[5];
        System.out.println("run,byte_ms,char_ms");
        for (int i = 0; i < 5; i++) {
            long t;
            if (i % 2 == 0) {
                t = System.nanoTime();
                readBytes();
                byteMs[i] = (System.nanoTime() - t) / 1e6;
                t = System.nanoTime();
                readChars();
                charMs[i] = (System.nanoTime() - t) / 1e6;
            } else {
                t = System.nanoTime();
                readChars();
                charMs[i] = (System.nanoTime() - t) / 1e6;
                t = System.nanoTime();
                readBytes();
                byteMs[i] = (System.nanoTime() - t) / 1e6;
            }
            System.out.printf(Locale.US, "%d,%.3f,%.3f%n", i + 1, byteMs[i], charMs[i]);
        }

        double byteAvg = Arrays.stream(byteMs).average().orElse(0.0);
        double charAvg = Arrays.stream(charMs).average().orElse(0.0);
        System.out.printf(Locale.US,
                "Summary: FileInputStream avg=%.3f ms (med=%.3f ms) | FileReader avg=%.3f ms (med=%.3f ms) | ratio=%.2fx%n",
                byteAvg, median(byteMs), charAvg, median(charMs), charAvg / byteAvg);
    }
}
