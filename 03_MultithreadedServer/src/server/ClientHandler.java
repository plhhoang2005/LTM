package server;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
// Moi ket noi duoc xu ly boi mot worker rieng.
public class ClientHandler implements Runnable {
    private final Socket socket;
    public ClientHandler(Socket socket) { this.socket = socket; }
    @Override public void run() {
        try (socket;
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             BufferedWriter out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))) {
            socket.setSoTimeout(30000);
            String worker = Thread.currentThread().getName();
            System.out.println(worker + " connected " + socket.getRemoteSocketAddress());
            String line;
            while ((line = in.readLine()) != null) {
                String response = new StringBuilder(line).reverse().toString();
                out.write(response); out.newLine(); out.flush();
                System.out.println(worker + " processed: " + line);
            }
        } catch (IOException e) { System.err.println(e.getMessage()); }
    }
}