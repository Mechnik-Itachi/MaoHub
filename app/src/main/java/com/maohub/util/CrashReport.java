package com.maohub.util;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.provider.MediaStore;
import android.widget.Toast;

import java.io.*;

public final class CrashReport {

    public static void install(Context context) {
        File file = new File(context.getFilesDir(), "crash.txt");
        Thread.UncaughtExceptionHandler def = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            try (PrintWriter w = new PrintWriter(file)) {
                e.printStackTrace(w);
            } catch (Throwable ignored) {}
            if (def != null) def.uncaughtException(t, e);
        });
    }

    public static void show(Activity a) {
        File file = new File(a.getFilesDir(), "crash.txt");
        if (!file.exists()) return;
        try {
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME,
                    "maohub_crash_" + file.lastModified() + ".txt");
            v.put(MediaStore.MediaColumns.MIME_TYPE, "text/plain");
            Uri uri = a.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            try (OutputStream out = a.getContentResolver().openOutputStream(uri)) {
                java.nio.file.Files.copy(file.toPath(), out);
            }
            file.delete();
            Toast.makeText(a, "Лог краша сохранён в Загрузки", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(a, "Не сохранилось: " + e, Toast.LENGTH_LONG).show();
        }
    }
}