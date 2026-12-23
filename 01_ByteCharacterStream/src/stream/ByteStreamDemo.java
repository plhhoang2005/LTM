package stream;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;

/**
 * Bai 1 - Demo Byte Stream: FileInputStream va FileOutputStream.
 * Ghi du lieu nhi phan mau, sao chep sang tep moi va kiem tra trung khop.
 */
public class ByteStreamDemo {

    public static void main(String[] args) throws IOException {
        Path src = Paths.get("build", "sample.bin");
        Path dst = Paths.get("build", "sample_copy.bin");
        Files.createDirectories(src.getParent());

        // 1. Ghi du lieu nhi phan mau (0..255) bang FileOutputStream
        byte[] sampleData = new byte[256];
        for (int i = 0; i < sampleData.length; i++) {
            sampleData[i] = (byte) i;
        }
        try (FileOutputStream fos = new FileOutputStream(src.toFile())) {
            fos.write(sampleData);
        }

        // 2. Sao chep bang FileInputStream / FileOutputStream theo mang byte[1024]
        byte[] buffer = new byte[1024];
        long copiedBytes = 0;
        try (FileInputStream fis = new FileInputStream(src.toFile());
             FileOutputStream fos = new FileOutputStream(dst.toFile())) {
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                fos.write(buffer, 0, bytesRead);
                copiedBytes += bytesRead;
            }
        }

        // 3. Kiem tra ket qua
        boolean identical = Arrays.equals(Files.readAllBytes(src), Files.readAllBytes(dst));
        System.out.println("=== DEMO BYTE STREAM ===");
        System.out.println("Tep goc     : " + src + " (" + Files.size(src) + " bytes)");
        System.out.println("Tep sao chep: " + dst + " (" + copiedBytes + " bytes)");
        System.out.println("Khop 100%   : " + identical);
    }
}
