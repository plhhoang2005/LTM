package bytestream;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Objects;

/**
 * Module 01 - Byte Stream & Character Stream.
 * Dich vu minh hoa xu ly du lieu nhi phan bang Byte Stream:
 * FileInputStream, FileOutputStream, DataInputStream, DataOutputStream.
 */
public class ByteStreamService {

    /**
     * Ket qua sao chep tep bang Byte Stream.
     */
    public static class CopyReport {
        public final String method;
        public final long totalBytes;
        public final double elapsedMs;
        public final String sha256Source;
        public final String sha256Dest;
        public final boolean identical;

        public CopyReport(String method, long totalBytes, double elapsedMs,
                          String sha256Source, String sha256Dest) {
            this.method = method;
            this.totalBytes = totalBytes;
            this.elapsedMs = elapsedMs;
            this.sha256Source = sha256Source;
            this.sha256Dest = sha256Dest;
            this.identical = Objects.equals(sha256Source, sha256Dest);
        }
    }

    /**
     * Ban ghi du lieu kieu nguyen thuy de minh hoa DataOutputStream / DataInputStream.
     */
    public static class PrimitiveRecord {
        public final int studentId;
        public final double gpa;
        public final boolean active;
        public final String fullName;

        public PrimitiveRecord(int studentId, double gpa, boolean active, String fullName) {
            this.studentId = studentId;
            this.gpa = gpa;
            this.active = active;
            this.fullName = fullName;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }
            if (!(obj instanceof PrimitiveRecord other)) {
                return false;
            }
            return this.studentId == other.studentId
                    && Double.compare(this.gpa, other.gpa) == 0
                    && this.active == other.active
                    && Objects.equals(this.fullName, other.fullName);
        }

        @Override
        public int hashCode() {
            return Objects.hash(studentId, gpa, active, fullName);
        }

