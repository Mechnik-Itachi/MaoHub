package com.maohub.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;

import com.maohub.R;
import com.maohub.mvp.model.CommitFile;
import com.maohub.mvp.model.FileModel;
import com.maohub.ui.activity.ViewerActivity;
import com.maohub.util.AppOpener;
import com.maohub.util.AppUtils;
import com.maohub.util.StringUtils;

public class ViewerScreenFragment extends Fragment {

    public static ViewerScreenFragment create(Bundle args) {
        ViewerScreenFragment screen = new ViewerScreenFragment();
        screen.setArguments(args);
        return screen;
    }

    private ViewerActivity.ViewerType type;
    private FileModel fileModel;
    private CommitFile commitFile;
    private String title, imageUrl;
    private Toolbar toolbar;
    private OnBackPressedCallback fullScreenBack;

    @Override
    public void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        Bundle args = requireArguments();
        type = (ViewerActivity.ViewerType) args.getSerializable("viewerType");
        fileModel = args.getParcelable("fileModel");
        title = args.getString("title");
        imageUrl = args.getString("imageUrl");
        if (type == ViewerActivity.ViewerType.DiffFile) commitFile = ViewerActivity.pendingCommitFile;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.activity_single_fragment, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        toolbar = view.findViewById(R.id.toolbar);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> getParentFragmentManager().popBackStack());
        if (fileModel != null || commitFile != null || imageUrl != null) {
            toolbar.inflateMenu(R.menu.menu_viewer);
            toolbar.setOnMenuItemClickListener(this::onMenuClick);
        }
        fullScreenBack = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                setFullScreen(false);
            }
        };
        requireActivity().getOnBackPressedDispatcher()
                .addCallback(getViewLifecycleOwner(), fullScreenBack);
        setBottomSpace(true);

        if (content() == null) {
            getChildFragmentManager().beginTransaction()
                    .add(R.id.container, createContent())
                    .commit();
        }
        view.post(this::refreshMenu);
    }

    private ViewerFragment content() {
        return (ViewerFragment) getChildFragmentManager().findFragmentById(R.id.container);
    }

    private ViewerFragment createContent() {
        switch (type) {
            case RepoFile: return ViewerFragment.create(fileModel);
            case DiffFile: return ViewerFragment.createForDiff(commitFile);
            case Image: return ViewerFragment.createForImage(title, imageUrl);
            case HtmlSource: return ViewerFragment.createForHtml(title, requireArguments().getString("source"));
            default: return ViewerFragment.createForMd(title, requireArguments().getString("source"));
        }
    }

    public String getViewerTitle() {
        if (type == ViewerActivity.ViewerType.RepoFile) return fileModel.getName();
        if (type == ViewerActivity.ViewerType.DiffFile) return commitFile.getShortFileName();
        return title;
    }

    public void refreshMenu() {
        ViewerFragment content = content();
        if (toolbar != null && content != null && content.getView() != null) {
            content.onPrepareOptionsMenu(toolbar.getMenu());
        }
    }

    private void setBottomSpace(boolean space) {
        int bottom = space ? (int) (76 * getResources().getDisplayMetrics().density) : 0;
        requireView().findViewById(R.id.container).setPadding(0, 0, 0, bottom);
    }

    private void setFullScreen(boolean full) {
        fullScreenBack.setEnabled(full);
        requireView().findViewById(R.id.app_bar).setVisibility(full ? View.GONE : View.VISIBLE);
        requireActivity().findViewById(R.id.bottom_bar).setVisibility(full ? View.GONE : View.VISIBLE);
        if (full) requireActivity().getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        else requireActivity().getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setBottomSpace(!full);
    }

    @Override
    public void onDestroyView() {
        if (fullScreenBack.isEnabled()) setFullScreen(false);
        toolbar = null;
        super.onDestroyView();
    }

    private boolean onMenuClick(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_fullscreen) {
            setFullScreen(true);
            return true;
        }
        String htmlUrl = null;
        if (fileModel != null) htmlUrl = fileModel.getHtmlUrl();
        if (commitFile != null) htmlUrl = commitFile.getBlobUrl();
        if (imageUrl != null) htmlUrl = imageUrl;
        if (!StringUtils.isBlank(htmlUrl)) {
            if (id == R.id.action_open_in_browser) {
                AppOpener.openInCustomTabsOrBrowser(requireActivity(), htmlUrl);
                return true;
            } else if (id == R.id.action_share) {
                AppOpener.shareText(requireActivity(), htmlUrl);
                return true;
            } else if (id == R.id.action_copy_url) {
                AppUtils.copyToClipboard(requireActivity(), htmlUrl);
                return true;
            }
        }
        if (id == R.id.action_view_file) {
            ViewerActivity.show(requireActivity(), commitFile.getContentsUrl(),
                    commitFile.getBlobUrl(), commitFile.getRawUrl());
            return true;
        } else if (id == R.id.action_download) {
            String url = imageUrl;
            String name = title;
            if (fileModel != null) {
                url = fileModel.getDownloadUrl();
                name = fileModel.getName();
                String repo = requireArguments().getString("repoName");
                if (!StringUtils.isBlank(repo)) name = repo + "-" + name;
            }
            AppOpener.startDownload(requireActivity(), url, name);
            return true;
        }
        return content() != null && content().onOptionsItemSelected(item);
    }
}