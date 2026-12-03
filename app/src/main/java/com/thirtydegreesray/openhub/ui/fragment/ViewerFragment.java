

package com.thirtydegreesray.openhub.ui.fragment;

import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ProgressBar;

import com.afollestad.materialdialogs.DialogAction;
import com.afollestad.materialdialogs.MaterialDialog;

import io.github.rosemoe.sora.widget.CodeEditor;

import com.thirtydegreesray.dataautoaccess.annotation.AutoAccess;
import com.thirtydegreesray.openhub.R;
import com.thirtydegreesray.openhub.dao.EditDraft;
import com.thirtydegreesray.openhub.inject.component.AppComponent;
import com.thirtydegreesray.openhub.inject.component.DaggerFragmentComponent;
import com.thirtydegreesray.openhub.inject.module.FragmentModule;
import com.thirtydegreesray.openhub.mvp.contract.IViewerContract;
import com.thirtydegreesray.openhub.mvp.model.CommitFile;
import com.thirtydegreesray.openhub.mvp.model.FileModel;
import com.thirtydegreesray.openhub.mvp.presenter.ViewerPresenter;
import com.thirtydegreesray.openhub.ui.activity.CodeEditorActivity;
import com.thirtydegreesray.openhub.ui.activity.MarkdownEditorActivity;
import com.thirtydegreesray.openhub.ui.activity.ViewerActivity;
import com.thirtydegreesray.openhub.ui.fragment.base.BaseFragment;
import com.thirtydegreesray.openhub.ui.widget.webview.CodeWebView;
import com.thirtydegreesray.openhub.util.AppOpener;
import com.thirtydegreesray.openhub.util.AppUtils;
import com.thirtydegreesray.openhub.util.BundleHelper;
import com.thirtydegreesray.openhub.util.CodeHighlighter;
import com.thirtydegreesray.openhub.util.PrefUtils;
import com.thirtydegreesray.openhub.util.StringUtils;

import butterknife.BindView;

/**
 * Created by ThirtyDegreesRay on 2017/8/19 15:59:55
 */

