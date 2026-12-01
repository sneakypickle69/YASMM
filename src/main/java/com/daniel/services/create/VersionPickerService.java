package com.daniel.services.create;

import com.daniel.components.create.ServerSoftware;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class VersionPickerService {

    public VersionPickerService() {
        getVersions(ServerSoftware.VANILLA);
    }

    public String getVersions(ServerSoftware software) {
        String versions;
        switch (software) {
            case VANILLA -> versions = getVanillaVersions();
            case FABRIC -> versions = "";
        }

        return "";
    }

    private String getVanillaVersions() {
        queryUrl("https://piston-meta.mojang.com/mc/game/version_manifest.json");

        return "";
    }

    private String queryUrl(String url) {
        HttpClient httpClient = HttpClient.newHttpClient();
        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        try {
            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            getLogger().info("HTTP request successful");
            return response.body();
        } catch (IOException | InterruptedException e) {
            getLogger().error("Failed to send HTTP request");
            throw new RuntimeException(e);
        }
    }

    private Logger getLogger() {
        return LoggerFactory.getLogger(VersionPickerService.class);
    }
}