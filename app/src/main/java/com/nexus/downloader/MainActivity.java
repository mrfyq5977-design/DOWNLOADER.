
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
    private Uri currentUri;
    private boolean directVideo = false;
    private boolean directAudio = false;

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
        page.setPadding(dp(22), dp(28), dp(22), dp(25));
        page.setBackgroundColor(BG);

        scroll.addView(page);

        TextView logo = makeText("NEXUS", 22, BLUE, true);
        page.addView(logo);

        TextView title = makeText("DOWNLOADER", 28, WHITE, true);
        page.addView(title);

        TextView subtitle = makeText(
                "مشاهدة وتنزيل واستماع",
                14, MUTED, false
        );
        page.addView(subtitle);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(17), dp(18), dp(17), dp(18));
        card.setBackground(round(PANEL, 20));

        LinearLayout.LayoutParams cp =
                new LinearLayout.LayoutParams(-1, -2);
        cp.topMargin = dp(25);
        page.addView(card, cp);

        TextView label = makeText(
                "ألصق رابط الفيديو أو الصوت",
                15, WHITE, true
        );
        label.setGravity(Gravity.RIGHT);
        card.addView(label);

        urlInput = new EditText(this);
        urlInput.setSingleLine(true);
        urlInput.setTextSize(14);
        urlInput.setTextColor(WHITE);
        urlInput.setHintTextColor(MUTED);
        urlInput.setHint("https://example.com/video.mp4");
        urlInput.setPadding(dp(12), dp(12), dp(12), dp(12));
        urlInput.setBackground(round(Color.rgb(29, 41, 61), 12));

        LinearLayout.LayoutParams ip =
                new LinearLayout.LayoutParams(-1, dp(55));
        ip.topMargin = dp(13);
        card.addView(urlInput, ip);

        Button analyze = makeButton("تحليل الرابط", BLUE);
        addButton(card, analyze);
        analyze.setOnClickListener(v -> analyzeLink());

        status = makeText(
                "بانتظار رابط جديد",
                13, MUTED, false
        );
        status.setGravity(Gravity.RIGHT);
        status.setPadding(0, dp(14), 0, dp(8));
        card.addView(status);

        TextView previewTitle = makeText(
                "خيارات الفيديو",
                18, WHITE, true
        );
        previewTitle.setPadding(0, dp(25), 0, dp(12));
        page.addView(previewTitle);

        Button watch = makeButton("▶ مشاهدة الفيديو", BLUE);
        addButton(page, watch);
        watch.setOnClickListener(v -> watchVideo());

        Button download = makeButton("⬇ تنزيل الملف", GREEN);
        addButton(page, download);
        download.setOnClickListener(v -> downloadFile());

        Button listen = makeButton("♫ الاستماع للصوت", BLUE);
        addButton(page, listen);
        listen.setOnClickListener(v -> listenAudio());

        TextView platforms = makeText(
                "المنصات",
                18, WHITE, true
        );
        platforms.setPadding(0, dp(28), 0, dp(12));
        page.addView(platforms);

        addPlatform(page, "TikTok");
        addPlatform(page, "Instagram");
        addPlatform(page, "YouTube");
        addPlatform(page, "Facebook");

        TextView note = makeText(
                "يدعم التطبيق تنزيل ملفات الفيديو والصوت المباشرة المصرح بها. روابط صفحات المنصات تفتح للمشاهدة عبر خدماتها الرسمية، ولا يتم تجاوز قيود التنزيل.",
                12, MUTED, false
        );
        note.setGravity(Gravity.RIGHT);
        note.setPadding(0, dp(20), 0, dp(10));
        page.addView(note);

        setContentView(scroll);
    }

    private void addButton(LinearLayout parent, Button button) {
        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, dp(52));
        p.topMargin = dp(11);
        parent.addView(button, p);
    }

    private void addPlatform(LinearLayout parent, String name) {
        TextView item = makeText(name, 15, BLUE, true);
        item.setGravity(Gravity.CENTER);
        item.setPadding(0, dp(14), 0, dp(14));
        item.setBackground(round(PANEL, 13));

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(8);
        parent.addView(item, p);
    }

    private void analyzeLink() {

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

        currentUri = uri;
        directVideo = false;
        directAudio = false;

        hideKeyboard();

        status.setText("جارٍ فحص الرابط...");

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {
                URL url = new URL(link);

                connection = (HttpURLConnection) url.openConnection();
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

                boolean video = type != null &&
                        type.toLowerCase(Locale.ROOT)
                                .startsWith("video/");

                boolean audio = type != null &&
                        type.toLowerCase(Locale.ROOT)
                                .startsWith("audio/");

                boolean success = response >= 200 && response < 400;

                runOnUiThread(() -> {

                    if (success && video) {
                        directVideo = true;
                        directAudio = false;
                        status.setText(
                                "تم العثور على ملف فيديو مباشر. يمكنك مشاهدته أو تنزيله."
                        );
                    } else if (success && audio) {
                        directAudio = true;
                        directVideo = false;
                        status.setText(
                                "تم العثور على ملف صوتي مباشر. يمكنك الاستماع إليه أو تنزيله."
                        );
                    } else {
                        status.setText(
                                "هذا رابط صفحة وليس ملفاً مباشراً. يمكنك فتحه للمشاهدة عبر المنصة الرسمية."
                        );
                    }
                });

            } catch (Exception e) {
                runOnUiThread(() ->
                        status.setText(
                                "تعذر تحليل الرابط. تحقق من الاتصال."
                        )
                );
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    private void watchVideo() {

        if (currentUri == null) {
            status.setText("حلل الرابط أولاً.");
            return;
        }

        if (!directVideo) {
            openExternal(currentUri);
            return;
        }

        openExternal(currentUri);
    }

    private void listenAudio() {

        if (currentUri == null) {
            status.setText("حلل الرابط أولاً.");
            return;
        }

        if (!directAudio) {
            status.setText(
                    "الاستماع المباشر يحتاج إلى رابط ملف صوتي."
            );
            return;
        }

        openExternal(currentUri);
    }

    private void downloadFile() {

        if (currentUri == null) {
            status.setText("حلل الرابط أولاً.");
            return;
        }

        if (!directVideo && !directAudio) {
            status.setText(
                    "لا يمكن تنزيل رابط الصفحة. استخدم خيار التنزيل الرسمي للمنصة."
            );
            return;
        }

        try {
            String filename = currentUri.getLastPathSegment();

            if (filename == null || filename.trim().isEmpty()) {
                filename = directVideo
                        ? "nexus_video.mp4"
                        : "nexus_audio.mp3";
            }

            filename = filename.replaceAll(
                    "[^a-zA-Z0-9._-]", "_"
            );

            DownloadManager.Request request =
                    new DownloadManager.Request(currentUri);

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
                    "بدأ التنزيل. ستجد الملف في مجلد Download."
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

    private void openExternal(Uri uri) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, uri);
            startActivity(intent);
        } catch (Exception e) {
            status.setText("لا يوجد تطبيق لفتح هذا الرابط.");
        }
    }

    private void hideKeyboard() {
        InputMethodManager imm =
                (InputMethodManager)
                        getSystemService(INPUT_METHOD_SERVICE);

        if (imm != null && urlInput != null) {
            imm.hideSoftInputFromWindow(
                    urlInput.getWindowToken(), 0
            );
        }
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

    private Button makeButton(String value, int color) {
        Button button = new Button(this);
        button.setText(value);
        button.setTextColor(BG);
        button.setTextSize(14);
        button.setAllCaps(false);
        button.setTypeface(
                Typeface.DEFAULT, Typeface.BOLD
        );
        button.setBackground(round(color, 14));
        return button;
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
}
