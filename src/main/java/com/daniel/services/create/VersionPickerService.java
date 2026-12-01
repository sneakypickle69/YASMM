package com.daniel.services.create;

import com.daniel.components.create.ServerSoftware;
import org.json.JSONArray;
import org.json.JSONObject;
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
        String response = queryUrl("https://piston-meta.mojang.com/mc/game/version_manifest.json");

        try {
            JSONObject jsonObject = new JSONObject(response);
            JSONArray versions = jsonObject.getJSONArray("versions");
            for (int i = 0; i < versions.length() - 1; i++) {
                System.out.println(versions.getJSONObject(i).getString("id"));
            JSONArray jsonArray = jsonObject.getJSONArray("versions");
            for (int i = 0; i < jsonArray.length() - 1; i++) {
                JSONObject currentJsonObject = jsonArray.getJSONObject(i);

                String currentVersion = currentJsonObject.getString("id");
                String versionType = currentJsonObject.getString("type");
                if (versionType.equals("release")) {
                    int versionAsInt = Integer.parseInt(currentVersion.replaceAll("\\.", ""));
                    if (versionAsInt > 124) {
                    }
                }
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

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