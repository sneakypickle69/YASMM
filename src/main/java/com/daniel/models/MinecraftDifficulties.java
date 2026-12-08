package com.daniel.models;

import java.util.ArrayList;
import java.util.List;

public enum MinecraftDifficulties {
    PEACEFUL("Peaceful"),
    EASY("Easy"),
    NORMAL("Normal"),
    HARD("Hard");

    private final String difficulty;

    MinecraftDifficulties(String difficulty) {
        this.difficulty = difficulty;
    }

    public String getDifficultyName() {
        return difficulty;
    }

    public static List<String> getAllDifficulties() {
        List<String> difficulties = new ArrayList<>();
        for (MinecraftDifficulties difficulty : values()) {
            difficulties.add(difficulty.getDifficultyName());
        }
        return difficulties;
    }
}
