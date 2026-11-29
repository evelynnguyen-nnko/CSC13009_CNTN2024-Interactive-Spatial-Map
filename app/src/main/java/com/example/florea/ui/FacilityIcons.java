package com.example.florea.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import androidx.appcompat.content.res.AppCompatResources;
import com.example.florea.R;
import java.util.HashMap;
import java.util.Map;

/** Local outline vectors rasterized once; Canvas reuses these tiny icon bitmaps. */
public final class FacilityIcons {
    private final Map<String, Bitmap> bitmaps = new HashMap<>();
    public FacilityIcons(Context context) {
        String[] types = {"ENTRANCE", "RESTROOM", "ATM", "INFORMATION", "ESCALATOR"};
        int[] ids = {R.drawable.ic_entrance, R.drawable.ic_restroom, R.drawable.ic_atm,
                R.drawable.ic_facility_info, R.drawable.ic_escalator};
        int size = Math.round(24 * context.getResources().getDisplayMetrics().density);
        for (int i = 0; i < types.length; i++) {
            Drawable vector = AppCompatResources.getDrawable(context, ids[i]);
            if (vector == null) continue;
            Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            vector.setBounds(0, 0, size, size); vector.draw(new Canvas(bitmap));
            bitmaps.put(types[i], bitmap);
        }
    }
    public Bitmap get(String type) { return bitmaps.get(type); }
}
