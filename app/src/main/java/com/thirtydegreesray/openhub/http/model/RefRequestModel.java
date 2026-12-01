package com.thirtydegreesray.openhub.http.model;

public class RefRequestModel {

    private String ref;   // "refs/heads/new-branch"
    private String sha;   // sha коммита, от которого создаём ветку

    public static RefRequestModel of(String ref, String sha) {
        RefRequestModel m = new RefRequestModel();
        m.ref = ref;
        m.sha = sha;
        return m;
    }
}