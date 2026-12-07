package com.daniel.services.create;

import com.daniel.components.create.ServerSoftware;
import com.daniel.utils.cache.GenericCache;
import com.daniel.utils.webrequests.WebRequests;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class VersionPickerService {
    //todo Set cache timeout to 1 day via parameters
    private final GenericCache<ServerSoftware, List<String>> cache = new GenericCache<>();

    public List<String> getMcVersions(ServerSoftware software) {
        return cache.get(software).orElseGet(() -> switch (software) {
            case VANILLA -> getVanillaVersions();
            case FABRIC -> getFabricVersions();
            case PURPUR -> getPurpurVersions();
        });
    }

    private List<String> getVanillaVersions() {
        String response = WebRequests.queryUrl("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json");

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

        cache.put(ServerSoftware.VANILLA, versions);

        return versions;
    }

    private List<String> getFabricVersions() {
        String response = WebRequests.queryUrl("https://meta.fabricmc.net/v2/versions/game");
        List<String> versions = new ArrayList<>();

        try {
            JSONArray jsonArray = new JSONArray(response);
            for (int i = 0; i < jsonArray.length() - 1; i++) {
                JSONObject currentJsonObject = jsonArray.getJSONObject(i);

                if (currentJsonObject.getBoolean("stable")) {
                    versions.add(currentJsonObject.getString("version"));
                }
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        cache.put(ServerSoftware.FABRIC, versions);

        return versions;
    }

    private List<String> getPurpurVersions() {
        String response = WebRequests.queryUrl("https://api.purpurmc.org/v2/purpur");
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

        cache.put(ServerSoftware.PURPUR, versions);

        return versions;
    }
}
