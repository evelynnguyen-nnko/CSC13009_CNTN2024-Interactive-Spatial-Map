package com.example.florea.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.ImageView;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.content.ContextCompat;
import com.example.florea.R;
import com.example.florea.model.MallData;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Compact, dismissible legend. Uses the same category colors as Canvas data. */
public final class LegendDialog {
    /** Shared marker column width so category swatches and state markers share one label edge. */
    private static final int MARKER_DP = 20;
    private LegendDialog() { }
    public static void show(Context context, MallData data) {
        LinearLayout content = new LinearLayout(context); content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(context, 16), dp(context, 8), dp(context, 16), dp(context, 12));
        GridLayout categories = new GridLayout(context); categories.setColumnCount(2);
        int index = 0;
        for (MallData.Category category : data.categories.values()) {
            LinearLayout row = new LinearLayout(context); row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            FrameLayout swatchBox = new FrameLayout(context);
            android.graphics.drawable.GradientDrawable disc = new android.graphics.drawable.GradientDrawable();
            disc.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            disc.setColor(context.getColor(CategoryBadges.colorRes(category.id)));
            View swatch = new View(context); swatch.setBackground(disc);
            swatchBox.addView(swatch, new FrameLayout.LayoutParams(dp(context, MARKER_DP), dp(context, MARKER_DP), android.view.Gravity.CENTER));
            ImageView glyph = new ImageView(context); glyph.setImageResource(CategoryBadges.iconRes(category.id));
            glyph.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            swatchBox.addView(glyph, new FrameLayout.LayoutParams(dp(context, 13), dp(context, 13), android.view.Gravity.CENTER));
            LinearLayout.LayoutParams swatchSize = new LinearLayout.LayoutParams(dp(context, MARKER_DP), dp(context, MARKER_DP));
            swatchSize.setMarginEnd(dp(context, 6)); row.addView(swatchBox, swatchSize);
            TextView label = text(context, category.name, 12); label.setMaxLines(2);
            row.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
            GridLayout.LayoutParams cell = new GridLayout.LayoutParams();
            cell.rowSpec = GridLayout.spec(index / 2); cell.columnSpec = GridLayout.spec(index % 2, 1f);
            cell.width = 0; cell.height = dp(context, 36); cell.setMarginEnd(dp(context, 6));
            categories.addView(row, cell); index++;
        }
        content.addView(categories, new LinearLayout.LayoutParams(-1, -2));
        int forest = context.getColor(R.color.forest_green), gold = context.getColor(R.color.muted_gold);
        View dot = new View(context);
        android.graphics.drawable.GradientDrawable dotShape = new android.graphics.drawable.GradientDrawable();
        dotShape.setShape(android.graphics.drawable.GradientDrawable.OVAL); dotShape.setColor(context.getColor(R.color.badge_home));
        dotShape.setStroke(dp(context, 1), context.getColor(R.color.ivory_paper)); dot.setBackground(dotShape);
        FrameLayout dotBox = new FrameLayout(context);
        dotBox.addView(dot, new FrameLayout.LayoutParams(dp(context, 9), dp(context, 9), android.view.Gravity.CENTER));
        content.addView(stateRow(context, dotBox, R.string.legend_small_store));
        content.addView(stateRow(context, glyph(context, "\u25CF", 10), R.string.legend_open));
        content.addView(stateRow(context, glyph(context, "\u2296", 15), R.string.legend_closed));
        content.addView(stateRow(context, glyph(context, "\u00D7", 16), R.string.legend_unavailable));
        content.addView(stateRow(context, swatch(context, Color.TRANSPARENT, forest, 2.5f, 255), R.string.legend_selected));
        ImageView heart = new ImageView(context); heart.setImageResource(R.drawable.ic_heart_outline);
        heart.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        content.addView(stateRow(context, heart, R.string.legend_saved));
        content.addView(stateRow(context, swatch(context, Color.parseColor("#CBBDD6"), Color.parseColor("#8A8A80"), 1f, 90), R.string.legend_filtered));
        content.addView(stateRow(context, swatch(context, Color.TRANSPARENT, gold, 2.5f, 255), R.string.legend_hover));
        GridLayout symbols = new GridLayout(context); symbols.setColumnCount(2);
        int[] icons = {R.drawable.ic_entrance, R.drawable.ic_restroom, R.drawable.ic_atm, R.drawable.ic_facility_info};
        int[] labels = {R.string.facility_entrance, R.string.facility_restroom, R.string.facility_atm, R.string.facility_information};
        for (int i = 0; i < icons.length; i++) {
            LinearLayout row = new LinearLayout(context); row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            ImageView icon = new ImageView(context); icon.setImageResource(icons[i]); icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            LinearLayout.LayoutParams iconSize = new LinearLayout.LayoutParams(dp(context, MARKER_DP), dp(context, MARKER_DP));
            iconSize.setMarginEnd(dp(context, 6)); row.addView(icon, iconSize);
            row.addView(text(context, context.getString(labels[i]), 12));
            GridLayout.LayoutParams cell = new GridLayout.LayoutParams();
            cell.rowSpec = GridLayout.spec(i / 2); cell.columnSpec = GridLayout.spec(i % 2, 1f);
            cell.width = 0; cell.height = dp(context, 34); symbols.addView(row, cell);
        }
        content.addView(symbols, new LinearLayout.LayoutParams(-1, -2));
        TextView facilities = text(context, context.getString(R.string.legend_facilities), 12);
        facilities.setPadding(0, dp(context, 8), 0, 0); content.addView(facilities);
        ScrollView scroll = new ScrollView(context); scroll.setFillViewport(false); scroll.addView(content);
        int height = Math.min(dp(context, 310), (int) (context.getResources().getDisplayMetrics().heightPixels * .42));
        LinearLayout container = new LinearLayout(context);
        container.addView(scroll, new LinearLayout.LayoutParams(-1, height));
        TextView title = text(context, context.getString(R.string.legend_title), 22);
        title.setTypeface(ResourcesCompat.getFont(context, R.font.cormorant_garamond_medium));
        title.setPadding(dp(context, 20), dp(context, 16), dp(context, 20), dp(context, 6));
        new MaterialAlertDialogBuilder(context).setCustomTitle(title).setView(container)
                .setBackground(ContextCompat.getDrawable(context, R.drawable.map_summary_background))
                .setPositiveButton(R.string.done, null).show();
    }
    /** Every legend row shares one fixed-width marker column so labels line up. */
    private static View stateRow(Context context, View marker, int label) {
        LinearLayout row = new LinearLayout(context); row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        FrameLayout box = new FrameLayout(context);
        FrameLayout.LayoutParams markerParams = marker instanceof ImageView
                ? new FrameLayout.LayoutParams(dp(context, 20), dp(context, 20), android.view.Gravity.CENTER)
                : marker instanceof TextView ? new FrameLayout.LayoutParams(-2, -2, android.view.Gravity.CENTER)
                : new FrameLayout.LayoutParams(dp(context, 18), dp(context, 12), android.view.Gravity.CENTER);
        box.addView(marker, markerParams);
        LinearLayout.LayoutParams boxParams = new LinearLayout.LayoutParams(dp(context, MARKER_DP), dp(context, MARKER_DP));
        boxParams.setMarginEnd(dp(context, 6)); row.addView(box, boxParams);
        row.addView(text(context, context.getString(label), 12));
        row.setMinimumHeight(dp(context, 32));
        return row;
    }
    private static TextView glyph(Context context, String symbol, int size) {
        TextView view = text(context, symbol, size); view.setGravity(android.view.Gravity.CENTER);
        view.setIncludeFontPadding(false); return view;
    }
    private static View swatch(Context context, int fill, int stroke, float strokeDp, int alpha) {
        android.graphics.drawable.GradientDrawable shape = new android.graphics.drawable.GradientDrawable();
        shape.setColor(fill); shape.setStroke(dp(context, strokeDp), stroke); shape.setCornerRadius(dp(context, 2));
        shape.setAlpha(alpha); View view = new View(context); view.setBackground(shape); return view;
    }
    private static TextView text(Context context, String value, int size) {
        TextView view = new TextView(context); view.setText(value); view.setTextSize(size);
        view.setTypeface(ResourcesCompat.getFont(context, R.font.be_vietnam_pro_regular));
        view.setTextColor(context.getColor(R.color.forest_green)); return view;
    }
    private static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
