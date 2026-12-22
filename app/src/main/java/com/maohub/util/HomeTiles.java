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
            "issues", "trending", "repos", "starred", "notifications", "bookmarks",
            "drafts", "news", "search", "history", "pinned", "home", "profile"););

    private static final List<String> DEFAULT_BAR = Arrays.asList(
            "home", "news", "search", "notifications", "profile");

    private static String key(String prefix) {
        return prefix + AppData.INSTANCE.getLoggedUser().getLogin();
    }

    public static boolean canBeTile(String id) {
        return !"home".equals(id) && !"profile".equals(id);
    }

    private static List<String> read(String prefix) {
        String raw = PrefUtils.getDefaultSp().getString(key(prefix), "");
        List<String> list = new ArrayList<>();
        for (String s : raw.split("\\n")) {
            if (ALL.contains(s) && !list.contains(s)) list.add(s);
        }
        return list;
    }

    public static List<String> getBar() {
        List<String> bar = read("bottomBar_");
        if (bar.size() != 5 || !bar.contains("home") || !bar.contains("profile")) {
            return new ArrayList<>(DEFAULT_BAR);
        }
        return bar;
    }

    public static List<String> getAll() {
        List<String> bar = getBar();
        List<String> list = read("homeTiles_");
        for (int i = list.size() - 1; i >= 0; i--) {
            if (!canBeTile(list.get(i)) || bar.contains(list.get(i))) list.remove(i);
        }
        if (list.isEmpty()) {
            for (String id : ALL) {
                if (list.size() < 4 && canBeTile(id) && !bar.contains(id)) list.add(id);
            }
        }
        return list;
    }

    public static boolean isGrid() {
        return PrefUtils.getDefaultSp().getBoolean(key("homeTilesGrid_"), true);
    }

    public static boolean isAvatar() {
        return PrefUtils.getDefaultSp().getBoolean(key("barAvatar_"), true);
    }

    public static void save(List<String> tiles, boolean grid, List<String> bar, boolean avatar) {
        PrefUtils.getDefaultSp().edit()
                .putString(key("homeTiles_"), TextUtils.join("\n", tiles))
                .putString(key("bottomBar_"), TextUtils.join("\n", bar))
                .putBoolean(key("homeTilesGrid_"), grid)
                .putBoolean(key("barAvatar_"), avatar)
                .apply();
    }

    public static int icon(String id) {
        switch (id) {
            case "issues": return R.drawable.ic_issues;
            case "notifications": return R.drawable.ic_notifications_black_24dp;
            case "trending": return R.drawable.ic_menu_trending;
            case "bookmarks": return R.drawable.ic_bookmark;
            case "repos": return R.drawable.ic_menu_repo;
            case "starred": return R.drawable.ic_menu_star;
            case "news": return R.drawable.ic_menu_news;
            case "search": return R.drawable.ic_search_title;
            case "home": return R.drawable.ic_menu_home;
            case "profile": return R.drawable.ic_menu_person;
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
            case "news": return R.string.news;
            case "search": return R.string.search;
            case "home": return R.string.home;
            case "profile": return R.string.profile;
            default: return R.string.drafts;
        }
    }
}