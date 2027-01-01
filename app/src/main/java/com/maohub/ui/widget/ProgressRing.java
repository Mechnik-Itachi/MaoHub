package com.maohub.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

/** Кольцо прогресса; при progress < 0 крутится. */
public class ProgressRing extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float stroke;
    private int progress = -1;

    public ProgressRing(Context context, AttributeSet attrs) {
        super(context, attrs);
        float density = getResources().getDisplayMetrics().density;
        stroke = 5 * density;
        paint.setTextSize(15 * density);
        paint.setTextAlign(Paint.Align.CENTER);
    }

    public void setProgress(int value) {
        progress = value;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float pad = stroke / 2, right = getWidth() - pad, bottom = getHeight() - pad;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        paint.setColor(0xFF30363D);
        canvas.drawOval(pad, pad, right, bottom, paint);
        paint.setColor(0xFF00C853);
        float start = progress < 0 ? SystemClock.uptimeMillis() / 3 % 360 : -90;
        float sweep = progress < 0 ? 90 : progress * 3.6f;
        canvas.drawArc(pad, pad, right, bottom, start, sweep, false, paint);
        if (progress < 0) {
            postInvalidateOnAnimation();
            return;
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFE6EDF3);
        canvas.drawText(progress + "%", getWidth() / 2f,
                getHeight() / 2f - (paint.ascent() + paint.descent()) / 2, paint);
    }
}
