package remote;

import java.rmi.Remote;
import java.rmi.RemoteException;

/**
 * Module 06 - Java RMI: Remote Interface.
 *
 * Định nghĩa hợp đồng (contract) các phương thức có thể được gọi từ xa giữa
 * RMIClient và RMIServer thông qua Stub và RMI Registry.
 * Mọi phương thức trong Remote Interface bắt buộc khai báo throws RemoteException.
 */
public interface RemoteService extends Remote {

    /**
     * Tên định danh dịch vụ đăng ký trên RMI Registry.
     */
    String SERVICE_NAME = "LTMRemoteService";

    /**
     * Chào hỏi từ xa, trả về thông tin phản hồi từ Server.
     *
     * @param clientName Tên Client gọi dịch vụ
     * @return Thông điệp phản hồi kèm thời gian và thông tin máy chủ
     * @throws RemoteException Nếu có lỗi truyền thông mạng RMI
     */
    String sayHello(String clientName) throws RemoteException;

    /**
     * Thực hiện phép tính số học cơ bản (+, -, *, /) trên máy chủ từ xa.
     *
     * @param a        Toán hạng thứ nhất
     * @param b        Toán hạng thứ hai
     * @param operator Toán tử: "+", "-", "*", "/"
     * @return Kết quả phép tính
     * @throws RemoteException          Nếu có lỗi truyền thông mạng RMI
     * @throws IllegalArgumentException Nếu toán tử không hợp lệ hoặc chia cho 0
     */
    double calculate(double a, double b, String operator) throws RemoteException;

    /**
     * Xử lý chuỗi trên máy chủ từ xa: đảo ngược chuỗi và thống kê ký tự/từ.
     *
     * @param input Chuỗi đầu vào (hỗ trợ UTF-8)
     * @return Chuỗi kết quả gồm chuỗi đảo ngược, số ký tự và số từ
     * @throws RemoteException Nếu có lỗi truyền thông mạng RMI
     */
    String reverseAndStats(String input) throws RemoteException;

    /**
     * Lấy thông tin trạng thái của RMI Server và tổng số lượt gọi từ xa đã phục vụ.
     *
     * @return Thông tin hệ thống và bộ đếm lượt gọi trên Server
     * @throws RemoteException Nếu có lỗi truyền thông mạng RMI
     */
    String getServerInfo() throws RemoteException;
}
