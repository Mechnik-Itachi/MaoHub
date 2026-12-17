package com.maohub.util;

import android.text.TextUtils;

import com.maohub.AppData;

import java.util.ArrayList;
import java.util.List;

public class PinnedRepos {

    private static String key() {
        return "pinnedRepos_" + AppData.INSTANCE.getLoggedUser().getLogin();
    }

    /** "owner/name", новые сверху */
    public static List<String> getAll() {
        String raw = PrefUtils.getDefaultSp().getString(key(), "");
        List<String> list = new ArrayList<>();
        for (String s : raw.split("\n")) {
            if (!s.isEmpty()) list.add(s);
        }
        return list;
    }

    public static boolean isPinned(String fullName) {
        for (String s : getAll()) {
            if (s.equalsIgnoreCase(fullName)) return true;
        }
        return false;
    }

    /** @return true, если репозиторий теперь закреплён */
    public static boolean toggle(String fullName) {
        List<String> list = getAll();
        boolean removed = false;
        for (int i = list.size() - 1; i >= 0; i--) {
            if (list.get(i).equalsIgnoreCase(fullName)) {
                list.remove(i);
                removed = true;
            }
        }
        if (!removed) list.add(0, fullName);
        PrefUtils.set(key(), TextUtils.join("\n", list));
        return !removed;
    }
    
    public static void setOrder(List<String> list) {
    	PrefUtils.set(key(), TextUtils.join("\n", list));
	}
}