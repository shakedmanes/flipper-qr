package com.flipperqr.busqr;

import android.content.Context;
import android.content.Intent;

import androidx.wear.tiles.TileService;

import com.google.android.gms.wearable.MessageEvent;
import com.google.android.gms.wearable.WearableListenerService;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;

/** Open contract: /busqr/cmd carries {"cmd":"show","v":..,"b":..} or {"cmd":"close"}. /busqr/show (raw) still works. */
public class ShowService extends WearableListenerService {
    @Override public void onMessageReceived(MessageEvent e) {
        String path = e.getPath();
        String body = new String(e.getData(), StandardCharsets.UTF_8);
        if ("/busqr/cmd".equals(path)) {
            try {
                JSONObject o = new JSONObject(body);
                String cmd = o.optString("cmd", "show");
                if ("close".equals(cmd)) { closeWatch(); return; }
                float b = o.has("b") ? (float) o.optDouble("b", -1) : -1f;
                show(o.optString("v", ""), b);
            } catch (Exception ignored) {}
        } else if ("/busqr/show".equals(path)) {
            show(body, -1f);
        }
    }

    private void show(String value, float bright) {
        if (value != null && !value.isEmpty()) {
            getSharedPreferences(QrTileService.PREFS, Context.MODE_PRIVATE)
                .edit().putString(QrTileService.KEY_LAST, value).apply();
            try { TileService.getUpdater(this).requestUpdate(QrTileService.class); } catch (Exception ignored) {}
        }
        Intent i = new Intent(this, DisplayActivity.class);
        i.putExtra(DisplayActivity.EXTRA_VALUE, value);
        if (bright >= 0f) i.putExtra(DisplayActivity.EXTRA_BRIGHT, bright);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(i);
    }

    private void closeWatch() {
        sendBroadcast(new Intent(DisplayActivity.ACTION_CLOSE).setPackage(getPackageName()));
    }
}
