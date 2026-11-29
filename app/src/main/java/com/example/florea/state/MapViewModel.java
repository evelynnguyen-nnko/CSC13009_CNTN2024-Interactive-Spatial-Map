package com.example.florea.state;

import android.app.Application;
import android.util.Log;
import android.os.Handler;
import android.os.Looper;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.example.florea.data.MallRepository;
import com.example.florea.data.BrandAssets;
import com.example.florea.map.Viewport;
import com.example.florea.model.MallData;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** One retained source for data, actions, UI snapshot and the numeric camera. */
public final class MapViewModel extends AndroidViewModel {
    private final MutableLiveData<MallData> data = new MutableLiveData<>();
    private final MutableLiveData<MapState.Snapshot> ui = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loadFailed = new MutableLiveData<>(false);
    private final ExecutorService loader = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private MapState actions;
    private Viewport viewport;
    private BrandAssets brandAssets;

    public MapViewModel(Application application) {
        super(application);
        loader.execute(() -> {
            try {
                MallData scene = new MallRepository().load(application.getAssets());
                BrandAssets artwork = BrandAssets.load(application.getAssets());
                MapState model = new MapState(scene);
                main.post(() -> { brandAssets = artwork; actions = model; data.setValue(scene); publish(); });
            }
            catch (Exception error) {
                Log.e("Florea", "Cannot load local map assets", error);
                loadFailed.postValue(true);
            }
        });
    }

    public LiveData<MallData> getData() { return data; }
    public LiveData<MapState.Snapshot> getUi() { return ui; }
    public LiveData<Boolean> getLoadFailed() { return loadFailed; }
    public BrandAssets getBrandAssets() { return brandAssets; }

    public Viewport getViewport(MallData scene) {
        if (viewport == null) viewport = new Viewport(scene.outline.left, scene.outline.top,
                scene.outline.right, scene.outline.bottom);
        return viewport;
    }

    public void tapStore(String id) {
        if (actions != null) { actions.tapStore(id); publish(); }
    }
    public void setQuery(String query) { if (actions != null && actions.setQuery(query)) publish(); }
    public void setCategory(String id) { if (actions != null && actions.setCategory(id)) publish(); }
    public void clearFilters() { if (actions != null && actions.clearFilters()) publish(); }
    public void toggleFavorite(String id) { if (actions != null) { actions.toggleFavorite(id); publish(); } }
    public void showSaved() { if (actions != null) { actions.showSaved(); publish(); } }
    public void closeSheet() { if (actions != null) { actions.closeSheet(); publish(); } }
    public void setExpanded(boolean expanded) { if (actions != null && actions.setExpanded(expanded)) publish(); }
    public boolean locateStore(String id) {
        if (actions == null) return false;
        boolean cleared = actions.locateStore(id); publish(); return cleared;
    }
    public void consumeLocate(String id) { if (actions != null && actions.consumeLocate(id)) publish(); }
    public void cancelLocate() { if (actions != null && actions.cancelLocate()) publish(); }
    private void publish() { ui.setValue(actions.snapshot()); }
    @Override protected void onCleared() { main.removeCallbacksAndMessages(null); loader.shutdownNow(); }
}
