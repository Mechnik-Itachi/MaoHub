package com.thirtydegreesray.openhub.http.model;

public class PullRequestRequestModel {

    private String title;
    private String head;   // новая ветка
    private String base;   // ветка, куда предлагаем влить
    private String body;

    public static PullRequestRequestModel of(String title, String head,
                                             String base, String body) {
        PullRequestRequestModel m = new PullRequestRequestModel();
        m.title = title;
        m.head = head;
        m.base = base;
        m.body = body;
        return m;
    }
}