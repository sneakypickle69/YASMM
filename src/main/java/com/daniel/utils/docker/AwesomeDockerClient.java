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

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

public class AwesomeDockerClient {
    private static final int STATISTICS_TIMEOUT_SECONDS = 10;

    public static DockerClient buildDockerClient() {
        DockerClientConfig config = DefaultDockerClientConfig.createDefaultConfigBuilder().build();

        DockerHttpClient dockerHttpClient = new ApacheDockerHttpClient.Builder()
                .dockerHost(config.getDockerHost())
                .sslConfig(config.getSSLConfig())
                .build();

        return DockerClientImpl.getInstance(config, dockerHttpClient);
    }

    public static String createContainer(DockerClient client, String image, String name, int hostPort, int port, String dataPath, List<String> envVars) throws InterruptedException {
        client.pullImageCmd(image)
                .exec(new PullImageResultCallback())
                .awaitCompletion();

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
}
