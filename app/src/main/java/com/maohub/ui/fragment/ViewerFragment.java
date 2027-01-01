
package com.maohub.ui.fragment;

import com.maohub.databinding.FragmentViewerBinding;

import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ProgressBar;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.afollestad.materialdialogs.DialogAction;
import com.afollestad.materialdialogs.MaterialDialog;

import io.github.rosemoe.sora.widget.CodeEditor;
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme;

import com.maohub.util.AutoAccess;
import com.maohub.R;
import com.maohub.dao.EditDraft;
import com.maohub.inject.component.AppComponent;
import com.maohub.inject.component.DaggerFragmentComponent;
import com.maohub.inject.module.FragmentModule;
import com.maohub.mvp.contract.IViewerContract;
import com.maohub.mvp.model.Branch;
import com.maohub.mvp.model.CommitFile;
import com.maohub.mvp.model.FileModel;
import com.maohub.mvp.presenter.ViewerPresenter;
import com.maohub.ui.activity.CodeEditorActivity;
import com.maohub.ui.activity.MarkdownEditorActivity;
import com.maohub.ui.activity.ViewerActivity;
import com.maohub.ui.adapter.BranchesAdapter;
import com.maohub.ui.fragment.base.BaseFragment;
import com.maohub.ui.widget.CommitDialog;
import com.maohub.ui.widget.webview.CodeWebView;
import com.maohub.util.AppOpener;
import com.maohub.util.AppUtils;
import com.maohub.util.BundleHelper;
import com.maohub.util.CodeHighlighter;
import com.maohub.util.PrefUtils;
import com.maohub.util.StringUtils;

import java.util.ArrayList;

/**
 * Created by ThirtyDegreesRay on 2017/8/19 15:59:55
 */

