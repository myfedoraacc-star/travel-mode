package com.myfedoraacc.travelmode;

import java.util.Locale;

/** A flashcard with SM-2 style spaced-repetition scheduling. */
final class Card {
    static final int AGAIN = 0, HARD = 1, GOOD = 2, EASY = 3;
    static final long DAY_MS = 86_400_000L;

    String id;
    String front;
    String back;
    double ease = 2.5;     // growth factor
    double interval = 0;   // days
    int reps = 0;          // successful reviews in a row
    long due;              // epoch ms

    /** Days until the next review if the card is rated {@code rating} now. 0 = again in a minute. */
    double nextInterval(int rating) {
        switch (rating) {
            case AGAIN:
                return 0;
            case HARD:
                return reps == 0 ? 1 : Math.max(1, interval * 1.2);
            case GOOD:
                if (reps == 0) return 1;
                if (reps == 1) return 3;
                return Math.max(interval + 1, interval * ease);
            default: // EASY
                if (reps == 0) return 4;
                return Math.max(interval + 2, interval * ease * 1.3);
        }
    }

    void rate(int rating, long now) {
        if (rating == AGAIN) {
            reps = 0;
            interval = 0;
            ease = Math.max(1.3, ease - 0.2);
            due = now + 60_000L;
            return;
        }
        double next = Math.round(nextInterval(rating));
        if (rating == HARD) ease = Math.max(1.3, ease - 0.15);
        if (rating == EASY) ease = ease + 0.15;
        interval = next;
        reps++;
        due = now + (long) (next * DAY_MS);
    }

    static String label(double days) {
        if (days <= 0) return "1 min";
        if (days < 1) {
            long hours = Math.max(1, Math.round(days * 24));
            return hours + " h";
        }
        if (days < 30) return Math.round(days) + " d";
        if (days < 365) return Math.round(days / 30) + " mo";
        return String.format(Locale.US, "%.1f y", days / 365);
    }
}
