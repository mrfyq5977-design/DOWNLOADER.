
package com.nexus.downloader;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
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
    private final int WHITE = Color.WHITE;
    private final int MUTED = Color.rgb(148, 163, 184);

    private EditText urlInput;
    private TextView status;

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
        page.setPadding(dp(22), dp(30), dp(22), dp(25));
        page.setBackgroundColor(BG);

        scroll.addView(page);

        TextView logo = makeText(
                "NEXUS",
                20,
                BLUE,
                true
        );

        page.addView(logo);

        TextView title = makeText(
                "DOWNLOADER",
                29,
                WHITE,
                true
        );

        title.setPadding(0, dp(5), 0, dp(5));
        page.addView(title);

        TextView subtitle = makeText(
                "حمّل فيديوهاتك المسموح بحفظها",
                14,
                MUTED,
                false
        );

        page.addView(subtitle);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(20), dp(18), dp(20));
        card.setBackground(round(PANEL, 20));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        -1, -2
                );

        cardParams.topMargin = dp(25);
        page.addView(card, cardParams);

        TextView label = makeText(
                "رابط الفيديو",
                16,
                WHITE,
                true
        );

        label.setGravity(Gravity.RIGHT);
        card.addView(label);

        urlInput = new EditText(this);
        urlInput.setSingleLine(true);
        urlInput.setTextSize(14);
        urlInput.setTextColor(WHITE);
        urlInput.setHintTextColor(MUTED);
        urlInput.setHint("ألصق رابط الفيديو هنا");
        urlInput.setPadding(
                dp(12), dp(12), dp(12), dp(12)
        );
        urlInput.setBackground(
                round(Color.rgb(29, 41, 61), 12)
        );

        LinearLayout.LayoutParams inputParams =
                new LinearLayout.LayoutParams(
                        -1, dp(55)
                );

        inputParams.topMargin = dp(14);
        card.addView(urlInput, inputParams);

        Button downloadButton = makeButton("بدء التنزيل");

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        -1, dp(52)
                );

        buttonParams.topMargin = dp(15);

        card.addView(downloadButton, buttonParams);

        downloadButton.setOnClickListener(
                v -> startDownload()
        );

        status = makeText(
                "بانتظار رابط الفيديو",
                13,
                MUTED,
                false
        );

        status.setGravity(Gravity.RIGHT);
        status.setPadding(0, dp(15), 0, 0);

        card.addView(status);

        TextView platforms = makeText(
                "المنصات المدعومة",
                18,
                WHITE,
                true
        );

        platforms.setPadding(0, dp(28), 0, dp(12));
        page.addView(platforms);

        addPlatform(page, "TikTok");
        addPlatform(page, "Instagram");
        addPlatform(page, "Facebook");
        addPlatform(page, "YouTube");

        TextView note = makeText(
                "يتم تنزيل روابط ملفات الفيديو المباشرة المسموح بها. روابط صفحات المنصات تحتاج إلى تكامل رسمي وصلاحية تنزيل.",
                12,
                MUTED,
                false
        );

        note.setGravity(Gravity.RIGHT);
        note.setPadding(0, dp(20), 0, dp(10));

        page.addView(note);

        setContentView(scroll);
    }

    private void addPlatform(
            LinearLayout parent,
            String name
    ) {

        TextView item = makeText(
                name,
                16,
                BLUE,
                true
        );

        item.setGravity(Gravity.CENTER);
        item.setPadding(0, dp(15), 0, dp(15));
        item.setBackground(round(PANEL, 14));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        -1, -2
                );

        params.bottomMargin = dp(9);

        parent.addView(item, params);
    }

    private void startDownload() {

        String link = urlInput.getText()
                .toString()
                .trim();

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

        status.setText("جارٍ فحص رابط الفيديو...");

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {

                URL url = new URL(link);

                connection = (HttpURLConnection)
                        url.openConnection();

                connection.setRequestMethod("HEAD");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);
                connection.setInstanceFollowRedirects(true);

                connection.setRequestProperty(
                        "User-Agent",
                        "NEXUS-DOWNLOADER/1.0"
                );

                connection.connect();

                int response = connection.getResponseCode();

                String contentType =
                        connection.getContentType();

                boolean isVideo =
                        contentType != null &&
                        contentType.toLowerCase(Locale.ROOT)
                                .startsWith("video/");

                if (response >= 200 &&
                        response < 400 &&
                        isVideo) {

                    runOnUiThread(
                            () -> enqueueDownload(uri)
                    );

                } else {

                    runOnUiThread(() ->
                            status.setText(
                                    "هذا رابط صفحة أو ملف غير مدعوم. استخدم رابط فيديو مباشر مصرحاً بتنزيله."
                            )
                    );
                }

            } catch (Exception e) {

                runOnUiThread(() ->
                        status.setText(
                                "تعذر فحص الرابط. تحقق من الاتصال."
                        )
                );

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    private void enqueueDownload(Uri uri) {

        try {

            String filename = uri.getLastPathSegment();

            if (filename == null ||
                    filename.trim().isEmpty()) {
                filename = "nexus_video.mp4";
            }

            filename = filename.replaceAll(
                    "[^a-zA-Z0-9._-]",
                    "_"
            );

            DownloadManager.Request request =
                    new DownloadManager.Request(uri);

            request.setTitle(filename);

            request.setDescription(
                    "NEXUS DOWNLOADER"
            );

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
                    (DownloadManager)
                    getSystemService(
                            Context.DOWNLOAD_SERVICE
                    );

            if (manager == null) {
                status.setText("خدمة التنزيل غير متاحة.");
                return;
            }

            manager.enqueue(request);

            status.setText(
                    "بدأ التنزيل. تحقق من مجلد Download."
            );

            Toast.makeText(
                    this,
                    "بدأ التنزيل",
                    Toast.LENGTH_SHORT
            ).show();

        } catch (Exception e) {

            status.setText(
                    "تعذر بدء التنزيل."
            );
        }
    }

    private void hideKeyboard() {

        InputMethodManager imm =
                (InputMethodManager)
                getSystemService(INPUT_METHOD_SERVICE);

        if (imm != null) {
            imm.hideSoftInputFromWindow(
                    urlInput.getWindowToken(),
                    0
            );
        }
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

    private Button makeButton(String value) {

        Button button = new Button(this);

        button.setText(value);
        button.setTextColor(BG);
        button.setTextSize(15);
        button.setAllCaps(false);

        button.setTypeface(
                Typeface.DEFAULT,
                Typeface.BOLD
        );

        button.setBackground(
                round(BLUE, 14)
        );

        return button;
    }

    private GradientDrawable round(
            int color,
            int radius
    ) {

        GradientDrawable drawable =
                new GradientDrawable();

        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));

        return drawable;
    }

    private int dp(int value) {

        return (int) (
                value *
                getResources()
                        .getDisplayMetrics()
                        .density + 0.5f
        );
    }
}