public class ViewerFragment extends BaseFragment<ViewerPresenter>
        implements IViewerContract.View,
        CodeWebView.ContentChangedListener{

    @BindView(R.id.web_view) CodeWebView webView;
    @BindView(R.id.code_view) CodeEditor codeView;
    @BindView(R.id.loader) ProgressBar loader;

    @AutoAccess boolean wrap = false;
    //store scroll y percent, recover position when needed
    @AutoAccess float scrollYPercent = 0;

    @NonNull
    public static ViewerFragment createForHtml(@NonNull String title, @NonNull String htmlSource) {
        ViewerFragment fragment = new ViewerFragment();
        fragment.setArguments(BundleHelper.builder().put("viewerType", ViewerActivity.ViewerType.HtmlSource)
                .put("title", title).put("source", htmlSource).build());
        return fragment;
    }

    @NonNull
    public static ViewerFragment createForMd(@NonNull String title, @NonNull String mdSource) {
        ViewerFragment fragment = new ViewerFragment();
        fragment.setArguments(BundleHelper.builder().put("viewerType", ViewerActivity.ViewerType.MarkDown)
                .put("title", title).put("source", mdSource).build());
        return fragment;
    }

    @NonNull
    public static ViewerFragment createForImage(@NonNull String title, @NonNull String imageUrl) {
        ViewerFragment fragment = new ViewerFragment();
        fragment.setArguments(BundleHelper.builder().put("viewerType", ViewerActivity.ViewerType.Image)
                .put("title", title).put("imageUrl", imageUrl).build());
        return fragment;
    }

    @NonNull
    public static ViewerFragment create(@NonNull FileModel fileModel) {
        ViewerFragment fragment = new ViewerFragment();
        fragment.setArguments(BundleHelper.builder().put("viewerType", ViewerActivity.ViewerType.RepoFile)
                .put("fileModel", fileModel).build());
        return fragment;
    }

    @NonNull
    public static ViewerFragment createForDiff(@NonNull CommitFile commitFile) {
        ViewerFragment fragment = new ViewerFragment();
        fragment.setArguments(BundleHelper.builder().put("viewerType", ViewerActivity.ViewerType.DiffFile)
                .put("commitFile", commitFile).build());
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setHasOptionsMenu(true);
    }

    @Override
    protected int getLayoutId() {
        return R.layout.fragment_viewer;
    }

    @Override
    protected void setupFragmentComponent(AppComponent appComponent) {
        DaggerFragmentComponent.builder()
                .appComponent(appComponent)
                .fragmentModule(new FragmentModule(this))
                .build()
                .inject(this);
    }

    @Override
    protected void initFragment(Bundle savedInstanceState) {
        wrap = PrefUtils.isCodeWrap();
        loader.setVisibility(View.VISIBLE);
        loader.setIndeterminate(true);
    }

    @Override
    public void onPrepareOptionsMenu(Menu menu) {
        super.onPrepareOptionsMenu(menu);
        MenuItem menuItemEdit = menu.findItem(R.id.action_edit);
            menuItemEdit.setVisible(false);
        MenuItem menuItemDelete = menu.findItem(R.id.action_delete_file);
            menuItemDelete.setVisible(false);
        MenuItem menuItemRename = menu.findItem(R.id.action_rename_file);
            menuItemRename.setVisible(false);
        MenuItem menuItem = menu.findItem(R.id.action_wrap_lines);
        MenuItem menuItemDownload = menu.findItem(R.id.action_download);
        MenuItem menuItemViewFile = menu.findItem(R.id.action_view_file);
        MenuItem menuItemRefresh = menu.findItem(R.id.action_refresh);
        if(ViewerActivity.ViewerType.RepoFile.equals(mPresenter.getViewerType())) {
            menuItemEdit.setVisible(mPresenter.canEdit());
            menuItemDelete.setVisible(true);
            menuItemRename.setVisible(true);
            menuItemEdit.setVisible(mPresenter.canEdit() && mPresenter.hasWritePermission());
            menuItemDelete.setVisible(mPresenter.hasWritePermission());
            menuItemRename.setVisible(mPresenter.hasWritePermission());
            menuItem.setVisible(mPresenter.isCode() && !StringUtils.isBlank(mPresenter.getDownloadSource()));
            menuItem.setChecked(wrap);
            menuItemDownload.setVisible(!StringUtils.isBlank(mPresenter.getFileModel().getDownloadUrl()));
            menuItemViewFile.setVisible(false);
            menuItemRefresh.setVisible(true);
        } else if(ViewerActivity.ViewerType.DiffFile.equals(mPresenter.getViewerType())){
            menuItem.setVisible(true);
            menuItem.setChecked(wrap);
            menuItemDownload.setVisible(false);
            menuItemViewFile.setVisible(!StringUtils.isBlank(mPresenter.getCommitFile().getContentsUrl()));
            menuItemRefresh.setVisible(false);
        } else if(ViewerActivity.ViewerType.Image.equals(mPresenter.getViewerType())) {
            menuItem.setVisible(false);
            menuItemViewFile.setVisible(false);
            menuItemRefresh.setVisible(false);
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if(item.getItemId() == R.id.action_wrap_lines){
            item.setChecked(!item.isChecked());
            wrap = item.isChecked();
            PrefUtils.set(PrefUtils.CODE_WRAP, wrap);
            if(ViewerActivity.ViewerType.RepoFile.equals(mPresenter.getViewerType())){
                loadCode(mPresenter.getDownloadSource(), mPresenter.getExtension());
            } else if(ViewerActivity.ViewerType.DiffFile.equals(mPresenter.getViewerType())){
                loadDiffFile(mPresenter.getCommitFile().getPatch());
            }
            return true;
        } else if(item.getItemId() == R.id.action_refresh){
            refresh();
            return true;
        } else if(item.getItemId() == R.id.action_edit){
            EditDraft draft = mPresenter.getDraft();
            if(draft == null){
                mPresenter.loadRawForEdit();
            } else {
                showDraftDialog(draft);
            }
            return true;
        } else if(item.getItemId() == R.id.action_delete_file){
            showDeleteDialog();
            return true;
        } else if(item.getItemId() == R.id.action_rename_file){
            showRenameDialog();
            ;return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void loadImageUrl(@NonNull String url) {
        webView.loadImage(url);
        webView.setContentChangedListener(this);
    }

    @Override
    public void loadMdText(@NonNull String text, @NonNull String baseUrl) {
        webView.setMdSource(text, baseUrl);
        webView.setContentChangedListener(this);
        loader.setVisibility(View.VISIBLE);
        loader.setIndeterminate(false);
    }

    @Override
    public void loadCode(@NonNull String text, @Nullable String extension) {
        webView.setVisibility(View.GONE);
        codeView.setVisibility(View.VISIBLE);
        codeView.setEditable(false);
        codeView.setText(text);
        codeView.setTextSize(PrefUtils.getCodeFontSize());
        codeView.setWordwrap(wrap);
        codeView.setLineNumberEnabled(PrefUtils.isCodeLineNumbers());
        codeView.setPinLineNumber(PrefUtils.isCodeLineNumbersPin());
        CodeHighlighter.apply(codeView, "f." + extension, AppUtils.isNightMode());
        loader.setVisibility(View.GONE);
        getActivity().invalidateOptionsMenu();
    }

    @Override
    public void loadDiffFile(@NonNull String text) {
        webView.setDiffFileSource(text, wrap);
        webView.setContentChangedListener(this);
        getActivity().invalidateOptionsMenu();
        loader.setVisibility(View.VISIBLE);
        loader.setIndeterminate(false);
    }

    @Override
    public void loadHtmlSource(@NonNull String htmlSource) {
        webView.setHtmlSource(htmlSource);
        webView.setContentChangedListener(this);
        loader.setVisibility(View.VISIBLE);
        loader.setIndeterminate(false);
    }

    @Override
    public void showLoading() {
        super.showLoading();
        loader.setVisibility(View.VISIBLE);
        loader.setIndeterminate(true);
    }

    @Override
    public void hideLoading() {
        super.hideLoading();
        loader.setVisibility(View.GONE);
    }

    public void refresh() {
        mPresenter.load(true);
    }

    @Override
    public void onContentChanged(int progress) {
        if (loader != null) {
            loader.setProgress(progress);
            if (progress == 100) {
                loader.setVisibility(View.GONE);
                //delay 300 mills, in case of content height unavailable
                webView.postDelayed(() -> {
                    if(webView == null) return;
                    int scrollY = (int) (webView.getContentHeight() * scrollYPercent);
                    webView.scrollTo(0, scrollY);
                }, 300);
            }
        }
    }

    @Override
    public void onScrollChanged(boolean reachedTop, int scroll) {

    }

    @Override
    public void scrollToTop() {
        super.scrollToTop();
        webView.scrollTo(0, 0);
        if (codeView.getVisibility() == View.VISIBLE) codeView.setSelection(0, 0);
        else webView.scrollTo(0, 0);
    }

    @Override
    public void onPause() {
        super.onPause();
        if(webView != null && webView.getVisibility() == View.VISIBLE){
            int scrollY = webView.getScrollY();
            scrollYPercent = scrollY * 1.0f / webView.getContentHeight();
        }
    }
    
    @Override
    public void showEditor(@NonNull String text) {
        getActivity().startActivityForResult(
                CodeEditorActivity.createIntent(getActivity(), R.string.edit, text,
                        mPresenter.buildDraft(text)),
                ViewerActivity.EDIT_FILE_REQUEST_CODE);
    }
    public void onFileEdited(final String text) {
        mPresenter.saveDraft(text);
        new MaterialDialog.Builder(getActivity())
                .title(R.string.commit_message)
                .input(getString(R.string.commit_message),
                        "Update " + mPresenter.getFileModel().getName(), false,
                        new MaterialDialog.InputCallback() {
                            @Override
                            public void onInput(@NonNull MaterialDialog dialog, CharSequence input) {
                                mPresenter.commitFile(text, input.toString());
                            }
                        })
                .positiveText(android.R.string.ok)
                .negativeText(android.R.string.cancel)
                
                .neutralText(R.string.commit_new_branch)
                .onNeutral(new MaterialDialog.SingleButtonCallback() {
                    @Override
                    public void onClick(@NonNull MaterialDialog dialog, @NonNull DialogAction which) {
                        String m = dialog.getInputEditText().getText().toString().trim();
                        if (m.isEmpty()) m = "Update " + mPresenter.getFileModel().getName();
                        mPresenter.commitToNewBranch(text, m);
                    }
                })
                .show();
    }

    @Override
    public void onCommitResult(boolean success, @NonNull String text) {
        if (success) {
            showSuccessToast(getString(R.string.commit_success));
            refresh();
        } else {
            showErrorToast(getString(R.string.commit_failed_draft_saved));
        }
    }
    
    private void showDraftDialog(final EditDraft draft) {
    new MaterialDialog.Builder(getActivity())
            .title(R.string.draft_found)
            .content(R.string.draft_found_content)
            .positiveText(R.string.draft_continue)
            .negativeText(R.string.draft_discard)
            .onPositive(new MaterialDialog.SingleButtonCallback() {
                @Override
                public void onClick(@NonNull MaterialDialog dialog, @NonNull DialogAction which) {
                    mPresenter.setEditBaseSha(draft.getBaseSha());
                    showEditor(draft.getContent());
                }
            })
            .onNegative(new MaterialDialog.SingleButtonCallback() {
                @Override
                public void onClick(@NonNull MaterialDialog dialog, @NonNull DialogAction which) {
                    mPresenter.deleteDraft();
                    mPresenter.loadRawForEdit();
                }
            })
            .show();
    }
    
    private void showDeleteDialog() {
        new MaterialDialog.Builder(getActivity())
            .title(R.string.delete_file)
            .content(R.string.delete_file_confirm)
            .input(getString(R.string.commit_message),
                    "Delete " + mPresenter.getFileModel().getName(), false,
                    new MaterialDialog.InputCallback() {
                        @Override
                        public void onInput(@NonNull MaterialDialog dialog, CharSequence input) {
                            mPresenter.deleteFile(input.toString());
                        }
                    })
            .positiveText(R.string.delete)
            .negativeText(android.R.string.cancel)
            .show();
    }

    @Override
    public void onDeleteSuccess() {
        showSuccessToast(getString(R.string.delete_success));
        getActivity().finish();
    }
    
    @Override
    public void onPullRequestCreated(@Nullable String url) {
        showSuccessToast(getString(R.string.pr_created));
        if (!StringUtils.isBlank(url)) {
            AppOpener.openInCustomTabsOrBrowser(getActivity(), url);
        }
    }
    
    private void showRenameDialog() {
        final String oldPath = mPresenter.getFileModel().getPath();
        new MaterialDialog.Builder(getActivity())
                .title(R.string.rename_file)
                .input(getString(R.string.new_file_name_hint), oldPath, false,
                        (dialog, input) -> {
                            String newPath = input.toString().trim();
                            if (newPath.isEmpty() || newPath.endsWith("/") || newPath.equals(oldPath)) {
                                showWarningToast(getString(R.string.new_file_name_hint));
                                return;
                            }
                            mPresenter.renameFile(newPath, "Rename " + oldPath + " to " + newPath);
                        })
                .positiveText(android.R.string.ok)
                .negativeText(android.R.string.cancel)
                .show();
    }

    @Override
    public void onRenameSuccess() {
        showSuccessToast(getString(R.string.rename_success));
        getActivity().finish();
    }
    
    @Override
    public void onWritePermissionLoaded() {
        getActivity().invalidateOptionsMenu();
    }
    
    @Override
    public void onDestroyView() {
        if (codeView != null) codeView.release();
        super.onDestroyView();
    }
}
