package com.example.florea;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowCompat;
import androidx.lifecycle.ViewModelProvider;
import com.example.florea.map.MallMapView;
import com.example.florea.model.MallData;
import com.example.florea.model.Store;
import com.example.florea.state.MapViewModel;

public class MainActivity extends AppCompatActivity {
    private MallMapView map;
    private TextView summary;
    private MapViewModel state;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        View root = findViewById(R.id.main);
        int left = root.getPaddingLeft(), top = root.getPaddingTop();
        int right = root.getPaddingRight(), bottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(left + bars.left, top + bars.top, right + bars.right, bottom + bars.bottom);
            return insets;
        });
        WindowCompat.getInsetsController(getWindow(), root).setAppearanceLightStatusBars(true);
        WindowCompat.getInsetsController(getWindow(), root).setAppearanceLightNavigationBars(true);
        map = findViewById(R.id.mall_map);
        summary = findViewById(R.id.selection_summary);
        TextView subtitle = findViewById(R.id.map_subtitle);
        Button reset = findViewById(R.id.reset_view);
        state = new ViewModelProvider(this).get(MapViewModel.class);
        map.setOnStoreTapListener(state::tapStore);
        reset.setOnClickListener(view -> map.resetView());
        state.getData().observe(this, scene -> {
            map.setScene(scene, state.getViewport(scene));
            reset.setEnabled(true);
            subtitle.setText(getString(R.string.map_subtitle, scene.stores.size()));
            updateSelection(state.getSelectedId().getValue());
        });
        state.getSelectedId().observe(this, this::updateSelection);
        state.getLoadFailed().observe(this, failed -> {
            if (Boolean.TRUE.equals(failed)) summary.setText(R.string.map_load_error);
        });
    }

    private void updateSelection(String id) {
        map.setSelectedId(id);
        MallData scene = state.getData().getValue();
        Store store = scene == null ? null : scene.storesById.get(id);
        if (store == null) { summary.setText(R.string.map_hint); return; }
        int statusText = store.status == Store.Status.OPEN ? R.string.status_open
                : store.status == Store.Status.CLOSED ? R.string.status_closed : R.string.status_unavailable;
        summary.setText(getString(R.string.selection_summary, store.name, store.id,
                scene.categories.get(store.categoryId).name, getString(statusText)));
    }
}
