package com.linkguard.app.database;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {
    public static final String DB_NAME = "linkguard.db";
    public static final int DB_VERSION = 1;

    public static final String TABLE = "analyses";
    public static final String COL_ID = "id";
    public static final String COL_URL = "url";
    public static final String COL_HOST = "host";
    public static final String COL_SCORE = "score";
    public static final String COL_LEVEL = "risk_level";
    public static final String COL_DETAILS = "details";
    public static final String COL_CREATED = "created_at";

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper get(Context c) {
        if (instance == null) instance = new DatabaseHelper(c.getApplicationContext());
        return instance;
    }

    private DatabaseHelper(Context c) { super(c, DB_NAME, null, DB_VERSION); }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_URL + " TEXT NOT NULL, "
                + COL_HOST + " TEXT, "
                + COL_SCORE + " INTEGER NOT NULL, "
                + COL_LEVEL + " TEXT NOT NULL, "
                + COL_DETAILS + " TEXT NOT NULL, "
                + COL_CREATED + " INTEGER NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }
}
