package stream;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Bai 1 - Demo Character Stream: InputStreamReader va OutputStreamWriter (UTF-8).
 * Ghi, sao chep va doc lai van ban tieng Viet co dau khong bi loi font.
 */
public class CharacterStreamDemo {

    public static void main(String[] args) throws IOException {
        Path src = Paths.get("build", "text_utf8.txt");
        Path dst = Paths.get("build", "text_utf8_copy.txt");
        Files.createDirectories(src.getParent());

        String text = "Xin chào Lập trình mạng!\n"
                + "Tiếng Việt có dấu: ă, â, đ, ê, ô, ơ, ư.\n"
                + "Character Stream xử lý Unicode UTF-8 chính xác.\n";

        // 1. Ghi van ban UTF-8 bang OutputStreamWriter
        try (OutputStreamWriter writer =
                     new OutputStreamWriter(new FileOutputStream(src.toFile()), StandardCharsets.UTF_8)) {
            writer.write(text);
        }

        // 2. Sao chep bang InputStreamReader / OutputStreamWriter
        char[] buffer = new char[1024];
        try (InputStreamReader reader =
                     new InputStreamReader(new FileInputStream(src.toFile()), StandardCharsets.UTF_8);
             OutputStreamWriter writer =
                     new OutputStreamWriter(new FileOutputStream(dst.toFile()), StandardCharsets.UTF_8)) {
            int charsRead;
            while ((charsRead = reader.read(buffer)) != -1) {
                writer.write(buffer, 0, charsRead);
            }
        }

        // 3. Doc lai tep sao chep va kiem tra
        StringBuilder result = new StringBuilder();
        try (InputStreamReader reader =
                     new InputStreamReader(new FileInputStream(dst.toFile()), StandardCharsets.UTF_8)) {
            int charsRead;
            while ((charsRead = reader.read(buffer)) != -1) {
                result.append(buffer, 0, charsRead);
            }
        }

        String readBack = result.toString();
        System.out.println("=== DEMO CHARACTER STREAM (UTF-8) ===");
        System.out.print(readBack);
        System.out.println("Tong so ky tu: " + readBack.length());
        System.out.println("Khop 100%    : " + text.equals(readBack));
    }
}
