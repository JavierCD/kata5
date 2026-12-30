package software.ulpgc.katas;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

public class CatalogServer {

    public static void main(String[] args) throws IOException {
        String serviceName = env("SERVICE_NAME", "catalog-v1");
        String nodeId = env("NODE_ID", "v1-a");
        String apiVersion = env("API_VERSION", "v1");
        int port = Integer.parseInt(env("PORT", "8081"));
        String consulUrl = env("CONSUL_URL", "http://172.28.0.10:8500");
        String hostAddress = InetAddress.getLocalHost().getHostAddress();

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());

        server.createContext("/health", exchange -> {
            String body = "{\"status\":\"UP\",\"node\":\"" + nodeId + "\"}";
            sendJson(exchange, 200, body, nodeId, apiVersion);
        });

        server.createContext("/books", exchange -> {
            String body = booksJson(apiVersion);
            sendJson(exchange, 200, body, nodeId, apiVersion);
        });

        server.start();
        System.out.println("Node " + nodeId + " (" + serviceName + ") listening on " + hostAddress + ":" + port);

        ConsulRegistrar registrar = new ConsulRegistrar(consulUrl);
        registrar.register(nodeId, serviceName, hostAddress, port);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            registrar.deregister(nodeId);
            server.stop(1);
        }));
    }

    private static String booksJson(String version) {
        if ("v2".equals(version)) {
            return """
                    {"version":"v2","books":[{"id":1,"title":"Clean Architecture","author":"Robert C. Martin"},{"id":2,"title":"Designing Data-Intensive Applications","author":"Martin Kleppmann"}]}
                    """.trim();
        }
        return """
                {"version":"v1","books":[{"id":1,"title":"Clean Architecture"},{"id":2,"title":"Designing Data-Intensive Applications"}]}
                """.trim();
    }

    private static void sendJson(HttpExchange exchange, int status, String body, String nodeId, String version) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().add("X-Node", nodeId);
        exchange.getResponseHeaders().add("X-Version", version);
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private static String env(String key, String defaultValue) {
        String value = System.getenv(key);
        return (value == null || value.isBlank()) ? defaultValue : value;
    }
}