package com.daniel.utils.docker;

import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.command.CreateContainerResponse;
import com.github.dockerjava.api.command.PullImageResultCallback;
import com.github.dockerjava.api.model.AccessMode;
import com.github.dockerjava.api.model.Bind;
import com.github.dockerjava.api.model.ExposedPort;
import com.github.dockerjava.api.model.HostConfig;
import com.github.dockerjava.api.model.PortBinding;
import com.github.dockerjava.api.model.Ports;
import com.github.dockerjava.api.model.SELContext;
import com.github.dockerjava.api.model.Volume;
import com.github.dockerjava.core.DefaultDockerClientConfig;
import com.github.dockerjava.core.DockerClientConfig;
import com.github.dockerjava.core.DockerClientImpl;
import com.github.dockerjava.httpclient5.ApacheDockerHttpClient;
import com.github.dockerjava.transport.DockerHttpClient;

import java.util.List;

public class AwesomeDockerClient {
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
}
