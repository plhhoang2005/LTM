package client;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import server.UDPServer;

/**
 * Module 05 - UDP & Datagram: UDP Ping-Pong Client.
 *
 * Hỗ trợ 2 chế độ:
 * 1. Auto Ping-Pong (--auto <số gói>): gửi liên tiếp các gói PING, đo RTT (ms)
 *    và in bảng thống kê độ trễ + tỷ lệ mất gói.
 * 2. Tương tác console (mặc định khi chạy trong NetBeans): cho phép nhập IP Server,
 *    cổng UDP và gửi trực tiếp thông điệp PING hoặc chuỗi tùy ý.
 */
public class UDPClient {

    public static final String DEFAULT_HOST = "127.0.0.1";
    public static final int DEFAULT_PORT = UDPServer.DEFAULT_PORT;
    public static final int DEFAULT_TIMEOUT_MS = 3000;
    public static final int BUFFER_SIZE = 1024;

    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    /**
     * Kết quả một lượt gửi/nhận Ping-Pong qua UDP.
     */
    public static class PingResult {
        public final boolean received;
        public final String requestMessage;
        public final String responseMessage;
        public final double rttMs;
        public final String serverEndpoint;
        public final String errorMessage;

        public PingResult(boolean received, String requestMessage, String responseMessage,
                          double rttMs, String serverEndpoint, String errorMessage) {
            this.received = received;
            this.requestMessage = requestMessage;
            this.responseMessage = responseMessage;
            this.rttMs = rttMs;
            this.serverEndpoint = serverEndpoint;
            this.errorMessage = errorMessage;
        }
    }

    /**
     * Gửi một gói tin UDP và chờ phản hồi trong khoảng timeoutMs.
     */
    public static PingResult sendAndReceive(DatagramSocket socket, InetAddress serverAddress,
                                            int serverPort, String message) throws IOException {
        byte[] sendData = message.getBytes(StandardCharsets.UTF_8);
        DatagramPacket sendPacket = new DatagramPacket(
                sendData, sendData.length, serverAddress, serverPort);

        byte[] receiveBuffer = new byte[BUFFER_SIZE];
        DatagramPacket receivePacket = new DatagramPacket(receiveBuffer, receiveBuffer.length);

        long startNanos = System.nanoTime();
        socket.send(sendPacket);

        try {
            socket.receive(receivePacket);
            long elapsedNanos = System.nanoTime() - startNanos;
            double rttMs = elapsedNanos / 1_000_000.0;
            String response = new String(
                    receivePacket.getData(),
                    receivePacket.getOffset(),
                    receivePacket.getLength(),
                    StandardCharsets.UTF_8
            ).trim();
            String endpoint = receivePacket.getAddress().getHostAddress() + ":" + receivePacket.getPort();
            return new PingResult(true, message, response, rttMs, endpoint, null);
        } catch (SocketTimeoutException e) {
            long elapsedNanos = System.nanoTime() - startNanos;
            double rttMs = elapsedNanos / 1_000_000.0;
            return new PingResult(false, message, null, rttMs,
                    serverAddress.getHostAddress() + ":" + serverPort,
                    "Het thoi gian cho phan hoi (Timeout)");
        }
    }

