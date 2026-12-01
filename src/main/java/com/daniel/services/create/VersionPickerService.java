package com.daniel.services.create;

import com.daniel.components.create.ServerSoftware;
import com.daniel.services.logger.AwesomeLogger;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class VersionPickerService {

    public static List<String> getVersions(ServerSoftware software) {
        List<String> versions;

        switch (software) {
            case VANILLA -> versions = getVanillaVersions();
            case PURPUR -> versions = getPurpurVersions();
            default -> versions = Collections.emptyList();
        }

        return versions;
    }

    private static List<String> getVanillaVersions() {
        String response = queryUrl("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json");

        List<String> versions = new ArrayList<>();
        try {
            JSONObject jsonObject = new JSONObject(response);
            JSONArray jsonArray = jsonObject.getJSONArray("versions");
            for (int i = 0; i < jsonArray.length() - 1; i++) {
                JSONObject currentJsonObject = jsonArray.getJSONObject(i);

                String currentVersion = currentJsonObject.getString("id");
                String versionType = currentJsonObject.getString("type");
                if (versionType.equals("release")) {
                    int versionAsInt = Integer.parseInt(currentVersion.replaceAll("\\.", ""));
                    if (versionAsInt > 124) {
                        versions.add(currentVersion);
                    }
                }
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        return versions;
    }

    private static List<String> getPurpurVersions() {
        String response = queryUrl("https://api.purpurmc.org/v2/purpur");
        List<String> versions = new ArrayList<>();
        try {
            JSONObject jsonObject = new JSONObject(response);
            JSONArray jsonArray = jsonObject.getJSONArray("versions");
            for (int i = 0; i < jsonArray.length() - 1; i++) {
                versions.add(jsonArray.getString(i));
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        Collections.reverse(versions);

        return versions;
    }

    private static String queryUrl(String url) {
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