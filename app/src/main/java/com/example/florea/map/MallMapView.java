package com.example.florea.map;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.InputDevice;
import android.view.PointerIcon;
import android.view.animation.AccelerateDecelerateInterpolator;
import com.example.florea.R;
import com.example.florea.data.BrandAssets;
import com.example.florea.model.MallData;
import com.example.florea.model.Store;
import java.util.Objects;
import java.util.Collections;
import java.util.Set;

/** The only map surface. Native controls live outside this View. */
public final class MallMapView extends View {
    public interface OnStoreTapListener { void onStoreTap(String storeId); }
    private MallData data;
    private MapRenderer renderer;
    private Viewport viewport;
    private String selectedId;
    private String hoveredId;
    private Set<String> matchingIds, favoriteIds = Collections.emptySet();
    private OnStoreTapListener storeTapListener;
    private final GestureDetector gestures;
    private final ScaleGestureDetector scales;
    private boolean multiTouch, dragged, pinchActive;
    private float previousFocusX, previousFocusY, previousSpan;
    private int previousPointerCount;
    private ValueAnimator cameraAnimator;

    public MallMapView(Context context) { this(context, null); }

    public MallMapView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setClickable(true);
        setContentDescription(context.getString(R.string.map_accessibility));
        scales = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScaleBegin(ScaleGestureDetector detector) {
                multiTouch = true; pinchActive = true;
                cancelCamera();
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
                    Store store = HitTester.find(data.stores, matchingIds, viewport.worldX(event.getX()), viewport.worldY(event.getY()));
                    // Excluded footprints are dimmed, not selectable or treated as empty walkways.
                    if (store == null && matchingIds != null && HitTester.find(data.stores,
                            viewport.worldX(event.getX()), viewport.worldY(event.getY())) != null) return true;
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

    public void setScene(MallData scene, Viewport retainedViewport, BrandAssets artwork) {
        if (data == scene && viewport == retainedViewport) return;
        data = scene; viewport = retainedViewport;
        renderer = new MapRenderer(getContext(), scene, artwork);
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
    public String getHoveredId() { return hoveredId; }
    public Set<String> getFavoriteIds() { return favoriteIds; }
    public Set<String> getMatchingIds() { return matchingIds; }

    public void setPresentation(String selection, Set<String> favorites, Set<String> matching) {
        if (Objects.equals(selectedId, selection) && favoriteIds.equals(favorites)
                && Objects.equals(matchingIds, matching)) return;
        selectedId = selection; favoriteIds = favorites; matchingIds = matching;
        if (hoveredId != null && matching != null && !matching.contains(hoveredId)) hoveredId = null;
        invalidate();
    }

    @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        cancelCamera();
        hoveredId = null;
        if (viewport != null) viewport.resize(width, height, getResources().getDimension(R.dimen.map_padding));
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (renderer != null && viewport.isReady()) renderer.draw(canvas, viewport, selectedId, hoveredId,
                favoriteIds, matchingIds, getWidth(), getHeight());
    }

    @Override public boolean onHoverEvent(MotionEvent event) {
        if (!event.isFromSource(InputDevice.SOURCE_MOUSE) || data == null || viewport == null || !viewport.isReady())
            return super.onHoverEvent(event);
        Store store = event.getActionMasked() == MotionEvent.ACTION_HOVER_EXIT ? null : HitTester.find(data.stores,
                matchingIds, viewport.worldX(event.getX()), viewport.worldY(event.getY()));
        String next = store == null ? null : store.id;
        if (!Objects.equals(hoveredId, next)) {
            hoveredId = next;
            setPointerIcon(PointerIcon.getSystemIcon(getContext(), next == null ? PointerIcon.TYPE_DEFAULT : PointerIcon.TYPE_HAND));
            invalidate();
        }
        return true;
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (data == null || viewport == null || !viewport.isReady()) return false;
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            if (hoveredId != null) { hoveredId = null; invalidate(); }
            cancelCamera(); multiTouch = false; dragged = false;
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
        if (viewport == null || !viewport.isReady()) return;
        if (viewport.isAtFit()) { cancelCamera(); return; }
        animateCamera(viewport.getFitScale(), viewport.getDefaultX(), viewport.getDefaultY());
    }

    public void locateStore(String id) {
        if (data == null || viewport == null || !viewport.isReady()) return;
        Store store = data.storesById.get(id);
        if (store == null) return;
        double[] target = viewport.focusTransform(store.labelX, store.labelY,
                store.geometry.right - store.geometry.left, store.geometry.bottom - store.geometry.top);
        animateCamera(target[0], target[1], target[2]);
    }

    private void animateCamera(double targetScale, double targetX, double targetY) {
        cancelCamera();
        double fromScale = viewport.getScale(), fromX = viewport.getTranslationX(), fromY = viewport.getTranslationY();
        cameraAnimator = ValueAnimator.ofFloat(0, 1);
        cameraAnimator.setDuration(300);
        cameraAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        cameraAnimator.addUpdateListener(animation -> {
            float fraction = (float) animation.getAnimatedValue();
            viewport.setTransform(fromScale + (targetScale - fromScale) * fraction,
                    fromX + (targetX - fromX) * fraction, fromY + (targetY - fromY) * fraction);
            invalidate();
        });
        cameraAnimator.start();
    }

    private void cancelCamera() { if (cameraAnimator != null) { cameraAnimator.cancel(); cameraAnimator = null; } }
    @Override protected void onDetachedFromWindow() { cancelCamera(); super.onDetachedFromWindow(); }
}
