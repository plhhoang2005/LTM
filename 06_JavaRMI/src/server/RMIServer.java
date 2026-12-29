package server;

import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.RemoteObject;
import remote.RemoteService;

/**
 * Module 06 - Java RMI: Phần 2 - RMI Server (Đăng ký dịch vụ vào RMI Registry).
 */
public class RMIServer {

    public static final int PORT = 1099;                 // Cổng mặc định của rmiregistry
    public static final String SERVICE_NAME = "MyService"; // Tên dịch vụ đăng ký trên Registry

    public static void main(String[] args) {
        try {
            // Bước 1: Khởi tạo đối tượng từ xa (tự động export và sinh Dynamic Stub)
            RemoteService service = new RemoteServiceImpl();
            System.out.println("[SERVER] Da tao RemoteServiceImpl.");
            System.out.println("[STUB  ] Stub sinh dong: " + RemoteObject.toStub(service).getClass().getName());

            // Bước 2: Kết nối đến tiến trình rmiregistry đang chạy ở cổng 1099
            // (Nếu chưa mở rmiregistry bên ngoài, tự khởi tạo Registry nhúng để chạy nhanh trên NetBeans)
            Registry registry;
            try {
                registry = LocateRegistry.getRegistry("127.0.0.1", PORT);
                registry.list(); // Kiểm tra kết nối tới rmiregistry độc lập
                System.out.println("[REGISTRY] Da ket noi toi rmiregistry doc lap tai cong " + PORT);
            } catch (RemoteException e) {
                registry = LocateRegistry.createRegistry(PORT);
                System.out.println("[REGISTRY] Da khoi tao RMI Registry nhung tai cong " + PORT);
            }

            // Bước 3: Đăng ký (rebind) đối tượng dịch vụ với tên "MyService" lên Registry
            registry.rebind(SERVICE_NAME, service);
            System.out.println("[READY ] RMI Server da dang ky \"" + SERVICE_NAME + "\" thanh cong!");
            System.out.println("Dang cho Client goi phuong thuc tu xa...");
        } catch (Exception e) {
            System.err.println("Loi RMI Server: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
