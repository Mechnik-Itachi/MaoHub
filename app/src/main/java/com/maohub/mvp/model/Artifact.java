package com.maohub.mvp.model;

import com.google.gson.annotations.SerializedName;

public class Artifact {

    private long id;
    private String name;
    @SerializedName("size_in_bytes") private long sizeInBytes;
    private boolean expired;

    public long getId() { return id; }
    public String getName() { return name; }
    public long getSizeInBytes() { return sizeInBytes; }
    public boolean isExpired() { return expired; }
}