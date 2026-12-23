package client;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import remote.RemoteService;
import server.RMIServer;

/**
 * Module 06 - Java RMI: RMI Client.
 *
 * Kết nối tới RMI Registry, tra cứu (lookup) Stub của dịch vụ RemoteService,
 * minh họa chi tiết quá trình truyền lời gọi phương thức từ xa qua Stub -> JRMP -> Server
 * và hỗ trợ cả chế độ demo tự động (--auto) lẫn tương tác trực tiếp trên console.
 */
public class RMIClient {

    public static final String DEFAULT_HOST = "127.0.0.1";
    public static final int DEFAULT_PORT = RMIServer.DEFAULT_PORT;
    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    private static void log(BufferedWriter writer, String message) throws IOException {
        String line = "[" + LocalDateTime.now().format(TIME_FMT) + "] " + message;
        System.out.println(line);
        if (writer != null) {
            writer.write(line);
            writer.newLine();
            writer.flush();
        }
    }

    private static BufferedWriter createLogWriter(Path logPath) throws IOException {
        if (logPath == null) {
            return null;
        }
        if (logPath.getParent() != null) {
            Files.createDirectories(logPath.getParent());
        }
        return Files.newBufferedWriter(
                logPath,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING
        );
    }

    private static RemoteService connectAndInspectStub(String host, int port, BufferedWriter logWriter)
            throws Exception {
        log(logWriter, "======================================================================");
        log(logWriter, "  JAVA RMI CLIENT - MODULE 06 (KIEN TRUC JAVA RMI)");
        log(logWriter, "======================================================================");
        log(logWriter, "[STEP 1] Ket noi toi RMI Registry tai " + host + ":" + port + "...");
        Registry registry = LocateRegistry.getRegistry(host, port);

        String[] boundNames = registry.list();
        log(logWriter, "[REGISTRY] Cac dich vu dang dang ky: " + Arrays.toString(boundNames));

        log(logWriter, "[STEP 2] Tra cuu (lookup) dich vu \"" + RemoteService.SERVICE_NAME + "\"...");
        long lookupStart = System.nanoTime();
        RemoteService service = (RemoteService) registry.lookup(RemoteService.SERVICE_NAME);
        double lookupMs = (System.nanoTime() - lookupStart) / 1_000_000.0;

        log(logWriter, String.format("[STUB]   Da nhan Stub tu Registry (%.3f ms):", lookupMs));
        log(logWriter, "         - Runtime Class   : " + service.getClass().getName());
        log(logWriter, "         - Is Dynamic Proxy: " + Proxy.isProxyClass(service.getClass()));
        log(logWriter, "         - Stub Detail     : " + service.toString());
        log(logWriter, "[FLOW]   Thu tu xu ly RMI: [1. Stub (Client Proxy)] -> [2. Skeleton / RMI Runtime (UnicastServerRef)] -> [3. Server (RemoteServiceImpl)]");
        log(logWriter, "----------------------------------------------------------------------");
        return service;
    }

