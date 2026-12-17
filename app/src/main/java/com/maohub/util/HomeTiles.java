package com.maohub.util;

import android.text.TextUtils;

import com.maohub.AppData;
import com.maohub.R;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class HomeTiles {

    /** все доступные кнопки */
    public static final List<String> ALL = Arrays.asList(
            "issues", "notifications", "trending", "bookmarks", "repos", "starred", "drafts");

    private static String key(String prefix) {
        return prefix + AppData.INSTANCE.getLoggedUser().getLogin();
    }

    public static List<String> getAll() {
        String raw = PrefUtils.getDefaultSp().getString(key("homeTiles_"), "");
        List<String> list = new ArrayList<>();
        for (String s : raw.split("\\n")) {
            if (ALL.contains(s)) list.add(s);
        }
        if (list.isEmpty()) list.addAll(ALL.subList(0, 4));
        return list;
    }

    public static boolean isGrid() {
        return PrefUtils.getDefaultSp().getBoolean(key("homeTilesGrid_"), true);
    }

    public static void save(List<String> list, boolean grid) {
        PrefUtils.set(key("homeTiles_"), TextUtils.join("\n", list));
        PrefUtils.getDefaultSp().edit().putBoolean(key("homeTilesGrid_"), grid).apply();
    }

    public static int icon(String id) {
        switch (id) {
            case "issues": return R.drawable.ic_issues;
            case "notifications": return R.drawable.ic_notifications_black_24dp;
            case "trending": return R.drawable.ic_menu_trending;
            case "bookmarks": return R.drawable.ic_bookmark;
            case "repos": return R.drawable.ic_menu_repo;
            case "starred": return R.drawable.ic_menu_star;
            default: return R.drawable.ic_edit;
        }
    }

    public static int title(String id) {
        switch (id) {
            case "issues": return R.string.issues;
            case "notifications": return R.string.notifications;
            case "trending": return R.string.trending;
            case "bookmarks": return R.string.bookmarks;
            case "repos": return R.string.my_repos;
            case "starred": return R.string.starred_repos;
            default: return R.string.drafts;
        }
    }
}
