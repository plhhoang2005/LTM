import java.io.BufferedWriter;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import remote.RemoteService;
import server.RemoteServiceImpl;

/**
 * Kiểm thử tích hợp tự động cho Module 06 - Java RMI.
 * Không phụ thuộc thư viện ngoài để chạy trực tiếp trong Apache NetBeans (Java with Ant).
 */
public class RMIIntegrationTest {

    private static int passed = 0;
    private static int failed = 0;
    private static final StringBuilder report = new StringBuilder();

    private static void assertTrue(String testName, boolean condition, String detail) {
        if (condition) {
            passed++;
            String line = String.format("[PASS] %-44s | %s", testName, detail);
            System.out.println(line);
            report.append(line).append(System.lineSeparator());
        } else {
            failed++;
            String line = String.format("[FAIL] %-44s | %s", testName, detail);
            System.err.println(line);
            report.append(line).append(System.lineSeparator());
        }
    }

    public static void main(String[] args) throws Exception {
        int testPort = 11099;
        System.setProperty("java.rmi.server.hostname", "127.0.0.1");

        String header = "=== KET QUA KIEM THU TU DONG - MODULE 06 (JAVA RMI) ===" + System.lineSeparator()
                + "Thoi gian: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                + System.lineSeparator()
                + "-----------------------------------------------------------------------";
        System.out.println(header);
        report.append(header).append(System.lineSeparator());

        Registry registry = LocateRegistry.createRegistry(testPort);
        RemoteServiceImpl impl = new RemoteServiceImpl(null);
        registry.rebind(RemoteService.SERVICE_NAME, impl);

        try {
            Registry clientReg = LocateRegistry.getRegistry("127.0.0.1", testPort);
            RemoteService stub = (RemoteService) clientReg.lookup(RemoteService.SERVICE_NAME);

            // TC01: Verify Stub is a Dynamic Proxy (not the local impl instance)
            assertTrue("TC01: Lookup tra ve Dynamic Stub Proxy",
                    Proxy.isProxyClass(stub.getClass()) && stub != impl,
                    "Class=" + stub.getClass().getName());

            // TC02: sayHello
            String hello = stub.sayHello("NhomLTM");
            assertTrue("TC02: Goi tu xa sayHello()",
                    hello != null && hello.contains("NhomLTM") && hello.contains("Luot goi #1"),
                    "Result=\"" + hello + "\"");

            // TC03: calculate (+, -, *, /)
            double add = stub.calculate(15.5, 4.5, "+");
            double sub = stub.calculate(15.5, 4.5, "-");
            double mul = stub.calculate(6.0, 7.0, "*");
            double div = stub.calculate(20.0, 4.0, "/");
            assertTrue("TC03: Goi tu xa calculate(+, -, *, /)",
                    add == 20.0 && sub == 11.0 && mul == 42.0 && div == 5.0,
                    String.format("+=%.1f, -=%.1f, *=%.1f, /=%.1f", add, sub, mul, div));

            // TC04: Remote exception propagation (divide by zero)
            boolean caughtDivZero = false;
            String errMsg = "";
            try {
                stub.calculate(10.0, 0.0, "/");
            } catch (IllegalArgumentException ex) {
                caughtDivZero = true;
                errMsg = ex.getMessage();
            }
            assertTrue("TC04: Truyen ngoai le chia cho 0 qua RMI",
                    caughtDivZero,
                    "Caught IllegalArgumentException: " + errMsg);

            // TC05: reverseAndStats
            String rev = stub.reverseAndStats("Java RMI");
            assertTrue("TC05: Goi tu xa reverseAndStats()",
                    rev != null && rev.contains("\"IMR avaJ\"") && rev.contains("So ky tu: 8") && rev.contains("So tu: 2"),
                    "Result=" + rev);

            // TC06: getServerInfo & stateful invocation counter
            String info = stub.getServerInfo();
            assertTrue("TC06: Goi tu xa getServerInfo() & dem luot",
                    info != null && info.contains("Tong luot goi RMI=8"),
                    "Result=" + info);
        } finally {
            try {
                registry.unbind(RemoteService.SERVICE_NAME);
            } catch (Exception ignored) {
            }
            UnicastRemoteObject.unexportObject(impl, true);
            UnicastRemoteObject.unexportObject(registry, true);
        }

        String summary = "-----------------------------------------------------------------------" + System.lineSeparator()
                + String.format("TONG KET: %d PASS / %d FAIL (Tong: %d test cases)", passed, failed, passed + failed);
        System.out.println(summary);
        report.append(summary).append(System.lineSeparator());

        Path outPath = Paths.get("results", "test_results.txt");
        Files.createDirectories(outPath.getParent());
        try (BufferedWriter writer = Files.newBufferedWriter(
                outPath, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            writer.write(report.toString());
        }

        if (failed > 0) {
            System.exit(1);
        }
    }
}
