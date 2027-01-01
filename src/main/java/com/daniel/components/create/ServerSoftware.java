package com.daniel.components.create;

import com.daniel.models.AddonType;

import java.util.Optional;

public enum ServerSoftware {
    VANILLA("Vanilla", null),
    FABRIC("Fabric", AddonType.MOD),
    PURPUR("Purpur", AddonType.PLUGIN);

    private final String software;
    private final AddonType addonType;

    ServerSoftware(String software, AddonType addonType) {
        this.software = software;
        this.addonType = addonType;
    }

    public String getSoftwareName() {
        return software;
    }

    public Optional<AddonType> getAddonType() {
        return Optional.ofNullable(addonType);
    }

    public static ServerSoftware getByValue(String value) {
        for (ServerSoftware software : values()) {
            if (software.getSoftwareName().equals(value)) {
                return software;
            }
        }
        return null;
    }
}
