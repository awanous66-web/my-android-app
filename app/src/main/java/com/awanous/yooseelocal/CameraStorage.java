package com.awanous.yooseelocal;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class CameraStorage {
    private static final String PREF_NAME = "yoosee_local_cams";
    private static final String KEY_CAMERAS = "cameras_json";
    private final SharedPreferences prefs;

    public CameraStorage(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public List<CameraItem> loadCameras() {
        List<CameraItem> list = new ArrayList<>();
        String raw = prefs.getString(KEY_CAMERAS, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                list.add(new CameraItem(
                    o.optString("id", String.valueOf(i)),
                    o.optString("name", "كاميرا"),
                    o.optString("ip", ""),
                    o.optInt("port", 554),
                    o.optString("rtspPath", "onvif1"),
                    o.optString("username", ""),
                    o.optString("password", ""),
                    o.optBoolean("online", false)
                ));
            }
        } catch (Exception ignored) {}
        return list;
    }

    public void saveCameras(List<CameraItem> list) {
        JSONArray arr = new JSONArray();
        for (CameraItem c : list) {
            try {
                JSONObject o = new JSONObject();
                o.put("id", c.id);
                o.put("name", c.name);
                o.put("ip", c.ip);
                o.put("port", c.port);
                o.put("rtspPath", c.rtspPath);
                o.put("username", c.username);
                o.put("password", c.password);
                o.put("online", c.online);
                arr.put(o);
            } catch (Exception ignored) {}
        }
        prefs.edit().putString(KEY_CAMERAS, arr.toString()).apply();
    }
}
