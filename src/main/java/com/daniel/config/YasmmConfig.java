package com.daniel.config;

import com.daniel.utils.paths.PathUtils;

import java.nio.file.Files;
import java.nio.file.Path;

public class YasmmConfig {
	private static final Path CONTAINER_CONFIG_DIR = Path.of("/config");

	public static Path getConfigDir() {
		if (Files.isDirectory(CONTAINER_CONFIG_DIR)) {
			return CONTAINER_CONFIG_DIR;
		}
		return getUserConfigFolder().resolve(PathUtils.APP_FOLDER);
	}

	private static Path getUserConfigFolder() {
		Path home = PathUtils.getHome();
		if (PathUtils.isWindows()) {
			return PathUtils.getFolderFromEnvironment("APPDATA", home.resolve("AppData").resolve("Roaming"));
		}
		if (PathUtils.isMac()) {
			return home.resolve("Library").resolve("Application Support");
		}
		return PathUtils.getFolderFromEnvironment("XDG_CONFIG_HOME", home.resolve(".config"));
	}
}
