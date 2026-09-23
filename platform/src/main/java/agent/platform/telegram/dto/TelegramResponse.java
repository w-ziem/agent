package agent.platform.telegram.dto;

import java.util.List;
import java.util.Map;

public record TelegramResponse(
        boolean ok,
        List<TelegramUpdate> result,
        Integer error_code,
        String description

) { }
