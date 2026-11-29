package com.example.florea.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import androidx.annotation.Nullable;
import com.example.florea.R;

/** "Onni" wordmark: Cormorant text with a tilted leaf replacing the dot of the last i. */
public final class WordmarkView extends View {
    private static final String HEAD = "Onn", STEM = "\u0131"; // dotless i
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint leafPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path leaf = new Path();
    private final Rect stemBounds = new Rect();
    private float headWidth, stemWidth, baseline, leafSize, leafX, leafY;

    public WordmarkView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        float size = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 34, getResources().getDisplayMetrics());
        if (attrs != null) {
            android.content.res.TypedArray a = context.obtainStyledAttributes(attrs, new int[]{android.R.attr.textSize});
            size = a.getDimension(0, size);
            a.recycle();
        }
        int forest = context.getColor(R.color.forest_green);
        text.setColor(forest); text.setTextSize(size);
        text.setTypeface(new Typography(context).editorial);
        leafPaint.setColor(forest); leafPaint.setStyle(Paint.Style.FILL);
        headWidth = text.measureText(HEAD); stemWidth = text.measureText(STEM);
        text.getTextBounds(STEM, 0, 1, stemBounds);
        Paint.FontMetrics metrics = text.getFontMetrics();
        baseline = -metrics.ascent + size * .02f;
        leafSize = size * .34f;
        // Pointed leaf, built once: tip at the origin, base at (0, 1) in unit space.
        leaf.moveTo(0, -1); leaf.cubicTo(.9f, -.45f, .75f, .55f, 0, 1); leaf.cubicTo(-.75f, .55f, -.9f, -.45f, 0, -1);
        leaf.close();
        // Dot sits just above the stem top, centred on the stem and leaning to the right.
        leafX = headWidth + stemWidth / 2f + size * .015f;
        leafY = baseline + stemBounds.top - leafSize * .95f;
        setContentDescription(context.getString(R.string.app_name));
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        Paint.FontMetrics m = text.getFontMetrics();
        int w = (int) Math.ceil(headWidth + stemWidth + leafSize * .4f);
        int h = (int) Math.ceil(m.descent - m.ascent + text.getTextSize() * .06f);
        setMeasuredDimension(resolveSize(w, widthSpec), resolveSize(h, heightSpec));
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawText(HEAD + STEM, 0, baseline, text);
        int saved = canvas.save();
        canvas.translate(leafX, leafY);
        canvas.rotate(38);
        canvas.scale(leafSize * .55f, leafSize * .62f);
        canvas.drawPath(leaf, leafPaint);
        canvas.restoreToCount(saved);
    }
}
