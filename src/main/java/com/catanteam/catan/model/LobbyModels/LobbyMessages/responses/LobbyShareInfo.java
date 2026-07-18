package com.catanteam.catan.model.LobbyModels.LobbyMessages.responses;

public class LobbyShareInfo {
    private final String host;
    private final String url;

    public LobbyShareInfo(String host, String url) {
        this.host = host;
        this.url = url;
    }

    public String getHost() {
        return host;
    }

    public String getUrl() {
        return url;
    }
}
