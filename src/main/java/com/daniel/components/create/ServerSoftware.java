package com.daniel.components.create;

public enum ServerSoftware {
    VANILLA("Vanilla"),
    FABRIC("Fabric"),
    PURPUR("Purpur");

    private final String software;

    ServerSoftware(String software) {
        this.software = software;
    }

    public String getSoftwareName() {
        return software;
    }

    public static ServerSoftware getByValue(String value) {
        for (ServerSoftware software  : values()) {
            if (software.getSoftwareName().equals(value)) {
                return software;
            }
        }
        return null;
    }
}
