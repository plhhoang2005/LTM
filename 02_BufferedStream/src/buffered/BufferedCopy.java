package buffered;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Path;

/**
 * Bai 2 - Chuong trinh sao chep tep CO dung BufferedInputStream 8 KiB (doc tung byte).
 */
public class BufferedCopy {

    static double copy(Path src, Path dest) throws IOException {
        long t = System.nanoTime();
        try (InputStream in = new BufferedInputStream(new FileInputStream(src.toFile()), 8192);
             OutputStream out = new BufferedOutputStream(new FileOutputStream(dest.toFile()), 8192)) {
            int value;
            while ((value = in.read()) != -1) {
                out.write(value);
            }
        }
        return (System.nanoTime() - t) / 1e6;
    }

    public static void main(String[] args) throws IOException {
        System.out.printf("BufferedCopy Time: %.3f ms%n",
                copy(Path.of("data/source.bin"), Path.of("data/with_buffer.bin")));
    }
}
