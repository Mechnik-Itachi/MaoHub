package com.thirtydegreesray.openhub.http.model;

import android.util.Base64;

public class ContentsRequestModel {

    private String message;
    private String content;   // base64, для delete не нужен
    private String sha;       // для create = null
    private String branch;

    public static ContentsRequestModel forCommit(String message, String text,
                                                 String sha, String branch) {
        ContentsRequestModel m = new ContentsRequestModel();
        m.message = message;
        m.content = Base64.encodeToString(text.getBytes(java.nio.charset.Charset.forName("UTF-8")),
                Base64.NO_WRAP);
        m.sha = sha;
        m.branch = branch;
        return m;
    }

    public static ContentsRequestModel forDelete(String message, String sha, String branch) {
        ContentsRequestModel m = new ContentsRequestModel();
        m.message = message;
        m.sha = sha;
        m.branch = branch;
        return m;
    }
}