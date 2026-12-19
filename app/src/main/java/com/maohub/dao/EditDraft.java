package com.maohub.dao;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

import java.util.Date;

/**
 * Entity mapped to table "EDIT_DRAFT".
 */
@Entity
public class EditDraft {

    @PrimaryKey
    @NonNull
    private String key; // owner/repo/branch/path

    @NonNull
    private String owner;

    @NonNull
    private String repo;
    private String branch;

    @NonNull
    private String path;
    private String baseSha;

    @NonNull
    private String content;

    @NonNull
    private Date updateTime;
    public EditDraft() {
    }

    @Ignore

    public EditDraft(String key) {
        this.key = key;
    }
    @Ignore
    public EditDraft(String key, String owner, String repo, String branch, String path,
                     String baseSha, String content, Date updateTime) {
        this.key = key;
        this.owner = owner;
        this.repo = repo;
        this.branch = branch;
        this.path = path;
        this.baseSha = baseSha;
        this.content = content;
        this.updateTime = updateTime;
    }

    @NonNull
    public String getKey() { return key; }
    public void setKey(@NonNull String key) { this.key = key; }

    @NonNull
    public String getOwner() { return owner; }
    public void setOwner(@NonNull String owner) { this.owner = owner; }

    @NonNull
    public String getRepo() { return repo; }
    public void setRepo(@NonNull String repo) { this.repo = repo; }

    public String getBranch() { return branch; }
    public void setBranch(String branch) { this.branch = branch; }

    @NonNull
    public String getPath() { return path; }
    public void setPath(@NonNull String path) { this.path = path; }

    public String getBaseSha() { return baseSha; }
    public void setBaseSha(String baseSha) { this.baseSha = baseSha; }

    @NonNull
    public String getContent() { return content; }
    public void setContent(@NonNull String content) { this.content = content; }

    @NonNull
    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(@NonNull Date updateTime) { this.updateTime = updateTime; }

}
