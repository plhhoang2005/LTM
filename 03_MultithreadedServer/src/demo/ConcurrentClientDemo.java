package demo;
import client.TCPClient;
import java.util.concurrent.*;
public class ConcurrentClientDemo {
    public static void main(String[] args) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(3);
        CountDownLatch start = new CountDownLatch(1);
        try {
            java.util.List<Future<String>> results = new java.util.ArrayList<>();
            for (int i=1;i<=3;i++) {
                String message = "Client " + i;
                results.add(pool.submit(() -> { start.await(); return message + " -> " + TCPClient.request("127.0.0.1",5000,message); }));
            }
            start.countDown();
            for (Future<String> result : results) System.out.println(result.get(10,TimeUnit.SECONDS));
        } finally { pool.shutdownNow(); }
    }
}