package com.thirtydegreesray.openhub.ui.widget;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.support.annotation.NonNull;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.SubMenu;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import com.thirtydegreesray.openhub.util.ViewUtils;

public class FilterPopupWindow {

    public interface OnItemClickListener {
        void onItemClick(@NonNull MenuItem item);
    }

    private PopupWindow popupWindow;

    public FilterPopupWindow(@NonNull Context context, @NonNull Menu menu,
                             @NonNull OnItemClickListener listener) {
        final float density = context.getResources().getDisplayMetrics().density;
        int bgColor = ViewUtils.getPrimaryColor(context);
        int textColor = ViewUtils.getPrimaryTextColor(context);
        int headerColor = ViewUtils.getSecondaryTextColor(context);
        int accentColor = ViewUtils.getAccentColor(context);
        int padding = (int) (16 * density);

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
            final List<LinearLayout> sections = new ArrayList<>();
            final List<TextView> arrows = new ArrayList<>();
        for (int i = 0; i < menu.size(); i++) {
            MenuItem group = menu.getItem(i);
            SubMenu subMenu = group.getSubMenu();
            if (!group.isVisible() || subMenu == null) continue;

            final LinearLayout list = new LinearLayout(context);
            list.setOrientation(LinearLayout.VERTICAL);
            list.setVisibility(View.GONE);
                sections.add(list);

            LinearLayout header = new LinearLayout(context);
            header.setOrientation(LinearLayout.HORIZONTAL);
            header.setGravity(Gravity.CENTER_VERTICAL);
            header.setPadding(padding, 0, padding, 0);
            applyRipple(context, header);
            TextView title = createText(context, group.getTitle(), headerColor, false, density);
            header.addView(title, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            final TextView arrow = createText(context, "\u25BC", headerColor, false, density);
            arrows.add(arrow);
            arrow.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            arrow.setPadding((int) (16 * density), 0, 0, 0);
            header.addView(arrow);
            header.setOnClickListener(v -> {
                boolean show = list.getVisibility() != View.VISIBLE;
                for (int k = 0; k < sections.size(); k++) {
                    sections.get(k).setVisibility(View.GONE);
                    arrows.get(k).setText("\u25BC");
            }
            if (show) {
                list.setVisibility(View.VISIBLE);
                arrow.setText("\u25B2");
            }
        });
            content.addView(header);

            for (int j = 0; j < subMenu.size(); j++) {
                final MenuItem item = subMenu.getItem(j);
                if (!item.isVisible()) continue;
                TextView row = createText(context, item.getTitle(),
                        item.isChecked() ? accentColor : textColor, item.isChecked(), density);
                row.setPadding(padding * 2, 0, padding, 0);
                applyRipple(context, row);
                row.setOnClickListener(v -> {
                    popupWindow.dismiss();
                    listener.onItemClick(item);
                });
                list.addView(row, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            content.addView(list);
        }

        ScrollView scrollView = new ScrollView(context) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                int maxHeight = (int) (getResources().getDisplayMetrics().heightPixels * 0.7f);
                super.onMeasure(widthMeasureSpec,
                    MeasureSpec.makeMeasureSpec(maxHeight, MeasureSpec.AT_MOST));
            }
        };
        scrollView.addView(content);

        GradientDrawable background = new GradientDrawable();
        background.setColor(bgColor);
        background.setCornerRadius(4 * density);

        int width = Math.min((int) (280 * density),
                (int) (context.getResources().getDisplayMetrics().widthPixels * 0.9f));
        popupWindow = new PopupWindow(scrollView, width,
                ViewGroup.LayoutParams.WRAP_CONTENT, true);
        popupWindow.setBackgroundDrawable(background);
        popupWindow.setOutsideTouchable(true);
        popupWindow.setElevation(8 * density);
    }

    public void show(@NonNull View anchor) {
        popupWindow.showAsDropDown(anchor, 0, 0, Gravity.END);
    }

    private TextView createText(Context context, CharSequence text, int color,
                                boolean bold, float density) {
        TextView textView = new TextView(context);
        textView.setText(text);
        textView.setTextColor(color);
        textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        textView.setTypeface(null, bold ? Typeface.BOLD : Typeface.NORMAL);
        textView.setGravity(Gravity.CENTER_VERTICAL);
        textView.setMinHeight((int) (48 * density));
        textView.setSingleLine(true);
        textView.setEllipsize(TextUtils.TruncateAt.END);
        return textView;
    }

    private void applyRipple(Context context, View view) {
        TypedValue value = new TypedValue();
        context.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, value, true);
        view.setBackgroundResource(value.resourceId);
    }
}
