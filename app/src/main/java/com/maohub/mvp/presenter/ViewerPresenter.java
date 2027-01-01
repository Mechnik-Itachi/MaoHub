

package com.maohub.mvp.presenter;

import android.net.Uri;

import com.maohub.util.AutoAccess;

import com.maohub.AppData;
import com.maohub.R;
import com.maohub.dao.DaoSession;
import com.maohub.dao.EditDraft;
import com.maohub.http.RepoService;
import com.maohub.http.core.HttpObserver;
import com.maohub.http.core.HttpProgressSubscriber;
import com.maohub.http.core.HttpResponse;
import com.maohub.http.model.ContentsRequestModel;
import com.maohub.http.model.PullRequestRequestModel;
import com.maohub.http.model.RefRequestModel;
import com.maohub.mvp.contract.IViewerContract;
import com.maohub.mvp.model.Branch;
import com.maohub.mvp.model.CommitFile;
import com.maohub.mvp.model.FileModel;
import com.maohub.mvp.model.Repository;
import com.maohub.mvp.model.RepositoryPermissions;
import com.maohub.mvp.presenter.base.BasePresenter;
import com.maohub.ui.activity.ViewerActivity;
import com.maohub.util.GitHubHelper;
import com.maohub.util.StringUtils;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import javax.inject.Inject;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Response;
import io.reactivex.rxjava3.core.Observable;

/**
 * Created by ThirtyDegreesRay on 2017/8/19 15:58:43
 */

