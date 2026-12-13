package arpa.homelab.pathblock;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.net.Uri;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

final class VisitStore extends SQLiteOpenHelper {
    static final String DOMAINS = "suggest_domains";
    static final String PATHS = "suggest_paths";
    private static final String GENERATION = "suggest_generation";
    private static final int RETENTION_DAYS = 7;
    private static VisitStore instance;

    record Result(String site, String path, long visits, int days) {
        String label() { return site + path; }
        String ruleInput() { return site + Uri.encode(path, "/"); }
    }

    static VisitStore get(Context context) {
        if (instance == null) instance = new VisitStore(context.getApplicationContext());
        return instance;
    }

    private VisitStore(Context context) {
        super(context, "visit-suggestions.db", null, 1);
    }

    @Override public void onConfigure(SQLiteDatabase db) {
        try (Cursor result = db.rawQuery("PRAGMA secure_delete=ON", null)) {
            result.moveToFirst();
        }
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE visits (site TEXT NOT NULL, path TEXT NOT NULL, "
                + "day INTEGER NOT NULL, visits INTEGER NOT NULL, PRIMARY KEY(site,path,day))");
        db.execSQL("CREATE TABLE dismissed (site TEXT NOT NULL, path TEXT NOT NULL, "
                + "day INTEGER NOT NULL, PRIMARY KEY(site,path))");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        throw new IllegalStateException("Unexpected visit database upgrade");
    }

    static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences("visit_suggestions", Context.MODE_PRIVATE);
    }

    static boolean enabled(Context context, String setting) {
        return preferences(context).getBoolean(setting, false);
    }

    static long generation(Context context) {
        return preferences(context).getLong(GENERATION, 0);
    }

    void setEnabled(Context context, String setting, boolean enabled) {
        if (!enabled) {
            if (DOMAINS.equals(setting)) {
                clear(context);
            } else {
                SQLiteDatabase db = getWritableDatabase();
                db.delete("visits", "path <> ''", null);
                db.delete("dismissed", "path <> ''", null);
            }
        }
        SharedPreferences prefs = preferences(context);
        SharedPreferences.Editor editor = prefs.edit().putBoolean(setting, enabled)
                .putLong(GENERATION, generation(context) + 1);
        if (DOMAINS.equals(setting) && !enabled) editor.putBoolean(PATHS, false);
        editor.apply();
    }

    void clear(Context context) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("visits", null, null);
            db.delete("dismissed", null, null);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        preferences(context).edit().putLong(GENERATION, generation(context) + 1).apply();
    }

    void record(Rule.Address address, boolean paths, long day) {
        String site = new Rule.Address(address.host(), address.port(), "/").label();
        site = site.substring(0, site.length() - 1);
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            expire(db, day);
            increment(db, site, "", day);
            if (paths) increment(db, site, address.path(), day);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private void increment(SQLiteDatabase db, String site, String path, long day) {
        db.execSQL("INSERT INTO visits (site,path,day,visits) VALUES (?,?,?,1) "
                + "ON CONFLICT(site,path,day) DO UPDATE SET visits=visits+1",
                new Object[]{site, path, day});
    }

    List<Result> ranked(boolean paths, String site, long day) {
        SQLiteDatabase db = getWritableDatabase();
        expire(db, day);
        String pathFilter = paths ? "v.path <> ''" : "v.path = ''";
        String siteFilter = site == null ? "" : " AND v.site = ?";
        List<Result> results = new ArrayList<>();
        try (Cursor cursor = db.rawQuery("SELECT v.site,v.path,SUM(v.visits),COUNT(*) "
                + "FROM visits v WHERE " + pathFilter + siteFilter
                + " AND NOT EXISTS (SELECT 1 FROM dismissed d WHERE d.site=v.site AND d.path=v.path)"
                + " GROUP BY v.site,v.path ORDER BY SUM(v.visits) DESC,COUNT(*) DESC,v.site,v.path",
                site == null ? null : new String[]{site})) {
            while (cursor.moveToNext()) {
                results.add(new Result(cursor.getString(0), cursor.getString(1),
                        cursor.getLong(2), cursor.getInt(3)));
            }
        }
        return results;
    }

    void dismiss(Result result, long day) {
        ContentValues values = new ContentValues();
        values.put("site", result.site());
        values.put("path", result.path());
        values.put("day", day);
        getWritableDatabase().replaceOrThrow("dismissed", null, values);
    }

    static long today() { return LocalDate.now().toEpochDay(); }

    private void expire(SQLiteDatabase db, long day) {
        String[] cutoff = {Long.toString(day - RETENTION_DAYS + 1), Long.toString(day)};
        db.delete("visits", "day < ? OR day > ?", cutoff);
        db.delete("dismissed", "day < ? OR day > ?", cutoff);
    }
}
