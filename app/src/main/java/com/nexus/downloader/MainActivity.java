
package com.nexus.downloader;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.media3.common.MediaItem;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private final int BG = 0xFF080D18;
    private final int CARD = 0xFF142238;
    private final int YELLOW = 0xFFFFD43B;
    private final int WHITE = 0xFFFFFFFF;

    private LinearLayout resultsLayout;
    private EditText searchInput;
    private PlayerView playerView;
    private ExoPlayer player;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        player = new ExoPlayer.Builder(this).build();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(14), dp(12), dp(14), dp(8));

        TextView title = new TextView(this);
        title.setText("NEXUS DOWNLOADER");
        title.setTextColor(YELLOW);
        title.setTextSize(23);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(10), 0, dp(15));
        title.setTypeface(null, 1);
        root.addView(title);

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setGravity(Gravity.CENTER);
        addTab(tabs, "Search");
        addTab(tabs, "Videos");
        addTab(tabs, "Music");
        addTab(tabs, "Downloads");

        root.addView(tabs);

        searchInput = new EditText(this);
        searchInput.setSingleLine(true);
        searchInput.setHint("ابحث عن فيديو...");
        searchInput.setHintTextColor(0xFFAAAAAA);
        searchInput.setTextColor(WHITE);
        searchInput.setTextSize(16);
        searchInput.setPadding(dp(12), 0, dp(12), 0);
        searchInput.setBackgroundColor(CARD);

        LinearLayout.LayoutParams searchParams =
                new LinearLayout.LayoutParams(
                        -1, dp(52));

        searchParams.setMargins(0, dp(16), 0, dp(8));
        root.addView(searchInput, searchParams);

        Button searchButton = makeButton("بحث");
        root.addView(searchButton);

        searchButton.setOnClickListener(v -> searchVideos());

        playerView = new PlayerView(this);
        playerView.setPlayer(player);
        playerView.setBackgroundColor(0xFF000000);

        LinearLayout.LayoutParams videoParams =
                new LinearLayout.LayoutParams(
                        -1, dp(210));

        videoParams.setMargins(0, dp(12), 0, dp(10));
        root.addView(playerView, videoParams);

        TextView resultTitle = new TextView(this);
        resultTitle.setText("الفيديوهات المتاحة");
        resultTitle.setTextColor(YELLOW);
        resultTitle.setTextSize(17);
        resultTitle.setTypeface(null, 1);
        resultTitle.setPadding(0, dp(8), 0, dp(8));
        root.addView(resultTitle);

        ScrollView scroll = new ScrollView(this);

        resultsLayout = new LinearLayout(this);
        resultsLayout.setOrientation(LinearLayout.VERTICAL);

        scroll.addView(resultsLayout);

        root.addView(scroll,
                new LinearLayout.LayoutParams(
                        -1, 0, 1));

        TextView footer = new TextView(this);
        footer.setText("NEXUS  •  Search & Download");
        footer.setTextColor(0xFF9CA3AF);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(8), 0, dp(5));
        root.addView(footer);

        setContentView(root);

        showMessage("اكتب اسم الفيديو واضغط بحث.");
    }

    private void addTab(LinearLayout parent, String name) {
        TextView tab = new TextView(this);
        tab.setText(name);
        tab.setTextColor(YELLOW);
        tab.setTextSize(12);
        tab.setGravity(Gravity.CENTER);
        tab.setPadding(dp(8), dp(10), dp(8), dp(10));

        parent.addView(tab,
                new LinearLayout.LayoutParams(0, -2, 1));
    }

    private Button makeButton(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(0xFF111111);
        button.setTextSize(15);
        button.setAllCaps(false);
        button.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(YELLOW));
        return button;
    }

    private void searchVideos() {
        String query = searchInput.getText().toString().trim();

        if (query.isEmpty()) {
            Toast.makeText(this,
                    "اكتب اسم الفيديو أولاً",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        resultsLayout.removeAllViews();
        showMessage("جاري البحث عن الفيديوهات...");

        executor.execute(() -> {
            try {
                String search =
                        "filemime:video/mp4 " + query;

                String encoded =
                        URLEncoder.encode(search, "UTF-8");

                String api =
                        "https://commons.wikimedia.org/w/api.php"
                        + "?action=query"
                        + "&generator=search"
                        + "&gsrsearch=" + encoded
                        + "&gsrnamespace=6"
                        + "&gsrlimit=20"
                        + "&prop=imageinfo"
                        + "&iiprop=url%7Cmime%7Cextmetadata"
                        + "&format=json";

                HttpURLConnection connection =
                        (HttpURLConnection)
                                new URL(api).openConnection();

                connection.setRequestMethod("GET");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(20000);
                connection.setRequestProperty(
                        "User-Agent",
                        "NEXUSDownloader/1.0 Android");

                int response = connection.getResponseCode();

                if (response != 200) {
                    throw new Exception(
                            "تعذر الاتصال بمصدر الفيديوهات");
                }

                java.io.InputStream input =
                        connection.getInputStream();

                java.io.ByteArrayOutputStream output =
                        new java.io.ByteArrayOutputStream();

                byte[] buffer = new byte[4096];
                int count;

                while ((count = input.read(buffer)) != -1) {
                    output.write(buffer, 0, count);
                }

                input.close();
                connection.disconnect();

                String json =
                        output.toString("UTF-8");

                JSONObject object =
                        new JSONObject(json);

                JSONObject queryObject =
                        object.optJSONObject("query");

                if (queryObject == null) {
                    throw new Exception(
                            "لم يتم العثور على نتائج");
                }

                JSONObject pages =
                        queryObject.optJSONObject("pages");

                if (pages == null) {
                    throw new Exception(
                            "لم يتم العثور على فيديوهات");
                }

                JSONArray keys =
                        pages.names();

                if (keys == null || keys.length() == 0) {
                    throw new Exception(
                            "لم يتم العثور على فيديوهات");
                }

                handler.post(() -> {
                    resultsLayout.removeAllViews();
                });

                for (int i = 0; i < keys.length(); i++) {

                    JSONObject page =
                            pages.optJSONObject(
                                    keys.getString(i));

                    if (page == null) continue;

                    String name =
                            page.optString("title", "Video");

                    JSONArray info =
                            page.optJSONArray("imageinfo");

                    if (info == null || info.length() == 0)
                        continue;

                    JSONObject media =
                            info.optJSONObject(0);

                    if (media == null) continue;

                    String mediaUrl =
                            media.optString("url", "");

                    String mime =
                            media.optString("mime", "");

                    if (mediaUrl.isEmpty()
                            || !mime.equals("video/mp4")) {
                        continue;
                    }

                    String license = "تحقق من الترخيص قبل الاستخدام";

                    JSONObject metadata =
                            media.optJSONObject("extmetadata");

                    if (metadata != null) {
                        JSONObject licenseObject =
                                metadata.optJSONObject(
                                        "LicenseShortName");

                        if (licenseObject != null) {
                            license = licenseObject.optString(
                                    "value", license);
                        }
                    }

                    final String videoName = name;
                    final String videoUrl = mediaUrl;
                    final String videoLicense = license;

                    handler.post(() ->
                            addVideoCard(
                                    videoName,
                                    videoUrl,
                                    videoLicense));
                }

                handler.post(() -> {
                    if (resultsLayout.getChildCount() == 0) {
                        showMessage(
                                "لم نجد فيديوهات MP4 لهذا البحث.");
                    }
                });

            } catch (Exception e) {
                handler.post(() -> {
                    resultsLayout.removeAllViews();
                    showMessage(
                            "حدث خطأ أثناء البحث. حاول مرة أخرى.");
                });
            }
        });
    }

    private void addVideoCard(
            String name,
            String url,
            String license) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        card.setBackgroundColor(CARD);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(-1, -2);

        cardParams.setMargins(0, dp(5), 0, dp(8));

        resultsLayout.addView(card, cardParams);

        TextView videoName = new TextView(this);
        videoName.setText(name.replace("File:", "")
                .replace("_", " "));
        videoName.setTextColor(WHITE);
        videoName.setTextSize(15);
        videoName.setTypeface(null, 1);

        card.addView(videoName);

        TextView source = new TextView(this);
        source.setText("Wikimedia Commons • " + license);
        source.setTextColor(0xFFB0BEC5);
        source.setTextSize(11);
        source.setPadding(0, dp(5), 0, dp(8));

        card.addView(source);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.CENTER);

        Button play = makeButton("مشاهدة");
        Button download = makeButton("تنزيل");

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        0, dp(45), 1);

        buttonParams.setMargins(
                dp(3), 0, dp(3), 0);

        buttons.addView(play, buttonParams);
        buttons.addView(download, buttonParams);

        card.addView(buttons);

        play.setOnClickListener(v -> playVideo(url));

        download.setOnClickListener(v ->
                downloadVideo(name, url));
    }

    private void playVideo(String url) {
        try {
            player.setMediaItem(
                    MediaItem.fromUri(Uri.parse(url)));

            player.prepare();
            player.play();

        } catch (Exception e) {
            Toast.makeText(this,
                    "تعذر تشغيل هذا الفيديو",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void downloadVideo(
            String name,
            String url) {

        try {
            DownloadManager manager =
                    (DownloadManager)
                            getSystemService(
                                    Context.DOWNLOAD_SERVICE);

            DownloadManager.Request request =
                    new DownloadManager.Request(
                            Uri.parse(url));

            request.setTitle(name);
            request.setDescription(
                    "NEXUS DOWNLOADER");

            request.setNotificationVisibility(
                    DownloadManager.Request
                            .VISIBILITY_VISIBLE_NOTIFY_COMPLETED);

            request.setDestinationInExternalPublicDir(
                    android.os.Environment.DIRECTORY_DOWNLOADS,
                    "NEXUS_" +
                    Uri.parse(url).getLastPathSegment());

            manager.enqueue(request);

            Toast.makeText(this,
                    "بدأ تنزيل الفيديو",
                    Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            Toast.makeText(this,
                    "تعذر بدء التنزيل",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void showMessage(String message) {
        TextView text = new TextView(this);
        text.setText(message);
        text.setTextColor(WHITE);
        text.setTextSize(14);
        text.setGravity(Gravity.CENTER);
        text.setPadding(0, dp(20), 0, dp(20));

        resultsLayout.addView(text);
    }

    private int dp(int value) {
        return (int) (value *
                getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        if (player != null) {
            player.release();
            player = null;
        }

        executor.shutdownNow();
        super.onDestroy();
    }
}
