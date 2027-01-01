

package com.maohub.mvp.presenter;

import android.net.Uri;
import android.content.ContentResolver;
import androidx.annotation.NonNull;

import com.maohub.util.AutoAccess;
import com.maohub.common.SizedMap;
import com.maohub.dao.DaoSession;
import com.maohub.dao.EditDraft;
import com.maohub.http.RepoService;
import com.maohub.http.core.HttpObserver;
import com.maohub.http.core.HttpResponse;
import com.maohub.http.error.HttpPageNoFoundError;
import com.maohub.http.model.ContentsRequestModel;
import com.maohub.mvp.contract.IRepoFilesContract;
import com.maohub.mvp.model.FileModel;
import com.maohub.mvp.model.FilePath;
import com.maohub.mvp.model.Repository;
import com.maohub.mvp.presenter.base.BasePagerPresenter;
import com.maohub.R;
import com.maohub.util.GitData;
import com.maohub.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.Map;
import java.util.List;

import javax.inject.Inject;

import okhttp3.ResponseBody;

import retrofit2.Response;
import io.reactivex.rxjava3.core.Observable;

/**
 * Created by ThirtyDegreesRay on 2017/8/14 16:06:30
 */

public class RepoFilesPresenter extends BasePagerPresenter<IRepoFilesContract.View>
        implements IRepoFilesContract.Presenter{

    private Map<String, ArrayList<FileModel>> cacheMap;
    @AutoAccess Repository repo ;
    @AutoAccess String curPath = "";
    @AutoAccess String curBranch = "";
    private ArrayList<FilePath> filePath;
    private FilePath homePath ;

    @Inject
    public RepoFilesPresenter(DaoSession daoSession) {
        super(daoSession);
        cacheMap = new SizedMap<>();
        filePath = new ArrayList<>();
        homePath = new FilePath("", "");
        filePath.add(homePath);
    }

    @Override
    public void onViewInitialized() {
        super.onViewInitialized();
    }

    @Override
    protected void loadData() {
        loadFiles(curPath, false);
    }

    @Override
    public void loadFiles(boolean isReload) {
        loadFiles(curPath, isReload);
    }

    @Override
    public void loadFiles(@NonNull String path, boolean isReload) {
        curPath = path;
        if (isReload) cacheMap.clear();
        curBranch = StringUtils.isBlank(curBranch) ? repo.getDefaultBranch() : curBranch;
        updateFilePath();
        ArrayList<FileModel> filesCache = cacheMap.get(getCacheKey());
        if(!isReload && filesCache != null){
            mView.showFiles(filesCache);
            return ;
        }

        mView.showLoading();
        HttpObserver<ArrayList<FileModel>> httpObserver =
                new HttpObserver<ArrayList<FileModel>>() {
                    @Override
                    public void onError(Throwable error) {
                        if(error instanceof HttpPageNoFoundError){
                            mView.showFiles(new ArrayList<FileModel>());
                        }else{
                            mView.showLoadError(getErrorTip(error));
                        }
                        mView.hideLoading();
                    }

                    @Override
                    public void onSuccess(HttpResponse<ArrayList<FileModel>> response) {
                        sort(response.body());
                        cacheMap.put(getCacheKey(), response.body());
                        mView.showFiles(response.body());
                        mView.hideLoading();
                    }
                };
        generalRxHttpExecute(new IObservableCreator<ArrayList<FileModel>>() {
            @Override
            public Observable<Response<ArrayList<FileModel>>> createObservable(boolean forceNetWork) {
                return getRepoService().getRepoFiles(true, repo.getOwner().getLogin(),
                        repo.getName(), curPath, curBranch);
            }
        }, httpObserver, false);
    }

    @Override
    public boolean goBack() {
        if(!StringUtils.isBlank(curPath)){
            curPath = curPath.contains("/") ?
                    curPath.substring(0, curPath.lastIndexOf("/")) : "";
            loadFiles(false);
            return true;
        }
        return false;
    }

    @Override
    public void goHome() {
        if(curPath.equals("")) return;
        curPath = "";
        loadFiles(false);
    }

    private void sort(ArrayList<FileModel> oriList){
        Collections.sort(oriList, new Comparator<FileModel>() {
            @Override
            public int compare(FileModel o1, FileModel o2) {
                if(!o1.getType().equals(o2.getType())){
                    return o1.isDir() ? -1 : 1;
                }
                return 0;
            }
        });
    }

    private String getCacheKey(){
        return curBranch + "-" + curPath;
    }

    public String getCurPath() {
        return curPath;
    }

    public void setCurPath(String curPath) {
        this.curPath = curPath;
    }

    public ArrayList<FilePath> getFilePath(){
        return filePath;
    }

    private void updateFilePath(){
        filePath.clear();
        filePath.add(homePath);
        if(!StringUtils.isBlank(curPath)){
            String[] pathArray = curPath.split("/");
            for(int i = 0; i < pathArray.length; i++){
                String name = pathArray[i];
                String fullPath = "";
                for(int j = 0; j <= i; j++){
                    fullPath = fullPath.concat(pathArray[j]).concat("/");
                }
                fullPath = fullPath.endsWith("/") ?
                        fullPath.substring(0, fullPath.length() - 1) : fullPath;
                FilePath path = new FilePath(name, fullPath);
                filePath.add(path);
            }
        }
        mView.showFilePath(filePath);
    }

    public String getRepoName(){
        return repo.getName();
    }

    public void setCurBranch(String curBranch) {
        this.curBranch = curBranch;
        curPath = "";
    }
    
    public void createFile(final String path, final String text, String message){
        final String owner = repo.getOwner().getLogin();
        final String repoName = repo.getName();
        final String encPath = Uri.encode(path, "/");
        final ContentsRequestModel body = ContentsRequestModel.forCommit(
                message, text, null, StringUtils.isBlank(curBranch) ? null : curBranch);

        HttpObserver<ResponseBody> httpObserver = new HttpObserver<ResponseBody>() {
            @Override
            public void onError(Throwable error) {
                mView.hideLoading();
                daoSession.getEditDraftDao().insertOrReplace(new EditDraft(
                        owner + "/" + repoName + "/" + curBranch + "/" + path,
                        owner, repoName, curBranch, path, null, text, new Date()));
                mView.showErrorToast(getString(R.string.commit_failed_draft_saved));
            }

            @Override
            public void onSuccess(HttpResponse<ResponseBody> response) {
                mView.hideLoading();
                mView.onFileCreated();
            }
        };
        generalRxHttpExecute(new IObservableCreator<ResponseBody>() {
            @Override
            public Observable<Response<ResponseBody>> createObservable(boolean forceNetWork) {
                return getRepoService().commitFile(owner, repoName, encPath, body);
            }
        }, httpObserver, false);
        mView.showLoading();
    }
    
    public void uploadFiles(final ContentResolver resolver, final List<Uri> uris,
                            final List<String> names, final String dir, final String message){
        final String owner = repo.getOwner().getLogin();
        final String repoName = repo.getName();
        final String ref = curBranch;
        final String tooLarge = getString(R.string.upload_too_large);
        final RepoService service = getRepoService();

        Observable<String> baseObs = StringUtils.isBlank(ref)
                ? service.getRepoInfo(true, owner, repoName)
                        .flatMap(r -> GitData.bodyOrError(r))
                        .map(repository -> repository.getDefaultBranch())
                : Observable.just(ref);

        final Observable<Response<ResponseBody>> chain = baseObs.flatMap(base -> {
            final String encBase = Uri.encode(base, "/");
            return Observable.range(0, uris.size())
                    .concatMap(i -> service.createGitBlob(owner, repoName,
                                    GitData.blobBody(GitData.readBase64(resolver, uris.get(i), tooLarge)))
                            .flatMap(r -> GitData.bodyOrError(r))
                            .map(rb -> new String[]{
                                    StringUtils.isBlank(dir) ? names.get(i) : dir + "/" + names.get(i),
                                    GitData.jsonString(rb, "sha")}))
                    .toList()
                    .toObservable()
                    .flatMap(entries -> service.getBranchRef(owner, repoName, encBase)
                            .flatMap(r -> GitData.bodyOrError(r))
                            .map(rb -> GitData.jsonString(rb, "object", "sha"))
                            .flatMap(headSha -> service.getGitCommit(owner, repoName, headSha)
                                    .flatMap(r -> GitData.bodyOrError(r))
                                    .map(rb -> GitData.jsonString(rb, "tree", "sha"))
                                    .flatMap(treeSha -> service.createGitTree(owner, repoName,
                                            GitData.treeBody(treeSha, entries)))
                                    .flatMap(r -> GitData.bodyOrError(r))
                                    .map(rb -> GitData.jsonString(rb, "sha"))
                                    .flatMap(newTree -> service.createGitCommit(owner, repoName,
                                            GitData.commitBody(message, newTree, headSha)))
                                    .flatMap(r -> GitData.bodyOrError(r))
                                    .map(rb -> GitData.jsonString(rb, "sha"))
                                    .flatMap(commitSha -> service.updateBranchRef(owner, repoName,
                                            encBase, GitData.refBody(commitSha)))));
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
                mView.onFilesUploaded();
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
    
    public void loadDirs(final String path, final ViewerPresenter.DirsCallback callback) {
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
                return getRepoService().getRepoFiles(true, repo.getOwner().getLogin(),
                        repo.getName(), Uri.encode(path, "/"), curBranch);
            }
        }, observer, false);
    }
}
