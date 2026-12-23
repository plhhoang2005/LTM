package charstream;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Module 01 - Byte Stream & Character Stream.
 * Dich vu minh hoa xu ly du lieu van ban Unicode bang Character Stream:
 * InputStreamReader, OutputStreamWriter (ke thua tu Reader / Writer).
 */
public class CharacterStreamService {

    /**
     * Ket qua thong ke noi dung tep van ban doc qua Character Stream.
     */
    public static class TextStats {
        public final long charCount;
        public final long lineCount;
        public final long wordCount;
        public final long utf8ByteCount;
        public final double elapsedMs;

        public TextStats(long charCount, long lineCount, long wordCount,
                         long utf8ByteCount, double elapsedMs) {
            this.charCount = charCount;
            this.lineCount = lineCount;
            this.wordCount = wordCount;
            this.utf8ByteCount = utf8ByteCount;
            this.elapsedMs = elapsedMs;
        }
    }

    private CharacterStreamService() {
    }

    /**
     * Ghi van ban ra tep voi bang ma chi dinh bang OutputStreamWriter.
     */
    public static void writeTextFile(Path file, String content, Charset charset) throws IOException {
        if (file.getParent() != null) {
            Files.createDirectories(file.getParent());
        }
        try (OutputStreamWriter writer =
                     new OutputStreamWriter(new FileOutputStream(file.toFile()), charset)) {
            writer.write(content);
        }
    }

    /**
     * Doc toan bo noi dung van ban tu tep voi bang ma chi dinh bang InputStreamReader.
     */
    public static String readTextFile(Path file, Charset charset) throws IOException {
        StringBuilder sb = new StringBuilder();
        char[] buffer = new char[4096];
        try (InputStreamReader reader =
                     new InputStreamReader(new FileInputStream(file.toFile()), charset)) {
            int charsRead;
            while ((charsRead = reader.read(buffer)) != -1) {
                sb.append(buffer, 0, charsRead);
            }
        }
        return sb.toString();
    }

    /**
     * Sao chep va chuyen doi bang ma tep van ban (vi du UTF-8 <-> UTF-16BE).
     */
    public static long copyTextFile(Path src, Path dst, Charset srcCharset, Charset dstCharset)
            throws IOException {
        if (dst.getParent() != null) {
            Files.createDirectories(dst.getParent());
        }
        long totalChars = 0;
        char[] buffer = new char[4096];
        try (InputStreamReader reader =
                     new InputStreamReader(new FileInputStream(src.toFile()), srcCharset);
             OutputStreamWriter writer =
                     new OutputStreamWriter(new FileOutputStream(dst.toFile()), dstCharset)) {
            int charsRead;
            while ((charsRead = reader.read(buffer)) != -1) {
                writer.write(buffer, 0, charsRead);
                totalChars += charsRead;
            }
        }
        return totalChars;
    }

    /**
     * Phan tich so ky tu, so dong, so tu va so byte UTF-8 cua tep van ban.
     */
    public static TextStats analyzeTextFile(Path file, Charset charset) throws IOException {
        long startNs = System.nanoTime();
        String content = readTextFile(file, charset);
        double elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0;

        long charCount = content.length();
        long lineCount = 0;
        if (!content.isEmpty()) {
            lineCount = 1;
            for (int i = 0; i < content.length(); i++) {
                if (content.charAt(i) == '\n') {
                    lineCount++;
                }
            }
            if (content.endsWith("\n")) {
                lineCount--;
            }
        }

        String trimmed = content.trim();
        long wordCount = trimmed.isEmpty() ? 0 : trimmed.split("\\s+").length;
        long utf8ByteCount = content.getBytes(StandardCharsets.UTF_8).length;

        return new TextStats(charCount, lineCount, wordCount, utf8ByteCount, elapsedMs);
    }

    /**
     * Co tinh sao chep tep nhi phan bang Character Stream UTF-8 de minh hoa
     * cac byte khong hop le bi thay the thanh U+FFFD (EF BF BD), lam hong tep.
     */
    public static void copyBinaryWronglyWithCharStream(Path src, Path dst) throws IOException {
        copyTextFile(src, dst, StandardCharsets.UTF_8, StandardCharsets.UTF_8);
    }
}
