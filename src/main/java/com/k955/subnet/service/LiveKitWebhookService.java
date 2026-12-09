package com.k955.subnet.service;

public interface LiveKitWebhookService {

    void processWebhook(String rawBody, String authorizationHeader);
}
