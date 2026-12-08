package com.myfedoraacc.travelmode;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Insets;
import android.os.Build;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** The black Travel Mode environment: Flashcards, Notes, motion cues and the X to leave. */
public class TravelActivity extends Activity {

    private static final float[] SENS = {0.6f, 1f, 1.6f};
    private static final String[] SENS_LABEL = {"Low", "Normal", "High"};

    private Store store;
    private SharedPreferences prefs;

    private LinearLayout column;
    private FrameLayout content;
    private TextView titleView;
    private TextView backButton;
    private MotionCueView cues;

    private Runnable onBack;   // null on the home screen
    private Runnable onLeave;  // saves the current screen (notes editor)
    private boolean resumed;

    private final List<Card> queue = new ArrayList<>();

    // ------------------------------------------------------------------ lifecycle

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = Store.get(this);
        prefs = getSharedPreferences("travel", MODE_PRIVATE);

        Window w = getWindow();
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams a = w.getAttributes();
            a.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            w.setAttributes(a);
        }
        if (Build.VERSION.SDK_INT >= 30) w.setDecorFitsSystemWindows(false);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Ui.BG);

        column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        root.addView(column, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        column.addView(buildTopBar(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        content = new FrameLayout(this);
        column.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        cues = new MotionCueView(this);
        cues.setVisibility(View.GONE);
        root.addView(cues, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        root.setOnApplyWindowInsetsListener(this::applyInsets);
        setContentView(root);
        hideSystemBars();
        showHome();
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        hideSystemBars();
        applyCueSettings();
    }

    @Override
    protected void onPause() {
        if (onLeave != null) onLeave.run();
        resumed = false;
        cues.stop();
        super.onPause();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemBars();
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        // Back moves up inside Travel Mode; only the X leaves it.
        if (onBack != null) onBack.run();
    }

    private void exitTravelMode() {
        if (onLeave != null) onLeave.run();
        onLeave = null;
        hideKeyboard();
        cues.stop();
        finishAndRemoveTask();
    }

    // ------------------------------------------------------------------ window

    @SuppressWarnings("deprecation")
    private void hideSystemBars() {
        Window w = getWindow();
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = w.getInsetsController();
            if (c != null) {
                c.hide(WindowInsets.Type.systemBars());
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
    }

    @SuppressWarnings("deprecation")
    private WindowInsets applyInsets(View v, WindowInsets in) {
        int l, t, r, b;
        if (Build.VERSION.SDK_INT >= 30) {
            Insets bars = in.getInsetsIgnoringVisibility(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            Insets ime = in.getInsets(WindowInsets.Type.ime());
            l = bars.left;
            t = bars.top;
            r = bars.right;
            b = Math.max(bars.bottom, ime.bottom);
        } else {
            l = in.getSystemWindowInsetLeft();
            t = in.getSystemWindowInsetTop();
            r = in.getSystemWindowInsetRight();
            b = in.getSystemWindowInsetBottom();
        }
        column.setPadding(l, t, r, b);
        return in;
    }

    private void hideKeyboard() {
        View f = getCurrentFocus();
        if (f != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(f.getWindowToken(), 0);
            f.clearFocus();
        }
    }

    private void showKeyboard(EditText e) {
        e.requestFocus();
        e.postDelayed(() -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(e, InputMethodManager.SHOW_IMPLICIT);
        }, 150);
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    private void confirm(String title, String message, String yes, Runnable action) {
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(yes, (d, which) -> action.run())
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ------------------------------------------------------------------ frame

    private View buildTopBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        int side = Ui.dp(this, Ui.SIDE_DP - 6);
        bar.setPadding(side, Ui.dp(this, 10), side, Ui.dp(this, 10));

        int size = Ui.dp(this, 46);
        backButton = Ui.circle(this, "‹", "Back");
        backButton.setTextSize(28);
        backButton.setPadding(0, 0, 0, Ui.dp(this, 4));
        backButton.setOnClickListener(v -> {
            if (onBack != null) onBack.run();
        });
        bar.addView(backButton, new LinearLayout.LayoutParams(size, size));

        titleView = Ui.text(this, "Travel Mode", 22, Ui.TEXT, true);
        titleView.setSingleLine(true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(this, 12);
        tlp.rightMargin = Ui.dp(this, 12);
        bar.addView(titleView, tlp);

        TextView close = Ui.circle(this, "✕", "Exit Travel Mode");
        close.setOnClickListener(v -> exitTravelMode());
        bar.addView(close, new LinearLayout.LayoutParams(size, size));
        return bar;
    }

    /** Swap in a new screen. {@code back} = where Back goes (null = home, Back does nothing). */
    private void setScreen(String title, View view, Runnable back) {
        if (onLeave != null) onLeave.run();
        onLeave = null;
        hideKeyboard();
        titleView.setText(title);
        backButton.setVisibility(back == null ? View.INVISIBLE : View.VISIBLE);
        onBack = back;
        content.removeAllViews();
        content.addView(view, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    // ------------------------------------------------------------------ motion cues

    private boolean cuesOn() {
        return prefs.getBoolean("cues", true);
    }

    private int sensIndex() {
        int i = prefs.getInt("sens", 1);
        return (i < 0 || i >= SENS.length) ? 1 : i;
    }

    private void applyCueSettings() {
        cues.setSensitivity(SENS[sensIndex()]);
        if (cuesOn() && resumed) cues.start();
        else cues.stop();
    }

    // ------------------------------------------------------------------ home

    private void showHome() {
        LinearLayout page = Ui.page(this);
        long now = System.currentTimeMillis();

        page.addView(Ui.text(this, "Flashcards and notes, nothing else. Tap ✕ when you arrive.",
                15, Ui.DIM, false));

        LinearLayout cards = tile("Flashcards",
                store.dueCount(now) + " due · " + store.cards.size() + " cards");
        cards.setOnClickListener(v -> showFlashcards());
        page.addView(cards, Ui.topMargin(this, 20));

        LinearLayout notes = tile("Notes", store.notes.size() + (store.notes.size() == 1 ? " note" : " notes"));
        notes.setOnClickListener(v -> showNotes());
        page.addView(notes, Ui.topMargin(this, 12));

        page.addView(Ui.text(this, "MOTION CUES", 13, Ui.DIM, true), Ui.topMargin(this, 32));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button toggle = Ui.button(this, cueLabel(), cuesOn() ? Ui.ACCENT_BG : Ui.CARD2);
        Button sens = Ui.button(this, "Strength: " + SENS_LABEL[sensIndex()], Ui.CARD2);
        toggle.setOnClickListener(v -> {
            prefs.edit().putBoolean("cues", !cuesOn()).apply();
            toggle.setText(cueLabel());
            toggle.setBackground(Ui.pressable(this, cuesOn() ? Ui.ACCENT_BG : Ui.CARD2, 14));
            applyCueSettings();
        });
        sens.setOnClickListener(v -> {
            int next = (sensIndex() + 1) % SENS.length;
            prefs.edit().putInt("sens", next).apply();
            sens.setText("Strength: " + SENS_LABEL[next]);
            applyCueSettings();
        });
        row.addView(toggle, Ui.weighted(this, 0, 6));
        row.addView(sens, Ui.weighted(this, 6, 0));
        page.addView(row, Ui.topMargin(this, 10));

        page.addView(Ui.text(this,
                "The dots on the screen edges slide with the vehicle's movement, so what you see "
                        + "matches what your body feels. This helps prevent car sickness while you read.",
                13, Ui.DIM, false), Ui.topMargin(this, 10));

        setScreen("Travel Mode", Ui.scroll(this, page), null);
    }

    private String cueLabel() {
        return cuesOn() ? "Cues: On" : "Cues: Off";
    }

    private LinearLayout tile(String title, String sub) {
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setBackground(Ui.pressable(this, Ui.CARD, 18));
        t.setPadding(Ui.dp(this, 22), Ui.dp(this, 26), Ui.dp(this, 22), Ui.dp(this, 26));
        t.setClickable(true);
        t.setFocusable(true);
        t.addView(Ui.text(this, title, 26, Ui.TEXT, true));
        t.addView(Ui.text(this, sub, 15, Ui.ACCENT, false), Ui.topMargin(this, 6));
        return t;
    }

    // ------------------------------------------------------------------ flashcards

    private void showFlashcards() {
        LinearLayout page = Ui.page(this);
        long now = System.currentTimeMillis();
        int due = store.dueCount(now);

        page.addView(Ui.text(this, due + " due now · " + store.cards.size() + " total",
                15, Ui.DIM, false));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button review = Ui.button(this, "Review (" + due + ")", due > 0 ? Ui.ACCENT_BG : Ui.CARD2);
        review.setOnClickListener(v -> startReview());
        Button add = Ui.button(this, "+ Add card", Ui.CARD2);
        add.setOnClickListener(v -> showCardEditor(null));
        row.addView(review, Ui.weighted(this, 0, 6));
        row.addView(add, Ui.weighted(this, 6, 0));
        page.addView(row, Ui.topMargin(this, 14));

        if (store.cards.isEmpty()) {
            page.addView(Ui.text(this, "No cards yet. Add a question on the front and the answer on the back.",
                    15, Ui.DIM, false), Ui.topMargin(this, 24));
        } else {
            page.addView(Ui.text(this, "Tap a card to edit · hold to delete", 13, Ui.DIM, false),
                    Ui.topMargin(this, 22));
            List<Card> sorted = new ArrayList<>(store.cards);
            sorted.sort((a, b) -> Long.compare(a.due, b.due));
            for (Card c : sorted) {
                String when = c.due <= now ? "Due now"
                        : "Due in " + Card.label((c.due - now) / (double) Card.DAY_MS);
                LinearLayout item = Ui.item(this, c.front, c.back, when);
                item.setOnClickListener(v -> showCardEditor(c));
                item.setOnLongClickListener(v -> {
                    confirm("Delete card?", c.front, "Delete", () -> {
                        store.deleteCard(c);
                        showFlashcards();
                    });
                    return true;
                });
                page.addView(item, Ui.topMargin(this, 10));
            }
        }
        setScreen("Flashcards", Ui.scroll(this, page), this::showHome);
    }

    private void showCardEditor(Card existing) {
        LinearLayout page = Ui.page(this);

        page.addView(Ui.text(this, "Front (question)", 14, Ui.DIM, true));
        EditText front = Ui.input(this, "e.g. Capital of Japan?", true);
        front.setMinLines(3);
        page.addView(front, Ui.topMargin(this, 6));

        page.addView(Ui.text(this, "Back (answer)", 14, Ui.DIM, true), Ui.topMargin(this, 16));
        EditText back = Ui.input(this, "e.g. Tokyo", true);
        back.setMinLines(3);
        page.addView(back, Ui.topMargin(this, 6));

        if (existing != null) {
            front.setText(existing.front);
            back.setText(existing.back);
        }

        Button save = Ui.button(this, existing == null ? "Save card" : "Save changes", Ui.ACCENT_BG);
        save.setOnClickListener(v -> {
            String f = front.getText().toString().trim();
            String b = back.getText().toString().trim();
            if (f.isEmpty() || b.isEmpty()) {
                toast("Fill in both sides");
                return;
            }
            if (existing == null) {
                store.addCard(f, b);
                toast("Card added");
                front.setText("");
                back.setText("");
                front.requestFocus();
            } else {
                existing.front = f;
                existing.back = b;
                store.saveCards();
                showFlashcards();
            }
        });
        page.addView(save, Ui.topMargin(this, 20));

        if (existing != null) {
            Button del = Ui.button(this, "Delete card", Ui.DANGER_BG);
            del.setOnClickListener(v -> confirm("Delete card?", existing.front, "Delete", () -> {
                store.deleteCard(existing);
                showFlashcards();
            }));
            page.addView(del, Ui.topMargin(this, 10));
        }

        setScreen(existing == null ? "New card" : "Edit card", Ui.scroll(this, page), this::showFlashcards);
        if (existing == null) showKeyboard(front);
    }

    private void startReview() {
        queue.clear();
        long now = System.currentTimeMillis();
        for (Card c : store.cards) if (c.due <= now) queue.add(c);
        queue.sort((a, b) -> Long.compare(a.due, b.due));
        showReviewCard();
    }

    private void showReviewCard() {
        LinearLayout page = Ui.page(this);

        if (queue.isEmpty()) {
            TextView done = Ui.text(this, "✓", 64, Ui.ACCENT, true);
            done.setGravity(Gravity.CENTER_HORIZONTAL);
            page.addView(done, Ui.topMargin(this, 40));
            TextView msg = Ui.text(this, "All caught up", 24, Ui.TEXT, true);
            msg.setGravity(Gravity.CENTER_HORIZONTAL);
            page.addView(msg, Ui.topMargin(this, 8));
            TextView sub = Ui.text(this, "No cards are due right now. Come back later.", 15, Ui.DIM, false);
            sub.setGravity(Gravity.CENTER_HORIZONTAL);
            page.addView(sub, Ui.topMargin(this, 6));
            Button back = Ui.button(this, "Back to flashcards", Ui.CARD2);
            back.setOnClickListener(v -> showFlashcards());
            page.addView(back, Ui.topMargin(this, 28));
            setScreen("Review", Ui.scroll(this, page), this::showFlashcards);
            return;
        }

        Card c = queue.get(0);
        page.addView(Ui.text(this, queue.size() + " left", 14, Ui.DIM, false));

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(Ui.pressable(this, Ui.CARD, 18));
        box.setPadding(Ui.dp(this, 22), Ui.dp(this, 28), Ui.dp(this, 22), Ui.dp(this, 28));
        box.setMinimumHeight(Ui.dp(this, 220));
        box.setGravity(Gravity.CENTER);

        TextView frontTv = Ui.text(this, c.front, 24, Ui.TEXT, true);
        frontTv.setGravity(Gravity.CENTER);
        box.addView(frontTv);

        View divider = new View(this);
        divider.setBackgroundColor(0xFF333333);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 1));
        dlp.topMargin = Ui.dp(this, 20);
        dlp.bottomMargin = Ui.dp(this, 20);
        divider.setVisibility(View.GONE);
        box.addView(divider, dlp);

        TextView backTv = Ui.text(this, c.back, 21, Ui.ACCENT, false);
        backTv.setGravity(Gravity.CENTER);
        backTv.setVisibility(View.GONE);
        box.addView(backTv);

        page.addView(box, Ui.topMargin(this, 10));

        Button show = Ui.button(this, "Show answer", Ui.ACCENT_BG);
        page.addView(show, Ui.topMargin(this, 16));

        LinearLayout rates = new LinearLayout(this);
        rates.setOrientation(LinearLayout.HORIZONTAL);
        rates.setVisibility(View.GONE);
        int[] colors = {0xFF5A1E1E, 0xFF4D3B12, 0xFF1E4D2B, 0xFF1B4F72};
        String[] names = {"Again", "Hard", "Good", "Easy"};
        for (int r = 0; r < 4; r++) {
            final int rating = r;
            Button b = Ui.button(this, names[r] + "\n" + Card.label(c.nextInterval(r)), colors[r]);
            b.setTextSize(14);
            b.setPadding(Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8));
            b.setOnClickListener(v -> {
                c.rate(rating, System.currentTimeMillis());
                store.saveCards();
                queue.remove(0);
                if (rating == Card.AGAIN) queue.add(c);
                showReviewCard();
            });
            rates.addView(b, Ui.weighted(this, r == 0 ? 0 : 4, r == 3 ? 0 : 4));
        }
        page.addView(rates, Ui.topMargin(this, 16));

        Runnable reveal = () -> {
            divider.setVisibility(View.VISIBLE);
            backTv.setVisibility(View.VISIBLE);
            show.setVisibility(View.GONE);
            rates.setVisibility(View.VISIBLE);
        };
        show.setOnClickListener(v -> reveal.run());
        box.setOnClickListener(v -> reveal.run());

        setScreen("Review", Ui.scroll(this, page), this::showFlashcards);
    }

    // ------------------------------------------------------------------ notes

    private void showNotes() {
        LinearLayout page = Ui.page(this);

        Button add = Ui.button(this, "+ New note", Ui.ACCENT_BG);
        add.setOnClickListener(v -> showNoteEditor(null));
        page.addView(add);

        if (store.notes.isEmpty()) {
            page.addView(Ui.text(this, "No notes yet.", 15, Ui.DIM, false), Ui.topMargin(this, 24));
        } else {
            page.addView(Ui.text(this, "Tap to open · hold to delete", 13, Ui.DIM, false),
                    Ui.topMargin(this, 22));
            List<Note> sorted = new ArrayList<>(store.notes);
            sorted.sort((a, b) -> Long.compare(b.updated, a.updated));
            java.text.DateFormat df = DateFormat.getMediumDateFormat(this);
            java.text.DateFormat tf = DateFormat.getTimeFormat(this);
            for (Note n : sorted) {
                String title = n.title == null || n.title.trim().isEmpty() ? "Untitled" : n.title;
                String preview = n.body == null ? "" : n.body.trim().replace('\n', ' ');
                Date d = new Date(n.updated);
                LinearLayout item = Ui.item(this, title, preview, df.format(d) + "  " + tf.format(d));
                item.setOnClickListener(v -> showNoteEditor(n));
                item.setOnLongClickListener(v -> {
                    confirm("Delete note?", title, "Delete", () -> {
                        store.deleteNote(n);
                        showNotes();
                    });
                    return true;
                });
                page.addView(item, Ui.topMargin(this, 10));
            }
        }
        setScreen("Notes", Ui.scroll(this, page), this::showHome);
    }

    private void showNoteEditor(Note existing) {
        LinearLayout page = Ui.page(this);
        page.setPadding(page.getPaddingLeft(), page.getPaddingTop(), page.getPaddingRight(), Ui.dp(this, 12));

        EditText title = Ui.input(this, "Title", false);
        title.setTextSize(20);
        page.addView(title);

        EditText body = Ui.input(this, "Write something…", true);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        blp.topMargin = Ui.dp(this, 10);
        page.addView(body, blp);

        if (existing != null) {
            title.setText(existing.title);
            body.setText(existing.body);
        }

        final Note[] ref = {existing};
        Runnable save = () -> {
            String t = title.getText().toString().trim();
            String b = body.getText().toString();
            if (ref[0] == null) {
                if (t.isEmpty() && b.trim().isEmpty()) return;
                ref[0] = store.addNote(t, b);
            } else if (!t.equals(ref[0].title) || !b.equals(ref[0].body)) {
                ref[0].title = t;
                ref[0].body = b;
                ref[0].updated = System.currentTimeMillis();
                store.saveNotes();
            }
        };

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button del = Ui.button(this, "Delete", Ui.DANGER_BG);
        del.setOnClickListener(v -> confirm("Delete note?", "This can't be undone.", "Delete", () -> {
            onLeave = null;
            if (ref[0] != null) store.deleteNote(ref[0]);
            showNotes();
        }));
        Button done = Ui.button(this, "Done", Ui.ACCENT_BG);
        done.setOnClickListener(v -> showNotes());
        row.addView(del, Ui.weighted(this, 0, 6));
        row.addView(done, Ui.weighted(this, 6, 0));
        page.addView(row, Ui.topMargin(this, 10));

        setScreen(existing == null ? "New note" : "Note", page, this::showNotes);
        onLeave = save;
        if (existing == null) showKeyboard(title);
    }
}
