

package com.maohub.ui.activity;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import android.view.Menu;
import android.view.MenuItem;

import com.maohub.util.AutoAccess;
import com.maohub.R;
import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.mvp.model.CommitFile;
import com.maohub.mvp.model.FileModel;
import com.maohub.ui.activity.base.SingleFragmentActivity;
import com.maohub.ui.fragment.ViewerFragment;
import com.maohub.util.AppOpener;
import com.maohub.util.AppUtils;
import com.maohub.util.BundleHelper;
import com.maohub.util.StringUtils;

/**
 * Created by ThirtyDegreesRay on 2017/8/19 15:05:44
 */

public class ViewerActivity extends SingleFragmentActivity<IBaseContract.Presenter, ViewerFragment> {

    public static CommitFile pendingCommitFile;

    public enum ViewerType{
        RepoFile, MarkDown, DiffFile, Image, HtmlSource
    }

    public static void showHtmlSource(@NonNull Context context, @NonNull String title,
                                    @NonNull String htmlSource){
        Intent intent = new Intent(context, ViewerActivity.class);
        intent.putExtras(BundleHelper.builder().put("viewerType", ViewerType.HtmlSource)
                .put("title", title).put("source", htmlSource).build());
        open(context, intent);
    }

    public static void showMdSource(@NonNull Context context, @NonNull String title,
                                    @NonNull String mdSource){
        Intent intent = new Intent(context, ViewerActivity.class);
        intent.putExtras(BundleHelper.builder().put("viewerType", ViewerType.MarkDown)
                .put("title", title).put("source", mdSource).build());
        open(context, intent);
    }

    public static void showImage(@NonNull Context context, @NonNull String imageUrl){
        String title = imageUrl.substring(imageUrl.lastIndexOf("/") + 1);
        showImage(context, title, imageUrl);
    }

    public static void showImage(@NonNull Context context, @NonNull String title,
                                 @NonNull String imageUrl){
        Intent intent = new Intent(context, ViewerActivity.class);
        intent.putExtras(BundleHelper.builder().put("viewerType", ViewerType.Image)
                .put("title", title).put("imageUrl", imageUrl).build());
        open(context, intent);
    }

    public static void showFromFiles(@NonNull Context context, @NonNull FileModel fileModel,
                                    @Nullable String repoName, boolean canDelete) {
        Intent intent = new Intent(context, ViewerActivity.class);
        intent.putExtras(BundleHelper.builder().put("viewerType", ViewerType.RepoFile)
                .put("fileModel", fileModel).put("repoName", repoName).build());
        intent.putExtra("canDelete", canDelete);
        open(context, intent);
    }

    public static void show(@NonNull Context context, @NonNull String url
            , @Nullable String htmlUrl){
        show(context, url, htmlUrl, null);
    }

    public static void show(@NonNull Context context, @NonNull String url
            , @Nullable String htmlUrl, @Nullable String downloadUrl){
        FileModel fileModel = new FileModel();
        fileModel.setHtmlUrl(htmlUrl);
        fileModel.setDownloadUrl(downloadUrl);
        fileModel.setUrl(url);
        fileModel.setName(url.substring(url.lastIndexOf("/") + 1,
                url.contains("?") ? url.indexOf("?") : url.length()));
        show(context, fileModel);
    }

    public static void show(@NonNull Context context, @NonNull FileModel fileModel){
        show(context, fileModel, null);
    }

    public static void show(@NonNull Context context, @NonNull FileModel fileModel
            , @Nullable String repoName){
        Intent intent = new Intent(context, ViewerActivity.class);
        intent.putExtras(BundleHelper.builder().put("viewerType", ViewerType.RepoFile)
                .put("fileModel", fileModel).put("repoName", repoName).build());
        open(context, intent);
    }

    public static void showForDiff(@NonNull Context context, @NonNull CommitFile commitFile){
        pendingCommitFile = commitFile;
        Intent intent = new Intent(context, ViewerActivity.class);
        intent.putExtras(BundleHelper.builder().put("viewerType", ViewerType.DiffFile).build());
        open(context, intent);
    }

    @AutoAccess ViewerType viewerType;

    @AutoAccess FileModel fileModel;
    CommitFile commitFile;
    @AutoAccess String repoName;

    @AutoAccess String title;
    @AutoAccess String source;

    @AutoAccess String imageUrl;

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        if(fileModel != null || commitFile != null || imageUrl != null)
            getMenuInflater().inflate(R.menu.menu_viewer, menu);
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    protected void initView(Bundle savedInstanceState) {
        if (ViewerType.DiffFile.equals(viewerType)) commitFile = pendingCommitFile;
        super.initView(savedInstanceState);
        setToolbarTitle("");
    }

