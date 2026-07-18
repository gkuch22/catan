package com.catanteam.catan.service;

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
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface networkInterface = interfaces.nextElement();
                if (!networkInterface.isUp() || networkInterface.isLoopback() || networkInterface.isVirtual()) {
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
}
