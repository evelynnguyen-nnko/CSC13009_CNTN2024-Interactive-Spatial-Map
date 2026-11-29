package com.example.florea.data;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** Small local PNGs decoded once on the ViewModel loader, shared by all UI surfaces.
 * Missing/corrupt artwork is optional: callers keep the existing brand name.
 */
public final class BrandAssets {
    private final Map<String, Bitmap> logos;
    private final int decodedImages, allocationBytes;

    private BrandAssets(Map<String, Bitmap> logos, int decodedImages, int allocationBytes) {
        this.logos = Collections.unmodifiableMap(logos);
        this.decodedImages = decodedImages; this.allocationBytes = allocationBytes;
    }

    public static BrandAssets load(AssetManager assets) {
        HashMap<String, Bitmap> byId = new HashMap<>(), byPath = new HashMap<>();
        int bytes = 0;
        try (InputStream stream = assets.open("data/brand_logos.json");
             ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            byte[] chunk = new byte[8192]; int count;
            while ((count = stream.read(chunk)) != -1) buffer.write(chunk, 0, count);
            JSONArray entries = new JSONObject(new String(buffer.toByteArray(), StandardCharsets.UTF_8)).getJSONArray("logos");
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inScaled = false; options.inPreferredConfig = Bitmap.Config.ARGB_8888;
            for (int i = 0; i < entries.length(); i++) {
                JSONObject entry = entries.getJSONObject(i);
                if (entry.isNull("asset")) continue;
                String path = entry.getString("asset");
                if (!path.matches("brand_logos/[a-z0-9_]+\\.png")) continue;
                try {
                    Bitmap bitmap = byPath.get(path);
                    if (bitmap == null) {
                        try (InputStream image = assets.open(path)) { bitmap = BitmapFactory.decodeStream(image, null, options); }
                        if (bitmap == null || bitmap.getWidth() > 256 || bitmap.getHeight() > 256) {
                            if (bitmap != null) bitmap.recycle();
                            continue;
                        }
                        byPath.put(path, bitmap); bytes += bitmap.getAllocationByteCount();
                    }
                    byId.put(entry.getString("storeId"), bitmap);
                } catch (Exception imageError) { Log.w("Florea", "Using brand name for " + path, imageError); }
            }
        } catch (Exception manifestError) { Log.w("Florea", "Using brand names: optional logo manifest unavailable", manifestError); }
        return new BrandAssets(byId, byPath.size(), bytes);
    }

    /** O(1), no disk/network access or decoding. Bitmap ownership stays in this cache. */
    public Bitmap get(String storeId) { return logos.get(storeId); }
    public int size() { return logos.size(); }
    public int getDecodedImages() { return decodedImages; }
    public int getAllocationBytes() { return allocationBytes; }
}
