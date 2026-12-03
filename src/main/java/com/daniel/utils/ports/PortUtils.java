package com.daniel.utils.ports;

import java.io.IOException;
import java.net.ServerSocket;

public class PortUtils {
	public static int findFreePort() {
		int port = 0;
		try (ServerSocket serverSocket = new ServerSocket(0)) {
			serverSocket.setReuseAddress(true);
			port = serverSocket.getLocalPort();
		} catch (IOException ignored) {}
		if (port > 0) {
			return port;
		}
		throw new RuntimeException("Could not find a free port");
	}
}
