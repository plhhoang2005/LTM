package client;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
public class TCPClient {
    public static String request(String host, int port, String message) throws IOException {
        if (message.contains("\n") || message.contains("\r")) throw new IllegalArgumentException("Single line only");
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 3000);
            socket.setSoTimeout(5000);
            try (BufferedWriter out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                out.write(message); out.newLine(); out.flush();
                String response = in.readLine();
                if (response == null) throw new EOFException("Server closed connection");
                return response;
            }
        }
    }
    public static void main(String[] args) throws IOException {
        String host = args.length > 0 ? args[0] : "127.0.0.1";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 5001;
        System.out.print("Nhap chuoi: ");
        String message = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8)).readLine();
        if (message != null) System.out.println("Server: " + request(host, port, message));
    }
}