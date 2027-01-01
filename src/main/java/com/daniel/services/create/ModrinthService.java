package com.daniel.services.create;

import com.daniel.models.AddonType;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.Collection;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

@Service
public class ModrinthService {
	public static final int PAGE_SIZE = 20;
	private static final String API_URL = "https://api.modrinth.com/v2";
	private static final String DOWNLOAD_URL = "https://cdn.modrinth.com/";
	private static final String USER_AGENT = "minecraft-server-manager";
	private static final Pattern FILE_NAME = Pattern.compile("[^.\\\\/:*?\"<>|\\p{Cntrl}][^\\\\/:*?\"<>|\\p{Cntrl}]*\\.jar");

	private final HttpClient httpClient = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(10))
			.followRedirects(HttpClient.Redirect.NORMAL)
			.build();

	public record Project(String id, String title, String description, String iconUrl) {
	}

	public record ProjectPage(List<Project> projects, int total) {
	}

	public record ProjectFile(String projectId, String title, String fileName, String url, String sha512) {
	}

	public static boolean isValidFileName(String fileName) {
		return FILE_NAME.matcher(fileName).matches();
	}

	public ProjectPage search(AddonType type, String minecraftVersion, String query, int offset) {
		JSONArray facets = new JSONArray()
				.put(new JSONArray().put("project_type:" + type.getSingular()))
				.put(new JSONArray(type.getLoaders().stream().map(loader -> "categories:" + loader).toList()))
				.put(new JSONArray().put("versions:" + minecraftVersion))
				.put(new JSONArray().put("server_side:required").put("server_side:optional"));
		JSONObject result = new JSONObject(request("/search?query=" + encode(query) + "&facets=" + encode(facets.toString())
				+ "&offset=" + offset + "&limit=" + PAGE_SIZE));

		List<Project> projects = streamObjects(result.getJSONArray("hits"))
				.map(hit -> new Project(hit.getString("project_id"), hit.getString("title"), hit.optString("description"), hit.optString("icon_url")))
				.toList();
		return new ProjectPage(projects, result.getInt("total_hits"));
	}

	public List<ProjectFile> findFiles(AddonType type, String minecraftVersion, Project project) {
		Map<String, ProjectFile> files = new LinkedHashMap<>();
		addFiles(type, minecraftVersion, project.id(), project.title(), files);
		return List.copyOf(files.values());
	}

	public void install(Path serverFolder, AddonType type, Collection<ProjectFile> files, Map<String, Path> uploads) {
		if (files.isEmpty() && uploads.isEmpty()) {
			return;
		}

		Path folder = serverFolder.resolve(type.getFolder());
		try {
			Files.createDirectories(folder);
			for (Map.Entry<String, Path> upload : uploads.entrySet()) {
				try (InputStream content = Files.newInputStream(upload.getValue())) {
					Files.copy(content, folder.resolve(upload.getKey()), StandardCopyOption.REPLACE_EXISTING);
				}
			}
		} catch (IOException e) {
			throw new IllegalStateException("Could not save the uploaded " + type.getFolder() + ": " + e.getMessage(), e);
		}
		files.forEach(file -> download(file, folder));
	}

	private void addFiles(AddonType type, String minecraftVersion, String projectId, String title, Map<String, ProjectFile> files) {
		if (files.containsKey(projectId)) {
			return;
		}

		JSONArray versions = new JSONArray(request("/project/" + encode(projectId) + "/version?loaders="
				+ encode(new JSONArray(type.getLoaders()).toString()) + "&game_versions=" + encode(new JSONArray().put(minecraftVersion).toString())));
		if (versions.isEmpty()) {
			throw new IllegalStateException(title + " is not available for Minecraft " + minecraftVersion);
		}

		JSONObject version = streamObjects(versions)
				.filter(current -> current.getString("version_type").equals("release"))
				.findFirst()
				.orElseGet(() -> versions.getJSONObject(0));
		files.put(projectId, readFile(projectId, title, version.getJSONArray("files")));

		streamObjects(version.getJSONArray("dependencies"))
				.filter(dependency -> dependency.getString("dependency_type").equals("required"))
				.map(this::getProjectId)
				.filter(id -> !id.isEmpty() && !files.containsKey(id))
				.forEach(id -> addFiles(type, minecraftVersion, id, new JSONObject(request("/project/" + encode(id))).getString("title"), files));
	}

	private ProjectFile readFile(String projectId, String title, JSONArray files) {
		JSONObject file = streamObjects(files)
				.filter(current -> current.getBoolean("primary"))
				.findFirst()
				.orElseGet(() -> files.getJSONObject(0));
		String fileName = file.getString("filename");
		String url = file.getString("url");
		if (!isValidFileName(fileName) || !url.startsWith(DOWNLOAD_URL)) {
			throw new IllegalStateException(title + " can't be installed automatically");
		}
		return new ProjectFile(projectId, title, fileName, url, file.getJSONObject("hashes").getString("sha512"));
	}

	private String getProjectId(JSONObject dependency) {
		if (!dependency.isNull("project_id")) {
			return dependency.getString("project_id");
		}
		return dependency.isNull("version_id") ? ""
				: new JSONObject(request("/version/" + encode(dependency.getString("version_id")))).getString("project_id");
	}

	private void download(ProjectFile file, Path folder) {
		Path target = folder.resolve(file.fileName());
		Path partialFile = folder.resolve(file.fileName() + ".part");
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-512");
			HttpResponse<InputStream> response = send(file.url(), Duration.ofMinutes(5), HttpResponse.BodyHandlers.ofInputStream());
			try (InputStream content = new DigestInputStream(response.body(), digest)) {
				Files.copy(content, partialFile, StandardCopyOption.REPLACE_EXISTING);
			}
			if (!HexFormat.of().formatHex(digest.digest()).equalsIgnoreCase(file.sha512())) {
				throw new IOException("the downloaded file is damaged");
			}
			Files.move(partialFile, target, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException | NoSuchAlgorithmException e) {
			deletePartialFile(partialFile);
			throw new IllegalStateException("Could not download " + file.title() + ": " + e.getMessage(), e);
		}
	}

	private void deletePartialFile(Path file) {
		try {
			Files.deleteIfExists(file);
		} catch (IOException ignored) {}
	}

	private String request(String path) {
		try {
			return send(API_URL + path, Duration.ofSeconds(20), HttpResponse.BodyHandlers.ofString()).body();
		} catch (IOException | JSONException e) {
			throw new IllegalStateException("Could not reach Modrinth: " + e.getMessage(), e);
		}
	}

	private <T> HttpResponse<T> send(String url, Duration timeout, HttpResponse.BodyHandler<T> bodyHandler) throws IOException {
		HttpRequest request = HttpRequest.newBuilder(URI.create(url))
				.header("User-Agent", USER_AGENT)
				.timeout(timeout)
				.build();
		try {
			HttpResponse<T> response = httpClient.send(request, bodyHandler);
			if (response.statusCode() != 200) {
				throw new IOException("Modrinth answered with status " + response.statusCode());
			}
			return response;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IOException("The request was interrupted", e);
		}
	}

	private static Stream<JSONObject> streamObjects(JSONArray array) {
		return StreamSupport.stream(array.spliterator(), false).map(JSONObject.class::cast);
	}

	private static String encode(String text) {
		return URLEncoder.encode(text, StandardCharsets.UTF_8);
	}
}
