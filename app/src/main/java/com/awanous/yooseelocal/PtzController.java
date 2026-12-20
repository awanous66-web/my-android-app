package com.awanous.yooseelocal;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class PtzController {

    private final String ptzUrl;
    private static final String PROFILE_TOKEN = "IPCProfilesToken1";

    public PtzController(String cameraIp) {
        this.ptzUrl = "http://" + cameraIp + "/onvif/ptz_service";
    }

    public void move(float pan, float tilt) {
        sendAsync(continuousMove(pan, tilt, 0));
    }

    public void zoom(float zoom) {
        sendAsync(continuousMove(0, 0, zoom));
    }

    public void stop() {
        sendAsync(stopRequest());
    }

    private String continuousMove(float pan, float tilt, float zoom) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<s:Envelope xmlns:s=\"http://www.w3.org/2003/05/soap-envelope\">"
                + "<s:Body>"
                + "<tptz:ContinuousMove xmlns:tptz=\"http://www.onvif.org/ver20/ptz/wsdl\" xmlns:tt=\"http://www.onvif.org/ver10/schema\">"
                + "<tptz:ProfileToken>" + PROFILE_TOKEN + "</tptz:ProfileToken>"
                + "<tptz:Velocity>"
                + "<tt:PanTilt x=\"" + pan + "\" y=\"" + tilt + "\"/>"
                + "<tt:Zoom x=\"" + zoom + "\"/>"
                + "</tptz:Velocity>"
                + "</tptz:ContinuousMove>"
                + "</s:Body></s:Envelope>";
    }

    private String stopRequest() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<s:Envelope xmlns:s=\"http://www.w3.org/2003/05/soap-envelope\">"
                + "<s:Body>"
                + "<tptz:Stop xmlns:tptz=\"http://www.onvif.org/ver20/ptz/wsdl\">"
                + "<tptz:ProfileToken>" + PROFILE_TOKEN + "</tptz:ProfileToken>"
                + "<tptz:PanTilt>true</tptz:PanTilt>"
                + "<tptz:Zoom>true</tptz:Zoom>"
                + "</tptz:Stop>"
                + "</s:Body></s:Envelope>";
    }

    private void sendAsync(String soapBody) {
        new Thread(() -> {
            try {
                URL url = new URL(ptzUrl);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                conn.setRequestProperty("Content-Type", "application/soap+xml; charset=utf-8");
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(soapBody.getBytes(StandardCharsets.UTF_8));
                    os.flush();
                }
                int code = conn.getResponseCode();
                conn.disconnect();
                if (code >= 400) {
                    android.util.Log.w("PtzController", "PTZ HTTP " + code);
                }
            } catch (Exception e) {
                android.util.Log.e("PtzController", "PTZ error", e);
            }
        }).start();
    }
}
