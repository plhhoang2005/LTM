package server;

import java.io.BufferedWriter;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Module 05 - UDP & Datagram: UDP Ping-Pong Server.
 *
 * Sử dụng DatagramSocket và DatagramPacket để lắng nghe các gói tin UDP từ Client.
 * Khi nhận được chuỗi "PING" (hoặc "PING ..."), Server phản hồi lại "PONG" tương ứng.
 * Hỗ trợ ghi log chi tiết ra console và tệp results/server.log để phục vụ báo cáo.
 */
public class UDPServer {

    public static final int DEFAULT_PORT = 9876;
    public static final int BUFFER_SIZE = 1024;
    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    private final int port;
    private final Path logPath;
    private volatile boolean running = true;
    private DatagramSocket socket;
    private final AtomicInteger receivedCount = new AtomicInteger(0);
    private final AtomicInteger sentCount = new AtomicInteger(0);

    public UDPServer(int port, Path logPath) {
        this.port = port;
        this.logPath = logPath;
    }

    public void start() throws IOException {
        if (logPath != null && logPath.getParent() != null) {
            Files.createDirectories(logPath.getParent());
        }

        try (BufferedWriter logWriter = createLogWriter()) {
            socket = new DatagramSocket(port);
            log(logWriter, "============================================================");
            log(logWriter, "  UDP PING-PONG SERVER - MODULE 05 (UDP & DATAGRAM)");
            log(logWriter, "============================================================");
            log(logWriter, "Trang thai    : DANG LANG NGHE (UDP)");
            log(logWriter, "Cong UDP      : " + socket.getLocalPort());
            log(logWriter, "Dia chi cuc bo: 127.0.0.1 (localhost)");
            for (String ip : getLocalIPv4Addresses()) {
                log(logWriter, "Dia chi LAN   : " + ip + " (dung de ket noi tu may khac)");
            }
            log(logWriter, "Lenh kiem tra : netstat -ano -p udp | findstr :" + socket.getLocalPort());
            log(logWriter, "Nhan Ctrl+C hoac gui 'SHUTDOWN' de dung Server.");
            log(logWriter, "------------------------------------------------------------");

            byte[] receiveBuffer = new byte[BUFFER_SIZE];
            DatagramPacket receivePacket = new DatagramPacket(receiveBuffer, receiveBuffer.length);

            while (running) {
                try {
                    // Reset độ dài buffer trước mỗi lần receive (tránh cắt dữ liệu gói sau)
                    receivePacket.setLength(receiveBuffer.length);
                    socket.receive(receivePacket);

                    int seq = receivedCount.incrementAndGet();
                    InetAddress clientAddress = receivePacket.getAddress();
                    int clientPort = receivePacket.getPort();
                    int payloadBytes = receivePacket.getLength();
                    String receivedMsg = new String(
                            receivePacket.getData(),
                            receivePacket.getOffset(),
                            payloadBytes,
                            StandardCharsets.UTF_8
                    ).trim();

                    log(logWriter, String.format(
                            "[RECV #%d] Tu %s:%d | %d bytes | Noi dung: \"%s\"",
                            seq, clientAddress.getHostAddress(), clientPort, payloadBytes, receivedMsg));

                    String responseMsg = buildResponse(receivedMsg);
                    byte[] responseData = responseMsg.getBytes(StandardCharsets.UTF_8);
                    DatagramPacket sendPacket = new DatagramPacket(
                            responseData, responseData.length, clientAddress, clientPort);
                    socket.send(sendPacket);
                    int sentSeq = sentCount.incrementAndGet();

                    log(logWriter, String.format(
                            "[SEND #%d] Den %s:%d | %d bytes | Noi dung: \"%s\"",
                            sentSeq, clientAddress.getHostAddress(), clientPort,
                            responseData.length, responseMsg));

                    if ("SHUTDOWN".equalsIgnoreCase(receivedMsg)) {
                        log(logWriter, "[INFO] Nhan lenh SHUTDOWN. Dang dung UDP Server...");
                        running = false;
                    }
                } catch (SocketException se) {
                    if (running) {
                        log(logWriter, "[ERROR] Loi socket: " + se.getMessage());
                    }
                }
            }

            log(logWriter, "------------------------------------------------------------");
            log(logWriter, String.format(
                    "[SUMMARY] Tong goi da nhan: %d | Tong goi da phan hoi: %d",
                    receivedCount.get(), sentCount.get()));
            log(logWriter, "[INFO] UDP Server da dung an toan.");
        } finally {
            stop();
        }
    }

    /**
     * Xây dựng thông điệp phản hồi theo giao thức Ping -> Pong.
     */
    public static String buildResponse(String message) {
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS"));
        if (message.isEmpty()) {
            return "Pong (Empty payload) | ServerTime=" + now;
        }
        String upper = message.toUpperCase();
        if (upper.equals("PING")) {
            return "Pong";
        }
        if (upper.startsWith("PING ")) {
            String suffix = message.substring(5).trim();
            return "Pong " + suffix + " | ServerTime=" + now;
        }
        if (upper.equals("SHUTDOWN")) {
            return "PONG_SHUTDOWN_ACK | ServerTime=" + now;
        }
        return "Pong (Echo: " + message + ") | ServerTime=" + now;
    }

    public void stop() {
        running = false;
        if (socket != null && !socket.isClosed()) {
            socket.close();
        }
    }

    public int getPort() {
        return socket != null ? socket.getLocalPort() : port;
    }

    private BufferedWriter createLogWriter() throws IOException {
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

    private void log(BufferedWriter writer, String message) throws IOException {
        String line = "[" + LocalDateTime.now().format(TIME_FMT) + "] " + message;
        System.out.println(line);
        if (writer != null) {
            writer.write(line);
            writer.newLine();
            writer.flush();
        }
    }

    private static List<String> getLocalIPv4Addresses() {
        List<String> addresses = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) {
                    continue;
                }
                Enumeration<InetAddress> inetAddresses = ni.getInetAddresses();
                while (inetAddresses.hasMoreElements()) {
                    InetAddress addr = inetAddresses.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        addresses.add(addr.getHostAddress() + " (" + ni.getDisplayName() + ")");
                    }
                }
            }
        } catch (SocketException ignored) {
            // Bỏ qua nếu không truy vấn được danh sách card mạng
        }
        return addresses;
    }

    public static void main(String[] args) {
        // Ưu tiên IPv4 để cổng hiển thị rõ ràng dưới mục UDP 0.0.0.0:9876 khi kiểm tra bằng netstat -ano -p udp
        System.setProperty("java.net.preferIPv4Stack", "true");

        int port = DEFAULT_PORT;
        Path logPath = Paths.get("results", "server.log");

        for (int i = 0; i < args.length; i++) {
            if ("--port".equalsIgnoreCase(args[i]) && i + 1 < args.length) {
                port = Integer.parseInt(args[++i]);
            } else if ("--log".equalsIgnoreCase(args[i]) && i + 1 < args.length) {
                logPath = Paths.get(args[++i]);
            } else if (!args[i].startsWith("--") && i == 0) {
                port = Integer.parseInt(args[i]);
            }
        }

        UDPServer server = new UDPServer(port, logPath);
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop, "UDPServer-ShutdownHook"));

        try {
            server.start();
        } catch (IOException e) {
            System.err.println("[FATAL] Khong the khoi dong UDP Server tren cong " + port + ": " + e.getMessage());
        }
    }
}