public class ViewerPresenter extends BasePresenter<IViewerContract.View>
        implements IViewerContract.Presenter{

    @AutoAccess ViewerActivity.ViewerType viewerType;

    @AutoAccess FileModel fileModel;
    private String downloadSource;

    @AutoAccess String title;
    @AutoAccess String source;
    @AutoAccess String imageUrl;

    CommitFile commitFile;

    @Inject
    public ViewerPresenter(DaoSession daoSession) {
        super(daoSession);
    }

    @Override
    public void onViewInitialized() {
        super.onViewInitialized();
        if(ViewerActivity.ViewerType.RepoFile.equals(viewerType)){
            load(false);
            loadWritePermission();
        } else if(ViewerActivity.ViewerType.DiffFile.equals(viewerType)) {
            commitFile = ViewerActivity.pendingCommitFile;
            mView.loadDiffFile(commitFile.getPatch());
        } else if(ViewerActivity.ViewerType.Image.equals(viewerType)) {
            mView.loadImageUrl(imageUrl);
        } else if(ViewerActivity.ViewerType.HtmlSource.equals(viewerType)) {
            mView.loadMdText(source, null);
        } else {
            mView.loadMdText(source, null);
        }
    }

    @Override
    public void load(boolean isReload) {
        final String url = fileModel.getUrl();
        final String htmlUrl = fileModel.getHtmlUrl();
        if(StringUtils.isBlank(url) || StringUtils.isBlank(htmlUrl)){
            mView.showWarningToast(getString(R.string.url_invalid));
            mView.hideLoading();
            return;
        }

        if(GitHubHelper.isArchive(url)){
            mView.showWarningToast(getString(R.string.view_archive_file_error));
            mView.hideLoading();
            return;
        }

        if(GitHubHelper.isImage(url)){
            mView.loadImageUrl(fileModel.getDownloadUrl());
            mView.hideLoading();
            return;
        }

        HttpObserver<ResponseBody> httpObserver =
                new HttpObserver<ResponseBody>() {
                    @Override
                    public void onError(Throwable error) {
                        mView.hideLoading();
                        mView.showErrorToast(getErrorTip(error));
                    }

                    @Override
                    public void onSuccess(HttpResponse<ResponseBody> response) {
                        mView.hideLoading();
                        try {
                            downloadSource = response.body().string();
                            if(GitHubHelper.isMarkdown(url)){
                                mView.loadMdText(downloadSource, htmlUrl);
                            }else{
                                mView.loadCode(downloadSource, getExtension());
                            }
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                    }
                };
        generalRxHttpExecute(new IObservableCreator<ResponseBody>() {
            @Override
            public Observable<Response<ResponseBody>> createObservable(boolean forceNetWork) {
                return GitHubHelper.isMarkdown(url) ?
                        getRepoService().getFileAsHtmlStream(forceNetWork, url) :
                        getRepoService().getFileAsStream(forceNetWork, url);
            }
        }, httpObserver, false);
        mView.showLoading();
    }

    public boolean isCode(){
        String url = fileModel != null ? fileModel.getUrl() : commitFile.getBlobUrl();
        return !GitHubHelper.isArchive(url) &&
                !GitHubHelper.isImage(url) &&
                !GitHubHelper.isMarkdown(url);
    }

    public String getDownloadSource() {
        return downloadSource;
    }

    public String getExtension(){
        return GitHubHelper.getExtension(fileModel.getUrl());
    }

    private java.util.ArrayList<Branch> branchList;

    public String getCurrentRef() {
        return fileModel == null ? null : Uri.parse(fileModel.getUrl()).getQueryParameter("ref");
    }

    public void loadBranches() {
        if (branchList != null) {
            mView.showBranches(branchList, getCurrentRef());
            return;
        }
        Uri uri = Uri.parse(fileModel.getUrl());
        final String owner = uri.getPathSegments().get(1);
        final String repo = uri.getPathSegments().get(2);
        final java.util.ArrayList<Branch> all = new java.util.ArrayList<>();
        HttpProgressSubscriber<java.util.ArrayList<Branch>> subscriber = new HttpProgressSubscriber<>(
                mView.getProgressDialog(getLoadTip()),
                new HttpObserver<java.util.ArrayList<Branch>>() {
                    @Override
                    public void onError(Throwable error) {
                        mView.showErrorToast(getErrorTip(error));
                    }

                    @Override
                    public void onSuccess(HttpResponse<java.util.ArrayList<Branch>> response) {
                        for (Branch b : response.body()) b.setBranch(false);
                        all.addAll(response.body());
                        branchList = all;
                        mView.showBranches(branchList, getCurrentRef());
                    }
                });
        Observable<Response<java.util.ArrayList<Branch>>> observable =
                getRepoService().getBranches(owner, repo).flatMap(r -> {
                    all.addAll(r.body());
                    return getRepoService().getTags(owner, repo);
                });
        generalRxHttpExecute(observable, subscriber);
    }

    public void switchRef(final String ref) {
        Uri uri = Uri.parse(fileModel.getUrl());
        final String owner = uri.getPathSegments().get(1);
        final String repo = uri.getPathSegments().get(2);
        final String path = Uri.encode(fileModel.getPath(), "/");
        HttpObserver<ResponseBody> observer = new HttpObserver<ResponseBody>() {
            @Override
            public void onError(Throwable error) {
                mView.hideLoading();
                mView.showErrorToast(getErrorTip(error));
            }

            @Override
            public void onSuccess(HttpResponse<ResponseBody> response) {
                try {
                    JSONObject json = new JSONObject(response.body().string());
                    fileModel.setSha(json.getString("sha"));
                    fileModel.setUrl(json.getString("url"));
                    fileModel.setHtmlUrl(json.getString("html_url"));
                    fileModel.setDownloadUrl(json.isNull("download_url") ? null : json.getString("download_url"));
                    editBaseSha = null;
                } catch (Exception e) {
                    mView.hideLoading();
                    mView.showErrorToast(String.valueOf(e.getMessage()));
                    return;
                }
                mView.onRefSwitched(ref);
                load(true);
            }
        };
        generalRxHttpExecute(new IObservableCreator<ResponseBody>() {
            @Override
            public Observable<Response<ResponseBody>> createObservable(boolean forceNetWork) {
                return getRepoService().getContentInfo(owner, repo, path, ref);
            }
        }, observer, false);
        mView.showLoading();
    }

    public FileModel getFileModel() {
        return fileModel;
    }

    public CommitFile getCommitFile() {
        return commitFile;
    }

    public ViewerActivity.ViewerType getViewerType() {
        return viewerType;
    }
    
    public boolean canEdit(){
        return fileModel != null
                && !GitHubHelper.isArchive(fileModel.getName())
                && !GitHubHelper.isImage(fileModel.getName());
    }

    private String editBaseSha;

    public void setEditBaseSha(String sha){
        editBaseSha = sha;
    }

    private String draftKey(){
        Uri uri = Uri.parse(fileModel.getUrl());
        String branch = uri.getQueryParameter("ref");
        return uri.getPathSegments().get(1) + "/" + uri.getPathSegments().get(2) + "/"
                + (branch == null ? "" : branch) + "/" + fileModel.getPath();
    }

    public EditDraft getDraft(){
        return daoSession.getEditDraftDao().load(draftKey());
    }

    public EditDraft buildDraft(String text){
        Uri uri = Uri.parse(fileModel.getUrl());
        return new EditDraft(
                draftKey(), uri.getPathSegments().get(1), uri.getPathSegments().get(2),
                uri.getQueryParameter("ref"), fileModel.getPath(), editBaseSha, text, new Date());
    }

    public void saveDraft(String text){
        daoSession.getEditDraftDao().insertOrReplace(buildDraft(text));
    }

    public void deleteDraft(){
        daoSession.getEditDraftDao().deleteByKey(draftKey());
    }

    public void loadRawForEdit(){
        HttpObserver<ResponseBody> httpObserver = new HttpObserver<ResponseBody>() {
            @Override
            public void onError(Throwable error) {
                mView.hideLoading();
                mView.showErrorToast(getErrorTip(error));
            }

            @Override
            public void onSuccess(HttpResponse<ResponseBody> response) {
                mView.hideLoading();
                try {
                    byte[] data = response.body().bytes();
                    editBaseSha = blobSha(data);
                    mView.showEditor(new String(data, "UTF-8"));
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        };
        generalRxHttpExecute(new IObservableCreator<ResponseBody>() {
            @Override
            public Observable<Response<ResponseBody>> createObservable(boolean forceNetWork) {
                return getRepoService().getFileAsStream(forceNetWork, fileModel.getUrl());
            }
        }, httpObserver, false);
        mView.showLoading();
    }

    public void commitFile(final String text, String message){
        Uri uri = Uri.parse(fileModel.getUrl());
        final String owner = uri.getPathSegments().get(1);
        final String repo = uri.getPathSegments().get(2);
        final String path = Uri.encode(fileModel.getPath(), "/");
        final ContentsRequestModel body = ContentsRequestModel.forCommit(
                message, text, editBaseSha, uri.getQueryParameter("ref"));   // ← editBaseSha

        HttpObserver<ResponseBody> httpObserver = new HttpObserver<ResponseBody>() {
            @Override
            public void onError(Throwable error) {
                mView.hideLoading();
                mView.showErrorToast(getErrorTip(error));
                mView.onCommitResult(false, text);
                String detail = error.getClass().getSimpleName() + ": " + error.getMessage();
                mView.showErrorToast(detail);
            }

            @Override
            public void onSuccess(HttpResponse<ResponseBody> response) {   // ← вот этот
                mView.hideLoading();
                try {
                    String newSha = new JSONObject(response.body().string())
                            .getJSONObject("content").getString("sha");
                    fileModel.setSha(newSha);
                } catch (Exception e) {
                    e.printStackTrace();
                }
                deleteDraft();                                              // ← добавить
                mView.onCommitResult(true, text);
            }
        };
        generalRxHttpExecute(new IObservableCreator<ResponseBody>() {
            @Override
            public Observable<Response<ResponseBody>> createObservable(boolean forceNetWork) {
                return getRepoService().commitFile(owner, repo, path, body);
            }
        }, httpObserver, false);
        mView.showLoading();
    }
    
    public void deleteFile(String message){
        Uri uri = Uri.parse(fileModel.getUrl());
        final String owner = uri.getPathSegments().get(1);
        final String repo = uri.getPathSegments().get(2);
        final String path = Uri.encode(fileModel.getPath(), "/");
        final ContentsRequestModel body = ContentsRequestModel.forDelete(
                message, fileModel.getSha(), uri.getQueryParameter("ref"));

        HttpObserver<ResponseBody> httpObserver = new HttpObserver<ResponseBody>() {
            @Override
            public void onError(Throwable error) {
                mView.hideLoading();
                mView.showErrorToast(getErrorTip(error));
            }

            @Override
            public void onSuccess(HttpResponse<ResponseBody> response) {
                mView.hideLoading();
                deleteDraft();
                mView.onDeleteSuccess();
            }
        };
        generalRxHttpExecute(new IObservableCreator<ResponseBody>() {
            @Override
            public Observable<Response<ResponseBody>> createObservable(boolean forceNetWork) {
                return getRepoService().deleteFile(owner, repo, path, body);
            }
        }, httpObserver, false);
        mView.showLoading();
    }
    
    private static <T> Observable<T> bodyOrError(Response<T> r){
        return r.isSuccessful() ? Observable.just(r.body())
            : Observable.<T>error(new RuntimeException(r.message()));
    }

    private static String parseSha(ResponseBody rb){
        try {
            return new JSONObject(rb.string()).getJSONObject("object").getString("sha");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static String blobSha(byte[] data){
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-1");
            md.update(("blob " + data.length + "\0").getBytes("UTF-8"));
            return String.format("%040x", new java.math.BigInteger(1, md.digest(data)));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public void commitToNewBranch(final String text, final String message){
        Uri uri = Uri.parse(fileModel.getUrl());
        final String owner = uri.getPathSegments().get(1);
        final String repo = uri.getPathSegments().get(2);
        final String path = Uri.encode(fileModel.getPath(), "/");
        final String ref = uri.getQueryParameter("ref");
        final String newBranch = AppData.INSTANCE.getLoggedUser().getLogin()
                + "-patch-" + (System.currentTimeMillis() / 1000);
        final RepoService service = getRepoService();

        Observable<String> baseObs = StringUtils.isBlank(ref)
                ? service.getRepoInfo(true, owner, repo)
                        .flatMap(r -> bodyOrError(r))
                        .map(repository -> repository.getDefaultBranch())
                : Observable.just(ref);

        final Observable<Response<ResponseBody>> chain = baseObs.flatMap(base ->
                service.getBranchRef(owner, repo, Uri.encode(base, "/"))
                        .flatMap(r -> bodyOrError(r))
                        .map(rb -> parseSha(rb))
                        .flatMap(sha -> service.createBranchRef(owner, repo,
                                RefRequestModel.of("refs/heads/" + newBranch, sha)))
                        .flatMap(r -> bodyOrError(r))
                        .flatMap(x -> service.commitFile(owner, repo, path,
                                ContentsRequestModel.forCommit(message, text, editBaseSha, newBranch)))
                        .flatMap(r -> bodyOrError(r))
                        .flatMap(x -> service.createPullRequest(owner, repo,
                                PullRequestRequestModel.of(message.split("\n", 2)[0], newBranch, base,
                                        message.contains("\n") ? message.split("\n", 2)[1].trim() : ""))));

        HttpObserver<ResponseBody> httpObserver = new HttpObserver<ResponseBody>() {
            @Override
            public void onError(Throwable error) {
                mView.hideLoading();
                mView.onCommitResult(false, text);
            }

            @Override
            public void onSuccess(HttpResponse<ResponseBody> response) {
                mView.hideLoading();
                deleteDraft();
                String url = null;
                try {
                    url = new JSONObject(response.body().string()).getString("html_url");
                } catch (Exception e) {
                    e.printStackTrace();
                }
                mView.onPullRequestCreated(url);
            }
        };
        generalRxHttpExecute(new IObservableCreator<ResponseBody>() {
            @Override
            public Observable<Response<ResponseBody>> createObservable(boolean forceNetWork) {
                return chain;
            }
        }, httpObserver, false);
        mView.showLoading();
    }
    
    private static String jsonString(ResponseBody rb, String... keys){
        try {
            JSONObject o = new JSONObject(rb.string());
            for (int i = 0; i < keys.length - 1; i++) o = o.getJSONObject(keys[i]);
            return o.getString(keys[keys.length - 1]);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static RequestBody jsonBody(JSONObject o){
        return RequestBody.create(MediaType.parse("application/json"), o.toString());
    }

    private static RequestBody treeBody(String baseTree, String oldPath, String newPath, String blobSha){
        try {
            JSONArray tree = new JSONArray()
                    .put(new JSONObject().put("path", oldPath).put("mode", "100644")
                            .put("type", "blob").put("sha", JSONObject.NULL))
                    .put(new JSONObject().put("path", newPath).put("mode", "100644")
                            .put("type", "blob").put("sha", blobSha));
            return jsonBody(new JSONObject().put("base_tree", baseTree).put("tree", tree));
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
    }

    private static RequestBody commitBody(String message, String tree, String parent){
        try {
            return jsonBody(new JSONObject().put("message", message).put("tree", tree)
                    .put("parents", new JSONArray().put(parent)));
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
    }

    private static RequestBody refBody(String sha){
        try {
            return jsonBody(new JSONObject().put("sha", sha));
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
    }

    private Observable<Response<ResponseBody>> ensureNotExists(Response<ResponseBody> r){
        if (r.code() == 404) return Observable.just(r);
        return Observable.<Response<ResponseBody>>error(new RuntimeException(
                r.isSuccessful() ? getString(R.string.rename_target_exists) : r.message()));
    }

    public interface DirsCallback {
        void onDirs(ArrayList<String> names);
    }
    
    public void loadDirs(final String path, final DirsCallback callback) {
        Uri uri = Uri.parse(fileModel.getUrl());
        final String owner = uri.getPathSegments().get(1);
        final String repo = uri.getPathSegments().get(2);
        final String ref = uri.getQueryParameter("ref");
        HttpObserver<ArrayList<FileModel>> observer = new HttpObserver<ArrayList<FileModel>>() {
            @Override
            public void onError(Throwable error) {
                mView.showErrorToast(getErrorTip(error));
            }
    
            @Override
            public void onSuccess(HttpResponse<ArrayList<FileModel>> response) {
                ArrayList<String> names = new ArrayList<>();
                for (FileModel file : response.body()) {
                    if (file.isDir()) names.add(file.getName());
                }
                callback.onDirs(names);
            }
        };
        generalRxHttpExecute(new IObservableCreator<ArrayList<FileModel>>() {
            @Override
            public Observable<Response<ArrayList<FileModel>>> createObservable(boolean forceNetWork) {
                return getRepoService().getRepoFiles(true, owner, repo, Uri.encode(path, "/"), ref);
            }
        }, observer, false);
    }

    public void renameFile(final String newPath, final String message){
        Uri uri = Uri.parse(fileModel.getUrl());
        final String owner = uri.getPathSegments().get(1);
        final String repo = uri.getPathSegments().get(2);
        final String ref = uri.getQueryParameter("ref");
        final String oldPath = fileModel.getPath();
        final String encOld = Uri.encode(oldPath, "/");
        final String encNew = Uri.encode(newPath, "/");
        final RepoService service = getRepoService();

        Observable<String> baseObs = StringUtils.isBlank(ref)
                ? service.getRepoInfo(true, owner, repo)
                        .flatMap(r -> bodyOrError(r))
                        .map(repository -> repository.getDefaultBranch())
                : Observable.just(ref);

        final Observable<Response<ResponseBody>> chain = baseObs.flatMap(base -> {
            final String encBase = Uri.encode(base, "/");
            return service.getContentInfo(owner, repo, encNew, base)
                    .flatMap(r -> ensureNotExists(r))
                    .flatMap(x -> service.getContentInfo(owner, repo, encOld, base))
                    .flatMap(r -> bodyOrError(r))
                    .map(rb -> jsonString(rb, "sha"))
                    .flatMap(blobSha -> service.getBranchRef(owner, repo, encBase)
                            .flatMap(r -> bodyOrError(r))
                            .map(rb -> jsonString(rb, "object", "sha"))
                            .flatMap(headSha -> service.getGitCommit(owner, repo, headSha)
                                    .flatMap(r -> bodyOrError(r))
                                    .map(rb -> jsonString(rb, "tree", "sha"))
                                    .flatMap(treeSha -> service.createGitTree(owner, repo,
                                            treeBody(treeSha, oldPath, newPath, blobSha)))
                                    .flatMap(r -> bodyOrError(r))
                                    .map(rb -> jsonString(rb, "sha"))
                                    .flatMap(newTree -> service.createGitCommit(owner, repo,
                                            commitBody(message, newTree, headSha)))
                                    .flatMap(r -> bodyOrError(r))
                                    .map(rb -> jsonString(rb, "sha"))
                                    .flatMap(commitSha -> service.updateBranchRef(owner, repo,
                                            encBase, refBody(commitSha)))));
        });

        HttpObserver<ResponseBody> httpObserver = new HttpObserver<ResponseBody>() {
            @Override
            public void onError(Throwable error) {
                mView.hideLoading();
                mView.showErrorToast(getErrorTip(error));
            }

            @Override
            public void onSuccess(HttpResponse<ResponseBody> response) {
                mView.hideLoading();
                deleteDraft();
                mView.onRenameSuccess();
            }
        };
        generalRxHttpExecute(new IObservableCreator<ResponseBody>() {
            @Override
            public Observable<Response<ResponseBody>> createObservable(boolean forceNetWork) {
                return chain;
            }
        }, httpObserver, false);
        mView.showLoading();
    }
    
    private boolean canWrite;

    public boolean hasWritePermission(){
        return canWrite;
    }

    private void loadWritePermission(){
        Uri uri = Uri.parse(fileModel.getUrl());
        final String owner = uri.getPathSegments().get(1);
        final String repoName = uri.getPathSegments().get(2);
        HttpObserver<Repository> httpObserver = new HttpObserver<Repository>() {
            @Override
            public void onError(Throwable error) {
                // права неизвестны, кнопки остаются скрытыми
            }

            @Override
            public void onSuccess(HttpResponse<Repository> response) {
                RepositoryPermissions p = response.body().getPermissions();
                canWrite = p != null && (p.isAdmin() || p.isPush());
                mView.onWritePermissionLoaded();
            }
        };
        generalRxHttpExecute(new IObservableCreator<Repository>() {
            @Override
            public Observable<Response<Repository>> createObservable(boolean forceNetWork) {
                return getRepoService().getRepoInfo(forceNetWork, owner, repoName);
            }
        }, httpObserver, false);
    }
}
