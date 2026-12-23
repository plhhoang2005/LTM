import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import server.UDPServer;

/**
 * Kiểm thử cơ bản cho Module 05 - UDP & Datagram.
 */
public class UDPIntegrationTest {

    private static String sendUdp(DatagramSocket socket, InetAddress ip, int port, String msg) throws Exception {
        byte[] data = msg.getBytes(StandardCharsets.UTF_8);
        socket.send(new DatagramPacket(data, data.length, ip, port));

        byte[] buf = new byte[1024];
        DatagramPacket recv = new DatagramPacket(buf, buf.length);
        socket.receive(recv);
        return new String(recv.getData(), 0, recv.getLength(), StandardCharsets.UTF_8).trim();
    }

    public static void main(String[] args) throws Exception {
        // Khởi động UDPServer trên luồng nền
        Thread serverThread = new Thread(() -> UDPServer.main(new String[0]));
        serverThread.setDaemon(true);
        serverThread.start();
        Thread.sleep(500);

        InetAddress localhost = InetAddress.getByName("127.0.0.1");
        int passed = 0;

        try (DatagramSocket client = new DatagramSocket()) {
            client.setSoTimeout(1500);

            // Test 1: Gửi "Ping" -> nhận đúng "Pong"
            String r1 = sendUdp(client, localhost, UDPServer.PORT, "Ping");
            if (!"Pong".equals(r1)) throw new AssertionError("TC01 FAIL: " + r1);
            System.out.println("[PASS] TC01: Gui \"Ping\" -> Nhan \"" + r1 + "\"");
            passed++;

            // Test 2: Gửi chuỗi tùy ý -> nhận "Pong: ..."
            String r2 = sendUdp(client, localhost, UDPServer.PORT, "Xin chao UDP");
            if (!"Pong: Xin chao UDP".equals(r2)) throw new AssertionError("TC02 FAIL: " + r2);
            System.out.println("[PASS] TC02: Gui chuoi tuy y -> Nhan \"" + r2 + "\"");
            passed++;

            // Test 3: Kiểm tra Timeout khi gửi tới cổng không tồn tại
            try (DatagramSocket timeoutSocket = new DatagramSocket()) {
                timeoutSocket.setSoTimeout(500);
                try {
                    sendUdp(timeoutSocket, localhost, 19999, "Ping");
                    throw new AssertionError("TC03 FAIL: Khong nem SocketTimeoutException");
                } catch (SocketTimeoutException expected) {
                    System.out.println("[PASS] TC03: Bat dung SocketTimeoutException khi cong dong");
                    passed++;
                }
            }

            // Dừng Server an toàn
            sendUdp(client, localhost, UDPServer.PORT, "EXIT_SERVER");
        }

        System.out.println("TONG KET MODULE 05: " + passed + "/3 PASS");
    }
}
