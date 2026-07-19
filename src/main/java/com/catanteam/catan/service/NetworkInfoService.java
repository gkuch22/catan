package com.catanteam.catan.service;

import java.net.DatagramSocket;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Enumeration;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.catanteam.catan.model.LobbyModels.LobbyMessages.responses.LobbyShareInfo;

@Service
public class NetworkInfoService {
    private static final String[] VIRTUAL_NAME_HINTS = {
        "vethernet", "hyper-v", "virtualbox", "vmware", "docker",
        "wsl", "tailscale", "zerotier", "npcap", "tap-", "ppp",
    };

    private final int serverPort;

    public NetworkInfoService(@Value("${server.port:8080}") int serverPort) {
        this.serverPort = serverPort;
    }

    public LobbyShareInfo getLobbyShareInfo() {
        String host = resolveHost().orElse("localhost");
        String url = "http://" + host + ":" + serverPort + "/Lobby";
        return new LobbyShareInfo(host, url);
    }

    private Optional<String> resolveHost() {
        return resolveHostByOutboundRoute().or(this::resolveHostByInterfaceScan);
    }

    private Optional<String> resolveHostByOutboundRoute() {
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.connect(InetAddress.getByName("8.8.8.8"), 53);
            InetAddress local = socket.getLocalAddress();
            if (local instanceof Inet4Address && !local.isAnyLocalAddress() && !local.isLoopbackAddress()) {
                return Optional.of(local.getHostAddress());
            }
        } catch (Exception e) {
        }
        return Optional.empty();
    }

    private Optional<String> resolveHostByInterfaceScan() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface networkInterface = interfaces.nextElement();
                if (!networkInterface.isUp() || networkInterface.isLoopback() || networkInterface.isVirtual()
                        || looksVirtual(networkInterface)) {
                    continue;
                }

                Enumeration<InetAddress> addresses = networkInterface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress address = addresses.nextElement();
                    if (address instanceof Inet4Address inet4Address && !inet4Address.isLoopbackAddress()) {
                        String host = inet4Address.getHostAddress();
                        if (!host.startsWith("127.") && !host.startsWith("169.254.")) {
                            return Optional.of(host);
                        }
                    }
                }
            }
        } catch (SocketException e) {
            return Optional.empty();
        }

        return Optional.empty();
    }

    private boolean looksVirtual(NetworkInterface networkInterface) {
        String name = (networkInterface.getName() + " " + networkInterface.getDisplayName()).toLowerCase();
        for (String hint : VIRTUAL_NAME_HINTS) {
            if (name.contains(hint)) {
                return true;
            }
        }
        return false;
    }
}
