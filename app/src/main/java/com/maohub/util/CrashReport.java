package com.maohub.util;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.*;

import java.io.*;
import java.util.List;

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
        if (android.os.Build.VERSION.SDK_INT < 30) return;
        StringBuilder sb = new StringBuilder();
        try {
            File file = new File(a.getFilesDir(), "crash.txt");
            if (file.exists()) append(sb, new FileInputStream(file), null);
            boolean traced = false;
            for (ApplicationExitInfo info : a.getSystemService(ActivityManager.class)
                    .getHistoricalProcessExitReasons(null, 0, 5)) {
                sb.append("reason=").append(info.getReason())
                        .append(" status=").append(info.getStatus())
                        .append(" pss=").append(info.getPss() / 1024).append("MB ")
                        .append(info.getDescription()).append('\n');
                if (!traced && info.getReason() == ApplicationExitInfo.REASON_ANR) {
                    append(sb, info.getTraceInputStream(), "\"main\"");
                    traced = true;
                }
            }
            File watch = new File(a.getFilesDir(), "watch.txt");
            if (watch.exists()) sb.append(new String(
                    java.nio.file.Files.readAllBytes(watch.toPath()), "UTF-8"));
        } catch (Exception e) {
            sb.append(e);
        }
        String text = sb.length() == 0 ? "пусто" : sb.toString();
        try {
            ContentValues v = new ContentValues();
            v.put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME,
                    "maohub_crash_" + System.currentTimeMillis() + ".txt");
            v.put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "text/plain");
            android.net.Uri uri = a.getContentResolver().insert(
                    android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            try (OutputStream out = a.getContentResolver().openOutputStream(uri)) {
                out.write(text.getBytes("UTF-8"));
            }
        } catch (Exception e) {
            android.widget.Toast.makeText(a, "Не сохранилось: " + e,
                    android.widget.Toast.LENGTH_LONG).show();
        }
        new androidx.appcompat.app.AlertDialog.Builder(a)
                .setMessage(text)
                .setPositiveButton(android.R.string.copy, (d, w) ->
                        a.getSystemService(ClipboardManager.class)
                                .setPrimaryClip(ClipData.newPlainText("crash", text)))
                .show();
    }

    private static void append(StringBuilder sb, InputStream in, String from) throws IOException {
        if (in == null) return;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(in))) {
            String line;
            boolean on = from == null;
            while ((line = br.readLine()) != null && sb.length() < 4000) {
                if (!on) on = line.startsWith(from);
                else if (from != null && line.isEmpty()) break;
                if (on) sb.append(line).append('\n');
            }
        }
    }
    
    public static void watch(Context c) {
        File file = new File(c.getFilesDir(), "watch.txt");
        Thread main = android.os.Looper.getMainLooper().getThread();
        new Thread(() -> {
            StringBuilder mem = new StringBuilder();
            Runtime rt = Runtime.getRuntime();
            for (int i = 0; i < 120; i++) {
                mem.append(i).append(": java=")
                        .append((rt.totalMemory() - rt.freeMemory()) >> 20)
                        .append('/').append(rt.maxMemory() >> 20)
                        .append(" native=")
                        .append(android.os.Debug.getNativeHeapAllocatedSize() >> 20).append('\n');
                StringBuilder sb = new StringBuilder(mem);
                for (java.util.Map.Entry<Thread, StackTraceElement[]> e
                        : Thread.getAllStackTraces().entrySet()) {
                    Thread t = e.getKey();
                    StackTraceElement[] s = e.getValue();
                    if (t != main && (t.getState() != Thread.State.RUNNABLE || s.length == 0
                            || t == Thread.currentThread())) continue;
                    sb.append("--- ").append(t.getName()).append('\n');
                    for (int k = 0; k < Math.min(s.length, 25); k++)
                        sb.append(s[k]).append('\n');
                }
                try (PrintWriter w = new PrintWriter(file)) {
                    w.print(sb);
                    w.close();
                    Thread.sleep(500);
                } catch (Exception ignored) {}
            }
        }).start();
    }
}