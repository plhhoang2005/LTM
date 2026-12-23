import client.UDPClient;
import java.io.BufferedWriter;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import server.UDPServer;

/**
 * Kiểm thử tích hợp tự động cho Module 05 - UDP & Datagram.
 * Không phụ thuộc thư viện ngoài để chạy trực tiếp trong Apache NetBeans (Java with Ant).
 */
public class UDPIntegrationTest {

    private static int passed = 0;
    private static int failed = 0;
    private static final StringBuilder report = new StringBuilder();

    private static void assertTrue(String testName, boolean condition, String detail) {
        if (condition) {
            passed++;
            String line = String.format("[PASS] %-42s | %s", testName, detail);
            System.out.println(line);
            report.append(line).append(System.lineSeparator());
        } else {
            failed++;
            String line = String.format("[FAIL] %-42s | %s", testName, detail);
            System.err.println(line);
            report.append(line).append(System.lineSeparator());
        }
    }

    public static void main(String[] args) throws Exception {
        int testPort = 19876;
        String header = "=== KET QUA KIEM THU TU DONG - MODULE 05 (UDP & DATAGRAM) ===" + System.lineSeparator()
                + "Thoi gian: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                + System.lineSeparator()
                + "-----------------------------------------------------------------------";
        System.out.println(header);
        report.append(header).append(System.lineSeparator());

        UDPServer server = new UDPServer(testPort, null);
        Thread serverThread = new Thread(() -> {
            try {
                server.start();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, "UDPServer-TestThread");
        serverThread.setDaemon(true);
        serverThread.start();
        Thread.sleep(400);

        try (DatagramSocket clientSocket = new DatagramSocket()) {
            clientSocket.setSoTimeout(1500);
            InetAddress localhost = InetAddress.getByName("127.0.0.1");

            // Test 1: Basic "Ping" -> "Pong" (exact match per rubric)
            UDPClient.PingResult r1 = UDPClient.sendAndReceive(clientSocket, localhost, testPort, "Ping");
            assertTrue("TC01: Basic \"Ping\" -> \"Pong\"",
                    r1.received && "Pong".equals(r1.responseMessage),
                    "Response=\"" + r1.responseMessage + "\", RTT=" + String.format("%.3f ms", r1.rttMs));

            // Test 2: Indexed "Ping #1" -> "Pong #1 ..."
            UDPClient.PingResult r2 = UDPClient.sendAndReceive(clientSocket, localhost, testPort, "Ping #1");
            assertTrue("TC02: Indexed \"Ping #1\" -> \"Pong #1\"",
                    r2.received && r2.responseMessage != null && r2.responseMessage.startsWith("Pong #1"),
                    "Response=\"" + r2.responseMessage + "\", RTT=" + String.format("%.3f ms", r2.rttMs));

            // Test 3: UTF-8 Vietnamese message echo
            String vnMsg = "Xin chao Lap trinh mang UDP!";
            UDPClient.PingResult r3 = UDPClient.sendAndReceive(clientSocket, localhost, testPort, vnMsg);
            assertTrue("TC03: Echo custom message",
                    r3.received && r3.responseMessage != null && r3.responseMessage.contains(vnMsg),
                    "Response=\"" + r3.responseMessage + "\"");

            // Test 4: Sequential 5 Ping packets (0% loss on loopback)
            int okCount = 0;
            for (int i = 1; i <= 5; i++) {
                UDPClient.PingResult ri = UDPClient.sendAndReceive(clientSocket, localhost, testPort, "Ping #" + i);
                if (ri.received && ri.responseMessage.startsWith("Pong #" + i)) {
                    okCount++;
                }
            }
            assertTrue("TC04: 5 goi PING lien tiep (0% mat goi)",
                    okCount == 5,
                    "Thanh cong " + okCount + "/5 goi");

            // Test 5: Timeout when sending to unused UDP port
            try (DatagramSocket timeoutSocket = new DatagramSocket()) {
                timeoutSocket.setSoTimeout(500);
                UDPClient.PingResult r5 = UDPClient.sendAndReceive(timeoutSocket, localhost, 19999, "PING");
                assertTrue("TC05: Xu ly Timeout khi cong dong",
                        !r5.received && r5.errorMessage != null,
                        "Trang thai=" + r5.errorMessage + " (" + String.format("%.1f ms", r5.rttMs) + ")");
            }

            // Cleanly stop server
            UDPClient.PingResult rShutdown = UDPClient.sendAndReceive(clientSocket, localhost, testPort, "SHUTDOWN");
            assertTrue("TC06: SHUTDOWN xac nhan dung Server",
                    rShutdown.received && rShutdown.responseMessage.startsWith("PONG_SHUTDOWN_ACK"),
                    "Response=\"" + rShutdown.responseMessage + "\"");
        } finally {
            server.stop();
        }

        String summary = "-----------------------------------------------------------------------" + System.lineSeparator()
                + String.format("TONG KET: %d PASS / %d FAIL (Tong: %d test cases)", passed, failed, passed + failed);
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
