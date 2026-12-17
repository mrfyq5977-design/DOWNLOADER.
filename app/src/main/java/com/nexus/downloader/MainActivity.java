
package com.nexus.downloader;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.media3.common.MediaItem;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;

import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;

public class MainActivity extends Activity {

    private final int BG = Color.rgb(8, 13, 24);
    private final int PANEL = Color.rgb(17, 26, 43);
    private final int BLUE = Color.rgb(56, 189, 248);
    private final int GREEN = Color.rgb(34, 197, 94);
    private final int WHITE = Color.WHITE;
    private final int MUTED = Color.rgb(148, 163, 184);

    private EditText urlInput;
    private TextView status;
    private PlayerView playerView;
    private ExoPlayer player;

    private Uri currentUri;
    private String mediaType = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        buildScreen();
    }

    private void buildScreen() {

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(25), dp(20), dp(20));
        page.setBackgroundColor(BG);

        TextView logo = makeText("NEXUS", 25, BLUE, true);
        page.addView(logo);

        TextView title = makeText("DOWNLOADER", 27, WHITE, true);
        page.addView(title);

        TextView subtitle = makeText(
                "تنزيل ومشاهدة واستماع",
                14, MUTED, false
        );
        page.addView(subtitle);

        urlInput = new EditText(this);
        urlInput.setSingleLine(true);
        urlInput.setTextColor(WHITE);
        urlInput.setHintTextColor(MUTED);
        urlInput.setTextSize(14);
        urlInput.setHint("ألصق رابط الفيديو أو الصوت");
        urlInput.setPadding(dp(13), dp(12), dp(13), dp(12));
        urlInput.setBackground(round(PANEL, 13));

        LinearLayout.LayoutParams inputParams =
                new LinearLayout.LayoutParams(-1, dp(55));
        inputParams.topMargin = dp(25);
        page.addView(urlInput, inputParams);

        Button download = makeButton(
                "⬇ تنزيل مباشرة", GREEN
        );
        addButton(page, download);
        download.setOnClickListener(v -> checkAndDownload());

        Button watch = makeButton(
                "▶ مشاهدة داخل NEXUS", BLUE
        );
        addButton(page, watch);
        watch.setOnClickListener(v -> playMedia(false));

        Button listen = makeButton(
                "♫ الاستماع للصوت", BLUE
        );
        addButton(page, listen);
        listen.setOnClickListener(v -> playMedia(true));

        status = makeText(
                "ألصق رابط ملف مباشر للبدء",
                13, MUTED, false
        );
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, dp(15), 0, dp(12));
        page.addView(status);

        playerView = new PlayerView(this);
        playerView.setBackgroundColor(Color.BLACK);
        playerView.setUseController(true);

        LinearLayout.LayoutParams playerParams =
                new LinearLayout.LayoutParams(-1, dp(230));
        playerParams.topMargin = dp(12);
        page.addView(playerView, playerParams);

        setContentView(page);
    }

    private void checkAndDownload() {

        String link = urlInput.getText().toString().trim();

        if (link.isEmpty()) {
            urlInput.setError("أدخل الرابط أولاً");
            return;
        }

        Uri uri = Uri.parse(link);

        if (!"https".equalsIgnoreCase(uri.getScheme())
                || uri.getHost() == null) {
            status.setText("الرابط غير صالح.");
            return;
        }

        hideKeyboard();
        status.setText("جارٍ التحقق من الملف...");

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {
                URL url = new URL(link);

                connection = (HttpURLConnection)
                        url.openConnection();

                connection.setRequestMethod("HEAD");
                connection.setConnectTimeout(12000);
                connection.setReadTimeout(12000);
                connection.setInstanceFollowRedirects(true);

                connection.setRequestProperty(
                        "User-Agent",
                        "NEXUS-DOWNLOADER/1.0"
                );

                connection.connect();

                int response = connection.getResponseCode();
                String type = connection.getContentType();

                boolean success = response >= 200
                        && response < 300;

                boolean video = type != null &&
                        type.toLowerCase(Locale.ROOT)
                                .startsWith("video/");

                boolean audio = type != null &&
                        type.toLowerCase(Locale.ROOT)
                                .startsWith("audio/");

                runOnUiThread(() -> {

                    if (!success || (!video && !audio)) {
                        currentUri = null;
                        mediaType = "";

                        status.setText(
                                "الرابط غير مدعوم أو ليس ملفاً مباشراً. لم يبدأ التنزيل."
                        );
                        return;
                    }

                    currentUri = uri;
                    mediaType = video ? "video" : "audio";

                    startDownload(uri, video);
                });

            } catch (Exception e) {
                runOnUiThread(() ->
                        status.setText(
                                "تعذر التحقق من الرابط."
                        )
                );
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    private void startDownload(Uri uri, boolean video) {

        try {
            String filename = uri.getLastPathSegment();

            if (filename == null || filename.isEmpty()) {
                filename = video
                        ? "NEXUS_VIDEO.mp4"
                        : "NEXUS_AUDIO.mp3";
            }

            filename = filename.replaceAll(
                    "[^a-zA-Z0-9._-]", "_"
            );

            DownloadManager.Request request =
                    new DownloadManager.Request(uri);

            request.setTitle(filename);
            request.setDescription("NEXUS DOWNLOADER");

            request.setNotificationVisibility(
                    DownloadManager.Request
                            .VISIBILITY_VISIBLE_NOTIFY_COMPLETED
            );

            request.setDestinationInExternalPublicDir(
                    Environment.DIRECTORY_DOWNLOADS,
                    filename
            );

            request.setAllowedOverMetered(true);
            request.setAllowedOverRoaming(false);

            DownloadManager manager =
                    (DownloadManager) getSystemService(
                            Context.DOWNLOAD_SERVICE
                    );

            if (manager == null) {
                status.setText("خدمة التنزيل غير متاحة.");
                return;
            }

            manager.enqueue(request);

            status.setText(
                    "بدأ التنزيل في مجلد Downloads."
            );

            Toast.makeText(
                    this,
                    "بدأ التنزيل",
                    Toast.LENGTH_SHORT
            ).show();

        } catch (Exception e) {
            status.setText("تعذر بدء التنزيل.");
        }
    }

    private void playMedia(boolean audioOnly) {

        if (currentUri == null) {
            status.setText("أدخل رابط ملف مباشر أولاً.");
            return;
        }

        if (audioOnly && !"audio".equals(mediaType)) {
            status.setText(
                    "هذا الخيار يشغّل الملفات الصوتية المباشرة فقط. استخراج الصوت من الفيديو يحتاج ميزة تحويل إضافية."
            );
            return;
        }

        try {
            releasePlayer();

            player = new ExoPlayer.Builder(this).build();
            playerView.setPlayer(player);

            MediaItem item = MediaItem.fromUri(currentUri);
            player.setMediaItem(item);
            player.prepare();
            player.play();

            status.setText(
                    audioOnly
                            ? "جارٍ تشغيل الصوت داخل التطبيق."
                            : "جارٍ تشغيل الوسائط داخل التطبيق."
            );

        } catch (Exception e) {
            status.setText("تعذر تشغيل هذا الملف.");
        }
    }

    private void releasePlayer() {
        if (player != null) {
            player.release();
            player = null;
        }
    }

    private void hideKeyboard() {

        InputMethodManager imm =
                (InputMethodManager)
                        getSystemService(INPUT_METHOD_SERVICE);

        if (imm != null) {
            imm.hideSoftInputFromWindow(
                    urlInput.getWindowToken(), 0
            );
        }
    }

    private void addButton(
            LinearLayout parent, Button button
    ) {
        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, dp(52));
        p.topMargin = dp(12);
        parent.addView(button, p);
    }

    private Button makeButton(String value, int color) {
        Button button = new Button(this);
        button.setText(value);
        button.setTextColor(BG);
        button.setTextSize(14);
        button.setAllCaps(false);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setBackground(round(color, 14));
        return button;
    }

    private TextView makeText(
            String value, int size, int color, boolean bold
    ) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);

        if (bold) {
            text.setTypeface(
                    Typeface.DEFAULT, Typeface.BOLD
            );
        }

        return text;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable drawable =
                new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private int dp(int value) {
        return (int) (
                value * getResources()
                        .getDisplayMetrics().density + 0.5f
        );
    }

    @Override
    protected void onStop() {
        super.onStop();
        releasePlayer();
    }

    @Override
    protected void onDestroy() {
        releasePlayer();
        super.onDestroy();
    }
}
