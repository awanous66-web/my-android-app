package com.awanous.yooseelocal;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.OptIn;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.rtsp.RtspMediaSource;
import androidx.media3.ui.PlayerView;

public class PlayerActivity extends AppCompatActivity {

    private ExoPlayer player;
    private String rtspUrl;
    private String cameraName;
    private String cameraId;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int retryCount = 0;
    private static final int MAX_RETRIES = 3;
    private PtzController ptz;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_player);
        hideSystemBars();

        cameraName = getIntent().getStringExtra("camera_name");
        rtspUrl = getIntent().getStringExtra("rtsp_url");
        cameraId = getIntent().getStringExtra("camera_id");

        TextView tvTitle = findViewById(R.id.tvCamTitle);
        tvTitle.setText(cameraName != null ? cameraName : "بث مباشر");

        Button btnExternal = findViewById(R.id.btnExternal);
        btnExternal.setOnClickListener(v -> openInExternalPlayer());

        ptz = new PtzController();
        setupPtzButtons();

        if (rtspUrl == null || rtspUrl.trim().isEmpty()) {
            Toast.makeText(this, "رابط RTSP غير صالح", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        PlayerView playerView = findViewById(R.id.playerView);
        player = new ExoPlayer.Builder(this).build();
        playerView.setPlayer(player);

        player.addListener(new Player.Listener() {
            @Override
            public void onPlayerError(PlaybackException error) {
                if (retryCount < MAX_RETRIES) {
                    retryCount++;
                    Toast.makeText(PlayerActivity.this,
                            "إعادة المحاولة " + retryCount + "/" + MAX_RETRIES,
                            Toast.LENGTH_SHORT).show();
                    handler.postDelayed(() -> startPlayback(), 2000);
                } else {
                    Toast.makeText(PlayerActivity.this,
                            "تعذر تشغيل البث: تأكد من المسار أو كلمة السر",
                            Toast.LENGTH_LONG).show();
                }
            }
        });

        startPlayback();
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

    @OptIn(markerClass = UnstableApi.class)
    private void startPlayback() {
        try {
            if (player == null || rtspUrl == null) return;
            RtspMediaSource source = new RtspMediaSource.Factory()
                    .setForceUseRtpTcp(true)
                    .setTimeoutMs(20000)
                    .setUserAgent("ExoPlayer/1.9.0")
                    .createMediaSource(MediaItem.fromUri(Uri.parse(rtspUrl)));
            player.setMediaSource(source);
            player.prepare();
            player.setPlayWhenReady(true);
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
        if (player != null) {
            player.release();
            player = null;
        }
        handler.removeCallbacksAndMessages(null);
    }
}
