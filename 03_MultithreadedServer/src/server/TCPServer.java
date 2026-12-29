package server;
import java.net.*;
import java.io.*;
import java.util.concurrent.*;
public class TCPServer {
    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 5000;
        ThreadPoolExecutor pool = new ThreadPoolExecutor(4, 4, 0L, TimeUnit.MILLISECONDS, new ArrayBlockingQueue<>(16));
        try (ServerSocket server = new ServerSocket(port)) {
            System.out.println("Listening on " + server.getLocalPort());
            while (true) {
                Socket socket = server.accept();
                try { pool.execute(new ClientHandler(socket)); }
                catch (RejectedExecutionException e) { socket.close(); }
            }
        } finally { pool.shutdownNow(); }
    }
    
}
