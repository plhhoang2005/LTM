import client.TCPClient;
import java.net.*;
import java.io.*;
import java.util.concurrent.*;
public class IntegrationTest {
    public static void main(String[] args) throws Exception {
        int port;
        try (ServerSocket s = new ServerSocket(0)) { port=s.getLocalPort(); }
        Process server = new ProcessBuilder(System.getProperty("java.home")+java.io.File.separator+"bin"+java.io.File.separator+"java", "-cp", System.getProperty("java.class.path"), "server.TCPServer", String.valueOf(port)).redirectErrorStream(true).start();
        ExecutorService pool = Executors.newFixedThreadPool(3);
        try {
            long deadline = System.nanoTime()+TimeUnit.SECONDS.toNanos(5);
            while (true) {
                try (Socket probe = new Socket("127.0.0.1",port)) { break; }
                catch (IOException e) { if (System.nanoTime()>deadline) throw e; Thread.sleep(50); }
            }
            CountDownLatch ready = new CountDownLatch(3);
            java.util.List<Future<String>> futures = new java.util.ArrayList<>();
            for(int i=0;i<3;i++) futures.add(pool.submit(() -> {
                try(Socket s = new Socket("127.0.0.1",port)) {
                    s.setSoTimeout(5000);
                    ready.countDown();
                    if(!ready.await(3,TimeUnit.SECONDS)) throw new AssertionError("Concurrent connections failed");
                    var out = new PrintWriter(s.getOutputStream(),true);
                    out.println("abc");
                    return new BufferedReader(new InputStreamReader(s.getInputStream())).readLine();
                }
            }));
            for(var f:futures) if(!"cba".equals(f.get(8,TimeUnit.SECONDS))) throw new AssertionError("Wrong response");
            for(String message : new String[]{"Hello","Tiếng Việt",""}) {
                String expected = new StringBuilder(message).reverse().toString();
                if(!expected.equals(TCPClient.request("127.0.0.1",port,message))) throw new AssertionError(message);
            }
            System.out.println("PASS");
        } finally { pool.shutdownNow(); server.destroyForcibly(); server.waitFor(); }
    }
}