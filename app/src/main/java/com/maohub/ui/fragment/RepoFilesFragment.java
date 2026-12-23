

package com.maohub.ui.fragment;

import com.maohub.databinding.FragmentRepoFilesBinding;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.view.KeyEvent;
import android.view.View;

import com.afollestad.materialdialogs.MaterialDialog;

import com.maohub.util.AutoAccess;
import com.maohub.R;
import com.maohub.inject.component.AppComponent;
import com.maohub.inject.component.DaggerFragmentComponent;
import com.maohub.inject.module.FragmentModule;
import com.maohub.mvp.contract.IRepoFilesContract;
import com.maohub.mvp.model.Branch;
import com.maohub.mvp.model.FileModel;
import com.maohub.mvp.model.FilePath;
import com.maohub.mvp.model.Repository;
import com.maohub.mvp.model.RepositoryPermissions;
import com.maohub.mvp.presenter.RepoFilesPresenter;
import com.maohub.ui.activity.CodeEditorActivity;
import com.maohub.ui.activity.RepositoryActivity;
import com.maohub.ui.activity.ViewerActivity;
import com.maohub.ui.activity.base.PagerActivity;
import com.maohub.ui.activity.MarkdownEditorActivity;
import com.maohub.ui.adapter.FilePathAdapter;
import com.maohub.ui.adapter.RepoFilesAdapter;
import com.maohub.ui.fragment.base.ListFragment;
import com.maohub.util.BundleHelper;
import com.maohub.util.StringUtils;

import java.util.ArrayList;

import javax.inject.Inject;


/**
 * Created by ThirtyDegreesRay on 2017/8/14 16:13:20
 */

