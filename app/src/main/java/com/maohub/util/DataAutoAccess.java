package com.maohub.util;

import android.os.Bundle;
import android.os.Parcelable;

import java.io.Serializable;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class DataAutoAccess {

    private static final Map<Class<?>, List<Field>> CACHE = new ConcurrentHashMap<>();

    private DataAutoAccess() {}

    private static List<Field> fields(Class<?> cls) {
        List<Field> list = CACHE.get(cls);
        if (list != null) return list;
        list = new ArrayList<>();
        for (Class<?> c = cls; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (f.isAnnotationPresent(AutoAccess.class)) {
                    f.setAccessible(true);
                    list.add(f);
                }
            }
        }
        CACHE.put(cls, list);
        return list;
    }

    @SuppressWarnings("unchecked")
    public static void saveData(Object target, Bundle outState) {
        if (target == null || outState == null) return;
        try {
            for (Field f : fields(target.getClass())) {
                Object v = f.get(target);
                if (v == null) continue;
                String key = keyOf(f);;
                if (v instanceof Parcelable) {
                    outState.putParcelable(key, (Parcelable) v);
                } else if (v instanceof ArrayList && !((ArrayList<?>) v).isEmpty()
                        && ((ArrayList<?>) v).get(0) instanceof Parcelable) {
                    outState.putParcelableArrayList(key, (ArrayList<? extends Parcelable>) v);
                } else if (v instanceof Serializable) {
                    outState.putSerializable(key, (Serializable) v);
                }
            }
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    public static void getData(Object target, Bundle bundle) {
        if (target instanceof android.app.Activity) {
            android.content.Intent intent = ((android.app.Activity) target).getIntent();
            if (intent != null) readFrom(target, intent.getExtras());
        }
        readFrom(target, bundle);
    }

    @SuppressWarnings("deprecation")
    private static void readFrom(Object target, Bundle bundle) {
        if (target == null || bundle == null) return;
        try {
            for (Field f : fields(target.getClass())) {
                String key = keyOf(f);
                if (!bundle.containsKey(key)) continue;
                Object v = bundle.get(key);
                if (v != null) f.set(target, v);
            }
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }
    
    private static String keyOf(Field f) {
        String name = f.getAnnotation(AutoAccess.class).dataName();
        return name.isEmpty() ? f.getName() : name;
    }
}