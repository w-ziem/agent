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

/*
* Works synchronously because processing updates is synchronous by design
* */
@RequiredArgsConstructor
@Service
public class UpdatePoller {
    private final TelegramProperties properties;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final UpdateProcessor updateProcessor;

    private long lastOffset = 0;
    private volatile boolean isRunning = true;

    @EventListener(ApplicationReadyEvent.class)
    public void startPolling() throws InterruptedException {
        System.out.println("Starting update polling...");
        pollUpdates();
    }

    private void pollUpdates() throws InterruptedException {

        while (isRunning) {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(UriComponentsBuilder
                            .fromUriString(properties.getBotUrl() + "/getUpdates")
                            .queryParam("offset", this.lastOffset)
                            .queryParam("limit", 5)
                            .queryParam("timeout", 10)
                            .build()
                            .toUri())
                    .GET()
                    .build();

            try {
                HttpResponse<String> res = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                this.handleResponse(res);
                // loop auto-polls next
            } catch (Exception e) {
                System.err.println("Http error polling updates: " + e.getMessage());
                sleep(10_000);
            }

        }
    }

    private void handleResponse(HttpResponse<String> res) {
        try {
            // Http status code, doesn't indicate success of the request, just that the
            // server handled the request
            if (res.statusCode() == 200) {
                TelegramResponse telegramResponse = objectMapper.readValue(res.body(), TelegramResponse.class);

                if (telegramResponse.ok() && !telegramResponse.result().isEmpty()) {
                    for (TelegramUpdate update : telegramResponse.result()) {
                        if (update.message() != null) {
                            try {
                                updateProcessor.processUpdate(update);
                                // update offset only if the update was processed successfully
                                this.lastOffset = Math.max(this.lastOffset, update.updateId() + 1);
                            } catch (ProcessingFailedException ex) {
                                System.err.println("Error processing update: " + ex.getMessage());
                                // if processing failed, offset is not updated, so this update will be processed
                                // again
                            }
                        }
                    }
                } else if (telegramResponse.ok() && telegramResponse.result().isEmpty()) {
                    // if no updates, just start polling again
                    return;
                } else {
                    // if ok is false, something went wrong, fallback
                    System.err.println("getUpdates response error_code: " + telegramResponse.error_code());
                    sleep(10000);
                }
            } else {
                System.err.println("getUpdates response error_code: " + res.statusCode());
                System.err.println("getUpdates response description: " + res.body());
                System.out.println("Sleeping for 10 seconds and retrying...");
                sleep(10000); // Http Error, sleep for 10 seconds and retry
                return;
            }
        } catch (Exception e) {
            System.err.println("Error handling response: " + e.getMessage());
        }
    }

    @PreDestroy
    public void stopPolling() {
        this.isRunning = false;
    }
}
