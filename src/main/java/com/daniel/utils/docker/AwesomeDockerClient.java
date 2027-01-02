package com.daniel.utils.docker;

import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.async.ResultCallback;
import com.github.dockerjava.api.command.CreateContainerResponse;
import com.github.dockerjava.api.command.InspectContainerResponse;
import com.github.dockerjava.api.command.PullImageResultCallback;
import com.github.dockerjava.api.model.AccessMode;
import com.github.dockerjava.api.model.Bind;
import com.github.dockerjava.api.model.Container;
import com.github.dockerjava.api.model.ExposedPort;
import com.github.dockerjava.api.model.Frame;
import com.github.dockerjava.api.model.HostConfig;
import com.github.dockerjava.api.model.PortBinding;
import com.github.dockerjava.api.model.Ports;
import com.github.dockerjava.api.model.SELContext;
import com.github.dockerjava.api.model.Statistics;
import com.github.dockerjava.api.model.Volume;
import com.github.dockerjava.core.DefaultDockerClientConfig;
import com.github.dockerjava.core.DockerClientConfig;
import com.github.dockerjava.core.DockerClientImpl;
import com.github.dockerjava.httpclient5.ApacheDockerHttpClient;
import com.github.dockerjava.transport.DockerHttpClient;

import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

public class AwesomeDockerClient {
    private static final int STATISTICS_TIMEOUT_SECONDS = 10;
    private static final int COMMAND_TIMEOUT_SECONDS = 10;

    public static DockerClient buildDockerClient() {
        DockerClientConfig config = DefaultDockerClientConfig.createDefaultConfigBuilder().build();

        DockerHttpClient dockerHttpClient = new ApacheDockerHttpClient.Builder()
                .dockerHost(config.getDockerHost())
                .sslConfig(config.getSSLConfig())
                .build();

        return DockerClientImpl.getInstance(config, dockerHttpClient);
    }

    public static void pullImage(DockerClient client, String image) throws InterruptedException {
        client.pullImageCmd(image)
                .exec(new PullImageResultCallback())
                .awaitCompletion();
    }

    public static String createContainer(DockerClient client, String image, String name, int hostPort, int port, String dataPath, List<String> envVars) {
        HostConfig hostConfig = new HostConfig()
                .withPortBindings(new PortBinding(Ports.Binding.bindPort(port), ExposedPort.tcp(hostPort)));
        if (!dataPath.isEmpty()) {
            hostConfig.withBinds(new Bind(dataPath, new Volume("/data"), AccessMode.rw, SELContext.single));
        }

        CreateContainerResponse containerResponse = client.createContainerCmd(image)
                .withName(name)
                .withExposedPorts(ExposedPort.tcp(hostPort))
                .withHostConfig(hostConfig)
                .withEnv(envVars)
                .exec();

        return containerResponse.getId();
    }

    public static void runContainer(DockerClient client, String containerId) {
        client.startContainerCmd(containerId).exec();
    }

    public static void stopContainer(DockerClient client, String containerId, int timeoutSeconds) {
        client.stopContainerCmd(containerId).withTimeout(timeoutSeconds).exec();
    }

    public static void renameContainer(DockerClient client, String containerId, String name) {
        client.renameContainerCmd(containerId).withName(name).exec();
    }

    public static void removeContainer(DockerClient client, String containerId) {
        client.removeContainerCmd(containerId).exec();
    }

    public static List<Container> listContainers(DockerClient client, boolean includeStopped) {
        return client.listContainersCmd().withShowAll(includeStopped).exec();
    }

    public static InspectContainerResponse inspectContainer(DockerClient client, String containerIdOrName) {
        return client.inspectContainerCmd(containerIdOrName).exec();
    }

    public static Optional<Statistics> readStatistics(DockerClient client, String containerId) throws IOException, InterruptedException {
        AtomicReference<Statistics> result = new AtomicReference<>();
        try (var callback = new ResultCallback.Adapter<Statistics>() {
            @Override
            public void onNext(Statistics statistics) {
                result.set(statistics);
            }
        }) {
            client.statsCmd(containerId).withNoStream(true).exec(callback).awaitCompletion(STATISTICS_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        }
        return Optional.ofNullable(result.get());
    }

    public static Closeable followLogsSinceStart(DockerClient client, String containerId, int historyLines,
                                               Consumer<String> lineListener, Runnable endListener) {
        Instant startedAt = Instant.parse(inspectContainer(client, containerId).getState().getStartedAt());
        return client.logContainerCmd(containerId)
                .withStdOut(true)
                .withStdErr(true)
                .withFollowStream(true)
                .withTail(historyLines)
                .withSince((int) Math.max(0, startedAt.getEpochSecond()))
                .exec(createLineCallback(lineListener, endListener));
    }

    public static void readLogs(DockerClient client, String containerId, Consumer<String> lineListener) throws IOException, InterruptedException {
        try (var callback = createLineCallback(lineListener, () -> {})) {
            client.logContainerCmd(containerId)
                    .withStdOut(true)
                    .withStdErr(true)
                    .withTailAll()
                    .exec(callback)
                    .awaitCompletion();
        }
    }

    private static ResultCallback.Adapter<Frame> createLineCallback(Consumer<String> lineListener, Runnable endListener) {
        StringBuilder text = new StringBuilder();
        return new ResultCallback.Adapter<>() {
            @Override
            public void onNext(Frame frame) {
                text.append(new String(frame.getPayload(), StandardCharsets.UTF_8));
                for (int end = text.indexOf("\n"); end >= 0; end = text.indexOf("\n")) {
                    lineListener.accept(text.substring(0, end));
                    text.delete(0, end + 1);
                }
            }

            @Override
            public void onComplete() {
                if (!text.isEmpty()) {
                    lineListener.accept(text.toString());
                }
                endListener.run();
                super.onComplete();
            }
        };
    }

    public static String runCommand(DockerClient client, String containerId, String... command) throws IOException, InterruptedException {
        String commandId = client.execCreateCmd(containerId)
                .withCmd(command)
                .withAttachStdout(true)
                .withAttachStderr(true)
                .exec()
                .getId();

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (var callback = new ResultCallback.Adapter<Frame>() {
            @Override
            public void onNext(Frame frame) {
                output.writeBytes(frame.getPayload());
            }
        }) {
            if (!client.execStartCmd(commandId).exec(callback).awaitCompletion(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                throw new IOException("The command took too long");
            }
        }

        String text = output.toString(StandardCharsets.UTF_8).strip();
        Long exitCode = client.inspectExecCmd(commandId).exec().getExitCodeLong();
        if (exitCode == null || exitCode != 0) {
            throw new IOException(text.isEmpty() ? "The command failed" : text);
        }
        return text;
    }
}
