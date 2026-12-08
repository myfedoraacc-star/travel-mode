package com.myfedoraacc.travelmode;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Keeps cards and notes in two small JSON files inside the app's private storage. */
final class Store {
    private static final String TAG = "TravelStore";
    private static Store instance;

    final List<Card> cards = new ArrayList<>();
    final List<Note> notes = new ArrayList<>();
    private final File cardsFile;
    private final File notesFile;

    static synchronized Store get(Context c) {
        if (instance == null) instance = new Store(c.getApplicationContext());
        return instance;
    }

    private Store(Context c) {
        cardsFile = new File(c.getFilesDir(), "cards.json");
        notesFile = new File(c.getFilesDir(), "notes.json");
        loadCards();
        loadNotes();
    }

    // ---------- cards ----------

    Card addCard(String front, String back) {
        Card k = new Card();
        k.id = UUID.randomUUID().toString();
        k.front = front;
        k.back = back;
        k.due = System.currentTimeMillis();
        cards.add(k);
        saveCards();
        return k;
    }

    void deleteCard(Card k) {
        cards.remove(k);
        saveCards();
    }

    int dueCount(long now) {
        int n = 0;
        for (Card k : cards) if (k.due <= now) n++;
        return n;
    }

    void saveCards() {
        try {
            JSONArray arr = new JSONArray();
            for (Card k : cards) {
                JSONObject o = new JSONObject();
                o.put("id", k.id);
                o.put("front", k.front);
                o.put("back", k.back);
                o.put("ease", k.ease);
                o.put("interval", k.interval);
                o.put("reps", k.reps);
                o.put("due", k.due);
                arr.put(o);
            }
            write(cardsFile, arr.toString());
        } catch (Exception e) {
            Log.e(TAG, "saveCards", e);
        }
    }

    private void loadCards() {
        try {
            JSONArray arr = read(cardsFile);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Card k = new Card();
                k.id = o.optString("id", UUID.randomUUID().toString());
                k.front = o.optString("front");
                k.back = o.optString("back");
                k.ease = o.optDouble("ease", 2.5);
                k.interval = o.optDouble("interval", 0);
                k.reps = o.optInt("reps", 0);
                k.due = o.optLong("due", 0);
                cards.add(k);
            }
        } catch (Exception e) {
            Log.e(TAG, "loadCards", e);
        }
    }

    // ---------- notes ----------

    Note addNote(String title, String body) {
        Note n = new Note();
        n.id = UUID.randomUUID().toString();
        n.title = title;
        n.body = body;
        n.updated = System.currentTimeMillis();
        notes.add(n);
        saveNotes();
        return n;
    }

    void deleteNote(Note n) {
        notes.remove(n);
        saveNotes();
    }

    void saveNotes() {
        try {
            JSONArray arr = new JSONArray();
            for (Note n : notes) {
                JSONObject o = new JSONObject();
                o.put("id", n.id);
                o.put("title", n.title);
                o.put("body", n.body);
                o.put("updated", n.updated);
                arr.put(o);
            }
            write(notesFile, arr.toString());
        } catch (Exception e) {
            Log.e(TAG, "saveNotes", e);
        }
    }

    private void loadNotes() {
        try {
            JSONArray arr = read(notesFile);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Note n = new Note();
                n.id = o.optString("id", UUID.randomUUID().toString());
                n.title = o.optString("title");
                n.body = o.optString("body");
                n.updated = o.optLong("updated", 0);
                notes.add(n);
            }
        } catch (Exception e) {
            Log.e(TAG, "loadNotes", e);
        }
    }

    // ---------- file helpers ----------

    private static JSONArray read(File f) throws Exception {
        if (!f.exists()) return new JSONArray();
        String s = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        if (s.trim().isEmpty()) return new JSONArray();
        return new JSONArray(s);
    }

    /** Write to a temp file, then rename, so a crash never leaves a half-written file. */
    private static void write(File f, String data) throws Exception {
        File tmp = new File(f.getParentFile(), f.getName() + ".tmp");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            out.write(data.getBytes(StandardCharsets.UTF_8));
            out.getFD().sync();
        }
        if (!tmp.renameTo(f)) {
            Files.write(f.toPath(), data.getBytes(StandardCharsets.UTF_8));
            //noinspection ResultOfMethodCallIgnored
            tmp.delete();
        }
    }
}
