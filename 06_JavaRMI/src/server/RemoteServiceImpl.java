package server;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import remote.RemoteService;

/**
 * Module 06 - Java RMI: Phần 2 - Cài đặt đối tượng từ xa (Server Implementation).
 *
 * Kế thừa UnicastRemoteObject để Java tự xuất bản (export) đối tượng này qua mạng
 * và sinh Stub tương ứng.
 */
public class RemoteServiceImpl extends UnicastRemoteObject implements RemoteService {

    // Hàm khởi tạo bắt buộc khai báo throws RemoteException
    public RemoteServiceImpl() throws RemoteException {
        super(); // Export đối tượng từ xa lên một cổng TCP JRMP
    }

    @Override
    public String sayHello(String name) throws RemoteException {
        // Minh họa thứ tự xử lý phía Server: RMI Runtime (thay thế Skeleton từ Java 2+) -> Server Impl
        System.out.println("[2. SKELETON / RMI Runtime] Nhan yeu cau sayHello() -> giai goi tham so & chuyen den Server");
        String result = "Xin chao " + name + "! Phan hoi tu Java RMI Server.";
        System.out.println("[3. SERVER - RemoteServiceImpl] Thuc thi sayHello(\"" + name + "\") -> Tra ve Stub");
        return result;
    }

    @Override
    public int add(int a, int b) throws RemoteException {
        System.out.println("[2. SKELETON / RMI Runtime] Nhan yeu cau add() -> giai goi tham so & chuyen den Server");
        int sum = a + b;
        System.out.println("[3. SERVER - RemoteServiceImpl] Thuc thi add(" + a + ", " + b + ") = " + sum + " -> Tra ve Stub");
        return sum;
    }
}
