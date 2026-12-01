package com.thirtydegreesray.openhub.util;

import java.util.ArrayList;
import java.util.List;

public class LineDiff {

    private static final int CONTEXT = 3;

    /** Unified diff (хунки как у GitHub patch). Пустая строка, если отличий нет. */
    public static String unified(String oldText, String newText) {
        String[] a = oldText.split("\n", -1);
        String[] b = newText.split("\n", -1);

        int pre = 0;
        while (pre < a.length && pre < b.length && a[pre].equals(b[pre])) pre++;
        int suf = 0;
        while (suf < a.length - pre && suf < b.length - pre
                && a[a.length - 1 - suf].equals(b[b.length - 1 - suf])) suf++;

        int n = a.length - pre - suf;
        int m = b.length - pre - suf;

        List<String> ops = new ArrayList<>();
        for (int i = 0; i < pre; i++) ops.add(" " + a[i]);

        if ((long) n * m <= 4000000L) {
            int[][] dp = new int[n + 1][m + 1];
            for (int i = n - 1; i >= 0; i--) {
                for (int j = m - 1; j >= 0; j--) {
                    dp[i][j] = a[pre + i].equals(b[pre + j])
                            ? dp[i + 1][j + 1] + 1
                            : Math.max(dp[i + 1][j], dp[i][j + 1]);
                }
            }
            int i = 0, j = 0;
            while (i < n && j < m) {
                if (a[pre + i].equals(b[pre + j])) {
                    ops.add(" " + a[pre + i]); i++; j++;
                } else if (dp[i + 1][j] >= dp[i][j + 1]) {
                    ops.add("-" + a[pre + i]); i++;
                } else {
                    ops.add("+" + b[pre + j]); j++;
                }
            }
            while (i < n) ops.add("-" + a[pre + i++]);
            while (j < m) ops.add("+" + b[pre + j++]);
        } else {
            // слишком большой кусок: показываем заменой целиком
            for (int i = 0; i < n; i++) ops.add("-" + a[pre + i]);
            for (int j = 0; j < m; j++) ops.add("+" + b[pre + j]);
        }

        for (int k = 0; k < suf; k++) ops.add(" " + a[a.length - suf + k]);
        return toHunks(ops);
    }

    private static String toHunks(List<String> ops) {
        int len = ops.size();
        boolean[] show = new boolean[len];
        boolean changed = false;
        for (int k = 0; k < len; k++) {
            if (ops.get(k).charAt(0) != ' ') {
                changed = true;
                for (int c = Math.max(0, k - CONTEXT); c <= Math.min(len - 1, k + CONTEXT); c++) {
                    show[c] = true;
                }
            }
        }
        if (!changed) return "";

        int[] oldNo = new int[len];
        int[] newNo = new int[len];
        int o = 1, nw = 1;
        for (int k = 0; k < len; k++) {
            oldNo[k] = o;
            newNo[k] = nw;
            char t = ops.get(k).charAt(0);
            if (t != '+') o++;
            if (t != '-') nw++;
        }

        StringBuilder sb = new StringBuilder();
        int k = 0;
        while (k < len) {
            if (!show[k]) { k++; continue; }
            int start = k, oc = 0, nc = 0;
            while (k < len && show[k]) {
                char t = ops.get(k).charAt(0);
                if (t != '+') oc++;
                if (t != '-') nc++;
                k++;
            }
            sb.append("@@ -").append(oldNo[start]).append(',').append(oc)
                    .append(" +").append(newNo[start]).append(',').append(nc).append(" @@\n");
            for (int q = start; q < k; q++) sb.append(ops.get(q)).append('\n');
        }
        return sb.toString();
    }
}