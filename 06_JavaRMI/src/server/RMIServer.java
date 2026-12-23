package server;

import java.io.BufferedWriter;
import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.RemoteObject;
import java.rmi.server.UnicastRemoteObject;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.List;
import remote.RemoteService;

/**
 * Module 06 - Java RMI: RMI Server.
 *
 * Khởi tạo đối tượng từ xa RemoteServiceImpl, kết nối đến RMI Registry (mặc định cổng 1099),
 * đăng ký dịch vụ bằng rebind() và in thông tin chi tiết về Stub & Registry.
 */
public class RMIServer {

    public static final int DEFAULT_PORT = 1099;
    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    private static synchronized void log(BufferedWriter writer, String message) {
        String line = "[" + LocalDateTime.now().format(TIME_FMT) + "] " + message;
        System.out.println(line);
        if (writer != null) {
            try {
                writer.write(line);
                writer.newLine();
                writer.flush();
            } catch (IOException ignored) {
                // Bỏ qua lỗi ghi file log
            }
        }
    }

    private static List<String> getLocalIPv4Addresses() {
        List<String> list = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> nis = NetworkInterface.getNetworkInterfaces();
            while (nis.hasMoreElements()) {
                NetworkInterface ni = nis.nextElement();
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) {
                    continue;
                }
                Enumeration<InetAddress> addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress addr = addrs.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        list.add(addr.getHostAddress() + " (" + ni.getDisplayName() + ")");
                    }
                }
            }
        } catch (SocketException ignored) {
            // Bỏ qua
        }
        return list;
    }

    public static void main(String[] args) {
        int port = DEFAULT_PORT;
        String hostname = "127.0.0.1";
        boolean externalOnly = false;
        boolean forceEmbedded = false;
        Path logPath = Paths.get("results", "server.log");

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--port":
                    if (i + 1 < args.length) port = Integer.parseInt(args[++i]);
                    break;
                case "--host":
                    if (i + 1 < args.length) hostname = args[++i];
                    break;
                case "--external-only":
                    externalOnly = true;
                    break;
                case "--embedded":
                    forceEmbedded = true;
                    break;
                case "--log":
                    if (i + 1 < args.length) logPath = Paths.get(args[++i]);
                    break;
                default:
                    if (i == 0 && !args[i].startsWith("--")) {
                        port = Integer.parseInt(args[i]);
                    }
                    break;
            }
        }

        // Đặt java.rmi.server.hostname giúp Stub nhúng đúng địa chỉ IP khi gọi giữa 2 máy
        if (System.getProperty("java.rmi.server.hostname") == null) {
            System.setProperty("java.rmi.server.hostname", hostname);
        }

        BufferedWriter logWriter = null;
        try {
            if (logPath != null && logPath.getParent() != null) {
                Files.createDirectories(logPath.getParent());
                logWriter = Files.newBufferedWriter(
                        logPath,
                        StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE,
                        StandardOpenOption.TRUNCATE_EXISTING
                );
            }

            final BufferedWriter writerRef = logWriter;
            log(writerRef, "======================================================================");
            log(writerRef, "  JAVA RMI SERVER - MODULE 06 (KIEN TRUC JAVA RMI)");
            log(writerRef, "======================================================================");
            log(writerRef, "java.rmi.server.hostname : " + System.getProperty("java.rmi.server.hostname"));
            log(writerRef, "Cong RMI Registry        : " + port);
            log(writerRef, "Ten dich vu (bind name)  : " + RemoteService.SERVICE_NAME);
            for (String ip : getLocalIPv4Addresses()) {
                log(writerRef, "Dia chi LAN (tham khao)  : " + ip);
            }

            // Bước 1: Tạo & export đối tượng từ xa (sinh Dynamic Stub)
            log(writerRef, "----------------------------------------------------------------------");
            log(writerRef, "[STEP 1] Khoi tao va export RemoteServiceImpl (UnicastRemoteObject)...");
            RemoteServiceImpl service = new RemoteServiceImpl(writerRef);
            Remote stub = RemoteObject.toStub(service);
            log(writerRef, "[STUB]   Stub da duoc sinh dong boi RMI Runtime:");
            log(writerRef, "         - Class : " + stub.getClass().getName());
            log(writerRef, "         - Ref   : " + stub.toString());
            log(writerRef, "[NOTE]   Trong Java RMI hien dai (Java 17+), Skeleton tinh da bi loai bo;");
            log(writerRef, "         RMI Runtime (UnicastServerRef) truc tiep giai goi va dieu phoi yeu cau.");

            // Bước 2: Kết nối RMI Registry độc lập (rmiregistry) hoặc tạo Registry nhúng
            log(writerRef, "[STEP 2] Ket noi den RMI Registry tai cong " + port + "...");
            Registry registry;
            if (forceEmbedded) {
                registry = LocateRegistry.createRegistry(port);
                log(writerRef, "[REGISTRY] Da khoi tao RMI Registry nhung (LocateRegistry.createRegistry) tai cong " + port);
            } else {
                Registry externalRegistry = LocateRegistry.getRegistry("127.0.0.1", port);
                try {
                    externalRegistry.list(); // Kiểm tra rmiregistry độc lập đang chạy
                    registry = externalRegistry;
                    log(writerRef, "[REGISTRY] Da ket noi thanh cong den tien trinh rmiregistry doc lap tai 127.0.0.1:" + port);
                } catch (RemoteException ex) {
                    if (externalOnly) {
                        log(writerRef, "[ERROR] Khong tim thay rmiregistry doc lap tai cong " + port + ": " + ex.getMessage());
                        log(writerRef, "[HINT]  Hay khoi dong 'rmiregistry " + port + "' tu thu muc build/classes truoc.");
                        UnicastRemoteObject.unexportObject(service, true);
                        System.exit(1);
                        return;
                    }
                    log(writerRef, "[REGISTRY] Khong thay rmiregistry doc lap -> tu dong khoi tao Registry nhung tai cong " + port);
                    registry = LocateRegistry.createRegistry(port);
                }
            }

            // Bước 3: Đăng ký (bind/rebind) Stub vào RMI Registry
            log(writerRef, "[STEP 3] Dang ky dich vu \"" + RemoteService.SERVICE_NAME + "\" vao RMI Registry...");
            registry.rebind(RemoteService.SERVICE_NAME, service);
            log(writerRef, "[BOUND]  URL dich vu: rmi://" + System.getProperty("java.rmi.server.hostname")
                    + ":" + port + "/" + RemoteService.SERVICE_NAME);
            log(writerRef, "[LIST]   Danh sach dich vu hien co tren Registry: " + Arrays.toString(registry.list()));
            log(writerRef, "----------------------------------------------------------------------");
            log(writerRef, "[READY]  RMI Server san sang tiep nhan loi goi phuong thuc tu xa tu Client!");

            final Registry regRef = registry;
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    regRef.unbind(RemoteService.SERVICE_NAME);
                } catch (Exception ignored) {
                    // Bỏ qua nếu registry đã dừng trước
                }
                try {
                    UnicastRemoteObject.unexportObject(service, true);
                } catch (Exception ignored) {
                    // Bỏ qua
                }
                log(writerRef, "[INFO] RMI Server da go dang ky dich vu va dung an toan.");
                if (writerRef != null) {
                    try {
                        writerRef.close();
                    } catch (IOException ignored) {
                        // Bỏ qua
                    }
                }
            }, "RMIServer-ShutdownHook"));

            // Giữ JVM sống để tiếp nhận lời gọi từ xa
            Object keepAliveLock = new Object();
            synchronized (keepAliveLock) {
                keepAliveLock.wait();
            }
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            System.err.println("[FATAL] Loi khoi dong RMI Server: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
