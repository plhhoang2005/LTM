package server;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;

/**
 * Module 05 - UDP & Datagram: UDP Server (Phản hồi "Ping" -> "Pong").
 */
public class UDPServer {

    public static final int PORT = 9876; // Cổng UDP cố định của Server

    public static void main(String[] args) {
        // Ưu tiên IPv4 để khi chạy "netstat -ano -p udp | findstr :9876" hiển thị rõ 0.0.0.0:9876
        System.setProperty("java.net.preferIPv4Stack", "true");

        // Bước 1: Tạo DatagramSocket gắn vào cổng 9876 (try-with-resources tự đóng socket khi thoát)
        try (DatagramSocket serverSocket = new DatagramSocket(PORT)) {
            System.out.println("=== UDP SERVER DANG LANG NGHE TAI CONG " + PORT + " ===");
            System.out.println("Dia chi IP may nay: " + InetAddress.getLocalHost().getHostAddress());
            System.out.println("Kiem tra cong bang lenh: netstat -ano -p udp | findstr :" + PORT);

            byte[] buffer = new byte[1024]; // Bộ đệm 1024 bytes dùng để chứa dữ liệu gói tin đến

            // Bước 2: Vòng lặp lắng nghe liên tục các gói tin UDP từ Client
            while (true) {
                // Tạo DatagramPacket rỗng để nhận dữ liệu
                DatagramPacket receivePacket = new DatagramPacket(buffer, buffer.length);
                serverSocket.receive(receivePacket); // Chờ (block) đến khi có gói tin tới

                // Giải mã dữ liệu byte nhận được thành chuỗi UTF-8
                String message = new String(
                        receivePacket.getData(), 0, receivePacket.getLength(), StandardCharsets.UTF_8
                ).trim();

                // Lấy địa chỉ IP và cổng nguồn của Client trực tiếp từ gói tin nhận được
                InetAddress clientIP = receivePacket.getAddress();
                int clientPort = receivePacket.getPort();
                System.out.println("[NHAN] Tu " + clientIP.getHostAddress() + ":" + clientPort
                        + " -> \"" + message + "\"");

                // Bước 3: Tạo nội dung phản hồi theo giao thức Ping -> Pong
                String reply;
                if ("Ping".equalsIgnoreCase(message)) {
                    reply = "Pong";
                } else if ("EXIT_SERVER".equalsIgnoreCase(message)) {
                    reply = "Server stopped";
                } else {
                    reply = "Pong: " + message;
                }

                // Bước 4: Đóng gói chuỗi phản hồi và gửi ngược lại đúng IP + Port của Client
                byte[] sendData = reply.getBytes(StandardCharsets.UTF_8);
                DatagramPacket sendPacket = new DatagramPacket(
                        sendData, sendData.length, clientIP, clientPort
                );
                serverSocket.send(sendPacket);
                System.out.println("[GUI ] Den " + clientIP.getHostAddress() + ":" + clientPort
                        + " -> \"" + reply + "\"");

                if ("EXIT_SERVER".equalsIgnoreCase(message)) {
                    break;
                }
            }
        } catch (Exception e) {
            System.err.println("Loi UDP Server: " + e.getMessage());
        }
    }
}
