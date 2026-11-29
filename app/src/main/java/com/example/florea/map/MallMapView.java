package com.example.florea.map;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import com.example.florea.R;
import com.example.florea.model.MallData;
import com.example.florea.model.Store;
import java.util.Objects;

/** The only map surface. Native controls live outside this View. */
public final class MallMapView extends View {
    public interface OnStoreTapListener { void onStoreTap(String storeId); }
    private MallData data;
    private MapRenderer renderer;
    private Viewport viewport;
    private String selectedId;
    private OnStoreTapListener storeTapListener;
    private final GestureDetector gestures;
    private final ScaleGestureDetector scales;
    private boolean multiTouch, dragged, pinchActive;
    private float previousFocusX, previousFocusY, previousSpan;
    private int previousPointerCount;
    private ValueAnimator resetAnimator;

    public MallMapView(Context context) { this(context, null); }

    public MallMapView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setClickable(true);
        setContentDescription(context.getString(R.string.map_accessibility));
        scales = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScaleBegin(ScaleGestureDetector detector) {
                multiTouch = true; pinchActive = true;
                cancelReset();
                return true;
            }
            @Override public boolean onScale(ScaleGestureDetector detector) {
                // Apply each span in updatePinch, including motion after Android's
                // minimum-span threshold ends onScale while both fingers remain down.
                return true;
            }
        });
        scales.setQuickScaleEnabled(false);
        gestures = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent event) { return true; }
            @Override public boolean onScroll(MotionEvent first, MotionEvent current, float dx, float dy) {
                dragged = true;
                if (viewport != null && current.getPointerCount() == 1 && !scales.isInProgress()
                        && viewport.pan(-dx, -dy)) invalidate();
                return true;
            }
            @Override public boolean onSingleTapUp(MotionEvent event) {
                if (!multiTouch && !dragged && viewport != null && data != null) {
                    Store store = HitTester.find(data.stores, viewport.worldX(event.getX()), viewport.worldY(event.getY()));
                    if (storeTapListener != null) storeTapListener.onStoreTap(store == null ? null : store.id);
                    performClick();
                }
                return true;
            }
        });
        gestures.setIsLongpressEnabled(false);
        // Every completed tap selects/toggles immediately; there is no double-tap action.
        // Otherwise nearby consecutive taps can be consumed as a double tap.
        gestures.setOnDoubleTapListener(null);
    }

    public void setScene(MallData scene, Viewport retainedViewport) {
        if (data == scene && viewport == retainedViewport) return;
        data = scene; viewport = retainedViewport;
        renderer = new MapRenderer(getContext(), scene);
        viewport.resize(getWidth(), getHeight(), getResources().getDimension(R.dimen.map_padding));
        invalidate();
    }

    public void setSelectedId(String id) {
        if (Objects.equals(selectedId, id)) return;
        selectedId = id;
        invalidate();
    }

    public void setOnStoreTapListener(OnStoreTapListener listener) { storeTapListener = listener; }
    public Viewport getViewport() { return viewport; }
    public MallData getMapData() { return data; }
    public String getSelectedId() { return selectedId; }

    @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        cancelReset();
        if (viewport != null) viewport.resize(width, height, getResources().getDimension(R.dimen.map_padding));
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (renderer != null && viewport.isReady()) renderer.draw(canvas, viewport, selectedId, getWidth(), getHeight());
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (data == null || viewport == null || !viewport.isReady()) return false;
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            cancelReset(); multiTouch = false; dragged = false;
            pinchActive = false; previousPointerCount = 0;
            getParent().requestDisallowInterceptTouchEvent(true);
        }
        if (event.getPointerCount() > 1) multiTouch = true;
        scales.onTouchEvent(event);
        updatePinch(event);
        gestures.onTouchEvent(event);
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            getParent().requestDisallowInterceptTouchEvent(false);
        }
        return true;
    }

    private void updatePinch(MotionEvent event) {
        int action = event.getActionMasked();
        int pointers = event.getPointerCount() - (action == MotionEvent.ACTION_POINTER_UP ? 1 : 0);
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) pointers = 0;
        float span = scales.getCurrentSpan(), focusX = scales.getFocusX(), focusY = scales.getFocusY();
        if (action == MotionEvent.ACTION_MOVE && pinchActive && pointers > 1
                && pointers == previousPointerCount && previousSpan > .001f && span > .001f) {
            if (viewport.zoom((double) span / previousSpan, previousFocusX, previousFocusY, focusX, focusY)) invalidate();
        }
        // Pointer changes rebase the gesture, rather than turning a new finger into zoom.
        previousSpan = span; previousFocusX = focusX; previousFocusY = focusY;
        previousPointerCount = pointers;
        if (pointers < 2) pinchActive = false;
    }

    @Override public boolean performClick() { super.performClick(); return true; }

    /** Only the camera changes. Selection/base operating states remain untouched. */
    public void resetView() {
        if (viewport == null || !viewport.isReady() || viewport.isAtFit()) return;
        cancelReset();
        double fromScale = viewport.getScale(), fromX = viewport.getTranslationX(), fromY = viewport.getTranslationY();
        double targetScale = viewport.getFitScale(), targetX = viewport.getDefaultX(), targetY = viewport.getDefaultY();
        resetAnimator = ValueAnimator.ofFloat(0, 1);
        resetAnimator.setDuration(300);
        resetAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        resetAnimator.addUpdateListener(animation -> {
            float fraction = (float) animation.getAnimatedValue();
            viewport.setTransform(fromScale + (targetScale - fromScale) * fraction,
                    fromX + (targetX - fromX) * fraction, fromY + (targetY - fromY) * fraction);
            invalidate();
        });
        resetAnimator.start();
    }

    private void cancelReset() { if (resetAnimator != null) { resetAnimator.cancel(); resetAnimator = null; } }
    @Override protected void onDetachedFromWindow() { cancelReset(); super.onDetachedFromWindow(); }
}
