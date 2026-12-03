package com.fabri.ministerium;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

final class StudySearchHistory {
    private static final String KEY = "queries";
    private static final int LIMIT = 20;

    static synchronized List<String> read(Context context) {
        List<String> queries = new ArrayList<>();
        try {
            JSONArray saved = new JSONArray(preferences(context).getString(KEY, "[]"));
            for (int index = 0; index < saved.length() && queries.size() < LIMIT; index++) {
                String query = saved.optString(index).trim();
                if (!query.isEmpty()) queries.add(query);
            }
        } catch (JSONException ignored) {
            // Invalid history cannot affect notes or the current search.
        }
        return queries;
    }

    static synchronized void record(Context context, String query) {
        String clean = query.trim();
        if (clean.length() < 2 || clean.length() > 300) return;
        JSONArray values = new JSONArray().put(clean);
        for (String saved : read(context)) {
            if (values.length() == LIMIT) break;
            if (!saved.equalsIgnoreCase(clean)) values.put(saved);
        }
        preferences(context).edit().putString(KEY, values.toString()).apply();
    }

    static synchronized void clear(Context context) {
        preferences(context).edit().remove(KEY).apply();
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences("study_search_history", Context.MODE_PRIVATE);
    }
}
