package com.daniel.utils.network;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Comparator;
import java.util.regex.Pattern;

public class NetworkUtils {
	private static final String LOOPBACK_IP = "127.0.0.1";
	private static final Pattern VIRTUAL_NETWORK = Pattern.compile("docker|br-|veth|virbr|vmnet|vboxnet|tun|tap|wg");

	public static String getLocalIp() {
		try {
			return NetworkInterface.networkInterfaces()
					.filter(NetworkUtils::isLocalNetwork)
					.sorted(Comparator.comparingInt(NetworkInterface::getIndex))
					.flatMap(NetworkInterface::inetAddresses)
					.filter(address -> address instanceof Inet4Address && address.isSiteLocalAddress())
					.map(InetAddress::getHostAddress)
					.findFirst()
					.orElse(LOOPBACK_IP);
		} catch (SocketException e) {
			return LOOPBACK_IP;
		}
	}

	private static boolean isLocalNetwork(NetworkInterface network) {
		try {
			return network.isUp()
					&& !network.isLoopback()
					&& !network.isPointToPoint()
					&& network.getHardwareAddress() != null
					&& !VIRTUAL_NETWORK.matcher(network.getName()).lookingAt();
		} catch (SocketException e) {
			return false;
		}
	}
}
