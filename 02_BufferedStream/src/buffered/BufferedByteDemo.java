package buffered;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Bai 2 - Demo Buffered Byte Stream: BufferedInputStream va BufferedOutputStream.
 * So sanh toc do sao chep tep 512 KB tung byte giua khong dem va co dem (8 KB).
 */
public class BufferedByteDemo {

    private static final int FILE_SIZE = 512 * 1024;
    private static final int BUFFER_SIZE = 8192;

    public static void main(String[] args) throws IOException {
        Path src = Paths.get("build", "data_512kb.bin");
        Path dstUnbuffered = Paths.get("build", "copy_unbuffered.bin");
        Path dstBuffered = Paths.get("build", "copy_buffered.bin");
        Files.createDirectories(src.getParent());

        // 1. Tao tep nhi phan mau 512 KB
        byte[] data = new byte[FILE_SIZE];
        for (int i = 0; i < data.length; i++) {
            data[i] = (byte) (i & 0xFF);
        }
        try (BufferedOutputStream bos = new BufferedOutputStream(
                new FileOutputStream(src.toFile()), BUFFER_SIZE)) {
            bos.write(data);
            bos.flush();
        }

        // 2. Copy tung byte KHONG dung bo dem
        long t1 = System.nanoTime();
        try (FileInputStream fis = new FileInputStream(src.toFile());
             FileOutputStream fos = new FileOutputStream(dstUnbuffered.toFile())) {
            int b;
            while ((b = fis.read()) != -1) {
                fos.write(b);
            }
        }
        double unbufferedMs = (System.nanoTime() - t1) / 1_000_000.0;

        // 3. Copy tung byte CO dung bo dem (8 KB)
        long t2 = System.nanoTime();
        try (BufferedInputStream bis = new BufferedInputStream(
                new FileInputStream(src.toFile()), BUFFER_SIZE);
             BufferedOutputStream bos = new BufferedOutputStream(
                new FileOutputStream(dstBuffered.toFile()), BUFFER_SIZE)) {
            int b;
            while ((b = bis.read()) != -1) {
                bos.write(b);
            }
            bos.flush();
        }
        double bufferedMs = (System.nanoTime() - t2) / 1_000_000.0;

        // 4. In ket qua so sanh
        boolean sameSize = Files.size(src) == Files.size(dstUnbuffered)
                && Files.size(src) == Files.size(dstBuffered);
        System.out.println("=== DEMO BUFFERED BYTE STREAM (512 KB) ===");
        System.out.printf("Khong dem (FileInput/OutputStream)   : %.3f ms%n", unbufferedMs);
        System.out.printf("Co dem    (Buffered 8 KB)            : %.3f ms%n", bufferedMs);
        System.out.printf("Tang toc                             : %.2fx%n", unbufferedMs / bufferedMs);
        System.out.println("Kich thuoc khop nhau                 : " + sameSize
                + " (" + Files.size(src) + " bytes)");
    }
}