    private static void runAutoDemo(String host, int port, String clientName, Path logPath) throws Exception {
        try (BufferedWriter logWriter = createLogWriter(logPath)) {
            RemoteService service = connectAndInspectStub(host, port, logWriter);

            // 1. sayHello
            log(logWriter, "[CALL 1] [1. STUB] Dong goi & gui loi goi: service.sayHello(\"" + clientName + "\") -> [2. SKELETON/RMI Runtime] -> [3. SERVER]");
            long t1 = System.nanoTime();
            String helloRes = service.sayHello(clientName);
            double ms1 = (System.nanoTime() - t1) / 1_000_000.0;
            log(logWriter, String.format("[RESP 1] [STUB <- SERVER] (%.3f ms) -> %s", ms1, helloRes));

            // 2. calculate (+)
            log(logWriter, "[CALL 2] [1. STUB] Dong goi & gui loi goi: service.calculate(25.5, 14.5, \"+\") -> [2. SKELETON/RMI Runtime] -> [3. SERVER]");
            long t2 = System.nanoTime();
            double sum = service.calculate(25.5, 14.5, "+");
            double ms2 = (System.nanoTime() - t2) / 1_000_000.0;
            log(logWriter, String.format("[RESP 2] [STUB <- SERVER] (%.3f ms) -> 25.5 + 14.5 = %.2f", ms2, sum));

            // 3. calculate (*)
            log(logWriter, "[CALL 3] [1. STUB] Dong goi & gui loi goi: service.calculate(12.0, 8.0, \"*\") -> [2. SKELETON/RMI Runtime] -> [3. SERVER]");
            long t3 = System.nanoTime();
            double prod = service.calculate(12.0, 8.0, "*");
            double ms3 = (System.nanoTime() - t3) / 1_000_000.0;
            log(logWriter, String.format("[RESP 3] [STUB <- SERVER] (%.3f ms) -> 12.0 * 8.0 = %.2f", ms3, prod));

            // 4. reverseAndStats
            String sampleText = "Lap trinh mang Java RMI";
            log(logWriter, "[CALL 4] [1. STUB] Dong goi & gui loi goi: service.reverseAndStats(\"" + sampleText + "\") -> [2. SKELETON/RMI Runtime] -> [3. SERVER]");
            long t4 = System.nanoTime();
            String revRes = service.reverseAndStats(sampleText);
            double ms4 = (System.nanoTime() - t4) / 1_000_000.0;
            log(logWriter, String.format("[RESP 4] [STUB <- SERVER] (%.3f ms) -> %s", ms4, revRes));

            // 5. Exception propagation demo (divide by zero)
            log(logWriter, "[CALL 5] [1. STUB] Dong goi & gui loi goi: service.calculate(10.0, 0.0, \"/\") (kiem tra truyen ngoai le)");
            long t5 = System.nanoTime();
            try {
                service.calculate(10.0, 0.0, "/");
            } catch (IllegalArgumentException ex) {
                double ms5 = (System.nanoTime() - t5) / 1_000_000.0;
                log(logWriter, String.format(
                        "[RESP 5] [STUB <- SERVER] (%.3f ms) -> Nhan ngoai le tu Server: %s: %s",
                        ms5, ex.getClass().getSimpleName(), ex.getMessage()));
            }

            // 6. getServerInfo
            log(logWriter, "[CALL 6] [1. STUB] Dong goi & gui loi goi: service.getServerInfo() -> [2. SKELETON/RMI Runtime] -> [3. SERVER]");
            long t6 = System.nanoTime();
            String info = service.getServerInfo();
            double ms6 = (System.nanoTime() - t6) / 1_000_000.0;
            log(logWriter, String.format("[RESP 6] [STUB <- SERVER] (%.3f ms) -> %s", ms6, info));

            log(logWriter, "----------------------------------------------------------------------");
            log(logWriter, "[DONE]   Hoan tat 6 loi goi phuong thuc tu xa qua Java RMI.");
            log(logWriter, "======================================================================");
        }
    }

