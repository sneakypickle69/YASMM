package com.daniel.models;

import java.util.ArrayList;
import java.util.List;

public enum MinecraftGamemodes {
    SURVIVAL("Survival"),
    CREATIVE("Creative"),
    ADVENTURE("Adventure"),
    SPECTATOR("Spectator");

    private String gamemode;

    MinecraftGamemodes(String gamemode) {
        this.gamemode = gamemode;
    }

    public String getGamemodeName() {
        return gamemode;
    }

    public static List<String> getAllGamemodes() {
        List<String> gamemodes = new ArrayList<>();
        for (MinecraftGamemodes gamemode : values()) {
            gamemodes.add(gamemode.getGamemodeName());
        }
        return gamemodes;
    }
}
