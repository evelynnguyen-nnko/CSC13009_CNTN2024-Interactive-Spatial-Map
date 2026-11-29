package com.example.florea.ui;

import android.content.Context;
import android.graphics.Typeface;
import androidx.core.content.res.ResourcesCompat;
import com.example.florea.R;

/** Resource fonts resolved outside rendering; held by a renderer/dialog instance. */
public final class Typography {
    public final Typeface regular, semibold, editorial;
    public Typography(Context context) {
        regular = ResourcesCompat.getFont(context, R.font.be_vietnam_pro_regular);
        semibold = ResourcesCompat.getFont(context, R.font.be_vietnam_pro_semibold);
        editorial = ResourcesCompat.getFont(context, R.font.cormorant_garamond_medium);
    }
}
