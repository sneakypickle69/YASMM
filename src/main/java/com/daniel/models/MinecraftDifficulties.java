package com.daniel.models;

import java.util.ArrayList;
import java.util.List;

public enum MinecraftDifficulties {
    PEACEFUL(0, "Peaceful"),
    EASY(1, "Easy"),
    NORMAL(2, "Normal"),
    HARD(3, "Hard");

    private final String name;
    private final int value;

    MinecraftDifficulties(int value, String name) {
        this.value = value;
        this.name = name;
    }

    public int getValue() {
        return value;
    }

    public String getName() {
        return name;
    }

    public static MinecraftDifficulties getByValue(String value) {
        for (MinecraftDifficulties entry : values()) {
            if (String.valueOf(entry.getValue()).equals(value)) {
                return entry;
            }
        }
        return NORMAL;
    }

    public static List<String> getAllDifficulties() {
        List<String> difficulties = new ArrayList<>();
        for (MinecraftDifficulties difficulty : values()) {
            difficulties.add(difficulty.getName());
        }
        return difficulties;
    }
}
