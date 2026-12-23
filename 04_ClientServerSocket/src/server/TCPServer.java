package server;
import java.net.*;
import java.io.*;

public class TCPServer {
    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 5001;
        
        try (ServerSocket server = new ServerSocket(port)) {
            System.out.println("Listening on " + server.getLocalPort());
            while (true) {
                Socket socket = server.accept();
                handle(socket);
            }
        } 
    }
    public static void handle(Socket socket) {
        try (socket;
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), java.nio.charset.StandardCharsets.UTF_8));
             BufferedWriter out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), java.nio.charset.StandardCharsets.UTF_8))) {
            socket.setSoTimeout(30000);
            String line = in.readLine();
            if (line != null) {
                System.out.println("Received: " + line);
                out.write("Received OK"); out.newLine(); out.flush();
            }
        } catch (IOException e) { System.err.println(e.getMessage()); }
    }
}
