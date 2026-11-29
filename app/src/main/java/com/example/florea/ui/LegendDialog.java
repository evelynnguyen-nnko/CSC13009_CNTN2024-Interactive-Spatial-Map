package com.example.florea.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.View;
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
    private LegendDialog() { }
    public static void show(Context context, MallData data) {
        LinearLayout content = new LinearLayout(context); content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(context, 16), dp(context, 8), dp(context, 16), dp(context, 12));
        GridLayout categories = new GridLayout(context); categories.setColumnCount(2);
        int index = 0;
        for (MallData.Category category : data.categories.values()) {
            LinearLayout row = new LinearLayout(context); row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            View swatch = new View(context); swatch.setBackgroundColor(Color.parseColor(category.color));
            LinearLayout.LayoutParams swatchSize = new LinearLayout.LayoutParams(dp(context, 12), dp(context, 12));
            swatchSize.setMarginEnd(dp(context, 6)); row.addView(swatch, swatchSize);
            TextView label = text(context, category.name, 12); label.setMaxLines(2);
            row.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
            GridLayout.LayoutParams cell = new GridLayout.LayoutParams();
            cell.rowSpec = GridLayout.spec(index / 2); cell.columnSpec = GridLayout.spec(index % 2, 1f);
            cell.width = 0; cell.height = dp(context, 36); cell.setMarginEnd(dp(context, 6));
            categories.addView(row, cell); index++;
        }
        content.addView(categories, new LinearLayout.LayoutParams(-1, -2));
        for (int string : new int[]{R.string.legend_open, R.string.legend_closed, R.string.legend_unavailable,
                R.string.legend_selected, R.string.legend_saved, R.string.legend_filtered, R.string.legend_hover}) {
            TextView row = text(context, context.getString(string), 12);
            row.setPadding(0, dp(context, 5), 0, dp(context, 5)); content.addView(row);
        }
        GridLayout symbols = new GridLayout(context); symbols.setColumnCount(2);
        int[] icons = {R.drawable.ic_entrance, R.drawable.ic_restroom, R.drawable.ic_atm, R.drawable.ic_facility_info};
        int[] labels = {R.string.facility_entrance, R.string.facility_restroom, R.string.facility_atm, R.string.facility_information};
        for (int i = 0; i < icons.length; i++) {
            LinearLayout row = new LinearLayout(context); row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            ImageView icon = new ImageView(context); icon.setImageResource(icons[i]); icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            LinearLayout.LayoutParams iconSize = new LinearLayout.LayoutParams(dp(context, 20), dp(context, 20));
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
    private static TextView text(Context context, String value, int size) {
        TextView view = new TextView(context); view.setText(value); view.setTextSize(size);
        view.setTypeface(ResourcesCompat.getFont(context, R.font.be_vietnam_pro_regular));
        view.setTextColor(context.getColor(R.color.forest_green)); return view;
    }
    private static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
