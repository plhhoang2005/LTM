package remote;

import java.rmi.Remote;
import java.rmi.RemoteException;

/**
 * Module 06 - Java RMI: Phần 1 - Remote Interface.
 *
 * Khai báo các phương thức cho phép Client gọi từ xa trên Server.
 * Bắt buộc: kế thừa java.rmi.Remote và mọi phương thức phải throws RemoteException.
 */
public interface RemoteService extends Remote {

    // Phương thức chào hỏi từ xa
    String sayHello(String name) throws RemoteException;

    // Phương thức tính tổng hai số nguyên từ xa (tương tự ví dụ Bài 10)
    int add(int a, int b) throws RemoteException;
}
