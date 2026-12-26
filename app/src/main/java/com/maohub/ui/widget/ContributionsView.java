package com.maohub.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

public class ContributionsView extends View {

    private final JsonArray weeks;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp;

    public ContributionsView(Context context, JsonArray weeks) {
        super(context);
        this.weeks = weeks;
        dp = getResources().getDisplayMetrics().density;
        paint.setTextSize(11 * dp);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(Math.round((weeks.size() * 13 + 20) * dp), Math.round(107 * dp));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        String[] months = java.text.DateFormatSymbols.getInstance().getShortMonths();
        int previous = 0;
        for (int w = 0; w < weeks.size(); w++) {
            JsonArray days = weeks.get(w).getAsJsonObject().getAsJsonArray("contributionDays");
            int month = Integer.parseInt(days.get(0).getAsJsonObject()
                    .get("date").getAsString().substring(5, 7));
            if (w > 0 && month != previous) {
                paint.setColor(0xFF9A9A9A);
                canvas.drawText(months[month - 1], w * 13 * dp, 11 * dp, paint);
            }
            previous = month;
            for (int d = 0; d < days.size(); d++) {
                JsonObject day = days.get(d).getAsJsonObject();
                paint.setColor(color(day.get("contributionLevel").getAsString()));
                float x = w * 13 * dp;
                float y = (17 + day.get("weekday").getAsInt() * 13) * dp;
                canvas.drawRoundRect(x, y, x + 11 * dp, y + 11 * dp, 2 * dp, 2 * dp, paint);
            }
        }
    }

    private int color(String level) {
        switch (level) {
            case "FIRST_QUARTILE": return 0xFF0E4429;
            case "SECOND_QUARTILE": return 0xFF006D32;
            case "THIRD_QUARTILE": return 0xFF26A641;
            case "FOURTH_QUARTILE": return 0xFF39D353;
            default: return 0x22888888;
        }
    }
    
    public interface OnMonthClick {
        void onClick(String yearMonth);
    }

    private OnMonthClick listener;

    public void setOnMonthClick(OnMonthClick listener) {
        this.listener = listener;
    }

    @Override
    public boolean onTouchEvent(android.view.MotionEvent event) {
        if (event.getAction() == android.view.MotionEvent.ACTION_UP && listener != null) {
            int w = (int) (event.getX() / (13 * dp));
            if (w >= 0 && w < weeks.size()) {
                listener.onClick(weeks.get(w).getAsJsonObject().getAsJsonArray("contributionDays")
                        .get(0).getAsJsonObject().get("date").getAsString().substring(0, 7));
            }
        }
        return true;
    }
}