package com.daniel.models;

import java.util.ArrayList;
import java.util.List;

public enum MinecraftGamemodes {
    SURVIVAL(0, "Survival"),
    CREATIVE(1, "Creative"),
    ADVENTURE(2, "Adventure"),
    SPECTATOR(3, "Spectator");

    private final int value;
    private final String name;

    MinecraftGamemodes(int value, String name) {
        this.value = value;
        this.name = name;
    }

    public int getValue() {
        return value;
    }

    public String getName() {
        return name;
    }

    public static MinecraftGamemodes getByValue(String value) {
        for (MinecraftGamemodes entry : values()) {
            if (String.valueOf(entry.getValue()).equals(value)) {
                return entry;
            }
        }
        return SURVIVAL;
    }

    public static List<String> getAllGamemodes() {
        List<String> names = new ArrayList<>();
        for (MinecraftGamemodes gamemode : values()) {
            names.add(gamemode.getName());
        }
        return names;
    }
}
