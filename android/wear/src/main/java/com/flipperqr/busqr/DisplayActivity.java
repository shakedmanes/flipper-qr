package com.flipperqr.busqr;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.util.HashMap;
import java.util.Map;

/** Shows any QR value full-screen. Value + brightness come from the relay or a busqr:// link. */
public class DisplayActivity extends Activity {
    public static final String EXTRA_VALUE  = "com.flipperqr.busqr.VALUE";
    public static final String EXTRA_BRIGHT = "com.flipperqr.busqr.BRIGHT";
    public static final String ACTION_CLOSE = "com.flipperqr.busqr.CLOSE";
    private static final float DEFAULT_BRIGHT = 0.4f;   // low profile by default

    private BroadcastReceiver closeRx;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
          | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);

        closeRx = new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) { finish(); }
        };
        registerReceiver(closeRx, new IntentFilter(ACTION_CLOSE));

        apply(getIntent());
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        apply(i);
    }

    @Override protected void onDestroy() {
        if (closeRx != null) { try { unregisterReceiver(closeRx); } catch (Exception ignored) {} }
        super.onDestroy();
    }

    private void apply(Intent i) {
        setBrightness(brightFrom(i));
        render(valueFrom(i));
    }

    private void setBrightness(float b) {
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = b;
        getWindow().setAttributes(lp);
    }

    private float brightFrom(Intent i) {
        float b = i != null ? i.getFloatExtra(EXTRA_BRIGHT, -1f) : -1f;
        if (b < 0 && i != null) {
            Uri d = i.getData();
            if (d != null) {
                String s = d.getQueryParameter("b");
                if (s != null) { try { b = Float.parseFloat(s); } catch (Exception ignored) {} }
            }
        }
        if (b < 0f) return DEFAULT_BRIGHT;
        if (b > 1f) return 1f;
        if (b < 0.05f) return 0.05f;
        return b;
    }

    private String valueFrom(Intent i) {
        if (i == null) return null;
        String v = i.getStringExtra(EXTRA_VALUE);
        if (v != null) return v;
        Uri d = i.getData();
        if (d != null) return d.getQueryParameter("v");
        return null;
    }

    private void render(String value) {
        if (value == null || value.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText("No code to show");
            tv.setGravity(Gravity.CENTER);
            tv.setBackgroundColor(Color.WHITE);
            tv.setTextColor(Color.BLACK);
            setContentView(tv);
            return;
        }
        ImageView iv = new ImageView(this);
        iv.setBackgroundColor(Color.WHITE);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int pad = Math.round(getResources().getDisplayMetrics().density * 10);
        iv.setPadding(pad, pad, pad, pad);
        Bitmap bmp = qr(value, 480);
        if (bmp != null) iv.setImageBitmap(bmp);
        setContentView(iv);
    }

    private Bitmap qr(String text, int size) {
        try {
            Map<EncodeHintType, Object> h = new HashMap<>();
            h.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
            h.put(EncodeHintType.MARGIN, 2);
            BitMatrix m = new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, h);
            int w = m.getWidth(), ht = m.getHeight();
            Bitmap bmp = Bitmap.createBitmap(w, ht, Bitmap.Config.RGB_565);
            for (int x = 0; x < w; x++)
                for (int y = 0; y < ht; y++)
                    bmp.setPixel(x, y, m.get(x, y) ? Color.BLACK : Color.WHITE);
            return bmp;
        } catch (Exception e) { return null; }
    }
}
