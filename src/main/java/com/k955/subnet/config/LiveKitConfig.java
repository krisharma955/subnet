package com.k955.subnet.config;

import io.livekit.server.RoomServiceClient;
import io.livekit.server.WebhookReceiver;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "livekit")
public class LiveKitConfig {

    private String url = "ws://localhost:7880";
    private String apiKey = "";
    private String apiSecret = "";
    private long tokenTtl = 3600L;

    public String getHttpUrl() {
        if (url == null) {
            return "http://localhost:7880";
        }
        if (url.startsWith("wss://")) {
            return "https://" + url.substring(6);
        }
        if (url.startsWith("ws://")) {
            return "http://" + url.substring(5);
        }
        return url;
    }

    @Bean
    public RoomServiceClient roomServiceClient() {
        return RoomServiceClient.createClient(getHttpUrl(), apiKey, apiSecret);
    }

    @Bean
    public WebhookReceiver webhookReceiver() {
        return new WebhookReceiver(apiKey, apiSecret);
    }
}
