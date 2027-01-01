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
            "drafts", "news", "search", "history", "pinned", "public_news", "collections", "topics", "home", "profile");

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

    public static boolean canBeBar(String id) {
        return !"history".equals(id) && !"pinned".equals(id) && !"public_news".equals(id)
                && !"collections".equals(id) && !"topics".equals(id);
    }
    
    public static List<String> getAll() {
        List<String> bar = getBar();
        List<String> list = read("homeTiles_");
        for (int i = list.size() - 1; i >= 0; i--) {
            String id = list.get(i);
            if (!canBeTile(id) || bar.contains(id)
                    || "history".equals(id) && isHistoryShown()
                    || "pinned".equals(id) && isPinnedShown()) list.remove(i);
        }
        if (list.isEmpty()) {
            for (String id : ALL) {
                if (list.size() < 4 && canBeTile(id) && canBeBar(id) && !bar.contains(id)) list.add(id);
            }
        }
        return list;
    }
    
    public static int getColumns() {
        boolean grid = PrefUtils.getDefaultSp().getBoolean(key("homeTilesGrid_"), true);
        return PrefUtils.getDefaultSp().getInt(key("homeColumns_"), grid ? 2 : 1);
    }
    
    public static boolean isAvatar() {
        return PrefUtils.getDefaultSp().getBoolean(key("barAvatar_"), true);
    }
    
    public static boolean isHistoryShown() {
        return PrefUtils.getDefaultSp().getBoolean(key("showHistory_"), true);
    }
    
    public static boolean isPinnedShown() {
        return PrefUtils.getDefaultSp().getBoolean(key("showPinned_"), true);
    }
    
    public static void save(List<String> tiles, int columns, List<String> bar,
                            boolean avatar, boolean history, boolean pinned) {
        PrefUtils.getDefaultSp().edit()
                .putString(key("homeTiles_"), TextUtils.join("\n", tiles))
                .putString(key("bottomBar_"), TextUtils.join("\n", bar))
                .putInt(key("homeColumns_"), columns)
                .putBoolean(key("barAvatar_"), avatar)
                .putBoolean(key("showHistory_"), history)
                .putBoolean(key("showPinned_"), pinned)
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
            case "history": return R.drawable.ic_history_clock;
            case "pinned": return R.drawable.ic_menu_repo;
            case "public_news": return R.drawable.ic_menu_news;
            case "collections": return R.drawable.ic_collections;
            case "topics": return R.drawable.ic_topic;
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
            case "history": return R.string.trace;
            case "pinned": return R.string.pinned;
            case "public_news": return R.string.public_news;
            case "collections": return R.string.repo_collections;
            case "topics": return R.string.topics;
            default: return R.string.drafts;
        }
    }
}