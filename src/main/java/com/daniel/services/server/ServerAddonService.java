package com.daniel.services.server;

import com.daniel.models.AddonType;
import com.daniel.models.Server;
import com.daniel.services.create.ModrinthService;
import com.daniel.services.create.ModrinthService.ProjectFile;
import com.daniel.utils.logger.AwesomeLogger;
import org.json.JSONException;
import org.json.JSONObject;
import org.springframework.stereotype.Service;
import org.springframework.util.FileSystemUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

@Service
public class ServerAddonService {
	private static final String DOWNLOAD_FOLDER = ".yasmm-addons";
	private static final Pattern PLUGIN_NAME = Pattern.compile("(?m)^name:\\s*[\"']?([^\"'#\\r\\n]+)");
	private static final Pattern PLUGIN_FOLDER_NAME = Pattern.compile("[A-Za-z0-9_-][A-Za-z0-9_.-]*");

	private final ModrinthService modrinthService;
	private final ServerControlService controlService;

	public ServerAddonService(ModrinthService modrinthService, ServerControlService controlService) {
		this.modrinthService = modrinthService;
		this.controlService = controlService;
	}

	public List<String> getInstalledFiles(Server server, AddonType type) {
		Path folder = getFolder(server, type);
		if (!Files.isDirectory(folder)) {
			return List.of();
		}
		try {
			return listJars(folder).stream().map(file -> file.getFileName().toString()).toList();
		} catch (IOException e) {
			throw new IllegalStateException("Could not read the folder " + folder, e);
		}
	}

	public CompletableFuture<Boolean> update(Server server, AddonType type, Collection<ProjectFile> files,
											 Map<String, Path> uploads, Set<String> removedFiles, boolean deletePluginData) {
		return controlService.updateFiles(server, () -> {
			Path downloadFolder = download(server, type, files, uploads);
			return () -> replaceFiles(getFolder(server, type), downloadFolder, type, removedFiles, deletePluginData);
		});
	}

	private Path download(Server server, AddonType type, Collection<ProjectFile> files, Map<String, Path> uploads) {
		Path downloadFolder = Path.of(server.getDataPath(), DOWNLOAD_FOLDER);
		try {
			FileSystemUtils.deleteRecursively(downloadFolder);
			Files.createDirectories(downloadFolder.resolve(type.getFolder()));
			modrinthService.install(downloadFolder, type, files, uploads);
			return downloadFolder;
		} catch (IOException e) {
			throw new IllegalStateException("Could not write to the server folder: " + e.getMessage(), e);
		} catch (RuntimeException e) {
			deleteFolder(downloadFolder);
			throw e;
		}
	}

	private void replaceFiles(Path folder, Path downloadFolder, AddonType type, Set<String> removedFiles, boolean deletePluginData) {
		try {
			Files.createDirectories(folder);
			List<Path> newFiles = listJars(downloadFolder.resolve(type.getFolder()));
			Set<String> newIds = new HashSet<>();
			newFiles.forEach(file -> readId(file, type).ifPresent(newIds::add));

			for (Path file : listJars(folder)) {
				Optional<String> id = readId(file, type);
				boolean replaced = id.filter(newIds::contains).isPresent();
				if (replaced || removedFiles.contains(file.getFileName().toString())) {
					Files.delete(file);
					if (deletePluginData && type == AddonType.PLUGIN && !replaced) {
						id.ifPresent(name -> deletePluginData(folder, name));
					}
				}
			}
			for (Path file : newFiles) {
				Files.move(file, folder.resolve(file.getFileName()), StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			throw new IllegalStateException("Could not change the " + type.getFolder() + ": " + e.getMessage(), e);
		} finally {
			deleteFolder(downloadFolder);
		}
	}

	private void deletePluginData(Path folder, String pluginName) {
		String folderName = pluginName.replace(' ', '_');
		if (PLUGIN_FOLDER_NAME.matcher(folderName).matches()) {
			deleteFolder(folder.resolve(folderName));
		}
	}

	private Optional<String> readId(Path file, AddonType type) {
		try (ZipFile jar = new ZipFile(file.toFile())) {
			for (String name : type.getDescriptorFiles()) {
				ZipEntry entry = jar.getEntry(name);
				if (entry == null) {
					continue;
				}
				try (InputStream content = jar.getInputStream(entry)) {
					String text = new String(content.readAllBytes(), StandardCharsets.UTF_8);
					if (type == AddonType.MOD) {
						return Optional.of(new JSONObject(text).getString("id"));
					}
					Matcher matcher = PLUGIN_NAME.matcher(text);
					return matcher.find() ? Optional.of(matcher.group(1).strip()) : Optional.empty();
				}
			}
		} catch (IOException | JSONException e) {
			AwesomeLogger.warn("Could not read " + file + ": " + e.getMessage());
		}
		return Optional.empty();
	}

	private List<Path> listJars(Path folder) throws IOException {
		try (Stream<Path> files = Files.list(folder)) {
			return files.filter(file -> file.toString().endsWith(".jar") && Files.isRegularFile(file)).sorted().toList();
		}
	}

	private void deleteFolder(Path folder) {
		try {
			FileSystemUtils.deleteRecursively(folder);
		} catch (IOException e) {
			AwesomeLogger.warn("Could not delete " + folder + ": " + e.getMessage());
		}
	}

	private Path getFolder(Server server, AddonType type) {
		return Path.of(server.getDataPath(), type.getFolder());
	}
}
