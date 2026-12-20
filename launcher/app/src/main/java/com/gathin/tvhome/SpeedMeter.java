package com.gathin.tvhome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.net.TrafficStats;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;
import java.util.concurrent.ForkJoinPool;

/** A fixed-size header control. New samples only invalidate this view, never remeasure Home. */
public final class SpeedMeter extends View {
    static final String SETTING = "show_live_speed";
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Typeface medium, regular;
    private final float dp;
    private boolean resumed, visible, running;
    private int generation;
    private long last, rx, tx;
    private String down = "—", up = "—";
    private final Runnable tick = this::sample;

    public SpeedMeter(Context context, AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        medium = getResources().getFont(R.font.outfit_medium);
        regular = getResources().getFont(R.font.outfit_regular);
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    void setResumed(boolean active) {
        resumed = active;
        sync();
    }

    @Override public void onVisibilityAggregated(boolean shown) {
        super.onVisibilityAggregated(shown);
        visible = shown;
        sync();
    }

    private void sync() {
        if (running == (resumed && visible)) return;
        running = resumed && visible;
        generation++;
        removeCallbacks(tick);
        last = 0;
        down = up = "—";
        invalidate();
        if (running) post(tick);
    }

    private void sample() {
        int session = generation;
        ForkJoinPool.commonPool().execute(() -> {
            long received = TrafficStats.getTotalRxBytes();
            long sent = TrafficStats.getTotalTxBytes();
            long now = SystemClock.elapsedRealtime();
            post(() -> {
                if (!running || session != generation) return;
                long ms = now - last;
                if (last != 0) {
                    down = SpeedRate.format(rx, received, ms);
                    up = SpeedRate.format(tx, sent, ms);
                    invalidate();
                }
                rx = received;
                tx = sent;
                last = now;
                postDelayed(tick, 1000);
            });
        });
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.save();
        canvas.scale(dp, dp);
        boolean focus = isFocused();
        if (focus) {
            paint.setColor(0xf5ffffff);
            canvas.drawRoundRect(0, 0, getWidth()/dp, 42, 13, 13, paint);
        }
        // Match the 15/13 type pair and 5dp gap of the adjacent greeting/date block.
        row(canvas, down, 16, 1, focus ? 0xff10151c : 0xf2ffffff);
        row(canvas, up, 38, -1, focus ? 0xff2b3543 : 0xb3ffffff);
        canvas.restore();
    }

    private void row(Canvas canvas, String rate, float baseline, int direction, int color) {
        paint.setColor(color);
        paint.setStrokeWidth(1.5f);
        float middle = baseline - (direction == 1 ? 5.5f : 4.8f);
        float tip = middle + direction * 4.7f;
        canvas.drawLine(14, middle - direction * 4.7f, 14, tip, paint);
        canvas.drawLine(10.5f, tip - direction * 3.5f, 14, tip, paint);
        canvas.drawLine(17.5f, tip - direction * 3.5f, 14, tip, paint);
        int space = rate.indexOf(' ');
        paint.setTypeface(direction == 1 ? medium : regular);
        paint.setTextSize(direction == 1 ? 15 : 13);
        paint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(rate, 0, space < 0 ? rate.length() : space, 59, baseline, paint);
        paint.setTextAlign(Paint.Align.LEFT);
        paint.setTextSize(12);
        if (space >= 0) canvas.drawText(rate, space+1, rate.length(), 64, baseline, paint);
        else canvas.drawText("Kbps", 64, baseline, paint);
    }
}
