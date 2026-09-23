package agent.platform.telegram.dto;

public record TelegramUpdate(
    long update_id,
    String text
    // ... other fields (Probably should process them but not now)
) { }
