package com.example.florea.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import androidx.appcompat.content.res.AppCompatResources;
import com.example.florea.R;
import java.util.HashMap;
import java.util.Map;

/**
 * Category colour and glyph for the round map badges. Glyphs are rasterized once here so
 * the Canvas only draws cached bitmaps.
 */
public final class CategoryBadges {
    private static final String[] IDS = {"FASHION_SPORTS", "FOOD_BEVERAGE", "BEAUTY_WELLNESS",
            "JEWELRY_ACCESSORIES", "HOME_LIFESTYLE", "TECHNOLOGY", "ENTERTAINMENT", "SERVICES_SPECIALTY"};
    private static final int[] ICONS = {R.drawable.ic_cat_fashion, R.drawable.ic_cat_food,
            R.drawable.ic_cat_beauty, R.drawable.ic_cat_jewelry, R.drawable.ic_cat_home,
            R.drawable.ic_cat_tech, R.drawable.ic_cat_entertainment, R.drawable.ic_cat_services};
    private static final int[] COLORS = {R.color.badge_fashion, R.color.badge_food, R.color.badge_beauty,
            R.color.badge_jewelry, R.color.badge_home, R.color.badge_tech, R.color.badge_entertainment,
            R.color.badge_services};

    private final Map<String, Bitmap> icons = new HashMap<>();
    private final Map<String, Integer> colors = new HashMap<>();
    private final int fallbackColor;

    public CategoryBadges(Context context) {
        fallbackColor = context.getColor(R.color.forest_green);
        int size = Math.round(28 * context.getResources().getDisplayMetrics().density);
        for (int i = 0; i < IDS.length; i++) {
            colors.put(IDS[i], context.getColor(COLORS[i]));
            Drawable vector = AppCompatResources.getDrawable(context, ICONS[i]);
            if (vector == null) continue;
            Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            vector.setBounds(0, 0, size, size); vector.draw(new Canvas(bitmap));
            icons.put(IDS[i], bitmap);
        }
    }

    public Bitmap icon(String categoryId) { return icons.get(categoryId); }

    /** Vector resource and colour resource for legend rows, which are native Views. */
    public static int iconRes(String categoryId) { return ICONS[indexOf(categoryId)]; }
    public static int colorRes(String categoryId) { return COLORS[indexOf(categoryId)]; }
    private static int indexOf(String categoryId) {
        for (int i = 0; i < IDS.length; i++) if (IDS[i].equals(categoryId)) return i;
        return 0;
    }

    public int color(String categoryId) {
        Integer color = colors.get(categoryId);
        return color == null ? fallbackColor : color;
    }
}
