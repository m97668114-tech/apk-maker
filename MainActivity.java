package com.template.app;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private WebView web;
    private FrameLayout box;
    private View full;
    private boolean fs;
    private long last;

    private void immersive() {
        getWindow().getDecorView().setSystemUiVisibility(full != null ? 5894 : fs ? 4100 : 0);
    }

    @Override
    public void onWindowFocusChanged(boolean has) {
        super.onWindowFocusChanged(has);
        if (has) immersive();
    }

    private String asset(String name) {
        try (java.io.InputStream in = getAssets().open(name)) {
            java.util.Scanner s = new java.util.Scanner(in, "UTF-8").useDelimiter("\\A");
            return s.hasNext() ? s.next() : "";
        } catch (Exception e) { return ""; }
    }

    private int color(String s, int fallback) {
        try { return Color.parseColor(s.trim()); } catch (Exception e) { return fallback; }
    }

    private TextView text(CharSequence s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        t.setGravity(android.view.Gravity.CENTER);
        t.setPadding(40, 30, 40, 0);
        return t;
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        box = new FrameLayout(this);
        box.addView(web);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.setWebViewClient(new WebViewClient());
        web.addJavascriptInterface(new Object() {
            @android.webkit.JavascriptInterface
            public void share(String t) {
                android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND);
                i.setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, t);
                startActivity(android.content.Intent.createChooser(i, null));
            }

            private void toast(final String m) {
                runOnUiThread(() -> android.widget.Toast.makeText(MainActivity.this, m, android.widget.Toast.LENGTH_SHORT).show());
            }

            @android.webkit.JavascriptInterface
            public void save(String data, String name) {
                String perm = "android.permission.WRITE_EXTERNAL_STORAGE";
                if (android.os.Build.VERSION.SDK_INT < 29 && checkSelfPermission(perm) != 0) {
                    requestPermissions(new String[]{perm}, 1);
                    return;
                }
                try {
                    byte[] bytes = android.util.Base64.decode(data.substring(data.indexOf(',') + 1), android.util.Base64.DEFAULT);
                    android.content.ContentValues v = new android.content.ContentValues();
                    v.put("_display_name", name);
                    v.put("mime_type", "image/jpeg");
                    android.net.Uri u = getContentResolver().insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
                    try (java.io.OutputStream o = getContentResolver().openOutputStream(u)) { o.write(bytes); }
                    toast("در گالری ذخیره شد");
                } catch (Exception e) { toast("ذخیره نشد"); }
            }
        }, "Estorio");
        fs = !asset("full.txt").isEmpty();
        immersive();
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onShowCustomView(View v, CustomViewCallback done) {
                full = v;
                v.setBackgroundColor(Color.BLACK);
                box.addView(v);
                immersive();
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
            }
            @Override
            public void onHideCustomView() {
                box.removeView(full);
                full = null;
                immersive();
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
            }
        });

        int bar = color(asset("bar.txt"), 0xff1f2937);
        getWindow().setStatusBarColor(bar);

        String[] sp = asset("splash.txt").split("\n", 2);
        int c = color(sp[0], bar);
        int dark = Color.rgb(Color.red(c) / 2, Color.green(c) / 2, Color.blue(c) / 2);
        final float d = getResources().getDisplayMetrics().density;
        LinearLayout splash = new LinearLayout(this);
        splash.setOrientation(LinearLayout.VERTICAL);
        splash.setGravity(android.view.Gravity.CENTER);
        splash.setClickable(true);
        splash.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c, dark}));

        ImageView logo = new ImageView(this);
        logo.setImageDrawable(getApplicationInfo().loadIcon(getPackageManager()));
        logo.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), 30 * d);
            }
        });
        logo.setClipToOutline(true);
        splash.addView(logo, (int) (128 * d), (int) (128 * d));
        TextView name = text(getApplicationInfo().loadLabel(getPackageManager()), 26);
        splash.addView(name);
        if (sp.length > 1) splash.addView(text(sp[1], 15));
        box.addView(splash);
        setContentView(box);
        web.loadUrl("file:///android_asset/index.html");

        logo.setAlpha(0f);
        logo.setScaleX(.5f);
        logo.setScaleY(.5f);
        logo.animate().alpha(1).scaleX(1).scaleY(1).setDuration(700).start();
        name.setAlpha(0f);
        name.setTranslationY(40 * d);
        name.animate().alpha(1).translationY(0).setStartDelay(250).setDuration(600).start();
        splash.postDelayed(() -> splash.animate().alpha(0).scaleX(1.1f).scaleY(1.1f).setDuration(350)
                .withEndAction(() -> box.removeView(splash)).start(), 2000);
    }

    @Override
    public void onBackPressed() {
        if (full != null) web.evaluateJavascript("document.exitFullscreen()", null);
        else if (web.canGoBack()) web.goBack();
        else if (System.currentTimeMillis() - last < 2000) super.onBackPressed();
        else {
            last = System.currentTimeMillis();
            android.widget.Toast.makeText(this, "برای خروج دوباره بزنید", android.widget.Toast.LENGTH_SHORT).show();
        }
    }
}
