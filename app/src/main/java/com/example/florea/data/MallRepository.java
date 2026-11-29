package com.example.florea.data;

import android.content.res.AssetManager;
import com.example.florea.model.MallData;
import com.example.florea.model.MapShape;
import com.example.florea.model.Store;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/** Parses fixed local assets once; nothing here depends on Canvas or View. */
public final class MallRepository {
    public MallData load(AssetManager assets) throws IOException, JSONException {
        JSONObject layout = read(assets, "mall_layout.json");
        if (layout.getInt("schemaVersion") != 1) throw new JSONException("Unsupported schema");
        LinkedHashMap<String, MallData.Category> categories = new LinkedHashMap<>();
        JSONArray categoryArray = layout.getJSONArray("categories");
        for (int i = 0; i < categoryArray.length(); i++) {
            JSONObject c = categoryArray.getJSONObject(i);
            String id = c.getString("id");
            categories.put(id, new MallData.Category(id, c.getString("name"), c.getString("color")));
        }
        ArrayList<Store> stores = new ArrayList<>();
        JSONArray storeArray = read(assets, "stores.json").getJSONArray("stores");
        if (storeArray.length() != 180) throw new JSONException("Expected 180 stores");
        for (int i = 0; i < storeArray.length(); i++) {
            JSONObject s = storeArray.getJSONObject(i);
            JSONArray label = s.getJSONArray("labelPoint");
            stores.add(new Store(s.getString("id"), s.getString("name"), s.getString("category"),
                    s.getString("zoneId"), s.getString("kind"), s.getString("openingHours"),
                    s.getString("description"), Store.Status.valueOf(s.getString("status")),
                    shape(s.getJSONObject("geometry")), label.getDouble(0), label.getDouble(1),
                    s.getDouble("labelRadius"), s.getJSONArray("statusPoint").getDouble(0),
                    s.getJSONArray("statusPoint").getDouble(1)));
        }
        ArrayList<MallData.Label> zones = new ArrayList<>();
        JSONArray zoneArray = read(assets, "zones.json").getJSONArray("zones");
        for (int i = 0; i < zoneArray.length(); i++) {
            JSONObject z = zoneArray.getJSONObject(i);
            JSONArray point = z.getJSONArray("labelPoint");
            zones.add(new MallData.Label(z.getString("name"), point.getDouble(0), point.getDouble(1)));
        }
        ArrayList<MallData.Facility> facilities = new ArrayList<>();
        JSONArray facilityArray = read(assets, "facilities.json").getJSONArray("facilities");
        for (int i = 0; i < facilityArray.length(); i++) {
            JSONObject f = facilityArray.getJSONObject(i);
            JSONArray point = f.getJSONArray("position");
            facilities.add(new MallData.Facility(f.getString("type"), f.getString("name"),
                    point.getDouble(0), point.getDouble(1)));
        }
        ArrayList<MallData.Decoration> decorations = new ArrayList<>();
        JSONArray decorationArray = layout.getJSONArray("decorations");
        for (int i = 0; i < decorationArray.length(); i++) {
            JSONObject d = decorationArray.getJSONObject(i);
            JSONArray point = d.getJSONArray("position");
            decorations.add(new MallData.Decoration(d.getString("type"), point.getDouble(0),
                    point.getDouble(1), d.optDouble("radius", 0),
                    d.has("geometry") ? shape(d.getJSONObject("geometry")) : null));
        }
        return new MallData(shape(layout.getJSONObject("outline")), shapes(layout.getJSONArray("walkways")),
                shapes(layout.getJSONArray("gardens")), stores, categories, zones, facilities, decorations);
    }

    private List<MapShape> shapes(JSONArray array) throws JSONException {
        ArrayList<MapShape> result = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) result.add(shape(array.getJSONObject(i).getJSONObject("geometry")));
        return result;
    }

    private MapShape shape(JSONObject value) throws JSONException {
        if ("rectangle".equals(value.getString("type"))) {
            return MapShape.rectangle(value.getDouble("x"), value.getDouble("y"),
                    value.getDouble("width"), value.getDouble("height"));
        }
        if (!"polygon".equals(value.getString("type"))) throw new JSONException("Unknown geometry");
        JSONArray vertices = value.getJSONArray("vertices");
        double[] points = new double[vertices.length() * 2];
        for (int i = 0; i < vertices.length(); i++) {
            JSONArray point = vertices.getJSONArray(i);
            points[i * 2] = point.getDouble(0); points[i * 2 + 1] = point.getDouble(1);
        }
        return MapShape.polygon(points);
    }

    private JSONObject read(AssetManager assets, String name) throws IOException, JSONException {
        try (InputStream stream = assets.open("data/" + name);
             ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = stream.read(buffer)) != -1) bytes.write(buffer, 0, count);
            return new JSONObject(new String(bytes.toByteArray(), StandardCharsets.UTF_8));
        }
    }
}
