package com.example.florea;

import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.florea.map.MallMapView;
import com.example.florea.model.MallData;
import com.example.florea.model.Store;
import com.example.florea.state.MapState;
import com.example.florea.state.MapViewModel;
import com.example.florea.ui.LegendDialog;
import com.example.florea.ui.SheetAdapter;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Native controls emit actions; ViewModel snapshots update Canvas and sheet together. */
public class MainActivity extends AppCompatActivity {
    private MapViewModel state;
    private MallMapView map;
    private MallData data;
    private View root, body, sheet;
    private EditText search;
    private TextView summary, subtitle, mapSubtitle;
    private ImageButton favorite, expand;
    private MaterialButton saved;
    private RecyclerView list;
    private SheetAdapter adapter;
    private BottomSheetBehavior<View> behavior;
    private final List<Chip> chips = new ArrayList<>();
    private boolean rendering, sheetReady, imeVisible;
    private Boolean requestedExpanded;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this); setContentView(R.layout.activity_main);
        root = findViewById(R.id.main); body = findViewById(R.id.map_body);
        sheet = findViewById(R.id.bottom_sheet); map = findViewById(R.id.mall_map);
        search = findViewById(R.id.search_input); summary = findViewById(R.id.selection_summary);
        subtitle = findViewById(R.id.sheet_subtitle); mapSubtitle = findViewById(R.id.map_subtitle);
        favorite = findViewById(R.id.favorite_button); expand = findViewById(R.id.expand_sheet);
        saved = findViewById(R.id.saved_button); list = findViewById(R.id.sheet_list);
        state = new ViewModelProvider(this).get(MapViewModel.class);
        setupInsets(); setupSheet(); setupActions();
        state.getData().observe(this, scene -> {
            data = scene; map.setScene(scene, state.getViewport(scene), state.getBrandAssets());
            adapter.setData(scene, state.getBrandAssets()); buildCategories();
            for (int id : new int[]{R.id.search_input, R.id.saved_button, R.id.reset_view, R.id.legend_button})
                findViewById(id).setEnabled(true);
        });
        state.getUi().observe(this, this::render);
        state.getLoadFailed().observe(this, failed -> {
            if (Boolean.TRUE.equals(failed)) { summary.setText(R.string.map_load_error); mapSubtitle.setText(R.string.map_load_error); }
        });
    }

    private void setupInsets() {
        int left = root.getPaddingLeft(), top = root.getPaddingTop();
        int right = root.getPaddingRight(), bottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            imeVisible = insets.isVisible(WindowInsetsCompat.Type.ime());
            view.setPadding(left + bars.left, top + bars.top, right + bars.right, bottom + Math.max(bars.bottom, ime.bottom));
            // IME visibility can change without another map layout (for example
            // after its final animation frame). Resume a queued Locate then.
            view.post(this::performPendingLocate);
            return insets;
        });
        WindowCompat.getInsetsController(getWindow(), root).setAppearanceLightStatusBars(true);
        WindowCompat.getInsetsController(getWindow(), root).setAppearanceLightNavigationBars(true);
    }

    private void setupSheet() {
        behavior = BottomSheetBehavior.from(sheet); behavior.setHideable(false); behavior.setFitToContents(true);
        behavior.setGestureInsetBottomIgnored(true);
        adapter = new SheetAdapter(new SheetAdapter.Actions() {
            @Override public void locate(String id) { locateStore(id); }
            @Override public void toggleFavorite(String id) { state.toggleFavorite(id); }
            @Override public void clearFilters() { state.clearFilters(); }
            @Override public void explore() { state.closeSheet(); }
        });
        list.setLayoutManager(new LinearLayoutManager(this)); list.setAdapter(adapter);
        body.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (r - l != or - ol || b - t != ob - ot) resizeSheet();
        });
        // Coordinator first lays the sheet at y=0; its Behavior offsets it after
        // View.onLayout. Read the final top after that pass, never the temporary 0.
        sheet.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> sheet.post(() -> {
            syncMapHeight(); performPendingLocate();
        }));
        map.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> map.post(this::performPendingLocate));
        behavior.addBottomSheetCallback(new BottomSheetBehavior.BottomSheetCallback() {
            @Override public void onStateChanged(@NonNull View bottomSheet, int newState) {
                syncMapHeight();
                if (!sheetReady) return;
                if (newState == BottomSheetBehavior.STATE_COLLAPSED || newState == BottomSheetBehavior.STATE_EXPANDED) {
                    requestedExpanded = newState == BottomSheetBehavior.STATE_EXPANDED;
                    state.setExpanded(requestedExpanded); performPendingLocate();
                }
            }
            @Override public void onSlide(@NonNull View bottomSheet, float offset) { syncMapHeight(); }
        });
        body.post(this::resizeSheet);
        // After all Coordinator/IME layout offsets, give a queued camera action
        // one final opportunity. This does not schedule continuous redraws.
        body.getViewTreeObserver().addOnPreDrawListener(() -> {
            MapState.Snapshot snapshot = state.getUi().getValue();
            if (snapshot != null && snapshot.locateTargetId != null) {
                if (imeVisible) hideKeyboard();
                performPendingLocate();
            }
            return true;
        });
    }

    private void resizeSheet() {
        if (isDestroyed()) return;
        int height = body.getHeight(); if (height <= 0) return;
        sheetReady = false; requestedExpanded = null;
        boolean landscape = isLandscape();
        // Landscape: a side panel pinned to the top of the right column and as tall as the
        // map, so collapsed and expanded share one position and no empty space is left above it.
        int peek = landscape ? height : Math.max(1, Math.min(dp(96), Math.round(height * .4f)));
        int expandedHeight = landscape ? height : Math.max(peek, Math.round(height * .55f));
        ViewGroup.LayoutParams params = sheet.getLayoutParams();
        int panelWidth = landscape ? Math.min(dp(304), Math.round(body.getWidth() * .4f)) : body.getWidth();
        if (params.height != expandedHeight || params.width != panelWidth) {
            params.height = expandedHeight; params.width = panelWidth; sheet.setLayoutParams(params);
        }
        behavior.setPeekHeight(peek);
        behavior.setDraggable(!landscape);
        expand.setVisibility(landscape ? View.GONE : View.VISIBLE);
        sheet.post(() -> {
            if (isDestroyed()) return;
            sheetReady = true; applySheetState(state.getUi().getValue()); syncMapHeight(); performPendingLocate();
        });
    }

    private void syncMapHeight() {
        if (isDestroyed()) return;
        int height = expectedMapHeight(), width = expectedMapWidth();
        ViewGroup.LayoutParams params = map.getLayoutParams();
        if (params.height != height || params.width != width) {
            params.height = height; params.width = width; map.setLayoutParams(params);
        }
    }

    private boolean isLandscape() { return getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE; }
    private int expectedMapHeight() { return Math.max(1, isLandscape() ? body.getHeight() : Math.min(body.getHeight(), sheet.getTop())); }
    private int expectedMapWidth() { return Math.max(1, isLandscape() ? body.getWidth() - sheet.getLayoutParams().width - dp(12) : body.getWidth()); }
    /** Portrait locates once the sheet is collapsed; the landscape panel never covers the map. */
    private boolean locateReady() { return isLandscape() || behavior.getState() == BottomSheetBehavior.STATE_COLLAPSED; }
    private boolean mapBoundsReady() { return map.getHeight() == expectedMapHeight() && map.getWidth() == expectedMapWidth(); }

    private void applySheetState(MapState.Snapshot snapshot) {
        if (!sheetReady || snapshot == null) return;
        boolean wanted = snapshot.expanded || isLandscape();
        if (requestedExpanded == null || requestedExpanded != wanted) {
            requestedExpanded = wanted;
            // Landscape panel is always fully open, so its list scrolls; the stored flag only drives portrait.
            boolean open = snapshot.expanded || isLandscape();
            behavior.setState(open ? BottomSheetBehavior.STATE_EXPANDED : BottomSheetBehavior.STATE_COLLAPSED);
        }
    }

    private void setupActions() {
        map.setOnStoreTapListener(state::tapStore);
        findViewById(R.id.reset_view).setOnClickListener(v -> { state.cancelLocate(); map.resetView(); });
        findViewById(R.id.legend_button).setOnClickListener(v -> { if (data != null) LegendDialog.show(this, data); });
        saved.setOnClickListener(v -> { hideKeyboard(); state.showSaved(); });
        findViewById(R.id.clear_search).setOnClickListener(v -> state.setQuery(""));
        findViewById(R.id.clear_filters).setOnClickListener(v -> state.clearFilters());
        findViewById(R.id.close_sheet).setOnClickListener(v -> state.closeSheet());
        View.OnClickListener toggleSheet = v -> {
            MapState.Snapshot snapshot = state.getUi().getValue();
            if (snapshot != null) { hideKeyboard(); state.setExpanded(!snapshot.expanded); }
        };
        expand.setOnClickListener(toggleSheet); findViewById(R.id.sheet_header).setOnClickListener(toggleSheet);
        favorite.setOnClickListener(v -> {
            MapState.Snapshot snapshot = state.getUi().getValue();
            if (snapshot != null && snapshot.selectedId != null) state.toggleFavorite(snapshot.selectedId);
        });
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!rendering) state.setQuery(s.toString());
            }
            @Override public void afterTextChanged(Editable s) { }
        });
        search.setOnEditorActionListener((view, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEARCH) return false;
            hideKeyboard(); state.setExpanded(true); return true;
        });
    }

    private void buildCategories() {
        ChipGroup group = findViewById(R.id.category_chips); group.removeAllViews(); chips.clear();
        addChip(group, null, getString(R.string.category_all));
        for (MallData.Category category : data.categories.values()) addChip(group, category.id, shortCategory(category.id));
    }

    private void addChip(ChipGroup group, String id, String label) {
        Chip chip = new Chip(this); chip.setId(View.generateViewId()); chip.setTag(id); chip.setText(label);
        chip.setCheckable(true); chip.setCheckedIconVisible(false); chip.setEnsureMinTouchTargetSize(true);
        chip.setChipCornerRadius(dp(10)); chip.setChipStrokeWidth(dp(.5f));
        chip.setTextSize(12);
        int forest = getColor(R.color.forest_green), paper = getColor(R.color.ivory_paper);
        chip.setChipBackgroundColor(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{forest, getColor(R.color.soft_botanical)}));
        chip.setTextColor(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}}, new int[]{paper, forest}));
        chip.setOnClickListener(v -> { hideKeyboard(); state.setCategory(id); });
        group.addView(chip); chips.add(chip);
    }

    private String shortCategory(String id) {
        switch (id) {
            case "FASHION_SPORTS": return getString(R.string.category_fashion);
            case "FOOD_BEVERAGE": return getString(R.string.category_dining);
            case "BEAUTY_WELLNESS": return getString(R.string.category_beauty);
            case "JEWELRY_ACCESSORIES": return getString(R.string.category_jewelry);
            case "HOME_LIFESTYLE": return getString(R.string.category_home);
            case "TECHNOLOGY": return getString(R.string.category_technology);
            case "ENTERTAINMENT": return getString(R.string.category_entertainment);
            default: return getString(R.string.category_services);
        }
    }

    private void render(MapState.Snapshot snapshot) {
        if (data == null) return;
        rendering = true;
        if (!search.getText().toString().equals(snapshot.query)) { search.setText(snapshot.query); search.setSelection(search.length()); }
        rendering = false;
        findViewById(R.id.clear_search).setVisibility(snapshot.query.isEmpty() ? View.INVISIBLE : View.VISIBLE);
        findViewById(R.id.clear_filters).setVisibility(snapshot.filtered ? View.VISIBLE : View.GONE);
        for (Chip chip : chips) chip.setChecked(Objects.equals(chip.getTag(), snapshot.categoryId));
        saved.setText(String.valueOf(snapshot.favoriteIds.size()));
        saved.setContentDescription(getString(R.string.saved_accessibility, snapshot.favoriteIds.size()));
        mapSubtitle.setText(snapshot.filtered ? getString(R.string.result_count, snapshot.results.size(), data.stores.size())
                : getString(R.string.map_subtitle, data.stores.size()));
        map.setPresentation(snapshot.selectedId, snapshot.favoriteIds, snapshot.matchingIds);
        Store selected = data.storesById.get(snapshot.selectedId);
        boolean details = snapshot.mode == MapState.SheetMode.DETAILS && selected != null;
        ImageView logo = findViewById(R.id.sheet_logo);
        android.graphics.Bitmap bitmap = details ? state.getBrandAssets().get(selected.id) : null;
        logo.setImageBitmap(bitmap); logo.setVisibility(bitmap == null ? View.GONE : View.VISIBLE);
        favorite.setVisibility(details ? View.VISIBLE : View.GONE);
        findViewById(R.id.close_sheet).setVisibility((details && (snapshot.expanded || isLandscape())) || snapshot.mode == MapState.SheetMode.SAVED ? View.VISIBLE : View.GONE);
        if (details) {
            summary.setText(selected.name);
            subtitle.setText(getString(R.string.row_meta, data.categories.get(selected.categoryId).name,
                    SheetAdapter.statusText(this, selected)));
            boolean isSaved = snapshot.favoriteIds.contains(selected.id);
            favorite.setImageResource(isSaved ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline);
            favorite.setSelected(isSaved);
            favorite.setContentDescription(getString(isSaved ? R.string.remove_saved_store : R.string.save_store, selected.name));
        } else if (snapshot.mode == MapState.SheetMode.SAVED) {
            summary.setText(R.string.saved_stores); subtitle.setText(getString(R.string.saved_count, snapshot.favoriteIds.size()));
        } else if (snapshot.mode == MapState.SheetMode.RESULTS) {
            summary.setText(getResources().getQuantityString(R.plurals.result_title, snapshot.results.size(), snapshot.results.size())); subtitle.setText(R.string.result_hint);
        } else { summary.setText(R.string.explore_title); subtitle.setText(R.string.explore_subtitle); }
        expand.setRotation(snapshot.expanded ? 180 : 0);
        expand.setContentDescription(getString(snapshot.expanded ? R.string.collapse_panel : R.string.expand_panel));
        if (adapter.submit(snapshot)) list.scrollToPosition(0);
        applySheetState(snapshot); performPendingLocate();
    }

    private void locateStore(String id) {
        hideKeyboard();
        if (state.locateStore(id)) Snackbar.make(root, R.string.filters_cleared_for_locate, Snackbar.LENGTH_SHORT).show();
    }

    private void performPendingLocate() {
        if (isDestroyed()) return;
        MapState.Snapshot snapshot = state.getUi().getValue();
        if (snapshot == null || snapshot.locateTargetId == null || !sheetReady || imeVisible
                || map.getWidth() <= 0 || map.getHeight() <= 0
                || !locateReady() || !mapBoundsReady()) return;
        String id = snapshot.locateTargetId;
        map.post(() -> {
            MapState.Snapshot current = state.getUi().getValue();
            if (!isDestroyed() && current != null && Objects.equals(current.locateTargetId, id) && !imeVisible
                    && locateReady() && mapBoundsReady()) {
                map.locateStore(id); state.consumeLocate(id);
            }
        });
    }

    private void hideKeyboard() {
        root.requestFocus(); WindowCompat.getInsetsController(getWindow(), root).hide(WindowInsetsCompat.Type.ime());
    }
    private int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
