package com.example.florea.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.florea.R;
import com.example.florea.data.BrandAssets;
import com.example.florea.model.MallData;
import com.example.florea.model.Store;
import com.example.florea.state.MapState;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Native recycled list outside Canvas; one adapter serves all sheet modes. */
public final class SheetAdapter extends RecyclerView.Adapter<SheetAdapter.Holder> {
    public interface Actions {
        void locate(String id);
        void toggleFavorite(String id);
        void clearFilters();
        void explore();
    }
    private static final int EMPTY = 0, STORE = 1, DETAILS = 2;
    private final Actions actions;
    private MallData data;
    private BrandAssets artwork;
    private MapState.Snapshot state;
    private List<Store> rows = Collections.emptyList();

    public SheetAdapter(Actions actions) {
        this.actions = actions;
        setStateRestorationPolicy(StateRestorationPolicy.PREVENT_WHEN_EMPTY);
    }
    public void setData(MallData data, BrandAssets artwork) { this.data = data; this.artwork = artwork; }

    public boolean submit(MapState.Snapshot next) {
        boolean modeChanged = state == null || state.mode != next.mode;
        boolean changed = modeChanged || !Objects.equals(state.selectedId, next.selectedId)
                || !state.favoriteIds.equals(next.favoriteIds) || !state.results.equals(next.results);
        state = next;
        rows = state.mode == MapState.SheetMode.SAVED ? state.savedStores
                : state.mode == MapState.SheetMode.RESULTS ? state.results : Collections.emptyList();
        if (changed) notifyDataSetChanged();
        return modeChanged;
    }

    @Override public int getItemCount() { return state == null || data == null ? 0 : Math.max(1, rows.size()); }
    @Override public int getItemViewType(int position) {
        if (state.mode == MapState.SheetMode.DETAILS && state.selectedId != null) return DETAILS;
        return rows.isEmpty() ? EMPTY : STORE;
    }

    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        int layout = type == DETAILS ? R.layout.sheet_details : type == STORE ? R.layout.sheet_store_row : R.layout.sheet_empty;
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(layout, parent, false));
    }

    @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
        Context context = holder.itemView.getContext();
        if (getItemViewType(position) == DETAILS) {
            Store store = data.storesById.get(state.selectedId);
            bindLogo(holder.itemView.findViewById(R.id.detail_logo), store);
            holder.text(R.id.detail_name, store.name);
            holder.text(R.id.detail_meta, context.getString(R.string.detail_meta,
                    data.categories.get(store.categoryId).name, store.id, store.zoneId, statusText(context, store)));
            holder.text(R.id.detail_hours, context.getString(R.string.opening_hours, store.openingHours));
            holder.text(R.id.detail_description, store.description);
            holder.itemView.findViewById(R.id.detail_locate).setOnClickListener(v -> actions.locate(store.id));
        } else if (getItemViewType(position) == STORE) {
            Store store = rows.get(position);
            holder.itemView.setTag(store.id);
            holder.text(R.id.row_name, store.name);
            holder.text(R.id.row_meta, context.getString(R.string.row_meta, store.id,
                    data.categories.get(store.categoryId).name, statusText(context, store)));
            bindLogo(holder.itemView.findViewById(R.id.row_logo), store);
            holder.itemView.setOnClickListener(v -> actions.locate(store.id));
            View locate = holder.itemView.findViewById(R.id.row_locate);
            locate.setContentDescription(context.getString(R.string.locate_store, store.name));
            locate.setOnClickListener(v -> actions.locate(store.id));
            ImageButton remove = holder.itemView.findViewById(R.id.row_remove);
            remove.setVisibility(state.mode == MapState.SheetMode.SAVED ? View.VISIBLE : View.GONE);
            remove.setContentDescription(context.getString(R.string.remove_saved_store, store.name));
            remove.setOnClickListener(v -> actions.toggleFavorite(store.id));
        } else {
            boolean saved = state.mode == MapState.SheetMode.SAVED;
            boolean results = state.mode == MapState.SheetMode.RESULTS;
            holder.text(R.id.empty_title, context.getString(saved ? R.string.saved_empty_title
                    : results ? R.string.no_results : R.string.explore_title));
            holder.text(R.id.empty_body, context.getString(saved ? R.string.saved_empty_body
                    : results ? R.string.no_results_body : R.string.explore_body));
            TextView button = holder.itemView.findViewById(R.id.empty_action);
            button.setText(results ? R.string.clear_all_filters : R.string.explore_map);
            button.setOnClickListener(v -> { if (results) actions.clearFilters(); else actions.explore(); });
        }
    }

    private void bindLogo(ImageView view, Store store) {
        android.graphics.Bitmap logo = artwork == null ? null : artwork.get(store.id);
        // The neighbouring full brand name is always visible, including fallback.
        view.setImageBitmap(logo); view.setVisibility(logo == null ? View.GONE : View.VISIBLE);
    }

    public static String statusText(Context context, Store store) {
        return context.getString(store.status == Store.Status.OPEN ? R.string.status_open
                : store.status == Store.Status.CLOSED ? R.string.status_closed : R.string.status_unavailable);
    }

    static final class Holder extends RecyclerView.ViewHolder {
        Holder(View view) { super(view); }
        void text(int id, CharSequence value) { ((TextView) itemView.findViewById(id)).setText(value); }
    }
}
