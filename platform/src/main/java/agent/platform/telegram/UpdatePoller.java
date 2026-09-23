package agent.platform.telegram;

import agent.platform.common.HttpClientProvider;
import agent.platform.common.properties.TelegramProperties;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

@AllArgsConstructor
@Service
public class UpdatePoller {
    private final TelegramProperties properties;
    private final HttpClientProvider httpClientProvider;
    private final HttpClient httpClient;

    private void pollUpdates() {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(UriComponentsBuilder
                        .fromUriString(properties.getBotUrl() + "/getUpdates")
                        .queryParam("offset", 0)
                        .queryParam("limit", 5)
                        .queryParam("timeout", 30)
                        .build()
                        .toUri())
                .GET()
                .build();
        try {
            httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenAccept(response -> {
                        if (response.statusCode() == 200) {
                            System.out.println("Updates received: " + response.body());
                        } else {
                            System.err.println("Failed to receive updates. Status code: " + response.statusCode());
                        }
                    })
                    .exceptionally(ex -> {
                        System.err.println("Error receiving updates: " + ex.getMessage());
                        return null;
                    });
        } catch (Exception e) {
            System.err.println("Error sending request: " + e.getMessage());
        }
    }
}
