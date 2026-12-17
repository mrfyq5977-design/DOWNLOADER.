
package com.nexus.downloader;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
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
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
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

    private String currentType = "";
    private boolean checking = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        buildScreen();
    }

    private void buildScreen() {

        ScrollView scroll = new ScrollView(this);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(18), dp(25), dp(18), dp(22));
        page.setBackgroundColor(BG);

        scroll.addView(page);

        TextView logo = makeText(
                "NEXUS", 25, BLUE, true
        );
        page.addView(logo);

        TextView title = makeText(
                "DOWNLOADER", 27, WHITE, true
        );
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
        urlInput.setPadding(
                dp(12), dp(12), dp(12), dp(12)
        );
        urlInput.setBackground(round(PANEL, 13));

        LinearLayout.LayoutParams inputParams =
                new LinearLayout.LayoutParams(-1, dp(55));

        inputParams.topMargin = dp(24);
        page.addView(urlInput, inputParams);

        // الأزرار الثلاثة بجانب بعضها

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.CENTER);
        buttons.setWeightSum(3);

        LinearLayout.LayoutParams buttonsParams =
                new LinearLayout.LayoutParams(-1, dp(54));

        buttonsParams.topMargin = dp(15);
        page.addView(buttons, buttonsParams);

        Button download = makeButton("⬇ تنزيل", GREEN);
        Button watch = makeButton("▶ مشاهدة", BLUE);
        Button listen = makeButton("♫ استماع", BLUE);

        addHorizontalButton(buttons, download);
        addHorizontalButton(buttons, watch);
        addHorizontalButton(buttons, listen);

        download.setOnClickListener(v -> checkLink("download"));
        watch.setOnClickListener(v -> checkLink("watch"));
        listen.setOnClickListener(v -> checkLink("listen"));

        status = makeText(
                "ألصق الرابط واختر العملية المطلوبة",
                13, MUTED, false
        );

        status.setGravity(Gravity.CENTER);
        status.setPadding(0, dp(20), 0, dp(12));
        page.addView(status);

        TextView previewTitle = makeText(
                "مشغل NEXUS",
                17, WHITE, true
        );

        previewTitle.setPadding(0, dp(10), 0, dp(8));
        page.addView(previewTitle);

        playerView = new PlayerView(this);
        playerView.setBackgroundColor(Color.BLACK);
        playerView.setUseController(true);

        LinearLayout.LayoutParams playerParams =
                new LinearLayout.LayoutParams(-1, dp(230));

        page.addView(playerView, playerParams);

        TextView note = makeText(
                "يدعم الروابط المباشرة المسموح بتنزيلها. روابط صفحات المنصات تفتح عبر تطبيقها الرسمي أو المتصفح عند المشاهدة.",
                12, MUTED, false
        );

        note.setGravity(Gravity.CENTER);
        note.setPadding(0, dp(15), 0, dp(10));
        page.addView(note);

        setContentView(scroll);
    }

    private void addHorizontalButton(
            LinearLayout parent, Button button
    ) {

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        0, -1, 1
                );

        params.setMargins(dp(3), 0, dp(3), 0);

        parent.addView(button, params);
    }

    private void checkLink(String action) {

        if (checking) {
            status.setText("انتظر حتى ينتهي فحص الرابط.");
            return;
        }

        String link = urlInput.getText().toString().trim();

        if (link.isEmpty()) {
            urlInput.setError("ألصق الرابط أولاً");
            return;
        }

        Uri uri = Uri.parse(link);

        if (!"https".equalsIgnoreCase(uri.getScheme())
                || uri.getHost() == null) {

            status.setText("الرابط غير صالح.");
            return;
        }

        hideKeyboard();
        checking = true;

        status.setText("جارٍ فحص الرابط...");

        new Thread(() -> {

            HttpURLConnection connection = null;

            String type = "";
            String finalUrl = link;
            boolean valid = false;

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

                String contentType =
                        connection.getContentType();

                finalUrl = connection.getURL().toString();

                if (contentType != null) {
                    type = contentType
                            .split(";")[0]
                            .trim()
                            .toLowerCase(Locale.ROOT);
                }

                valid = response >= 200 && response < 300;

            } catch (Exception e) {
                valid = false;

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }

            final String resultType = type;
            final String resultUrl = finalUrl;
            final boolean resultValid = valid;

            runOnUiThread(() -> {

                checking = false;

                boolean video = resultType.startsWith("video/");
                boolean audio = resultType.startsWith("audio/");

                if (resultValid && (video || audio)) {

                    currentType = video ? "video" : "audio";

                    Uri mediaUri = Uri.parse(resultUrl);

                    if ("download".equals(action)) {
                        downloadFile(mediaUri, currentType);
                    } else if ("watch".equals(action)) {

                        if (video) {
                            playMedia(mediaUri);
                        } else {
                            status.setText(
                                    "هذا ملف صوتي. استخدم زر الاستماع."
                            );
                        }

                    } else if ("listen".equals(action)) {

                        if (audio) {
                            playMedia(mediaUri);
                        } else {
                            status.setText(
                                    "هذا ملف فيديو. استخراج الصوت يحتاج ميزة تحويل إضافية."
                            );
                        }
                    }

                } else {

                    currentType = "";

                    if ("watch".equals(action)) {
                        openPlatform(resultUrl);

                    } else if ("listen".equals(action)) {
                        status.setText(
                                "هذا الرابط ليس ملفاً صوتياً مباشراً مدعوماً."
                        );

                    } else {
                        status.setText(
                                "الرابط ليس ملف فيديو أو صوت مباشراً قابلاً للتنزيل. لم يبدأ التنزيل."
                        );
                    }
                }
            });

        }).start();
    }

    private void downloadFile(Uri uri, String type) {

        try {

            String filename = uri.getLastPathSegment();

            if (filename == null || filename.trim().isEmpty()) {
                filename = "video".equals(type)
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
                    "بدأ التنزيل. تحقق من مجلد Downloads."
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

    private void playMedia(Uri uri) {

        try {

            releasePlayer();

            player = new ExoPlayer.Builder(this).build();

            playerView.setPlayer(player);

            MediaItem item = MediaItem.fromUri(uri);

            player.setMediaItem(item);
            player.prepare();
            player.play();

            status.setText(
                    "جارٍ تشغيل الملف داخل NEXUS."
            );

            player.addListener(new Player.Listener() {

                @Override
                public void onPlayerError(
                        androidx.media3.common.PlaybackException error
                ) {
                    runOnUiThread(() ->
                            status.setText(
                                    "تعذر تشغيل الملف. قد تكون صيغته غير مدعومة."
                            )
                    );
                }
            });

        } catch (Exception e) {

            status.setText("تعذر تشغيل الملف.");
        }
    }

    private void openPlatform(String link) {

        try {

            Intent intent = new Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(link)
            );

            startActivity(intent);

            status.setText(
                    "تم فتح الرابط عبر التطبيق المناسب أو المتصفح."
            );

        } catch (Exception e) {

            status.setText(
                    "تعذر فتح الرابط على هذا الجهاز."
            );
        }
    }

    private void releasePlayer() {

        if (player != null) {

            player.release();
            player = null;
            playerView.setPlayer(null);
        }
    }

    private void hideKeyboard() {

        InputMethodManager manager =
                (InputMethodManager)
                        getSystemService(
                                INPUT_METHOD_SERVICE
                        );

        if (manager != null && urlInput != null) {

            manager.hideSoftInputFromWindow(
                    urlInput.getWindowToken(), 0
            );
        }
    }

    private Button makeButton(
            String value, int color
    ) {

        Button button = new Button(this);

        button.setText(value);
        button.setTextColor(BG);
        button.setTextSize(12);
        button.setAllCaps(false);

        button.setTypeface(
                Typeface.DEFAULT,
                Typeface.BOLD
        );

        button.setPadding(0, 0, 0, 0);
        button.setMinWidth(0);
        button.setBackground(round(color, 12));

        return button;
    }

    private TextView makeText(
            String value,
            int size,
            int color,
            boolean bold
    ) {

        TextView text = new TextView(this);

        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);

        if (bold) {
            text.setTypeface(
                    Typeface.DEFAULT,
                    Typeface.BOLD
            );
        }

        return text;
    }

    private GradientDrawable round(
            int color, int radius
    ) {

        GradientDrawable drawable =
                new GradientDrawable();

        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));

        return drawable;
    }

    private int dp(int value) {

        return (int) (
                value * getResources()
                        .getDisplayMetrics()
                        .density + 0.5f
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
