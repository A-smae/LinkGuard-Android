package com.linkguard.app.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.google.gson.Gson;
import com.linkguard.app.model.AnalysisResult;
import com.linkguard.app.model.HistoryItem;

import java.util.ArrayList;
import java.util.List;

/** Opérations SQLite de l'historique. À appeler depuis un thread d'arrière-plan. */
public final class HistoryRepository {
    private static final Gson GSON = new Gson();

    private HistoryRepository() { }

    public static long insert(Context c, AnalysisResult r) {
        SQLiteDatabase db = DatabaseHelper.get(c).getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put(DatabaseHelper.COL_URL, r.normalizedUrl);
        v.put(DatabaseHelper.COL_HOST, r.host);
        v.put(DatabaseHelper.COL_SCORE, r.score);
        v.put(DatabaseHelper.COL_LEVEL, r.riskLevel);
        v.put(DatabaseHelper.COL_DETAILS, GSON.toJson(r));
        v.put(DatabaseHelper.COL_CREATED, r.createdAt);
        return db.insert(DatabaseHelper.TABLE, null, v);
    }

    public static List<HistoryItem> getAll(Context c) {
        List<HistoryItem> list = new ArrayList<>();
        SQLiteDatabase db = DatabaseHelper.get(c).getReadableDatabase();
        Cursor cur = db.query(DatabaseHelper.TABLE,
                new String[]{DatabaseHelper.COL_ID, DatabaseHelper.COL_URL, DatabaseHelper.COL_HOST,
                        DatabaseHelper.COL_SCORE, DatabaseHelper.COL_LEVEL, DatabaseHelper.COL_CREATED},
                null, null, null, null, DatabaseHelper.COL_CREATED + " DESC");
        try {
            while (cur.moveToNext()) {
                HistoryItem h = new HistoryItem();
                h.id = cur.getLong(0);
                h.url = cur.getString(1);
                h.host = cur.getString(2);
                h.score = cur.getInt(3);
                h.riskLevel = cur.getString(4);
                h.createdAt = cur.getLong(5);
                list.add(h);
            }
        } finally {
            cur.close();
        }
        return list;
    }

    /** Retourne l'analyse complète, ou null si introuvable / illisible. */
    public static AnalysisResult getById(Context c, long id) {
        SQLiteDatabase db = DatabaseHelper.get(c).getReadableDatabase();
        Cursor cur = db.query(DatabaseHelper.TABLE, new String[]{DatabaseHelper.COL_DETAILS},
                DatabaseHelper.COL_ID + " = ?", new String[]{String.valueOf(id)}, null, null, null);
        try {
            if (!cur.moveToFirst()) return null;
            AnalysisResult r = GSON.fromJson(cur.getString(0), AnalysisResult.class);
            if (r != null) r.id = id;
            return r;
        } catch (RuntimeException e) {
            return null;
        } finally {
            cur.close();
        }
    }

    public static void delete(Context c, long id) {
        DatabaseHelper.get(c).getWritableDatabase().delete(DatabaseHelper.TABLE,
                DatabaseHelper.COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    public static void deleteAll(Context c) {
        DatabaseHelper.get(c).getWritableDatabase().delete(DatabaseHelper.TABLE, null, null);
    }
}
