package com.example.florea.state;

import android.app.Application;
import android.util.Log;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.example.florea.data.MallRepository;
import com.example.florea.map.Viewport;
import com.example.florea.model.MallData;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Phase 2 state: fixed scene + one selection + numeric viewport, retained on rotation. */
public final class MapViewModel extends AndroidViewModel {
    private final MutableLiveData<MallData> data = new MutableLiveData<>();
    private final MutableLiveData<String> selectedId = new MutableLiveData<>(null);
    private final MutableLiveData<Boolean> loadFailed = new MutableLiveData<>(false);
    private final ExecutorService loader = Executors.newSingleThreadExecutor();
    private Viewport viewport;

    public MapViewModel(Application application) {
        super(application);
        loader.execute(() -> {
            try { data.postValue(new MallRepository().load(application.getAssets())); }
            catch (Exception error) {
                Log.e("Florea", "Cannot load local map assets", error);
                loadFailed.postValue(true);
            }
        });
    }

    public LiveData<MallData> getData() { return data; }
    public LiveData<String> getSelectedId() { return selectedId; }
    public LiveData<Boolean> getLoadFailed() { return loadFailed; }

    public Viewport getViewport(MallData scene) {
        if (viewport == null) viewport = new Viewport(scene.outline.left, scene.outline.top,
                scene.outline.right, scene.outline.bottom);
        return viewport;
    }

    public void tapStore(String id) {
        MallData scene = data.getValue();
        if (scene == null || (id != null && !scene.storesById.containsKey(id))) return;
        selectedId.setValue(Objects.equals(id, selectedId.getValue()) ? null : id);
    }

    @Override protected void onCleared() { loader.shutdownNow(); }
}
