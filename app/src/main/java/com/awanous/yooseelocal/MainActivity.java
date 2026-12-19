package com.awanous.yooseelocal;

import android.content.Intent;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.text.format.Formatter;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class MainActivity extends AppCompatActivity {

    private CameraStorage storage;
    private final List<CameraItem> cameras = new ArrayList<>();
    private CameraAdapter adapter;
    private TextView tvStatus;
    private Button btnScan;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        storage = new CameraStorage(this);
        cameras.addAll(storage.loadCameras());

        tvStatus = findViewById(R.id.tvStatus);
        btnScan = findViewById(R.id.btnScan);
        Button btnAdd = findViewById(R.id.btnAdd);
        RecyclerView recycler = findViewById(R.id.recyclerCameras);

        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CameraAdapter();
        recycler.setAdapter(adapter);

        btnScan.setOnClickListener(v -> startNetworkScan());
        btnAdd.setOnClickListener(v -> showAddOrEditDialog(null, "", 554, -1));
    }

    private String getLocalIpAddress() {
        try {
            WifiManager wm = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
            if (wm != null) {
                int ip = wm.getConnectionInfo().getIpAddress();
                if (ip != 0) return Formatter.formatIpAddress(ip);
            }
        } catch (Exception ignored) {}
        return null;
    }

    private void startNetworkScan() {
        String localIp = getLocalIpAddress();
        if (localIp == null || localIp.equals("0.0.0.0")) {
            Toast.makeText(this, "تأكد من الاتصال بنفس شبكة Wi-Fi", Toast.LENGTH_SHORT).show();
            return;
        }
        btnScan.setEnabled(false);
        tvStatus.setText("جاري فحص الشبكة: " + localIp + " ...");

        NetworkScanner.scanSubnet(localIp, new NetworkScanner.Callback() {
            @Override
            public void onFound(String ip, int port) {
                runOnUiThread(() -> tvStatus.setText("تم رصد جهاز: " + ip + ":" + port));
            }

            @Override
            public void onDone(List<String> foundIps) {
                runOnUiThread(() -> {
                    btnScan.setEnabled(true);
                    if (foundIps.isEmpty()) {
                        tvStatus.setText("لم يتم العثور على كاميرات مفتوحة (554/8554/80)");
                        return;
                    }
                    tvStatus.setText("تم العثور على " + foundIps.size() + " جهاز — اختر لإضافته");
                    String[] items = foundIps.toArray(new String[0]);
                    new AlertDialog.Builder(MainActivity.this)
                            .setTitle("الكاميرات المكتشفة")
                            .setItems(items, (d, which) -> {
                                String picked = items[which];
                                String[] parts = picked.split(":");
                                String ip = parts[0];
                                int port = parts.length > 1 ? Integer.parseInt(parts[1]) : 554;
                                showAddOrEditDialog(null, ip, port, -1);
                            })
                            .setNegativeButton("إغلاق", null)
                            .show();
                });
            }
        });
    }

    private void showAddOrEditDialog(CameraItem existing, String presetIp, int presetPort, int editIndex) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, pad);

        EditText etName = new EditText(this);
        etName.setHint(R.string.camera_name);
        EditText etIp = new EditText(this);
        etIp.setHint(R.string.camera_ip);
        EditText etPath = new EditText(this);
        etPath.setHint(R.string.rtsp_path);
        EditText etUser = new EditText(this);
        etUser.setHint(R.string.username);
        EditText etPass = new EditText(this);
        etPass.setHint(R.string.password);

        if (existing != null) {
            etName.setText(existing.name);
            etIp.setText(existing.ip);
            etPath.setText(existing.rtspPath);
            etUser.setText(existing.username);
            etPass.setText(existing.password);
        } else {
            etIp.setText(presetIp);
            etPath.setText("onvif1");
        }

        box.addView(etName);
        box.addView(etIp);
        box.addView(etPath);
        box.addView(etUser);
        box.addView(etPass);

        new AlertDialog.Builder(this)
                .setTitle(existing == null ? "إضافة كاميرا وحفظ بياناتها" : "تعديل الكاميرا")
                .setView(box)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    String name = etName.getText().toString().trim();
                    String ip = etIp.getText().toString().trim();
                    String path = etPath.getText().toString().trim();
                    String user = etUser.getText().toString().trim();
                    String pass = etPass.getText().toString();

                    if (ip.isEmpty()) {
                        Toast.makeText(this, "أدخل عنوان IP للكاميرا", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (name.isEmpty()) name = "كاميرا " + ip;
                    if (path.isEmpty()) path = "onvif1";

                    CameraItem item = new CameraItem(
                            existing != null ? existing.id : UUID.randomUUID().toString(),
                            name, ip, presetPort > 0 ? presetPort : 554, path, user, pass, true
                    );

                    if (editIndex >= 0 && editIndex < cameras.size()) {
                        cameras.set(editIndex, item);
                    } else {
                        cameras.add(item);
                    }
                    storage.saveCameras(cameras);
                    adapter.notifyDataSetChanged();
                    tvStatus.setText("تم حفظ الكاميرا وبيانات الدخول محلياً");
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private class CameraAdapter extends RecyclerView.Adapter<CameraAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(android.R.layout.simple_list_item_2, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            CameraItem c = cameras.get(position);
            holder.title.setText("● " + c.name + "  (" + c.ip + ":" + c.port + ")");
            holder.title.setTextColor(0xFFFFFFFF);
            holder.subtitle.setText("المسار: " + c.rtspPath + "  |  اضغط للفتح • مطوّل للتعديل/الحذف");
            holder.subtitle.setTextColor(0xFF94A3B8);
            holder.itemView.setFocusable(true);

            holder.itemView.setOnClickListener(v -> {
                Intent i = new Intent(MainActivity.this, PlayerActivity.class);
                i.putExtra("camera_name", c.name);
                i.putExtra("rtsp_url", c.buildRtspUrl());
                i.putExtra("camera_id", c.id);
                startActivity(i);
            });

            holder.itemView.setOnLongClickListener(v -> {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle(c.name)
                        .setItems(new String[]{"تعديل الاسم/كلمة السر", "حذف الكاميرا"}, (d, which) -> {
                            if (which == 0) {
                                showAddOrEditDialog(c, c.ip, c.port, position);
                            } else {
                                cameras.remove(position);
                                storage.saveCameras(cameras);
                                adapter.notifyDataSetChanged();
                            }
                        })
                        .show();
                return true;
            });
        }

        @Override
        public int getItemCount() {
            return cameras.size();
        }

        class VH extends RecyclerView.ViewHolder {
            TextView title, subtitle;
            VH(View itemView) {
                super(itemView);
                title = itemView.findViewById(android.R.id.text1);
                subtitle = itemView.findViewById(android.R.id.text2);
            }
        }
    }
}