    @Override
    protected ViewerFragment createFragment() {
        ViewerFragment fragment;
        if(ViewerType.RepoFile.equals(viewerType)){
            fragment = ViewerFragment.create(fileModel);
        } else if(ViewerType.DiffFile.equals(viewerType)){
            fragment = ViewerFragment.createForDiff(commitFile);
        } else if(ViewerType.Image.equals(viewerType)){
            fragment = ViewerFragment.createForImage(title, imageUrl);
        } else if(ViewerType.HtmlSource.equals(viewerType)){
            fragment = ViewerFragment.createForHtml(title, source);
        } else {
            fragment = ViewerFragment.createForMd(title, source);
        }
        return fragment;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if(item.getItemId() == android.R.id.home)
            return super.onOptionsItemSelected(item);
        if(item.getItemId() == R.id.action_fullscreen){
            intoFullScreen();
            return true;
        }
        String htmlUrl = null;
        if(fileModel != null) htmlUrl = fileModel.getHtmlUrl();
        if(commitFile != null) htmlUrl = commitFile.getBlobUrl();
        if(imageUrl != null) htmlUrl = imageUrl;
        if(!StringUtils.isBlank(htmlUrl)){
            if (item.getItemId() == R.id.action_open_in_browser) {
                AppOpener.openInCustomTabsOrBrowser(getActivity(), htmlUrl);
                return true;
            } else if (item.getItemId() == R.id.action_share) {
                AppOpener.shareText(getActivity(), htmlUrl);
                return true;
            } else if (item.getItemId() == R.id.action_copy_url) {
                AppUtils.copyToClipboard(getActivity(), htmlUrl);
                return true;
            }
        }

        if (item.getItemId() == R.id.action_view_file) {
            ViewerActivity.show(getActivity(), commitFile.getContentsUrl(),
                    commitFile.getBlobUrl(), commitFile.getRawUrl());
            return true;
        } else if (item.getItemId() == R.id.action_download) {
            String downloadUrl ;
            String fileName ;
            if(fileModel != null){
                downloadUrl = fileModel.getDownloadUrl();
                fileName = fileModel.getName();
                if(!StringUtils.isBlank(repoName)) fileName = repoName.concat("-").concat(fileName);
            } else {
                downloadUrl = imageUrl;
                fileName = title;
            }
            AppOpener.startDownload(getActivity(), downloadUrl, fileName);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
    
    public static final int EDIT_FILE_REQUEST_CODE = 101;
    
    public String getViewerTitle() {
        if (ViewerType.RepoFile.equals(viewerType)) return fileModel.getName();
        if (ViewerType.DiffFile.equals(viewerType)) return commitFile.getShortFileName();
        return title;
    }
    
    private static void open(Context context, Intent intent) {
        android.os.Bundle image = com.maohub.ui.fragment.ImageViewerFragment.argsFrom(intent.getExtras());
        if (image != null) {
            java.util.ArrayList<android.os.Bundle> one = new java.util.ArrayList<>();
            one.add(image);
            openPager(context, one, 0);
            return;
        }
        if (context instanceof MainActivity) {
            ((MainActivity) context).pushScreen(
                    com.maohub.ui.fragment.ViewerScreenFragment.create(intent.getExtras()), "sub");
            return;
        }
        context.startActivity(intent);
    }
    
    private static void openPager(Context context,
                                java.util.ArrayList<android.os.Bundle> items, int index) {
        android.os.Bundle args = new android.os.Bundle();
                    com.maohub.ui.fragment.ImagePagerFragment.pendingItems = items;
        args.putInt("index", index);
        if (context instanceof MainActivity) {
            ((MainActivity) context).pushScreen(
                    com.maohub.ui.fragment.ImagePagerFragment.create(args), "image");
        } else {
            context.startActivity(new Intent(context, ImageViewerActivity.class).putExtras(args));
        }
    }
    
    public static void showFolderImages(Context context, java.util.List<FileModel> files,
                                        FileModel clicked, String repoName, boolean canDelete) {
        java.util.ArrayList<android.os.Bundle> items = new java.util.ArrayList<>();
        int index = 0;
        for (FileModel file : files) {
            android.os.Bundle extras = BundleHelper.builder().put("viewerType", ViewerType.RepoFile)
                    .put("fileModel", file).put("repoName", repoName).build();
            extras.putBoolean("canDelete", canDelete);
            android.os.Bundle item = com.maohub.ui.fragment.ImageViewerFragment.argsFrom(extras);
            if (item == null || file.isDir()) continue;
            if (file == clicked) index = items.size();
            items.add(item);
        }
        if (!items.isEmpty()) openPager(context, items, index);
    }
    
    /** false, если нажатой картинки нет в списке. */
    public static boolean showPageImages(Context context, org.json.JSONArray images, String clicked) {
        java.util.ArrayList<android.os.Bundle> items = new java.util.ArrayList<>();
        int index = -1;
        for (int i = 0; i < images.length(); i++) {
            org.json.JSONObject image = images.optJSONObject(i);
            String src = image.optString("src"), name = image.optString("name");
            android.os.Bundle extras = BundleHelper.builder().put("viewerType", ViewerType.Image)
                    .put("imageUrl", src)
                    .put("title", name.substring(name.lastIndexOf('/') + 1)).build();
            android.os.Bundle item = com.maohub.ui.fragment.ImageViewerFragment.argsFrom(extras);
            if (item == null) continue;
            if (clicked.equals(src) || clicked.equals(image.optString("href"))) index = items.size();
            items.add(item);
        }
        if (index < 0) return false;
        openPager(context, items, index);
        return true;
    }
    
    public static void showVector(Context context, FileModel model, java.io.File svg) {
        android.os.Bundle item = new android.os.Bundle();
        item.putString("svgFile", svg.getPath());
        item.putString("url", model.getDownloadUrl());
        item.putString("pageUrl", model.getHtmlUrl());
        item.putString("name", model.getName());
        item.putString("downloadName", model.getName());
        java.util.ArrayList<android.os.Bundle> items = new java.util.ArrayList<>();
        items.add(item);
        openPager(context, items, 0);
    }
}
