import java.lang.reflect.Proxy;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import remote.RemoteService;
import server.RMIServer;
import server.RemoteServiceImpl;

/**
 * Kiểm thử cơ bản cho Module 06 - Java RMI.
 */
public class RMIIntegrationTest {

    public static void main(String[] args) throws Exception {
        int testPort = 11099;
        Registry registry = LocateRegistry.createRegistry(testPort);
        RemoteServiceImpl impl = new RemoteServiceImpl();
        registry.rebind(RMIServer.SERVICE_NAME, impl);

        int passed = 0;
        try {
            Registry clientReg = LocateRegistry.getRegistry("127.0.0.1", testPort);
            RemoteService stub = (RemoteService) clientReg.lookup(RMIServer.SERVICE_NAME);

            // Test 1: Kiểm tra đối tượng nhận được là Dynamic Stub
            if (!Proxy.isProxyClass(stub.getClass())) {
                throw new AssertionError("TC01 FAIL: Khong phai Dynamic Stub");
            }
            System.out.println("[PASS] TC01: Lookup tra ve Dynamic Stub (" + stub.getClass().getName() + ")");
            passed++;

            // Test 2: Gọi từ xa sayHello()
            String hello = stub.sayHello("NhomLTM");
            if (!hello.contains("NhomLTM")) {
                throw new AssertionError("TC02 FAIL: " + hello);
            }
            System.out.println("[PASS] TC02: sayHello() -> \"" + hello + "\"");
            passed++;

            // Test 3: Gọi từ xa add(15, 25)
            int sum = stub.add(15, 25);
            if (sum != 40) {
                throw new AssertionError("TC03 FAIL: " + sum);
            }
            System.out.println("[PASS] TC03: add(15, 25) -> " + sum);
            passed++;
        } finally {
            registry.unbind(RMIServer.SERVICE_NAME);
            UnicastRemoteObject.unexportObject(impl, true);
            UnicastRemoteObject.unexportObject(registry, true);
        }

        System.out.println("TONG KET MODULE 06: " + passed + "/3 PASS");
    }
}
