package client;

import java.nio.charset.StandardCharsets;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.Scanner;
import remote.RemoteService;
import server.RMIServer;

/**
 * Module 06 - Java RMI: Phần 3 - RMI Client (Tra cứu Stub và gọi phương thức từ xa).
 */
public class RMIClient {

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {
            // Địa chỉ máy chạy RMI Registry (mặc định 127.0.0.1, có thể truyền IP LAN qua args[0])
            String host = (args.length > 0) ? args[0] : "127.0.0.1";

            // Bước 1: Kết nối đến RMI Registry trên cổng 1099
            Registry registry = LocateRegistry.getRegistry(host, RMIServer.PORT);

            // Bước 2: Tra cứu (lookup) tên dịch vụ -> nhận về đối tượng Stub (Proxy)
            RemoteService stub = (RemoteService) registry.lookup(RMIServer.SERVICE_NAME);
            System.out.println("[REGISTRY] Lookup thanh cong dich vu \"" + RMIServer.SERVICE_NAME + "\"");
            System.out.println("[1. STUB ] Doi tuong nhan duoc la Dynamic Stub: " + stub.getClass().getName());
            System.out.println("Thu tu xu ly RMI: [1. Stub] -> [2. Skeleton / RMI Runtime] -> [3. Server]");
            System.out.println("----------------------------------------------------------------");

            // Bước 3: Gọi phương thức từ xa 1 - sayHello()
            String name = (args.length > 1) ? args[1] : "Sinh vien LTM";
            System.out.println("[1. STUB ] Dang dong goi & gui loi goi: sayHello(\"" + name + "\")...");
            String greeting = stub.sayHello(name);
            System.out.println("[KET QUA ] " + greeting);

            // Bước 4: Gọi phương thức từ xa 2 - add(a, b)
            int a, b;
            if (args.length >= 4) {
                a = Integer.parseInt(args[2]);
                b = Integer.parseInt(args[3]);
            } else {
                System.out.print("\nNhap so nguyen a: ");
                a = scanner.nextInt();
                System.out.print("Nhap so nguyen b: ");
                b = scanner.nextInt();
            }

            System.out.println("[1. STUB ] Dang dong goi & gui loi goi: add(" + a + ", " + b + ")...");
            int sum = stub.add(a, b);
            System.out.println("[KET QUA ] " + a + " + " + b + " = " + sum);
        } catch (Exception e) {
            System.err.println("Loi RMI Client: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
