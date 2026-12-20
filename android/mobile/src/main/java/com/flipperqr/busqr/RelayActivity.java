package com.flipperqr.busqr;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import com.google.android.gms.wearable.MessageClient;
import com.google.android.gms.wearable.Node;
import com.google.android.gms.wearable.Wearable;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.List;

/** Relay: busqr://show?v=..&b=.. or busqr://close -> /busqr/cmd JSON to the watch. */
public class RelayActivity extends Activity {
    static final String PATH_CMD = "/busqr/cmd";

    @Override protected void onCreate(Bundle b) { super.onCreate(b); handle(getIntent()); }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); handle(i); }

    private void handle(Intent intent) {
        if (intent == null) { finish(); return; }
        Uri d = intent.getData();
        String host = d != null ? d.getHost() : null;

        if ("hopon".equals(host)) { openApp("co.hopon.client"); return; }

        byte[] payload;
        String feedback;

        if ("close".equals(host)) {
            payload = cmd("close", null, null);
            feedback = "Closed on watch";
        } else {
            String v = d != null ? d.getQueryParameter("v") : null;
            if (v == null && Intent.ACTION_SEND.equals(intent.getAction())) {
                String t = intent.getStringExtra(Intent.EXTRA_TEXT);
                if (t != null) v = t.trim();
            }
            if (v == null || v.isEmpty()) { toast("No QR value received"); finish(); return; }
            String b = d != null ? d.getQueryParameter("b") : null;
            payload = cmd("show", v, b);
            feedback = "Sent to watch ✓";
        }
        send(payload, feedback);
    }

    private byte[] cmd(String c, String v, String b) {
        try {
            JSONObject o = new JSONObject();
            o.put("cmd", c);
            if (v != null) o.put("v", v);
            if (b != null) o.put("b", Double.parseDouble(b));
            return o.toString().getBytes(StandardCharsets.UTF_8);
        } catch (Exception e) {
            return ("{\"cmd\":\"" + c + "\"}").getBytes(StandardCharsets.UTF_8);
        }
    }

    private void send(byte[] payload, String feedback) {
        Wearable.getNodeClient(this).getConnectedNodes()
            .addOnSuccessListener(nodes -> sendToNodes(nodes, payload, feedback))
            .addOnFailureListener(e -> { toast("Couldn't reach the watch"); finish(); });
    }

    private void sendToNodes(List<Node> nodes, byte[] payload, String feedback) {
        if (nodes == null || nodes.isEmpty()) { toast("No watch connected"); finish(); return; }
        final MessageClient mc = Wearable.getMessageClient(this);
        final int[] pending = { nodes.size() };
        final boolean[] anyOk = { false };
        final String fb = feedback;
        for (Node n : nodes) {
            mc.sendMessage(n.getId(), PATH_CMD, payload)
                .addOnSuccessListener(x -> { anyOk[0] = true; finishIfDone(pending, anyOk, fb); })
                .addOnFailureListener(e -> finishIfDone(pending, anyOk, fb));
        }
    }

    private void finishIfDone(int[] pending, boolean[] anyOk, String feedback) {
        if (--pending[0] <= 0) {
            toast(anyOk[0] ? feedback : "Watch didn't receive it");
            finish();
        }
    }

    /** Open an installed app by package (app-to-app launch, no BROWSABLE limit); fall back to its store page. */
    private void openApp(String pkg) {
        Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try { startActivity(launch); toast("Opening HopOn"); finish(); return; }
            catch (Exception ignored) {}
        }
        openStore(pkg);
        finish();
    }

    private void openStore(String pkg) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + pkg))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/apps/details?id=" + pkg))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (Exception ignored) { toast("Couldn't open HopOn"); }
        }
    }

    private void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_SHORT).show(); }
}