    private static void runInteractive(String defaultHost, int defaultPort, Path logPath) throws Exception {
        BufferedReader console = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        System.out.println("======================================================================");
        System.out.println("  JAVA RMI CLIENT - CHE DO TUONG TAC");
        System.out.println("======================================================================");

        System.out.print("Nhap IP/Hostname RMI Registry [" + defaultHost + "]: ");
        String hostInput = console.readLine();
        String host = (hostInput == null || hostInput.trim().isEmpty()) ? defaultHost : hostInput.trim();

        System.out.print("Nhap cong RMI Registry [" + defaultPort + "]: ");
        String portInput = console.readLine();
        int port = (portInput == null || portInput.trim().isEmpty())
                ? defaultPort : Integer.parseInt(portInput.trim());

        try (BufferedWriter logWriter = createLogWriter(logPath)) {
            RemoteService service = connectAndInspectStub(host, port, logWriter);

            while (true) {
                System.out.println("\nChon phuong thuc goi tu xa:");
                System.out.println("  1. sayHello(tenClient)");
                System.out.println("  2. calculate(a, b, toanTu)");
                System.out.println("  3. reverseAndStats(chuoi)");
                System.out.println("  4. getServerInfo()");
                System.out.println("  0. Thoat");
                System.out.print("Lua chon: ");

                String choice = console.readLine();
                if (choice == null || "0".equals(choice.trim())) {
                    log(logWriter, "[INFO] Nguoi dung da thoat RMI Client.");
                    break;
                }

                try {
                    switch (choice.trim()) {
                        case "1":
                            System.out.print("Nhap ten cua ban: ");
                            String name = console.readLine();
                            long t1 = System.nanoTime();
                            String r1 = service.sayHello(name);
                            log(logWriter, String.format("[sayHello] (%.3f ms) -> %s",
                                    (System.nanoTime() - t1) / 1_000_000.0, r1));
                            break;
                        case "2":
                            System.out.print("Nhap so a: ");
                            double a = Double.parseDouble(console.readLine().trim());
                            System.out.print("Nhap so b: ");
                            double b = Double.parseDouble(console.readLine().trim());
                            System.out.print("Nhap toan tu (+, -, *, /): ");
                            String op = console.readLine().trim();
                            long t2 = System.nanoTime();
                            double r2 = service.calculate(a, b, op);
                            log(logWriter, String.format("[calculate] (%.3f ms) -> %.4f %s %.4f = %.4f",
                                    (System.nanoTime() - t2) / 1_000_000.0, a, op, b, r2));
                            break;
                        case "3":
                            System.out.print("Nhap chuoi can xu ly: ");
                            String text = console.readLine();
                            long t3 = System.nanoTime();
                            String r3 = service.reverseAndStats(text);
                            log(logWriter, String.format("[reverseAndStats] (%.3f ms) -> %s",
                                    (System.nanoTime() - t3) / 1_000_000.0, r3));
                            break;
                        case "4":
                            long t4 = System.nanoTime();
                            String r4 = service.getServerInfo();
                            log(logWriter, String.format("[getServerInfo] (%.3f ms) -> %s",
                                    (System.nanoTime() - t4) / 1_000_000.0, r4));
                            break;
                        default:
                            System.out.println("Lua chon khong hop le!");
                    }
                } catch (Exception ex) {
                    log(logWriter, "[REMOTE-ERROR] " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
                }
            }
        }
    }

    public static void main(String[] args) {
        String host = DEFAULT_HOST;
        int port = DEFAULT_PORT;
        boolean autoMode = false;
        String clientName = "SinhVien_LTM";
        Path logPath = Paths.get("results", "client.log");

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--host":
                    if (i + 1 < args.length) host = args[++i];
                    break;
                case "--port":
                    if (i + 1 < args.length) port = Integer.parseInt(args[++i]);
                    break;
                case "--auto":
                    autoMode = true;
                    break;
                case "--name":
                    if (i + 1 < args.length) clientName = args[++i];
                    break;
                case "--log":
                    if (i + 1 < args.length) logPath = Paths.get(args[++i]);
                    break;
                default:
                    if (i == 0 && !args[i].startsWith("--")) {
                        host = args[i];
                    } else if (i == 1 && !args[i].startsWith("--")) {
                        port = Integer.parseInt(args[i]);
                    }
                    break;
            }
        }

        try {
            if (autoMode) {
                runAutoDemo(host, port, clientName, logPath);
            } else {
                runInteractive(host, port, logPath);
            }
        } catch (Exception e) {
            System.err.println("[ERROR] Khong the goi dich vu RMI tai " + host + ":" + port + " -> " + e.getMessage());
            e.printStackTrace();
        }
    }
}
