package com.daniel.services.stats;

import com.daniel.models.Server;
import com.daniel.repositories.ServerRepository;
import com.daniel.utils.docker.AwesomeDockerClient;
import com.daniel.utils.logger.AwesomeLogger;
import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.async.ResultCallback;
import com.github.dockerjava.api.model.Container;
import com.github.dockerjava.api.model.Statistics;
import com.github.dockerjava.api.model.StatisticNetworksConfig;
import com.sun.management.OperatingSystemMXBean;
import com.vaadin.flow.shared.Registration;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

@Service
public class ResourceStatsService {
	private static final Path MEMORY_INFO = Path.of("/proc/meminfo");

	private final ServerRepository serverRepository;
	private final DockerClient dockerClient = AwesomeDockerClient.buildDockerClient();
	private final OperatingSystemMXBean system = (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
	private final ScheduledExecutorService executor = Executors.newScheduledThreadPool(3, Thread.ofPlatform().daemon().factory());
	private final List<Runnable> listeners = new CopyOnWriteArrayList<>();

	private volatile SystemUsage systemUsage;
	private volatile NetworkUsage networkUsage;
	private volatile Map<String, Long> storageUsage;
	private volatile Map<String, String> runningContainers = Map.of();

	public ResourceStatsService(ServerRepository serverRepository) {
		this.serverRepository = serverRepository;
		system.getCpuLoad();
		executor.scheduleWithFixedDelay(() -> refresh(this::updateSystemUsage), 2, 2, TimeUnit.SECONDS);
		executor.scheduleWithFixedDelay(this::refreshRunningContainers, 2, 2, TimeUnit.SECONDS);
		executor.scheduleWithFixedDelay(() -> refresh(this::updateNetworkUsage), 5, 5, TimeUnit.SECONDS);
		executor.scheduleWithFixedDelay(() -> refresh(this::updateStorageUsage), 60, 60, TimeUnit.SECONDS);
	}

	public Registration addListener(Runnable listener) {
		Registration registration = Registration.addAndRemove(listeners, listener);
		executor.execute(this::refreshRunningContainers);
		executor.execute(() -> refresh(this::updateNetworkUsage));
		executor.execute(() -> refresh(this::updateStorageUsage));
		return registration;
	}

	public SystemUsage getSystemUsage() {
		return systemUsage;
	}

	public NetworkUsage getNetworkUsage() {
		return networkUsage;
	}

	public Map<String, Long> getStorageUsage() {
		return storageUsage;
	}

	public boolean isRunning(String containerId) {
		return runningContainers.containsKey(containerId);
	}

	public boolean isStarting(String containerId) {
		return runningContainers.getOrDefault(containerId, "").contains("health: starting");
	}

	public void refreshRunningContainers() {
		refresh(this::updateRunningContainers);
	}

	@PreDestroy
	void stop() throws IOException {
		executor.shutdownNow();
		dockerClient.close();
	}

	private void refresh(Runnable update) {
		if (listeners.isEmpty()) {
			return;
		}

		try {
			update.run();
			listeners.forEach(Runnable::run);
		} catch (RuntimeException e) {
			AwesomeLogger.warn("Could not update resource stats: " + e.getMessage());
		}
	}

	private void updateSystemUsage() {
		double totalMemory = system.getTotalMemorySize();
		double memoryPercent = (totalMemory - getAvailableMemory()) / totalMemory * 100;
		systemUsage = new SystemUsage(Math.max(0, system.getCpuLoad() * 100), memoryPercent);
	}

	private long getAvailableMemory() {
		if (Files.isReadable(MEMORY_INFO)) {
			try (var lines = Files.lines(MEMORY_INFO)) {
				return lines.filter(line -> line.startsWith("MemAvailable:"))
						.mapToLong(line -> Long.parseLong(line.replaceAll("\\D", "")) * 1024)
						.findFirst()
						.orElseGet(system::getFreeMemorySize);
			} catch (IOException ignored) {}
		}
		return system.getFreeMemorySize();
	}

	private void updateRunningContainers() {
		try {
			runningContainers = dockerClient.listContainersCmd().exec().stream()
					.collect(Collectors.toMap(Container::getId, Container::getStatus));
		} catch (RuntimeException e) {
			runningContainers = Map.of();
		}
	}

	private void updateNetworkUsage() {
		try {
			networkUsage = readNetworkUsage();
		} catch (RuntimeException e) {
			networkUsage = new NetworkUsage(false, 0, 0);
		}
	}

	private NetworkUsage readNetworkUsage() {
		Set<String> containerIds = serverRepository.findAll().stream()
				.map(Server::getContainerId)
				.filter(Objects::nonNull)
				.collect(Collectors.toSet());
		List<StatisticNetworksConfig> networks = dockerClient.listContainersCmd().exec().parallelStream()
				.map(Container::getId)
				.filter(containerIds::contains)
				.map(this::readNetworks)
				.flatMap(Collection::stream)
				.toList();

		return new NetworkUsage(
				true,
				networks.stream().mapToLong(StatisticNetworksConfig::getRxBytes).sum(),
				networks.stream().mapToLong(StatisticNetworksConfig::getTxBytes).sum()
		);
	}

	private Collection<StatisticNetworksConfig> readNetworks(String containerId) {
		AtomicReference<Statistics> result = new AtomicReference<>();
		try (var callback = new ResultCallback.Adapter<Statistics>() {
			@Override
			public void onNext(Statistics statistics) {
				result.set(statistics);
			}
		}) {
			dockerClient.statsCmd(containerId).withNoStream(true).exec(callback).awaitCompletion(10, TimeUnit.SECONDS);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		} catch (IOException | RuntimeException e) {
			AwesomeLogger.warn("Could not read the network stats of " + containerId + ": " + e.getMessage());
		}

		Statistics statistics = result.get();
		return statistics == null || statistics.getNetworks() == null ? List.of() : statistics.getNetworks().values();
	}

	private void updateStorageUsage() {
		Map<String, Long> usage = new LinkedHashMap<>();
		serverRepository.findAll().forEach(server -> usage.put(server.getName(), getFolderSize(Path.of(server.getDataPath()))));
		storageUsage = usage;
	}

	private long getFolderSize(Path folder) {
		AtomicLong size = new AtomicLong();
		try {
			Files.walkFileTree(folder, new SimpleFileVisitor<>() {
				@Override
				public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
					size.addAndGet(attributes.size());
					return FileVisitResult.CONTINUE;
				}

				@Override
				public FileVisitResult visitFileFailed(Path file, IOException e) {
					return FileVisitResult.CONTINUE;
				}

				@Override
				public FileVisitResult postVisitDirectory(Path directory, IOException e) {
					return FileVisitResult.CONTINUE;
				}
			});
		} catch (IOException e) {
			AwesomeLogger.warn("Could not read the size of " + folder + ": " + e.getMessage());
		}
		return size.get();
	}

	public record SystemUsage(double cpuPercent, double memoryPercent) {}

	public record NetworkUsage(boolean available, long downloadedBytes, long uploadedBytes) {}
}
