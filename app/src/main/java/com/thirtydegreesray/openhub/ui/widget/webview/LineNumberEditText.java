package com.thirtydegreesray.openhub.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import androidx.appcompat.widget.AppCompatEditText;
import android.text.Layout;
import android.util.AttributeSet;

import com.thirtydegreesray.openhub.util.ViewUtils;

public class LineNumberEditText extends AppCompatEditText {

    private final Paint numPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bgPaint = new Paint();
    private boolean showNumbers, pinned = true;
    private int basePadding, gap, gutterWidth, lastDigits = -1;

    public LineNumberEditText(Context context) { super(context); init(); }
    public LineNumberEditText(Context context, AttributeSet attrs) { super(context, attrs); init(); }
    public LineNumberEditText(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle); init();
    }

    private void init() {
        basePadding = getPaddingLeft();
        gap = (int) (6 * getResources().getDisplayMetrics().density);
        bgPaint.setColor(ViewUtils.getWindowBackground(getContext()));
        numPaint.setTypeface(Typeface.MONOSPACE);
        numPaint.setTextAlign(Paint.Align.RIGHT);
        numPaint.setColor(getCurrentTextColor());
        numPaint.setAlpha(140);
    }

    public void setLineNumbers(boolean show, boolean pin) {
        showNumbers = show;
        pinned = pin;
        lastDigits = -1;
        if (!show) setPadding(basePadding, getPaddingTop(), getPaddingRight(), getPaddingBottom());
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (showNumbers && getLayout() != null) drawNumbers(canvas);
    }

    private void drawNumbers(Canvas canvas) {
        Layout layout = getLayout();
        numPaint.setTextSize(getTextSize());
        int digits = Math.max(2, String.valueOf(layout.getLineCount()).length());
        gutterWidth = (int) (numPaint.measureText("0") * digits) + 2 * gap;
        if (digits != lastDigits) {
            lastDigits = digits;
            final int pad = gutterWidth + gap;
            post(new Runnable() {
                @Override public void run() {
                    setPadding(pad, getPaddingTop(), getPaddingRight(), getPaddingBottom());
                }
            });
        }

        int x0 = pinned ? getScrollX() : 0;
        canvas.drawRect(x0, getScrollY(), x0 + gutterWidth, getScrollY() + getHeight(), bgPaint);

        CharSequence text = getText();
        int first = layout.getLineForVertical(getScrollY());
        int last = layout.getLineForVertical(getScrollY() + getHeight());
        int p = 0;
        for (int i = 0, end = layout.getLineStart(first); i < end; i++) {
            if (text.charAt(i) == '\n') p++;
        }
        for (int i = first; i <= last; i++) {
            int start = layout.getLineStart(i);
            boolean paraStart = start == 0 || text.charAt(start - 1) == '\n';
            if (i > first && paraStart) p++;
            if (paraStart) {
                canvas.drawText(String.valueOf(p + 1), x0 + gutterWidth - gap,
                        getExtendedPaddingTop() + layout.getLineBaseline(i), numPaint);
            }
        }
    }
}