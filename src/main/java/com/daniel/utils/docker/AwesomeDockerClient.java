package com.daniel.utils.docker;

import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.command.CreateContainerResponse;
import com.github.dockerjava.api.command.PullImageResultCallback;
import com.github.dockerjava.api.model.ExposedPort;
import com.github.dockerjava.api.model.HostConfig;

import java.util.List;

public class AwesomeDockerClient {
    public static String runContainer(DockerClient client, String image, String name, int port, long memory, List<String> envVars) throws InterruptedException {
        client.pullImageCmd(image)
                .exec(new PullImageResultCallback())
                .awaitCompletion();

        CreateContainerResponse containerResponse = client.createContainerCmd(image)
                .withName(name)
                .withExposedPorts(ExposedPort.tcp(port))
                .withEnv(envVars)
                .withHostConfig(new HostConfig()
                        .withMemory(memory * 1024 * 1024))
                .exec();

        return containerResponse.getId();
    }
}
