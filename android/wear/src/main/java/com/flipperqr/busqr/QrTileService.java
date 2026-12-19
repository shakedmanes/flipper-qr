package com.flipperqr.busqr;

import android.content.Context;

import androidx.concurrent.futures.ResolvableFuture;
import androidx.wear.tiles.ColorBuilders;
import androidx.wear.tiles.DimensionBuilders;
import androidx.wear.tiles.LayoutElementBuilders;
import androidx.wear.tiles.ModifiersBuilders;
import androidx.wear.tiles.RequestBuilders;
import androidx.wear.tiles.ResourceBuilders;
import androidx.wear.tiles.TileBuilders;
import androidx.wear.tiles.TileService;
import androidx.wear.tiles.TimelineBuilders;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.util.HashMap;
import java.util.Map;

/** Zero-tap: a Tile that shows the last code (or the default bus pass) as a QR. */
public class QrTileService extends TileService {
    static final String PREFS = "busqr";
    static final String KEY_LAST = "last";
    static final String DEFAULT_VALUE = "10000000000002064501015";
    private static final int QR_PX = 300;
    private static final String RES_ID = "qr";

    private String value() {
        String v = getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LAST, null);
        return (v == null || v.isEmpty()) ? DEFAULT_VALUE : v;
    }

    // version changes with the value so the tile refreshes its image
    private String version() { return Integer.toString(value().hashCode()); }

    @Override
    protected ListenableFuture<TileBuilders.Tile> onTileRequest(RequestBuilders.TileRequest req) {
        LayoutElementBuilders.LayoutElement root =
            new LayoutElementBuilders.Box.Builder()
                .setWidth(DimensionBuilders.expand())
                .setHeight(DimensionBuilders.expand())
                .setModifiers(new ModifiersBuilders.Modifiers.Builder()
                    .setBackground(new ModifiersBuilders.Background.Builder()
                        .setColor(ColorBuilders.argb(0xFFFFFFFF))
                        .build())
                    .build())
                .addContent(new LayoutElementBuilders.Image.Builder()
                    .setResourceId(RES_ID)
                    .setWidth(DimensionBuilders.expand())
                    .setHeight(DimensionBuilders.expand())
                    .setContentScaleMode(LayoutElementBuilders.CONTENT_SCALE_MODE_FIT)
                    .build())
                .build();

        TileBuilders.Tile tile = new TileBuilders.Tile.Builder()
            .setResourcesVersion(version())
            .setTimeline(new TimelineBuilders.Timeline.Builder()
                .addTimelineEntry(new TimelineBuilders.TimelineEntry.Builder()
                    .setLayout(new LayoutElementBuilders.Layout.Builder().setRoot(root).build())
                    .build())
                .build())
            .build();

        ResolvableFuture<TileBuilders.Tile> f = ResolvableFuture.create();
        f.set(tile);
        return f;
    }

    @Override
    protected ListenableFuture<ResourceBuilders.Resources> onResourcesRequest(RequestBuilders.ResourcesRequest req) {
        ResourceBuilders.Resources.Builder res =
            new ResourceBuilders.Resources.Builder().setVersion(req.getVersion());
        byte[] data = rgb565(value());
        if (data != null) {
            res.addIdToImageMapping(RES_ID, new ResourceBuilders.ImageResource.Builder()
                .setInlineResource(new ResourceBuilders.InlineImageResource.Builder()
                    .setData(data)
                    .setWidthPx(QR_PX)
                    .setHeightPx(QR_PX)
                    .setFormat(ResourceBuilders.IMAGE_FORMAT_RGB_565)
                    .build())
                .build());
        }
        ResolvableFuture<ResourceBuilders.Resources> f = ResolvableFuture.create();
        f.set(res.build());
        return f;
    }

    private byte[] rgb565(String text) {
        try {
            Map<EncodeHintType, Object> h = new HashMap<>();
            h.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
            h.put(EncodeHintType.MARGIN, 2);
            BitMatrix m = new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, QR_PX, QR_PX, h);
            int w = m.getWidth(), ht = m.getHeight();
            byte[] out = new byte[w * ht * 2];
            int i = 0;
            for (int y = 0; y < ht; y++)
                for (int x = 0; x < w; x++) {
                    int px = m.get(x, y) ? 0x0000 : 0xFFFF; // byte-order-invariant for pure B/W
                    out[i++] = (byte) (px & 0xFF);
                    out[i++] = (byte) ((px >> 8) & 0xFF);
                }
            return out;
        } catch (Exception e) {
            return null;
        }
    }
}
