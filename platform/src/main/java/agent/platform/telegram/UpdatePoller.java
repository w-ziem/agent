package agent.platform.telegram;

import agent.platform.common.properties.TelegramProperties;
import agent.platform.telegram.dto.TelegramResponse;
import agent.platform.telegram.dto.TelegramUpdate;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.ObjectMapper;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static java.lang.Thread.sleep;

@RequiredArgsConstructor
@Service
public class UpdatePoller {
    private final TelegramProperties properties;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final UpdateProcessor updateProcessor;

    private long lastOffset = 0;
    private boolean isRunning = true;

    @EventListener(ApplicationReadyEvent.class)
    public void startPolling() {
        System.out.println("Starting update polling...");
        pollUpdates();
    }


    private void pollUpdates() {
        if(!this.isRunning) return;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(UriComponentsBuilder
                        .fromUriString(properties.getBotUrl() + "/getUpdates")
                        .queryParam("offset", this.lastOffset+1)
                        .queryParam("limit", 5)
                        .queryParam("timeout", 10)
                        .build()
                        .toUri())
                .GET()
                .build();

        httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenAccept(response -> this.handleResponse(response))
                .exceptionally(ex -> {
                    System.err.println("Error sending request: " + ex.getMessage());
                    pollUpdates();
                    return null;
                });

    }

    private void handleResponse(HttpResponse<String> res) {
        System.out.println("Recieved getUpdates respone: " + res.body());
        try {
            if (res.statusCode() == 200) { //Http status code, doesn't indicate success of the request, just that the request was handled by the server
                TelegramResponse telegramResponse = objectMapper.readValue(res.body(), TelegramResponse.class);

                if ( telegramResponse.ok() && !telegramResponse.result().isEmpty()) {
                    for( TelegramUpdate update : telegramResponse.result()) {
                        updateProcessor.processUpdate(update);
                        this.lastOffset = Math.max(this.lastOffset, update.update_id()+1); //update offset
                    }
                }

                if (!telegramResponse.ok()) {
                    System.err.println("Error: " + telegramResponse.description());
                }
            } else {
                System.err.println("getUpdates response error_code: " + res.statusCode());
                System.err.println("getUpdates response description: " + res.body());
                System.out.println("Sleeping for 10 seconds and retrying...");
                sleep(10000);
            }
        } catch (Exception e) {
            System.err.println("Error handling response: " + e.getMessage());
        } finally {
            pollUpdates();
        }
    }

    @PreDestroy
    public void stopPolling() {
        this.isRunning = false;
    }
}
