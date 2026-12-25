package com.gc.crossword;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewConfiguration;

final class BoardView extends View {
    final MainActivity host;
    final Engine.Game game;
    final Engine.Board b;
    final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    final ScaleGestureDetector pinch;
    final int slop;
    float unit, left, top, fit, startX, startY, lastX, lastY;
    boolean dragged;

    BoardView(MainActivity a, Engine.Game g) {
        super(a);
        host = a;
        game = g;
        b = g.board;
        slop = ViewConfiguration.get(a).getScaledTouchSlop();
        setContentDescription("填字格，点按选格，再点交点换向，双指缩放");
        setClickable(true);
        pinch = new ScaleGestureDetector(a, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector d) {
                zoom(d.getScaleFactor() * unit, d.getFocusX(), d.getFocusY());
                return true;
            }
        });
        pinch.setQuickScaleEnabled(false);
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        fit = Math.max(1, Math.min(host.dp(52),
                Math.min((w - host.dp(10f)) / b.width, (h - host.dp(10f)) / b.height)));
        unit = fit;
        clamp();
    }

    private float bounded(float p, float size, float visible) {
        if (size <= visible) return (visible - size) / 2;
        return Math.max(visible - size - host.dp(4), Math.min(host.dp(4), p));
    }

    private void clamp() {
        left = bounded(left, unit * b.width, getWidth());
        top = bounded(top, unit * b.height, getHeight());
        invalidate();
    }

    private void zoom(float newSize, float x, float y) {
        newSize = Math.max(fit, Math.min(newSize, host.dp(72)));
        left = x - (x - left) * newSize / unit;
        top = y - (y - top) * newSize / unit;
        unit = newSize;
        clamp();
        host.zoomLabel();
    }

    void toggleZoom() {
        if (unit <= 0) return;
        zoom(unit > fit + .5f ? fit : Math.max(host.dp(42), unit * 1.45f),
                getWidth() * .5f, getHeight() * .5f);
        follow();
    }

    void follow() {
        if (unit <= 0) return;
        float x = (game.cursor() % Engine.STRIDE + .5f) * unit;
        float y = (game.cursor() / Engine.STRIDE + .5f) * unit;
        float pad = 1.35f * unit;
        if (left + x < pad || left + x > getWidth() - pad) left = getWidth() * .5f - x;
        if (top + y < pad || top + y > getHeight() - pad) top = getHeight() * .5f - y;
        clamp();
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        pinch.onTouchEvent(e);
        float x = e.getX(), y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                startX = lastX = x;
                startY = lastY = y;
                dragged = false;
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
                dragged = true;
                break;
            case MotionEvent.ACTION_POINTER_UP:
                int remaining = e.getActionIndex() == 0 ? 1 : 0;
                lastX = e.getX(remaining);
                lastY = e.getY(remaining);
                break;
            case MotionEvent.ACTION_MOVE:
                if (Math.hypot(x - startX, y - startY) > slop) dragged = true;
                if (dragged && e.getPointerCount() == 1) {
                    left += x - lastX;
                    top += y - lastY;
                    clamp();
                }
                lastX = x;
                lastY = y;
                break;
            case MotionEvent.ACTION_UP:
                if (!dragged && unit > 0) {
                    int col = (int) Math.floor((x - left) / unit);
                    int row = (int) Math.floor((y - top) / unit);
                    if (col >= 0 && col < b.width && row >= 0 && row < b.height) {
                        game.pick(row * Engine.STRIDE + col);
                        host.refresh("");
                        performClick();
                    }
                }
                break;
        }
        return true;
    }

    @Override public boolean performClick() {
        super.performClick();
        return true;
    }

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        float gap = Math.min(unit * .043f, host.dp(1.5f));
        float radius = unit * .14f;
        boolean complete = game.done();
        for (int row = 0; row < b.height; row++) {
            float y = top + row * unit;
            if (y + unit < 0 || y >= getHeight()) continue;
            for (int col = 0; col < b.width; col++) {
                int cell = row * Engine.STRIDE + col;
                float x = left + col * unit;
                if (b.key[cell] == 0 || x + unit < 0 || x >= getWidth()) continue;
                boolean cursor = !complete && game.cursor() == cell;
                boolean marked = game.errors[cell];
                boolean focus = game.active().indexOf(cell) >= 0;
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(marked ? (cursor ? 0xffd32f25 : 0xffffe7e6)
                        : cursor ? MainActivity.BLUE : focus ? 0xffd8ebff : 0xfff5f7fb);
                c.drawRoundRect(x+gap, y+gap, x+unit-gap, y+unit-gap, radius, radius, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(Math.min(unit * .04f, host.dp(.85f)));
                paint.setColor(marked ? 0xffe54c42 : cursor ? MainActivity.BLUE
                        : focus ? 0xff85bcf4 : 0xffc6ceda);
                c.drawRoundRect(x+gap, y+gap, x+unit-gap, y+unit-gap, radius, radius, paint);
                paint.setStyle(Paint.Style.FILL);
                if (b.numbers[cell] != 0) {
                    paint.setTextAlign(Paint.Align.LEFT);
                    paint.setTypeface(Typeface.DEFAULT_BOLD);
                    paint.setTextSize(unit * .225f);
                    paint.setColor(cursor ? -1 : focus ? MainActivity.LINK : 0xff636f80);
                    c.drawText(Integer.toString(b.numbers[cell]), x+unit*.13f, y+unit*.30f, paint);
                }
                paint.setColor(cursor ? -1 : marked ? 0xffbc241b
                        : focus || complete ? MainActivity.LINK : MainActivity.TEXT);
                if (game.ink[cell] != 0) {
                    paint.setTextAlign(Paint.Align.CENTER);
                    paint.setTypeface(Typeface.DEFAULT_BOLD);
                    paint.setTextSize(unit * .54f);
                    c.drawText(String.valueOf(game.ink[cell]), x+unit*.51f, y+unit*.765f, paint);
                } else if (cursor) {
                    c.drawRoundRect(x+unit*.29f, y+unit*.75f, x+unit*.71f, y+unit*.80f, gap, gap, paint);
                }
            }
        }
    }
}
