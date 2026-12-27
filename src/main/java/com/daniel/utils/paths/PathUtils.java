package com.daniel.utils.paths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

public class PathUtils {
	public static final String APP_FOLDER = "YASMM";
	private static final Pattern WINDOWS_PATH = Pattern.compile(
			"[A-Za-z]:(?:\\\\[^<>:\"/\\\\|?*\\p{Cntrl}]*[^<>:\"/\\\\|?*\\p{Cntrl}. ])+\\\\?");
	private static final Pattern UNIX_PATH = Pattern.compile(
			"(?:/(?!\\.{1,2}(?:/|$))[^/\\\\:\\p{Cntrl}]+)+/?");

	public static boolean isWindows() {
		return System.getProperty("os.name").toLowerCase().startsWith("windows");
	}

	public static boolean isMac() {
		return System.getProperty("os.name").toLowerCase().startsWith("mac");
	}

	public static Path getHome() {
		return Path.of(System.getProperty("user.home"));
	}

	public static boolean isValidDataPath(String path) {
		return isValidDataPath(path, isWindows());
	}

	static boolean isValidDataPath(String path, boolean windows) {
		return (windows ? WINDOWS_PATH : UNIX_PATH).matcher(path).matches();
	}

	public static String getDefaultDataPath() {
		return getUserDataFolder().resolve(APP_FOLDER).toString();
	}

	public static void createFolder(String path) throws IOException {
		Files.createDirectories(Path.of(path));
	}

	private static Path getUserDataFolder() {
		Path home = getHome();
		if (isWindows()) {
			return getFolderFromEnvironment("LOCALAPPDATA", home.resolve("AppData").resolve("Local"));
		}
		if (isMac()) {
			return home.resolve("Library").resolve("Application Support");
		}
		return getFolderFromEnvironment("XDG_DATA_HOME", home.resolve(".local").resolve("share"));
	}

	public static Path getFolderFromEnvironment(String variable, Path fallback) {
		String value = System.getenv(variable);
		return value != null && isValidDataPath(value) ? Path.of(value) : fallback;
	}
}
