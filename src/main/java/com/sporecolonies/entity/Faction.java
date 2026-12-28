package com.sporecolonies.entity;

public enum Faction {
    VILLAGERS("villagers"),
    SURVIVORS("survivors"),
    MARAUDERS("marauders"),
    WANDERERS("wanderers"),
    INFECTED("infected");

    private final String id;

    Faction(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }
}
