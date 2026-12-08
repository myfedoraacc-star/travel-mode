package com.myfedoraacc.travelmode;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Small helpers for building the black UI in code (no XML layouts). */
final class Ui {
    static final int BG = 0xFF000000;
    static final int CARD = 0xFF141414;
    static final int CARD2 = 0xFF232323;
    static final int TEXT = 0xFFFFFFFF;
    static final int DIM = 0xFF9A9A9A;
    static final int ACCENT = 0xFF4FC3F7;
    static final int ACCENT_BG = 0xFF1B4F72;
    static final int DANGER_BG = 0xFF5A1E1E;

    /** Side padding of every page; the motion-cue dots live in the strip outside it. */
    static final float SIDE_DP = 40;

    private Ui() {}

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static GradientDrawable rounded(Context c, int color, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    static Drawable pressable(Context c, int color, float radiusDp) {
        GradientDrawable shape = rounded(c, color, radiusDp);
        return new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), shape, null);
    }

    static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLineSpacing(0, 1.15f);
        return t;
    }

    static Button button(Context c, String label, int bg) {
        Button b = new Button(c);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(TEXT);
        b.setTextSize(16);
        b.setBackground(pressable(c, bg, 14));
        b.setStateListAnimator(null);
        b.setMinHeight(dp(c, 52));
        b.setPadding(dp(c, 16), dp(c, 10), dp(c, 16), dp(c, 10));
        return b;
    }

    /** Round icon-style button (used for back and the X). */
    static TextView circle(Context c, String glyph, String description) {
        TextView t = new TextView(c);
        t.setText(glyph);
        t.setTextSize(20);
        t.setTextColor(TEXT);
        t.setGravity(Gravity.CENTER);
        t.setContentDescription(description);
        GradientDrawable oval = new GradientDrawable();
        oval.setShape(GradientDrawable.OVAL);
        oval.setColor(CARD2);
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), oval, null));
        t.setClickable(true);
        t.setFocusable(true);
        return t;
    }

    static EditText input(Context c, String hint, boolean multiLine) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setHintTextColor(0xFF666666);
        e.setTextColor(TEXT);
        e.setTextSize(17);
        e.setBackground(rounded(c, CARD, 12));
        e.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
        if (multiLine) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                    | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            e.setSingleLine(false);
            e.setGravity(Gravity.TOP | Gravity.START);
        } else {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            e.setSingleLine(true);
        }
        return e;
    }

    /** A vertical page with the standard side padding. */
    static LinearLayout page(Context c) {
        LinearLayout p = new LinearLayout(c);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setPadding(dp(c, SIDE_DP), dp(c, 8), dp(c, SIDE_DP), dp(c, 32));
        return p;
    }

    static ScrollView scroll(Context c, View child) {
        ScrollView s = new ScrollView(c);
        s.setFillViewport(true);
        s.setVerticalScrollBarEnabled(false);
        s.addView(child, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return s;
    }

    static LinearLayout.LayoutParams topMargin(Context c, float dp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(c, dp);
        return lp;
    }

    static LinearLayout.LayoutParams weighted(Context c, float leftDp, float rightDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = dp(c, leftDp);
        lp.rightMargin = dp(c, rightDp);
        return lp;
    }

    /** A rounded, tappable list item with a bold title and dim subtitle lines. */
    static LinearLayout item(Context c, String title, String... lines) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(pressable(c, CARD, 14));
        box.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 14));
        box.setClickable(true);
        box.setFocusable(true);
        TextView t = text(c, title, 17, TEXT, true);
        t.setMaxLines(2);
        t.setEllipsize(TextUtils.TruncateAt.END);
        box.addView(t);
        for (String line : lines) {
            if (line == null || line.isEmpty()) continue;
            TextView l = text(c, line, 14, DIM, false);
            l.setMaxLines(2);
            l.setEllipsize(TextUtils.TruncateAt.END);
            box.addView(l, topMargin(c, 4));
        }
        return box;
    }
}