    private static void runAutoPing(String host, int port, int count, int timeoutMs,
                                    int intervalMs, Path logPath) throws IOException {
        if (logPath != null && logPath.getParent() != null) {
            Files.createDirectories(logPath.getParent());
        }

        try (BufferedWriter logWriter = createLogWriter(logPath);
             DatagramSocket socket = new DatagramSocket()) {

            socket.setSoTimeout(timeoutMs);
            InetAddress serverAddr = InetAddress.getByName(host);

            log(logWriter, "============================================================");
            log(logWriter, "  UDP PING-PONG CLIENT - CHE DO TU DONG (AUTO BENCHMARK)");
            log(logWriter, "============================================================");
            log(logWriter, "Server muc tieu : " + host + " (" + serverAddr.getHostAddress() + "):" + port);
            log(logWriter, "Cong Client     : " + socket.getLocalPort());
            log(logWriter, "So goi PING     : " + count);
            log(logWriter, "Timeout moi goi : " + timeoutMs + " ms");
            log(logWriter, "------------------------------------------------------------");

            int received = 0;
            double minRtt = Double.MAX_VALUE;
            double maxRtt = 0.0;
            double totalRtt = 0.0;

            for (int i = 1; i <= count; i++) {
                // Goi dau tien gui chinh xac "Ping" -> nhan chinh xac "Pong" dung yeu cau de bai
                String payload = (i == 1) ? "Ping" : ("Ping #" + i);
                log(logWriter, String.format("[SEND #%d] -> %s:%d | Noi dung: \"%s\"",
                        i, serverAddr.getHostAddress(), port, payload));

                PingResult result = sendAndReceive(socket, serverAddr, port, payload);
                if (result.received) {
                    received++;
                    minRtt = Math.min(minRtt, result.rttMs);
                    maxRtt = Math.max(maxRtt, result.rttMs);
                    totalRtt += result.rttMs;
                    log(logWriter, String.format(
                            "[RECV #%d] <- %s | RTT = %.3f ms | Noi dung: \"%s\"",
                            i, result.serverEndpoint, result.rttMs, result.responseMessage));
                } else {
                    log(logWriter, String.format(
                            "[LOSS #%d] Khong nhan duoc PONG tu %s sau %.1f ms (%s)",
                            i, result.serverEndpoint, result.rttMs, result.errorMessage));
                }

                if (i < count && intervalMs > 0) {
                    try {
                        Thread.sleep(intervalMs);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }

            int lost = count - received;
            double lossPercent = count > 0 ? (lost * 100.0 / count) : 0.0;
            log(logWriter, "------------------------------------------------------------");
            log(logWriter, "THONG KE PING-PONG UDP:");
            log(logWriter, String.format("  Goi da gui : %d | Da nhan : %d | Mat goi : %d (%.1f%%)",
                    count, received, lost, lossPercent));
            if (received > 0) {
                log(logWriter, String.format("  RTT (ms)   : Min = %.3f | Avg = %.3f | Max = %.3f",
                        minRtt, totalRtt / received, maxRtt));
            }
            log(logWriter, "============================================================");
        }
    }

    private static void runInteractive(String defaultHost, int defaultPort, int timeoutMs,
                                       Path logPath) throws IOException {
        BufferedReader console = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        System.out.println("============================================================");
        System.out.println("  UDP PING-PONG CLIENT - MODULE 05 (UDP & DATAGRAM)");
        System.out.println("============================================================");

        System.out.print("Nhap IP/Hostname Server [" + defaultHost + "]: ");
        String hostInput = console.readLine();
        String host = (hostInput == null || hostInput.trim().isEmpty()) ? defaultHost : hostInput.trim();

        System.out.print("Nhap cong UDP Server [" + defaultPort + "]: ");
        String portInput = console.readLine();
        int port = (portInput == null || portInput.trim().isEmpty())
                ? defaultPort : Integer.parseInt(portInput.trim());

        System.out.println("\nChon che do chay:");
        System.out.println("  1. Tu dong gui 5 goi PING (do RTT & thong ke)");
        System.out.println("  2. Tuong tac thu cong (nhap PING / thong diep bat ky)");
        System.out.print("Lua chon [1]: ");
        String choice = console.readLine();

        if (choice == null || choice.trim().isEmpty() || "1".equals(choice.trim())) {
            runAutoPing(host, port, 5, timeoutMs, 300, logPath);
            return;
        }

        if (logPath != null && logPath.getParent() != null) {
            Files.createDirectories(logPath.getParent());
        }

        try (BufferedWriter logWriter = createLogWriter(logPath);
             DatagramSocket socket = new DatagramSocket()) {

            socket.setSoTimeout(timeoutMs);
            InetAddress serverAddr = InetAddress.getByName(host);

            log(logWriter, "Ket noi UDP toi " + serverAddr.getHostAddress() + ":" + port
                    + " (cong cuc bo: " + socket.getLocalPort() + ")");
            System.out.println("Nhap thong diep gui den Server (vi du: PING). Go 'exit' de thoat.");

            int seq = 0;
            while (true) {
                System.out.print("\nClient > ");
                String line = console.readLine();
                if (line == null || "exit".equalsIgnoreCase(line.trim())) {
                    log(logWriter, "[INFO] Nguoi dung da thoat UDP Client.");
                    break;
                }
                String msg = line.trim();
                if (msg.isEmpty()) {
                    msg = "Ping";
                }
                seq++;
                log(logWriter, String.format("[SEND #%d] -> %s:%d | \"%s\"",
                        seq, serverAddr.getHostAddress(), port, msg));

                PingResult result = sendAndReceive(socket, serverAddr, port, msg);
                if (result.received) {
                    log(logWriter, String.format(
                            "[RECV #%d] <- %s | RTT = %.3f ms | \"%s\"",
                            seq, result.serverEndpoint, result.rttMs, result.responseMessage));
                } else {
                    log(logWriter, String.format(
                            "[TIMEOUT #%d] %s sau %.1f ms",
                            seq, result.errorMessage, result.rttMs));
                }
            }
        }
    }

    private static BufferedWriter createLogWriter(Path logPath) throws IOException {
        if (logPath == null) {
            return null;
        }
        return Files.newBufferedWriter(
                logPath,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING
        );
    }

    private static void log(BufferedWriter writer, String message) throws IOException {
        String line = "[" + LocalDateTime.now().format(TIME_FMT) + "] " + message;
        System.out.println(line);
        if (writer != null) {
            writer.write(line);
            writer.newLine();
            writer.flush();
        }
    }

    public static void main(String[] args) {
        String host = DEFAULT_HOST;
        int port = DEFAULT_PORT;
        int timeoutMs = DEFAULT_TIMEOUT_MS;
        int autoCount = -1;
        int intervalMs = 300;
        Path logPath = Paths.get("results", "client.log");

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--host":
                    if (i + 1 < args.length) host = args[++i];
                    break;
                case "--port":
                    if (i + 1 < args.length) port = Integer.parseInt(args[++i]);
                    break;
                case "--auto":
                    autoCount = (i + 1 < args.length && !args[i + 1].startsWith("--"))
                            ? Integer.parseInt(args[++i]) : 5;
                    break;
                case "--timeout":
                    if (i + 1 < args.length) timeoutMs = Integer.parseInt(args[++i]);
                    break;
                case "--interval":
                    if (i + 1 < args.length) intervalMs = Integer.parseInt(args[++i]);
                    break;
                case "--log":
                    if (i + 1 < args.length) logPath = Paths.get(args[++i]);
                    break;
                default:
                    if (i == 0 && !args[i].startsWith("--")) {
                        host = args[i];
                    } else if (i == 1 && !args[i].startsWith("--")) {
                        port = Integer.parseInt(args[i]);
                    }
                    break;
            }
        }

        try {
            if (autoCount > 0) {
                runAutoPing(host, port, autoCount, timeoutMs, intervalMs, logPath);
            } else {
                runInteractive(host, port, timeoutMs, logPath);
            }
        } catch (IOException e) {
            System.err.println("[ERROR] Loi khi chay UDP Client: " + e.getMessage());
        }
    }
}
