package software.ulpgc.katas;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class ConsulRegistrar {
    private final String consulUrl;
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    public ConsulRegistrar(String consulUrl) {
        this.consulUrl = consulUrl;
    }

    public void register(String nodeId, String serviceName, String address, int port) {
        String payload = """
                {
                  "ID": "%s",
                  "Name": "%s",
                  "Address": "%s",
                  "Port": %d,
                  "Check": {
                    "HTTP": "http://%s:%d/health",
                    "Interval": "5s",
                    "Timeout": "2s",
                    "DeregisterCriticalServiceAfter": "30s"
                  }
                }
                """.formatted(nodeId, serviceName, address, port, address, port);

        for (int attempt = 1; attempt <= 15; attempt++) {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(consulUrl + "/v1/agent/service/register"))
                        .timeout(Duration.ofSeconds(3))
                        .header("Content-Type", "application/json")
                        .PUT(HttpRequest.BodyPublishers.ofString(payload))
                        .build();
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 200) {
                    System.out.println("Registered in Consul: id=" + nodeId + " service=" + serviceName + " addr=" + address + ":" + port);
                    return;
                }
                System.err.println("Consul returned status " + response.statusCode() + ", retrying...");
            } catch (Exception e) {
                System.err.println("Attempt " + attempt + " waiting for Consul: " + e.getMessage());
            }
            sleep(1000);
        }
        throw new IllegalStateException("Could not register service in Consul at " + consulUrl);
    }

    public void deregister(String nodeId) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(consulUrl + "/v1/agent/service/deregister/" + nodeId))
                    .timeout(Duration.ofSeconds(2))
                    .PUT(HttpRequest.BodyPublishers.noBody())
                    .build();
            client.send(request, HttpResponse.BodyHandlers.ofString());
            System.out.println("Deregistered from Consul: " + nodeId);
        } catch (Exception e) {
            System.err.println("Could not deregister " + nodeId + ": " + e.getMessage());
        }
    }

    private void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}