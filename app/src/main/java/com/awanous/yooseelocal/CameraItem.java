package com.awanous.yooseelocal;

public class CameraItem {
    public String id;
    public String name;
    public String ip;
    public int port;
    public String rtspPath;
    public String username;
    public String password;
    public boolean online;

    public CameraItem(String id, String name, String ip, int port,
                    String rtspPath, String username, String password, boolean online) {
        this.id = id;
        this.name = name;
        this.ip = ip;
        this.port = port;
        this.rtspPath =rtspPath;
        this.username = username;
        this.password = password;
        this.online = online;
    }

    public String buildRtspUrl() {
        String cleanPath = (rtspPath == null || rtspPath.trim().isEmpty())
                ? "onvif1"
                : rtspPath.trim().replaceAll("^/+", "");
        String auth = "";
        if (username != null && !username.trim().isEmpty()) {
            auth = username.trim();
            if (password != null && !password.isEmpty()) {
                auth += "
+" + password;
            }
            auth += "@";
        }
        int p = (port > 0) ? port : 554;
        return "rtsp://" + auth + ip.trim() + ":" + p + "/" + cleanPath;
    }
}
