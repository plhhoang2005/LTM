package server;

import java.io.BufferedWriter;
import java.io.IOException;
import java.net.InetAddress;
import java.rmi.RemoteException;
import java.rmi.server.RemoteServer;
import java.rmi.server.ServerNotActiveException;
import java.rmi.server.UnicastRemoteObject;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicInteger;
import remote.RemoteService;

/**
 * Module 06 - Java RMI: Remote Object Implementation.
 *
 * Kế thừa UnicastRemoteObject để tự động xuất bản (export) đối tượng qua giao thức JRMP.
 * Khi Client gọi phương thức qua Stub, RMI Runtime (UnicastServerRef - đảm nhiệm vai trò
 * thay thế Skeleton từ Java 2+) sẽ giải tuần tự hóa tham số (unmarshalling) và điều phối
 * vào các phương thức trong lớp này.
 */
public class RemoteServiceImpl extends UnicastRemoteObject implements RemoteService {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    private final Instant startTime;
    private final AtomicInteger invocationCounter = new AtomicInteger(0);
    private final transient BufferedWriter logWriter;

    public RemoteServiceImpl(BufferedWriter logWriter) throws RemoteException {
        super();
        this.startTime = Instant.now();
        this.logWriter = logWriter;
    }

    @Override
    public String sayHello(String clientName) throws RemoteException {
        int callId = invocationCounter.incrementAndGet();
        long startNs = System.nanoTime();
        String safeName = (clientName == null || clientName.trim().isEmpty()) ? "Anonymous" : clientName.trim();
        String host = resolveLocalHost();
        String now = LocalDateTime.now().format(TIME_FMT);

        String response = String.format(
                "Xin chao %s! Phan hoi tu RMI Server (%s) luc %s [Luot goi #%d]",
                safeName, host, now, callId);

        logInvocation(callId, "sayHello(\"" + safeName + "\")", response, startNs);
        return response;
    }

    @Override
    public double calculate(double a, double b, String operator) throws RemoteException {
        int callId = invocationCounter.incrementAndGet();
        long startNs = System.nanoTime();
        String op = (operator == null) ? "" : operator.trim();
        String callSignature = String.format("calculate(%.4f, %.4f, \"%s\")", a, b, op);

        double result;
        switch (op) {
            case "+":
                result = a + b;
                break;
            case "-":
                result = a - b;
                break;
            case "*":
                result = a * b;
                break;
            case "/":
                if (b == 0.0) {
                    logInvocation(callId, callSignature, "THROW IllegalArgumentException (Chia cho 0)", startNs);
                    throw new IllegalArgumentException("Khong the chia cho 0 (b = 0).");
                }
                result = a / b;
                break;
            default:
                logInvocation(callId, callSignature, "THROW IllegalArgumentException (Toan tu khong hop le)", startNs);
                throw new IllegalArgumentException("Toan tu khong hop le: " + op + " (chi ho tro +, -, *, /)");
        }

        logInvocation(callId, callSignature, String.valueOf(result), startNs);
        return result;
    }

    @Override
    public String reverseAndStats(String input) throws RemoteException {
        int callId = invocationCounter.incrementAndGet();
        long startNs = System.nanoTime();
        String safeInput = (input == null) ? "" : input;
        String reversed = new StringBuilder(safeInput).reverse().toString();
        int charCount = safeInput.length();
        String trimmed = safeInput.trim();
        int wordCount = trimmed.isEmpty() ? 0 : trimmed.split("\\s+").length;

        String response = String.format(
                "Dao nguoc: \"%s\" | So ky tu: %d | So tu: %d",
                reversed, charCount, wordCount);

        logInvocation(callId, "reverseAndStats(\"" + safeInput + "\")", response, startNs);
        return response;
    }

    @Override
    public String getServerInfo() throws RemoteException {
        int callId = invocationCounter.incrementAndGet();
        long startNs = System.nanoTime();
        long uptimeSec = Duration.between(startTime, Instant.now()).getSeconds();

        String info = String.format(
                "Host=%s | Java=%s | OS=%s | Uptime=%ds | Tong luot goi RMI=%d",
                resolveLocalHost(),
                System.getProperty("java.version"),
                System.getProperty("os.name"),
                uptimeSec,
                callId);

        logInvocation(callId, "getServerInfo()", info, startNs);
        return info;
    }

    private String resolveClientHost() {
        try {
            return RemoteServer.getClientHost();
        } catch (ServerNotActiveException e) {
            return "local-jvm";
        }
    }

    private String resolveLocalHost() {
        try {
            InetAddress local = InetAddress.getLocalHost();
            return local.getHostName() + "/" + local.getHostAddress();
        } catch (Exception e) {
            return "localhost";
        }
    }

    private synchronized void logInvocation(int callId, String methodCall, String result, long startNs) {
        double execMs = (System.nanoTime() - startNs) / 1_000_000.0;
        String now = LocalDateTime.now().format(TIME_FMT);
        String line1 = String.format(
                "[%s] [2. SKELETON / RMI RUNTIME] Tiep nhan yeu cau JRMP tu Client=%s (Thread=%s) -> Giai goi tham so & dieu phoi toi Server",
                now, resolveClientHost(), Thread.currentThread().getName());
        String line2 = String.format(
                "[%s] [3. SERVER - RemoteServiceImpl #%d] Thuc thi %s | Exec=%.3f ms | Result=%s -> Tra ket qua ve Stub",
                now, callId, methodCall, execMs, result);
        System.out.println(line1);
        System.out.println(line2);
        if (logWriter != null) {
            try {
                logWriter.write(line1);
                logWriter.newLine();
                logWriter.write(line2);
                logWriter.newLine();
                logWriter.flush();
            } catch (IOException ignored) {
                // Bỏ qua lỗi I/O ghi log phụ trợ
            }
        }
    }
}
