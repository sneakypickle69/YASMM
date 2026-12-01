package com.daniel.services.create;

import com.daniel.components.create.ServerSoftware;

import java.util.ArrayList;
import java.util.List;

public class ServerSoftwarePickerService {
    public static List<String> getAvailableServerSoftware() {
        List<String> softwares = new ArrayList<>();

        for (ServerSoftware software : ServerSoftware.values()) {
            softwares.add(software.getSoftwareName());
        }

        return softwares;
    }
}
