package agent.platform.common;

import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class HttpClientProvider {

    @Bean
    public HttpClient getClient() {
        return HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

}
