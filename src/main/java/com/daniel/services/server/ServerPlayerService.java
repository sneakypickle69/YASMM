package com.daniel.services.server;

import com.daniel.models.Player;
import com.daniel.models.Server;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.regex.Pattern;

@Service
public class ServerPlayerService {
	private static final Pattern PREFIX = Pattern.compile("\\[[^]]*]");
	private static final Pattern PLAYER_NAME = Pattern.compile("[.*]?\\w{1,16}");

	private static final List<String> PLAYER_DATA_FOLDERS = List.of("playerdata", "players/data");

	private final JsonMapper jsonMapper = new JsonMapper();
	private final ServerConsoleService consoleService;

	public ServerPlayerService(ServerConsoleService consoleService) {
		this.consoleService = consoleService;
	}

	public CompletableFuture<List<Player>> getPlayers(Server server, boolean running) {
		CompletableFuture<List<String>> onlinePlayers = running
				? consoleService.sendCommand(server, "list").thenApply(ServerPlayerService::parsePlayers)
				: CompletableFuture.completedFuture(List.of());
		return onlinePlayers.thenApplyAsync(names -> readPlayers(Path.of(server.getDataPath()), names));
	}

	public CompletableFuture<String> makeOperator(Server server, String player) {
		return consoleService.sendCommand(server, "op " + player);
	}

	public CompletableFuture<String> removeOperator(Server server, String player) {
		return consoleService.sendCommand(server, "deop " + player);
	}

	public CompletableFuture<String> kick(Server server, String player) {
		return consoleService.sendCommand(server, "kick " + player);
	}

	public CompletableFuture<String> ban(Server server, String player) {
		return consoleService.sendCommand(server, "ban " + player);
	}

	public CompletableFuture<String> unban(Server server, String player) {
		return consoleService.sendCommand(server, "pardon " + player);
	}

	static List<String> parsePlayers(String output) {
		return output.lines()
				.filter(line -> !line.endsWith(":"))
				.map(line -> line.substring(line.lastIndexOf(':') + 1))
				.flatMap(line -> Arrays.stream(line.split(",")))
				.map(name -> PREFIX.matcher(name).replaceAll("").strip())
				.filter(name -> PLAYER_NAME.matcher(name).matches())
				.distinct()
				.toList();
	}

	private List<Player> readPlayers(Path folder, List<String> onlineNames) {
		Map<String, String> operators = readNames(folder.resolve("ops.json"));
		Map<String, String> banned = readNames(folder.resolve("banned-players.json"));
		Map<String, String> known = new HashMap<>(operators);
		known.putAll(banned);
		known.putAll(readNames(folder.resolve("usercache.json")));

		TreeSet<String> online = toNameSet(onlineNames);
		TreeSet<String> operatorNames = toNameSet(operators.values());
		TreeSet<String> bannedNames = toNameSet(banned.values());
		TreeSet<String> names = toNameSet(onlineNames);
		Path world = folder.resolve(readWorldName(folder));
		known.forEach((id, name) -> {
			if (PLAYER_NAME.matcher(name).matches() && hasJoined(world, id)) {
				names.add(name);
			}
		});

		return names.stream()
				.map(name -> new Player(name, online.contains(name), operatorNames.contains(name), bannedNames.contains(name)))
				.sorted(Comparator.comparing(Player::online).reversed())
				.toList();
	}

	private TreeSet<String> toNameSet(Collection<String> names) {
		TreeSet<String> result = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
		result.addAll(names);
		return result;
	}

	private boolean hasJoined(Path world, String id) {
		return PLAYER_DATA_FOLDERS.stream().anyMatch(folder -> Files.exists(world.resolve(folder).resolve(id + ".dat")));
	}

	private String readWorldName(Path folder) {
		Properties properties = new Properties();
		try (Reader reader = Files.newBufferedReader(folder.resolve("server.properties"))) {
			properties.load(reader);
		} catch (IOException ignored) {}
		return properties.getProperty("level-name", "world");
	}

	private Map<String, String> readNames(Path file) {
		Map<String, String> names = new HashMap<>();
		if (!Files.exists(file)) {
			return names;
		}
		try {
			for (JsonNode entry : jsonMapper.readTree(Files.readString(file))) {
				names.put(entry.path("uuid").asString(""), entry.path("name").asString(""));
			}
		} catch (IOException | JacksonException e) {
			throw new CompletionException(e);
		}
		return names;
	}
}
