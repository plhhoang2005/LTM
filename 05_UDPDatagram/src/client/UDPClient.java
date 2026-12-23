package client;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import server.UDPServer;

/**
 * Module 05 - UDP & Datagram: UDP Client (Gửi "Ping" -> Nhận "Pong").
 */
public class UDPClient {

    public static void main(String[] args) {
        // Mở DatagramSocket phía Client (hệ điều hành tự cấp phát cổng tạm thời)
        try (DatagramSocket clientSocket = new DatagramSocket();
             Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {

            // Đặt thời gian chờ phản hồi tối đa 3 giây (tránh treo vô hạn nếu gói UDP bị mất)
            clientSocket.setSoTimeout(3000);

            // Bước 1: Nhập địa chỉ IP Server (Enter để dùng mặc định 127.0.0.1; nhập IP LAN khi chạy 2 máy)
            String serverHost;
            if (args.length > 0) {
                serverHost = args[0];
            } else {
                System.out.print("Nhap IP Server (Enter de dung 127.0.0.1): ");
                String input = scanner.nextLine().trim();
                serverHost = input.isEmpty() ? "127.0.0.1" : input;
            }

            InetAddress serverIP = InetAddress.getByName(serverHost);
            int serverPort = UDPServer.PORT;
            System.out.println("Da san sang gui UDP toi " + serverIP.getHostAddress() + ":" + serverPort);
            System.out.println("Nhap 'Ping' (hoac chuoi bat ky) de gui, nhap 'exit' de thoat.");

            // Bước 2: Gửi và nhận gói tin UDP
            while (true) {
                String message;
                if (args.length > 1) {
                    message = args[1]; // Hỗ trợ truyền trực tiếp chuỗi cần gửi qua tham số dòng lệnh
                } else {
                    System.out.print("\nClient nhap tin nhan [Ping]: ");
                    String line = scanner.nextLine().trim();
                    if ("exit".equalsIgnoreCase(line)) {
                        break;
                    }
                    message = line.isEmpty() ? "Ping" : line;
                }

                // Đóng gói chuỗi cần gửi thành DatagramPacket kèm IP và cổng đích của Server
                byte[] sendData = message.getBytes(StandardCharsets.UTF_8);
                DatagramPacket sendPacket = new DatagramPacket(
                        sendData, sendData.length, serverIP, serverPort
                );

                // Gửi gói tin đi và đo thời gian khứ hồi (RTT)
                long startTime = System.nanoTime();
                clientSocket.send(sendPacket);
                System.out.println("[GUI ] -> \"" + message + "\"");

                // Chuẩn bị DatagramPacket rỗng để đón phản hồi "Pong" từ Server
                byte[] receiveBuffer = new byte[1024];
                DatagramPacket receivePacket = new DatagramPacket(receiveBuffer, receiveBuffer.length);

                try {
                    clientSocket.receive(receivePacket);
                    double rttMs = (System.nanoTime() - startTime) / 1_000_000.0;

                    String reply = new String(
                            receivePacket.getData(), 0, receivePacket.getLength(), StandardCharsets.UTF_8
                    ).trim();
                    System.out.printf("[NHAN] <- \"%s\" (RTT = %.2f ms)%n", reply, rttMs);
                } catch (SocketTimeoutException e) {
                    System.out.println("[LOI ] Het thoi gian cho phan hoi (Timeout 3s - goi tin co the bi mat).");
                }

                // Nếu chạy bằng tham số dòng lệnh (args) thì gửi 1 lần rồi thoát
                if (args.length > 1) {
                    break;
                }
            }
        } catch (Exception e) {
            System.err.println("Loi UDP Client: " + e.getMessage());
        }
    }
}