public class ViewerFragment extends BaseFragment<ViewerPresenter>
        implements IViewerContract.View,
        CodeWebView.ContentChangedListener{

    CodeWebView webView;
    CodeEditor codeView;
    ProgressBar loader;
    View infoBar, branchChip;
    android.widget.TextView fileNameView, branchNameView;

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
        fragment.setArguments(BundleHelper.builder()
                .put("viewerType", ViewerActivity.ViewerType.DiffFile).build());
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
        fileNameView.setText(getActivity() instanceof ViewerActivity
                ? ((ViewerActivity) getActivity()).getViewerTitle()
                : ((ViewerScreenFragment) getParentFragment()).getViewerTitle());
        infoBar.findViewById(R.id.position_display).setVisibility(View.GONE);
        branchChip.setVisibility(View.GONE);
        webView.bottomSpace = getParentFragment() instanceof ViewerScreenFragment;
    }

    @Override
    public void onPrepareOptionsMenu(Menu menu) {
        super.onPrepareOptionsMenu(menu);
            if (menu.findItem(R.id.action_edit) == null) return;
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
            MenuItem preview = menu.findItem(R.id.action_preview_vector);
            if (preview != null) {
                preview.setVisible(com.maohub.util.VectorToSvg.isVector(mPresenter.getDownloadSource()));
            }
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
        if (item.getItemId() == R.id.action_preview_vector) {
            previewVector();
            return true;
        }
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

    private void previewVector() {
        String xml = mPresenter.getDownloadSource();
        FileModel model = mPresenter.getFileModel();
        java.io.File dir = requireContext().getCacheDir();
        loader.setIndeterminate(true);
        loader.setVisibility(View.VISIBLE);
        io.reactivex.rxjava3.core.Single.fromCallable(() -> {
                    java.io.File[] old = dir.listFiles((d, name) -> name.startsWith("vector_"));
                    if (old != null) {
                        long limit = System.currentTimeMillis() - 24 * 60 * 60 * 1000L;
                        for (java.io.File f : old) if (f.lastModified() < limit) f.delete();
                    }
                    java.io.File target = new java.io.File(dir, "vector_" + xml.hashCode() + ".svg");
                    try (java.io.OutputStream out = new java.io.FileOutputStream(target)) {
                        out.write(com.maohub.util.VectorToSvg.convert(xml)
                                .getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    }
                    return target;
                })
                .subscribeOn(io.reactivex.rxjava3.schedulers.Schedulers.io())
                .observeOn(io.reactivex.rxjava3.android.schedulers.AndroidSchedulers.mainThread())
                .subscribe(target -> {
                    if (getView() == null || isStateSaved()) return;
                    loader.setVisibility(View.GONE);
                    ViewerActivity.showVector(getActivity(), model, target);
                }, e -> {
                    if (getView() == null) return;
                    loader.setVisibility(View.GONE);
                    showErrorToast(e.getMessage());
                });
    }

    @Override
    public void loadImageUrl(@NonNull String url) {
        refreshBranchChip();
        webView.loadImage(url);
        webView.setContentChangedListener(this);
    }

    @Override
    public void loadMdText(@NonNull String text, @NonNull String baseUrl) {
        refreshBranchChip();
        webView.setMdSource(text, baseUrl);
        webView.setContentChangedListener(this);
        loader.setVisibility(View.VISIBLE);
        loader.setIndeterminate(false);
    }

    @Override
    public void loadCode(@NonNull String text, @Nullable String extension) {
        refreshBranchChip();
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
        updateMenu();
    }

    @Override
    public void loadDiffFile(@NonNull String text) {
        webView.setDiffFileSource(text, wrap);
        webView.setContentChangedListener(this);
        updateMenu();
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
        startActivityForResult(
                CodeEditorActivity.createIntent(getActivity(), R.string.edit, text,
                        mPresenter.buildDraft(text)),
                ViewerActivity.EDIT_FILE_REQUEST_CODE);
    }
    public void onFileEdited(final String text) {
        mPresenter.saveDraft(text);
        new CommitDialog(getActivity(), R.string.save_changes, mPresenter.getFileModel().getPath(),
                "Update " + mPresenter.getFileModel().getName(),
                R.string.commit_ok, m -> mPresenter.commitFile(text, m))
                .extra(R.string.commit_new_branch, m -> mPresenter.commitToNewBranch(text, m))
                .show();
    }

    @Override
    public void onCommitResult(boolean success, @NonNull String text) {
        if (success) {
            showSuccessToast(getString(R.string.commit_success));
            notifyFilesChanged();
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
        new CommitDialog(getActivity(), R.string.delete_file,
            getString(R.string.delete_file_confirm) + "\n" + mPresenter.getFileModel().getPath(),
            "Delete " + mPresenter.getFileModel().getName(),
            R.string.delete, m -> mPresenter.deleteFile(m))
            .danger().show();
    }

    @Override
    public void onDeleteSuccess() {
        showSuccessToast(getString(R.string.delete_success));
        notifyFilesChanged();
        close();
    }
    
    @Override
    public void onPullRequestCreated(@Nullable String url) {
        showSuccessToast(getString(R.string.pr_created));
        if (!StringUtils.isBlank(url)) {
            AppOpener.openInCustomTabsOrBrowser(getActivity(), url);
        }
    }
    
    private void showRenameDialog() {
        final String old = mPresenter.getFileModel().getPath();
        int i = old.lastIndexOf('/');
        new com.maohub.ui.widget.PathDialog(getActivity(), R.string.rename_file,
                i < 0 ? "" : old.substring(0, i), old.substring(i + 1), "Rename " + old,
                R.string.move_save, mPresenter::loadDirs, (folder, name, msg) -> {
            String path = folder.isEmpty() ? name : folder + "/" + name;
            if (path.equals(old)) return;
            String def = "Rename " + old;
            if (msg.isEmpty()) msg = def;
            if (msg.equals(def) || msg.startsWith(def + "\n"))
                msg = def + " to " + path + msg.substring(def.length());
            mPresenter.renameFile(path, msg);
        }).show();
    }

    @Override
    public void onRenameSuccess() {
        showSuccessToast(getString(R.string.rename_success));
        notifyFilesChanged();
        close();
    }
    
    @Override
    public void onWritePermissionLoaded() {
        updateMenu();
        refreshMenu();
    }
    
    @Override
    public void onDestroyView() {
        if (codeView != null) codeView.release();
        super.onDestroyView();
    }

    private void close() {
        if (getActivity() instanceof ViewerActivity) getActivity().finish();
        else requireParentFragment().getParentFragmentManager().popBackStack();
    }

    private void refreshMenu() {
        if (getParentFragment() instanceof ViewerScreenFragment) {
            ((ViewerScreenFragment) getParentFragment()).refreshMenu();
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable android.content.Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == android.app.Activity.RESULT_OK
                && requestCode == ViewerActivity.EDIT_FILE_REQUEST_CODE) {
            onFileEdited(CodeEditorActivity.pendingText);
        }
    }

    @Override
    protected void onBindViews(android.view.View root) {
        super.onBindViews(root);
        FragmentViewerBinding binding = FragmentViewerBinding.bind(root);
        webView = binding.webView;
        codeView = binding.codeView;
        loader = binding.loader;
        infoBar = root.findViewById(R.id.file_info_bar);
        branchChip = root.findViewById(R.id.branch_chip);
        fileNameView = root.findViewById(R.id.file_name);
        branchNameView = root.findViewById(R.id.branch_name);
    }
    
    private void refreshBranchChip() {
        if (!ViewerActivity.ViewerType.RepoFile.equals(mPresenter.getViewerType())) return;
        String ref = mPresenter.getCurrentRef();
        branchNameView.setText((StringUtils.isBlank(ref) ? "default" : ref) + " ▾");
        branchChip.setVisibility(View.VISIBLE);
        branchChip.setOnClickListener(v -> mPresenter.loadBranches());
    }

    @Override
    public void onRefSwitched(@Nullable String ref) {
        refreshBranchChip();
    }

    @Override
    public void showBranches(@NonNull final ArrayList<Branch> list, @Nullable final String curRef) {
        BranchesAdapter adapter = new BranchesAdapter(getActivity(), curRef == null ? "" : curRef);
        adapter.setData(list);
        RecyclerView rv = new RecyclerView(getActivity());
        rv.setLayoutManager(new LinearLayoutManager(getActivity()));
        rv.setAdapter(adapter);
        final androidx.appcompat.app.AlertDialog dialog = new androidx.appcompat.app.AlertDialog.Builder(getActivity())
                .setCancelable(true)
                .setTitle(getString(R.string.select_branch))
                .setView(rv)
                .setNegativeButton(getString(R.string.cancel), (d, w) -> d.cancel())
                .show();
        adapter.setOnItemClickListener((position, view) -> {
            Branch b = list.get(position);
            dialog.dismiss();
            if (!b.getName().equals(curRef)) mPresenter.switchRef(b.getName());
        });
    }
    
    private void notifyFilesChanged() {
        requireActivity().getSupportFragmentManager().setFragmentResult(
                ImageViewerFragment.FILE_DELETED, new Bundle());
    }
    
    private void updateMenu() {
        if (getParentFragment() instanceof ViewerScreenFragment) {
            ((ViewerScreenFragment) getParentFragment()).refreshMenu();
        } else {
            getActivity().invalidateOptionsMenu();
        }
    }
}