        @Override
        public String toString() {
            return String.format(
                    "PrimitiveRecord{studentId=%d, gpa=%.2f, active=%s, fullName='%s'}",
                    studentId, gpa, active, fullName);
        }
    }

    private ByteStreamService() {
    }

    /**
     * Tao tep nhi phan mau co header "LTM1" va day du gia tri byte 0x00..0xFF lap lai.
     */
    public static void createSampleBinaryFile(Path file, int sizeBytes) throws IOException {
        if (file.getParent() != null) {
            Files.createDirectories(file.getParent());
        }
        byte[] header = new byte[]{'L', 'T', 'M', '1'};
        byte[] data = new byte[Math.max(sizeBytes, header.length)];
        System.arraycopy(header, 0, data, 0, header.length);
        for (int i = header.length; i < data.length; i++) {
            data[i] = (byte) ((i - header.length) & 0xFF);
        }
        try (FileOutputStream fos = new FileOutputStream(file.toFile())) {
            fos.write(data);
        }
    }

    /**
     * Sao chep tep tung byte mot bang FileInputStream.read() va FileOutputStream.write(int).
     */
    public static CopyReport copyFileByteByByte(Path src, Path dst) throws IOException {
        if (dst.getParent() != null) {
            Files.createDirectories(dst.getParent());
        }
        long totalBytes = 0;
        long startNs = System.nanoTime();
        try (FileInputStream fis = new FileInputStream(src.toFile());
             FileOutputStream fos = new FileOutputStream(dst.toFile())) {
            int b;
            while ((b = fis.read()) != -1) {
                fos.write(b);
                totalBytes++;
            }
        }
        double elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0;
        return new CopyReport(
                "FileInputStream/FileOutputStream (byte-by-byte)",
                totalBytes,
                elapsedMs,
                computeSha256(src),
                computeSha256(dst)
        );
    }

    /**
     * Sao chep tep theo tung khoi mang byte[] bang FileInputStream va FileOutputStream.
     */
    public static CopyReport copyFileWithBuffer(Path src, Path dst, int chunkSize) throws IOException {
        if (dst.getParent() != null) {
            Files.createDirectories(dst.getParent());
        }
        byte[] buffer = new byte[chunkSize];
        long totalBytes = 0;
        long startNs = System.nanoTime();
        try (FileInputStream fis = new FileInputStream(src.toFile());
             FileOutputStream fos = new FileOutputStream(dst.toFile())) {
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                fos.write(buffer, 0, bytesRead);
                totalBytes += bytesRead;
            }
        }
        double elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0;
        return new CopyReport(
                "FileInputStream/FileOutputStream (byte[" + chunkSize + "])",
                totalBytes,
                elapsedMs,
                computeSha256(src),
                computeSha256(dst)
        );
    }

    /**
     * Doc toi da maxBytes dau tien cua tep va tra ve chuoi Hex Dump (offset + hex + ASCII).
     */
    public static String readHexPreview(Path file, int maxBytes) throws IOException {
        byte[] data = new byte[maxBytes];
        int totalRead = 0;
        try (FileInputStream fis = new FileInputStream(file.toFile())) {
            while (totalRead < maxBytes) {
                int r = fis.read(data, totalRead, maxBytes - totalRead);
                if (r == -1) {
                    break;
                }
                totalRead += r;
            }
        }

        StringBuilder sb = new StringBuilder();
        for (int offset = 0; offset < totalRead; offset += 16) {
            sb.append(String.format("%04X: ", offset));
            int lineLen = Math.min(16, totalRead - offset);
            for (int i = 0; i < 16; i++) {
                if (i < lineLen) {
                    sb.append(String.format("%02X ", data[offset + i] & 0xFF));
                } else {
                    sb.append("   ");
                }
                if (i == 7) {
                    sb.append(' ');
                }
            }
            sb.append(" |");
            for (int i = 0; i < lineLen; i++) {
                int val = data[offset + i] & 0xFF;
                sb.append(val >= 32 && val <= 126 ? (char) val : '.');
            }
            sb.append('|').append(System.lineSeparator());
        }
        return sb.toString();
    }

    /**
     * Ghi kieu du lieu nguyen thuy ra tep nhi phan bang DataOutputStream.
     */
    public static void writePrimitives(Path file, PrimitiveRecord record) throws IOException {
        if (file.getParent() != null) {
            Files.createDirectories(file.getParent());
        }
        try (DataOutputStream dos = new DataOutputStream(new FileOutputStream(file.toFile()))) {
            dos.writeInt(record.studentId);
            dos.writeDouble(record.gpa);
            dos.writeBoolean(record.active);
            dos.writeUTF(record.fullName);
        }
    }

    /**
     * Doc kieu du lieu nguyen thuy tu tep nhi phan bang DataInputStream.
     */
    public static PrimitiveRecord readPrimitives(Path file) throws IOException {
        try (DataInputStream dis = new DataInputStream(new FileInputStream(file.toFile()))) {
            int studentId = dis.readInt();
            double gpa = dis.readDouble();
            boolean active = dis.readBoolean();
            String fullName = dis.readUTF();
            return new PrimitiveRecord(studentId, gpa, active, fullName);
        }
    }

    /**
     * Tinh ma bam SHA-256 cua tep qua FileInputStream.
     */
    public static String computeSha256(Path file) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            try (FileInputStream fis = new FileInputStream(file.toFile())) {
                int n;
                while ((n = fis.read(buffer)) != -1) {
                    digest.update(buffer, 0, n);
                }
            }
            byte[] hash = digest.digest();
            StringBuilder hex = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                hex.append(String.format("%02x", b & 0xFF));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Thuat toan SHA-256 khong kha dung", e);
        }
    }

    /**
     * Co tinh doc tep UTF-8 bang FileInputStream roi ep (char) b de minh hoa loi mojibake.
     */
    public static String readCorruptedUtf8AsRawBytes(Path utf8File) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (FileInputStream fis = new FileInputStream(utf8File.toFile())) {
            int b;
            while ((b = fis.read()) != -1) {
                sb.append((char) b);
            }
        }
        return sb.toString();
    }
}
