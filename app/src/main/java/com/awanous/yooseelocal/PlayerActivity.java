package com.awanous.yooseelocal;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.videolan.libvlc.IVLCVout;
import org.videolan.libvlc.LibVLC;
import org.videolan.libvlc.Media;
import org.videolan.libvlc.MediaPlayer;
import org.videolan.libvlc.util.VLCVideoLayout;

import java.util.ArrayList;

public class PlayerActivity extends AppCompatActivity implements IVLCVout.Callback {

    private LibVLC libVLC;
    private MediaPlayer mediaPlayer;
    private VLCVideoLayout videoLayout;
    private PtzController ptz;

    private String rtspUrl;
    private String cameraName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_player);
        hideSystemBars();

        cameraName = getIntent().getStringExtra("camera_name");
        rtspUrl = getIntent().getStringExtra("rtsp_url");

        TextView tvTitle = findViewById(R.id.tvCamTitle);
        tvTitle.setText(cameraName != null ? cameraName : "بث مباشر");

        videoLayout = findViewById(R.id.videoLayout);
        ptz = new PtzController();

        Button btnExternal = findViewById(R.id.btnExternal);
        btnExternal.setOnClickListener(v -> openInExternalPlayer());

        setupPtzButtons();

        if (rtspUrl == null || rtspUrl.trim().isEmpty()) {
            Toast.makeText(this, "رابط RTSP غير صالح", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        startVlcPlayback();
    }

    private void setupPtzButtons() {
        Button up = findViewById(R.id.btnPtzUp);
        Button down = findViewById(R.id.btnPtzDown);
        Button left = findViewById(R.id.btnPtzLeft);
        Button right = findViewById(R.id.btnPtzRight);
        Button zoomIn = findViewById(R.id.btnZoomIn);
        Button zoomOut = findViewById(R.id.btnZoomOut);

        up.setOnTouchListener((v, e) -> hold(e, () -> ptz.move(0f, 0.5f)));
        down.setOnTouchListener((v, e) -> hold(e, () -> ptz.move(0f, -0.5f)));
        left.setOnTouchListener((v, e) -> hold(e, () -> ptz.move(-0.5f, 0f)));
        right.setOnTouchListener((v, e) -> hold(e, () -> ptz.move(0.5f, 0f)));
        zoomIn.setOnTouchListener((v, e) -> hold(e, () -> ptz.zoom(0.5f)));
        zoomOut.setOnTouchListener((v, e) -> hold(e, () -> ptz.zoom(-0.5f)));
    }

    private boolean hold(MotionEvent e, Runnable onStart) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            onStart.run();
        } else if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
            ptz.stop();
        }
        return true;
    }

    private void startVlcPlayback() {
        try {
            ArrayList<String> args = new ArrayList<>();
            args.add("--rtsp-tcp");
            args.add("--network-caching=1000");
            args.add("--live-caching=500");

            libVLC = new LibVLC(this, args);
            mediaPlayer = new MediaPlayer(libVLC);

            // ربط الـ Callback قبل attachViews
            mediaPlayer.getVLCVout().addCallback(this);
            mediaPlayer.attachViews(videoLayout, null, false, false);

            Media media = new Media(libVLC, Uri.parse(rtspUrl));
            media.setHWDecoderEnabled(true, false);
            media.addOption(":rtsp-tcp");
            mediaPlayer.setMedia(media);
            mediaPlayer.play();
        } catch (Exception e) {
            Toast.makeText(this, "خطأ في تشغيل البث: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void openInExternalPlayer() {
        if (rtspUrl == null) return;
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(Uri.parse(rtspUrl), "video/*");
        try {
            startActivity(Intent.createChooser(intent, "فتح البث بتطبيق خارجي"));
        } catch (Exception e) {
            Toast.makeText(this, "لا يوجد تطبيق يدعم RTSP", Toast.LENGTH_SHORT).show();
        }
    }

    private void hideSystemBars() {
        View decor = getWindow().getDecorView();
        decor.setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (mediaPlayer != null) {
            mediaPlayer.getVLCVout().removeCallback(this);
            mediaPlayer.stop();
            mediaPlayer.detachViews();
            mediaPlayer.release();
            mediaPlayer = null;
        }
        if (libVLC != null) {
            libVLC.release();
            libVLC = null;
        }
    }

    // دوال واجهة IVLCVout.Callback (يجب تنفيذها جميعاً)
    @Override
    public void onNewLayout(IVLCVout vlcVout, int width, int height, int visibleWidth, int visibleHeight, int sarNum, int sarDen) {}

    @Override
    public void onSurfacesCreated(IVLCVout vlcVout) {}

    @Override
    public void onSurfacesDestroyed(IVLCVout vlcVout) {}
}
