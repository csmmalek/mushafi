package com.csm.mushafi.prayer;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** الدول والمدن (assets/cities.json) لاختيار الموقع بالاسم بدل الإحداثيات. */
public final class CityList {
    public static final class City {
        public final String name;
        public final double lat;
        public final double lon;

        City(String name, double lat, double lon) {
            this.name = name;
            this.lat = lat;
            this.lon = lon;
        }
    }

    public static final class Country {
        public final String name;
        public final List<City> cities = new ArrayList<>();

        Country(String name) {
            this.name = name;
        }
    }

    private CityList() {
    }

    public static List<Country> load(Context context) {
        try (InputStream in = context.getAssets().open("cities.json")) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                bos.write(buf, 0, n);
            }
            return parse(new String(bos.toByteArray(), StandardCharsets.UTF_8));
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    static List<Country> parse(String json) throws Exception {
        List<Country> out = new ArrayList<>();
        JSONArray arr = new JSONObject(json).getJSONArray("countries");
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.getJSONObject(i);
            Country c = new Country(o.getString("n"));
            JSONArray cs = o.getJSONArray("c");
            for (int j = 0; j < cs.length(); j++) {
                JSONArray r = cs.getJSONArray(j);
                double lat = r.getDouble(1);
                double lon = r.getDouble(2);
                if (Math.abs(lat) <= 66 && Math.abs(lon) <= 180) {
                    c.cities.add(new City(r.getString(0), lat, lon));
                }
            }
            if (!c.cities.isEmpty()) {
                out.add(c);
            }
        }
        return out;
    }
}
