package com.thirtydegreesray.openhub.dao;

import org.greenrobot.greendao.annotation.*;

import java.util.Date;

/**
 * Entity mapped to table "EDIT_DRAFT".
 */
@Entity
public class EditDraft {

    @Id
    @NotNull
    private String key; // owner/repo/branch/path

    @NotNull
    private String owner;

    @NotNull
    private String repo;
    private String branch;

    @NotNull
    private String path;
    private String baseSha;

    @NotNull
    private String content;

    @NotNull
    private Date updateTime;

    @Generated
    public EditDraft() {
    }

    public EditDraft(String key) {
        this.key = key;
    }

    @Generated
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

    @NotNull
    public String getKey() { return key; }
    public void setKey(@NotNull String key) { this.key = key; }

    @NotNull
    public String getOwner() { return owner; }
    public void setOwner(@NotNull String owner) { this.owner = owner; }

    @NotNull
    public String getRepo() { return repo; }
    public void setRepo(@NotNull String repo) { this.repo = repo; }

    public String getBranch() { return branch; }
    public void setBranch(String branch) { this.branch = branch; }

    @NotNull
    public String getPath() { return path; }
    public void setPath(@NotNull String path) { this.path = path; }

    public String getBaseSha() { return baseSha; }
    public void setBaseSha(String baseSha) { this.baseSha = baseSha; }

    @NotNull
    public String getContent() { return content; }
    public void setContent(@NotNull String content) { this.content = content; }

    @NotNull
    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(@NotNull Date updateTime) { this.updateTime = updateTime; }

}
