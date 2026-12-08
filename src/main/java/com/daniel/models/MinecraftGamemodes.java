package com.daniel.models;

import java.util.ArrayList;
import java.util.List;

public enum MinecraftGamemodes {
    SURVIVAL(0, "Survival"),
    CREATIVE(1, "Creative"),
    ADVENTURE(2, "Adventure"),
    SPECTATOR(3, "Spectator");

    private int gamemodeValue;
    private String gamemodeName;

    MinecraftGamemodes(int gamemodeValue, String gamemodeName) {
        this.gamemodeValue = gamemodeValue;
        this.gamemodeName = gamemodeName;
    }

    public int getValue() {
        return gamemodeValue;
    }

    public String getName() {
        return gamemodeName;
    }

    public static List<String> getAllGamemodes() {
        List<String> names = new ArrayList<>();
        for (MinecraftGamemodes gamemode : values()) {
            names.add(gamemode.getName());
        }
        return names;
    }
}
