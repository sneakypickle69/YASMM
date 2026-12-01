package com.daniel.utils.webrequests;

import com.daniel.utils.logger.AwesomeLogger;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class WebRequests {
    public static String queryUrl(String url) {
        HttpClient httpClient = HttpClient.newHttpClient();
        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        try {
            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            AwesomeLogger.info("HTTP request successful");
            return response.body();
        } catch (IOException | InterruptedException e) {
            AwesomeLogger.error("Failed to send HTTP request");
            throw new RuntimeException(e);
        }
    }
}
