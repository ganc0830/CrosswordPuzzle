package com.gc.crossword;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;

abstract class Screen extends Activity {
    static final int WHITE = -1, TEXT = 0xff1d1d1f, DIM = 0xff666670, BLUE = 0xff0071e3;
    static final int BG = 0xfff5f5f7, LINK = 0xff0066cc, PALE = 0xffe7f2ff, LINE = 0xffe8e8ed;
    static final int FILL = -1, WRAP = -2;
    FrameLayout root;
    boolean wide, compact, tiny;

    int dp(float v) { return Math.round(getResources().getDisplayMetrics().density * v); }

    void install() {
        root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener((v, w) -> {
                android.graphics.Insets i = w.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(i.left, i.top, i.right, i.bottom);
                return w;
            });
        }
        setContentView(root);
    }

    LinearLayout page() {
        int w = getResources().getConfiguration().screenWidthDp;
        int h = getResources().getConfiguration().screenHeightDp;
        wide = w >= 540 && w > h;
        tiny = h < 600 || w < 355;
        compact = h < 710 || w < 355;
        if (getCurrentFocus() instanceof EditText) {
            InputMethodManager keyboard = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            keyboard.hideSoftInputFromWindow(root.getWindowToken(), 0);
        }
        root.removeAllViews();
        LinearLayout body = box(true);
        int pad = dp(compact ? 8 : 14);
        body.setPadding(pad, dp(compact ? 1 : 6), pad, dp(compact ? 4 : 9));
        root.addView(body, new FrameLayout.LayoutParams(w > 950 ? dp(940) : FILL, FILL, Gravity.CENTER));
        return body;
    }

    LinearLayout box(boolean vertical) {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(vertical ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        v.setGravity(Gravity.CENTER_VERTICAL);
        return v;
    }

    GradientDrawable rounded(int fill, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radius));
        return d;
    }

    void card(View v, int inset) {
        v.setBackground(rounded(WHITE, 18));
        int n = dp(inset);
        v.setPadding(n,n,n,n);
    }

    <T extends View> T put(LinearLayout parent, T v, int width, int height, float weight) {
        parent.addView(v, new LinearLayout.LayoutParams(width > 0 ? dp(width) : width,
                height > 0 ? dp(height) : height, weight));
        return v;
    }

    void space(LinearLayout parent, int n) {
        put(parent, new Space(this), n, n, 0);
    }

    TextView label(String s, float size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(s);
        v.setTextColor(color);
        v.setTextSize(size);
        v.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        v.setIncludeFontPadding(false);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }

    void click(View v, int fill, int radius, Runnable action) {
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(fill == BLUE ? 0x36ffffff : 0x240071e3),
                rounded(fill, radius), rounded(WHITE, radius)));
        v.setFocusable(true);
        v.setOnClickListener(view -> action.run());
    }

    TextView button(String title, int fill, Runnable action) {
        TextView t = label(title, 14, fill == BLUE ? WHITE : LINK, true);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine();
        click(t, fill, 50, action);
        return t;
    }

    TextView action(LinearLayout row, String s, int fill, Runnable run) {
        return put(row, button(s, fill, run), 0, FILL, 1);
    }

    LinearLayout scroll(LinearLayout parent) {
        ScrollView sc = put(parent, new ScrollView(this), FILL, 0, 1);
        LinearLayout list = box(true);
        list.setGravity(Gravity.TOP);
        sc.addView(list, FILL, WRAP);
        return list;
    }

    abstract void input(char letter);
    abstract void erase();

    void keys(LinearLayout parent) {
        LinearLayout keyboard = put(parent, box(true), FILL, wide ? 0 : tiny ? 126 : compact ? 144 : 171, wide ? 1 : 0);
        for (String letters : new String[]{"QWERTYUIOP","ASDFGHJKL","ZXCVBNM"}) {
            LinearLayout row = put(keyboard, box(false), FILL, 0, 1);
            if (letters.length() == 9) put(row, new Space(this), 0, 1, .5f);
            if (letters.length() == 7) put(row, new Space(this), 0, 1, .9f);
            for (char ch : letters.toCharArray()) key(row, String.valueOf(ch), 1, () -> input(ch));
            if (letters.length() == 9) put(row, new Space(this), 0, 1, .5f);
            if (letters.length() == 7) {
                TextView del = key(row, "退格", 1.7f, this::erase);
                del.setTextSize(14);
                del.setTextColor(LINK);
                put(row, new Space(this), 0, 1, .4f);
            }
        }
    }

    private TextView key(LinearLayout row, String s, float weight, Runnable action) {
        TextView key = label(s, tiny ? 17 : 19, TEXT, false);
        key.setGravity(Gravity.CENTER);
        click(key, WHITE, 9, action);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, FILL, weight);
        lp.setMargins(dp(2), dp(3), dp(2), dp(3));
        row.addView(key, lp);
        return key;
    }
}