public class RepoFilesFragment extends ListFragment<RepoFilesPresenter, RepoFilesAdapter>
        implements IRepoFilesContract.View, PagerActivity.IFragmentKeyListener,
        RepositoryActivity.RepositoryListener{

    public static RepoFilesFragment create(Repository repository) {
        RepoFilesFragment fragment = new RepoFilesFragment();
        fragment.setArguments(BundleHelper.builder().put("repo", repository).build());
        return fragment;
    }

    RecyclerView pathRecyclerView;
    @Inject FilePathAdapter filePathAdapter;
    
    View newFileButton;
    private boolean canWrite;
    private static final int NEW_FILE_REQUEST_CODE = 102;
    private static final int UPLOAD_REQUEST_CODE = 103;
    @AutoAccess String newFilePath;

    @Override
    public void showFiles(ArrayList<FileModel> files) {
        adapter.setData(files);
        postNotifyDataSetChanged();
    }

    @Override
    public void showFilePath(final ArrayList<FilePath> filePath) {
        filePathAdapter.setData(filePath);
        filePathAdapter.notifyDataSetChanged();
        if(filePath.size() != 0)
            pathRecyclerView.post(new Runnable() {
                @Override
                public void run() {
                    pathRecyclerView.smoothScrollToPosition(filePath.size() - 1);
                }
            });
    }

    @Override
    public void showLoading() {
        refreshLayout.setRefreshing(true);
    }

    @Override
    public void hideLoading() {
        refreshLayout.setRefreshing(false);
    }

    @Override
    protected int getLayoutId() {
        return R.layout.fragment_repo_files;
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
        super.initFragment(savedInstanceState);
        pathRecyclerView.setLayoutManager(
                new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        pathRecyclerView.setAdapter(filePathAdapter);
        filePathAdapter.setOnItemClickListener((position, view) ->
                mPresenter.loadFiles(filePathAdapter.getData().get(position).getFullPath(), false)
        );
        newFileButton.setOnClickListener(v -> showAddMenu());
        updateCanWrite((Repository) getArguments().getParcelable("repo"));
    }

    @Override
    protected void onReLoadData() {
        mPresenter.loadFiles(true);
    }

    @Override
    protected String getEmptyTip() {
        return getString(R.string.no_file);
    }

    @Override
    public void onItemClick(int position, @NonNull View view) {
        super.onItemClick(position, view);
        FileModel model = adapter.getData().get(position);
        if(model.isDir()){
            mPresenter.loadFiles(model.getPath(), false);
        }else{
            ViewerActivity.show(getActivity(), model, mPresenter.getRepoName());
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if(keyCode == KeyEvent.KEYCODE_BACK && event.getAction() == KeyEvent.ACTION_DOWN){
            return mPresenter.goBack();
        }
        return false;
    }

    @Override
    public void onFragmentShowed() {
        super.onFragmentShowed();
        if(mPresenter != null) mPresenter.prepareLoadData();
    }

    @Override
    public void onRepositoryInfoUpdated(Repository repository) {
        updateCanWrite(repository);
    }

    @Override
    public void onBranchChanged(Branch branch) {
        if(mPresenter == null){
            getArguments().putString("branch", branch.getName());
        } else {
            mPresenter.setCurBranch(branch.getName());
            mPresenter.setLoaded(false);
            mPresenter.prepareLoadData();
        }
    }
    
    private void askNewFileName() {
        String cur = mPresenter.getCurPath();
        new MaterialDialog.Builder(getActivity())
                .title(R.string.new_file)
                .input(getString(R.string.new_file_name_hint),
                        StringUtils.isBlank(cur) ? "" : cur + "/", false,
                        (dialog, input) -> {
                            String path = input.toString().trim();
                            if (path.isEmpty() || path.endsWith("/")) {
                                showWarningToast(getString(R.string.new_file_name_hint));
                                return;
                            }
                            newFilePath = path;
                            startActivityForResult(
                                    CodeEditorActivity.createIntent(getActivity(), R.string.new_file, "", null),
                                    NEW_FILE_REQUEST_CODE);
                        })
                .positiveText(android.R.string.ok)
                .negativeText(android.R.string.cancel)
                .show();
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != Activity.RESULT_OK || data == null) return;
        if (requestCode == NEW_FILE_REQUEST_CODE) {
            final String text = data.getStringExtra("text");
            final String path = newFilePath;
            new MaterialDialog.Builder(getActivity())
                    .title(R.string.commit_message)
                    .input(getString(R.string.commit_message), "Create " + path, false,
                            (dialog, input) -> mPresenter.createFile(path, text, input.toString()))
                    .positiveText(android.R.string.ok)
                    .negativeText(android.R.string.cancel)
                    .show();
        } else if (requestCode == UPLOAD_REQUEST_CODE) {
            onFilesPicked(data);
        }
    }

    @Override
    public void onFileCreated() {
        showSuccessToast(getString(R.string.file_created));
        mPresenter.loadFiles(true);
    }
    
    private void showAddMenu() {
        View root = getView();
        setAddMenuVisible(root.findViewById(R.id.add_scrim).getVisibility() != View.VISIBLE);
    }
    
    private void setAddMenuVisible(boolean visible) {
        View root = getView();
        root.findViewById(R.id.add_scrim).setVisibility(visible ? View.VISIBLE : View.GONE);
        View menu = root.findViewById(R.id.add_menu);
        menu.animate().cancel();
        if (visible) {
            menu.setAlpha(0f);
            menu.setScaleX(0.8f);
            menu.setScaleY(0.8f);
            menu.setVisibility(View.VISIBLE);
            menu.post(() -> {
                menu.setPivotX(menu.getWidth());
                menu.setPivotY(0);
                menu.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(160).start();
            });
        } else if (menu.getVisibility() == View.VISIBLE) {
            menu.animate().alpha(0f).scaleX(0.8f).scaleY(0.8f).setDuration(120)
                    .withEndAction(() -> menu.setVisibility(View.GONE)).start();
        }
    }

    private void pickFiles() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(Intent.createChooser(intent, getString(R.string.upload_files)),
                UPLOAD_REQUEST_CODE);
    }

    private void onFilesPicked(Intent data) {
        final ArrayList<Uri> uris = new ArrayList<>();
        if (data.getClipData() != null) {
            for (int i = 0; i < data.getClipData().getItemCount(); i++) {
                uris.add(data.getClipData().getItemAt(i).getUri());
            }
        } else if (data.getData() != null) {
            uris.add(data.getData());
        }
        if (uris.isEmpty()) return;

        final ArrayList<String> names = new ArrayList<>();
        for (Uri u : uris) names.add(displayName(u));

        new MaterialDialog.Builder(getActivity())
                .title(R.string.upload_files)
                .input(getString(R.string.commit_message),
                        "Add " + (names.size() == 1 ? names.get(0) : names.size() + " files"), false,
                        (dialog, input) -> mPresenter.uploadFiles(
                                getActivity().getContentResolver(), uris, names, input.toString()))
                .positiveText(android.R.string.ok)
                .negativeText(android.R.string.cancel)
                .show();
    }

    private String displayName(Uri uri) {
        String name = null;
        Cursor c = getActivity().getContentResolver().query(uri, null, null, null, null);
        try {
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) name = c.getString(idx);
            }
        } finally {
            if (c != null) c.close();
        }
        return name != null ? name : uri.getLastPathSegment();
    }

    @Override
    public void onFilesUploaded() {
        showSuccessToast(getString(R.string.upload_success));
        mPresenter.loadFiles(true);
    }
    
    private void updateCanWrite(Repository r) {
        RepositoryPermissions p = r == null ? null : r.getPermissions();
        if (p != null && (p.isAdmin() || p.isPush())) canWrite = true;
        if (newFileButton != null) {
            newFileButton.setVisibility(canWrite ? View.VISIBLE : View.GONE);
        }
    }   

    @Override
    protected void onBindViews(android.view.View root) {
        super.onBindViews(root);
        FragmentRepoFilesBinding binding = FragmentRepoFilesBinding.bind(root);
        pathRecyclerView = binding.pathRecyclerView;
        newFileButton = binding.newFileButton;
        binding.homeButton.setOnClickListener(v -> {
            if (!filePathAdapter.getData().isEmpty()) {
                mPresenter.loadFiles(filePathAdapter.getData().get(0).getFullPath(), false);
            }
        });
        binding.addScrim.setOnClickListener(x -> setAddMenuVisible(false));
        binding.addNew.setOnClickListener(x -> {
            setAddMenuVisible(false);
            askNewFileName();
        });
        binding.addUpload.setOnClickListener(x -> {
            setAddMenuVisible(false);
            pickFiles();
        });
    }
}
