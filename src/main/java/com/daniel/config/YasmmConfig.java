package com.daniel.config;

import com.daniel.utils.paths.PathUtils;

import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;

@Configuration
public class YasmmConfig {
	private static final Path CONTAINER_CONFIG_DIR = Path.of("/config");
	private static final String DATABASE_NAME = "config";
	private static final String DATABASE_USER = "sa";
	private static final String DATABASE_PASSWORD = "";

	@Bean
	public DataSource dataSource() throws IOException, SQLException {
		createDatabaseIfMissing();
		return DataSourceBuilder.create()
				.url(getDatabaseUrl())
				.username(DATABASE_USER)
				.password(DATABASE_PASSWORD)
				.build();
	}

	public static void createDatabaseIfMissing() throws IOException, SQLException {
		if (Files.exists(getConfigDir().resolve(DATABASE_NAME + ".mv.db"))) {
			return;
		}
		PathUtils.createFolder(getConfigDir().toString());
		DriverManager.getConnection(getDatabaseUrl(), DATABASE_USER, DATABASE_PASSWORD).close();
	}

	public static Path getConfigDir() {
		if (Files.isDirectory(CONTAINER_CONFIG_DIR)) {
			return CONTAINER_CONFIG_DIR;
		}
		return getUserConfigFolder().resolve(PathUtils.APP_FOLDER);
	}

	private static String getDatabaseUrl() {
		return "jdbc:h2:file:" + getConfigDir().resolve(DATABASE_NAME) + ";AUTO_SERVER=TRUE";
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
