package buffered;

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
import java.nio.file.Paths;

/**
 * Bai 2 - Demo Buffered Character Stream: BufferedReader va BufferedWriter.
 * Ghi tep van ban tieng Viet UTF-8, doc tung dong bang readLine() va danh so dong.
 */
public class BufferedCharacterDemo {

    public static void main(String[] args) throws IOException {
        Path src = Paths.get("build", "notes.txt");
        Path dst = Paths.get("build", "notes_numbered.txt");
        Files.createDirectories(src.getParent());

        String[] lines = {
            "Lập trình mạng với Java I/O.",
            "BufferedReader hỗ trợ đọc từng dòng bằng readLine().",
            "BufferedWriter hỗ trợ ghi theo bộ đệm và newLine().",
            "Dùng StandardCharsets.UTF_8 để hiển thị đúng tiếng Việt.",
            "Gọi flush() giúp đẩy dữ liệu từ RAM buffer xuống tệp."
        };

        // 1. Ghi 5 dong bang BufferedWriter
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(src.toFile()), StandardCharsets.UTF_8))) {
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
            writer.flush();
        }

        // 2. Doc tung dong bang BufferedReader va ghi danh so dong sang tep moi
        System.out.println("=== DEMO BUFFERED CHARACTER STREAM ===");
        int lineNumber = 0;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(src.toFile()), StandardCharsets.UTF_8));
             BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(dst.toFile()), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String numbered = "[" + lineNumber + "] " + line;
                writer.write(numbered);
                writer.newLine();
                System.out.println(numbered);
            }
            writer.flush();
        }
        System.out.println("Da xu ly " + lineNumber + " dong -> " + dst);
    }
}
