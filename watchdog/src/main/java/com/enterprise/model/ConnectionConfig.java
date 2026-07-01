package com.enterprise.model;


//Konfiguracja polaczenia z zasobem: URL, host, port oraz dane logowania.
public class ConnectionConfig {
    private String url;
    private String host;
    private int port;
    private String username;
    private String password;

    public ConnectionConfig() {
    }

    public ConnectionConfig(String url, String host, int port) {
        this(url, host, port, "", "");
    }

    public ConnectionConfig(String url, String host, int port, String username, String password) {
        this.url = url;
        this.host = host;
        this.port = port;
        this.username = username;
        this.password = password;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    @Override
    public String toString() {
        if (url != null && !url.trim().isEmpty()) {
            return url;
        }
        if (host != null && !host.trim().isEmpty()) {
            return port > 0 ? host + ":" + port : host;
        }
        return "";
    }
}

