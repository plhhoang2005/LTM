import bytestream.ByteStreamService;
import bytestream.ByteStreamService.CopyReport;
import bytestream.ByteStreamService.PrimitiveRecord;
import charstream.CharacterStreamService;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Kiem thu tu dong cho Module 01 - Byte Stream & Character Stream.
 * Khong phu thuoc thu vien ngoai de chay truc tiep trong Apache NetBeans (Java with Ant).
 */
public class ByteCharacterStreamTest {

    private static int passed = 0;
    private static int failed = 0;
    private static final StringBuilder report = new StringBuilder();

    private static void assertTrue(String testName, boolean condition, String detail) {
        if (condition) {
            passed++;
            String line = String.format("[PASS] %-46s | %s", testName, detail);
            System.out.println(line);
            report.append(line).append(System.lineSeparator());
        } else {
            failed++;
            String line = String.format("[FAIL] %-46s | %s", testName, detail);
            System.err.println(line);
            report.append(line).append(System.lineSeparator());
        }
    }

    public static void main(String[] args) throws Exception {
        Path testDir = Paths.get("build", "test_data");
        Files.createDirectories(testDir);

        String header = "=== KET QUA KIEM THU TU DONG - MODULE 01 (BYTE & CHARACTER STREAM) ==="
                + System.lineSeparator()
                + "Thoi gian: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                + System.lineSeparator()
                + "-----------------------------------------------------------------------";
        System.out.println(header);
        report.append(header).append(System.lineSeparator());

        // TC01: Byte Stream copy byte-by-byte 16 KB binary file (0x00..0xFF)
        Path bin16k = testDir.resolve("bin_16k.dat");
        Path binCopySingle = testDir.resolve("bin_16k_single.dat");
        int size16k = 16 * 1024;
        ByteStreamService.createSampleBinaryFile(bin16k, size16k);
        CopyReport r1 = ByteStreamService.copyFileByteByByte(bin16k, binCopySingle);
        assertTrue("TC01: Byte Stream copy byte-by-byte (16 KB)",
                r1.identical && r1.totalBytes == size16k,
                String.format("Bytes=%d, Time=%.3f ms, SHA256=%s...",
                        r1.totalBytes, r1.elapsedMs, r1.sha256Dest.substring(0, 12)));

        // TC02: Byte Stream copy using byte[4096]
        Path binCopyChunk = testDir.resolve("bin_16k_chunk.dat");
        CopyReport r2 = ByteStreamService.copyFileWithBuffer(bin16k, binCopyChunk, 4096);
        assertTrue("TC02: Byte Stream copy byte[4096] (16 KB)",
                r2.identical && Files.size(binCopyChunk) == size16k,
                String.format("Bytes=%d, Time=%.3f ms, SHA256=%s...",
                        r2.totalBytes, r2.elapsedMs, r2.sha256Dest.substring(0, 12)));

        // TC03: Character Stream UTF-8 Vietnamese & Unicode round-trip
        Path vnFile = testDir.resolve("vn_utf8.txt");
        String vnText = "Lập trình mạng: Tiếng Việt có dấu (ă â đ ê ô ơ ư) — ✓ ★ ∑\nDòng thứ 2!";
        CharacterStreamService.writeTextFile(vnFile, vnText, StandardCharsets.UTF_8);
        String vnRead = CharacterStreamService.readTextFile(vnFile, StandardCharsets.UTF_8);
        assertTrue("TC03: Character Stream UTF-8 tieng Viet",
                vnText.equals(vnRead),
                "Chars=" + vnRead.length() + ", Bytes=" + Files.size(vnFile));

        // TC04: Encoding conversion UTF-8 -> UTF-16BE -> UTF-8
        Path vnUtf16 = testDir.resolve("vn_utf16be.txt");
        Path vnBack = testDir.resolve("vn_back_utf8.txt");
        CharacterStreamService.copyTextFile(
                vnFile, vnUtf16, StandardCharsets.UTF_8, StandardCharsets.UTF_16BE);
        CharacterStreamService.copyTextFile(
                vnUtf16, vnBack, StandardCharsets.UTF_16BE, StandardCharsets.UTF_8);
        String vnRestored = CharacterStreamService.readTextFile(vnBack, StandardCharsets.UTF_8);
        assertTrue("TC04: Chuyen ma UTF-8 -> UTF-16BE -> UTF-8",
                vnText.equals(vnRestored) && Files.size(vnUtf16) != Files.size(vnFile),
                String.format("UTF-8=%d B, UTF-16BE=%d B, Restored=%d B",
                        Files.size(vnFile), Files.size(vnUtf16), Files.size(vnBack)));

        // TC05: Mojibake illustration when reading UTF-8 as raw (char) bytes
        String corrupted = ByteStreamService.readCorruptedUtf8AsRawBytes(vnFile);
        assertTrue("TC05: Minh hoa mojibake (Byte doc UTF-8)",
                !vnText.equals(corrupted) && corrupted.length() > vnText.length(),
                "RawLen=" + corrupted.length() + " != CharLen=" + vnText.length());

        // TC06: Binary corruption when copied via UTF-8 Character Stream
        Path binCorrupted = testDir.resolve("bin_16k_corrupted.dat");
        CharacterStreamService.copyBinaryWronglyWithCharStream(bin16k, binCorrupted);
        String origSha = ByteStreamService.computeSha256(bin16k);
        String wrongSha = ByteStreamService.computeSha256(binCorrupted);
        assertTrue("TC06: Minh hoa hong file nhi phan (Char UTF-8)",
                !origSha.equals(wrongSha),
                String.format("Orig=%d B (%s...) != Wrong=%d B (%s...)",
                        Files.size(bin16k), origSha.substring(0, 8),
                        Files.size(binCorrupted), wrongSha.substring(0, 8)));

        // TC07: DataOutputStream / DataInputStream primitive types
        Path primFile = testDir.resolve("primitive_test.dat");
        PrimitiveRecord expectedRec = new PrimitiveRecord(22110099, 3.95, true, "Trần Thị Ngọc Ánh");
        ByteStreamService.writePrimitives(primFile, expectedRec);
        PrimitiveRecord actualRec = ByteStreamService.readPrimitives(primFile);
        assertTrue("TC07: DataOutput/InputStream kieu nguyen thuy",
                expectedRec.equals(actualRec),
                "Loaded=" + actualRec);

        String summary = "-----------------------------------------------------------------------"
                + System.lineSeparator()
                + String.format("TONG KET: %d PASS / %d FAIL (Tong: %d test cases)",
                passed, failed, passed + failed);
        System.out.println(summary);
        report.append(summary).append(System.lineSeparator());

        Path outPath = Paths.get("results", "test_results.txt");
        Files.createDirectories(outPath.getParent());
        try (BufferedWriter writer = Files.newBufferedWriter(
                outPath, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            writer.write(report.toString());
        }

        if (failed > 0) {
            System.exit(1);
        }
    }
}
