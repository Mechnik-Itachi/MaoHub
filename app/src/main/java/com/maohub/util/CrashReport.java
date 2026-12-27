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
        List<ApplicationExitInfo> list = a.getSystemService(ActivityManager.class)
                .getHistoricalProcessExitReasons(null, 0, 1);
        if (list.isEmpty()) return;
        ApplicationExitInfo info = list.get(0);
        int r = info.getReason();
        if (r != ApplicationExitInfo.REASON_ANR && r != ApplicationExitInfo.REASON_CRASH
                && r != ApplicationExitInfo.REASON_CRASH_NATIVE && r != ApplicationExitInfo.REASON_LOW_MEMORY
                && r != ApplicationExitInfo.REASON_SIGNALED
                && r != ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE) return;
        SharedPreferences sp = a.getSharedPreferences("crash", Context.MODE_PRIVATE);
        if (sp.getLong("time", 0) == info.getTimestamp()) return;
        sp.edit().putLong("time", info.getTimestamp()).apply();

        StringBuilder sb = new StringBuilder("reason=" + r + " status=" + info.getStatus()
                + " pss=" + info.getPss() / 1024 + "MB\n" + info.getDescription() + "\n");
        try {
            if (r == ApplicationExitInfo.REASON_CRASH) {
                File file = new File(a.getFilesDir(), "crash.txt");
                append(sb, new FileInputStream(file), null);
                file.delete();
            } else if (r == ApplicationExitInfo.REASON_ANR) {
                append(sb, info.getTraceInputStream(), "\"main\"");
            }
        } catch (Exception e) {
            sb.append(e);
        }
        String text = sb.length() > 4000 ? sb.substring(0, 4000) : sb.toString();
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
}