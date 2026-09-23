package agent.platform.telegram;

import agent.platform.telegram.dto.TelegramUpdate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class UpdateProcessor {

    @Async
    public void processUpdate(TelegramUpdate update) {
        // TODO: Implement update processing logic here
        System.out.println("Processing update: " + update);
    }
}
