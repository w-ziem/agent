package agent.platform.telegram;

import agent.platform.telegram.dto.TelegramUpdate;
import org.springframework.stereotype.Service;

@Service
public class UpdateProcessor {


    public void processUpdate(TelegramUpdate update) throws ProcessingFailedException{
        // TODO: Implement update processing logic here
        // remember to check allowedChatId
        // throw ProcessingFailedException on fail
        System.out.println("Processing update: " + update);
    }
}
