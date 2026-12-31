package com.maohub.ui.fragment;

import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.maohub.BuildConfig;
import com.maohub.R;
import com.maohub.ui.activity.IssuesActivity;
import com.maohub.ui.activity.ProfileActivity;
import com.maohub.ui.activity.RepositoryActivity;
import com.maohub.util.AppOpener;

public class AboutFragment extends Fragment {

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.fragment_about, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        twoLines(view, R.id.about_app, R.string.app_github_name, getString(R.string.app_copyright));
        twoLines(view, R.id.about_version, R.string.version, BuildConfig.VERSION_NAME);
        twoLines(view, R.id.about_source, R.string.source_code,
                getString(R.string.source_code_wishes));
        twoLines(view, R.id.about_author, R.string.author_name,
                getString(R.string.author_location));

        view.findViewById(R.id.about_source).setOnClickListener(v ->
                RepositoryActivity.show(requireActivity(), getString(R.string.author_login_id),
                        getString(R.string.app_github_name)));
        view.findViewById(R.id.about_author).setOnClickListener(v -> openAuthor());
        view.findViewById(R.id.about_follow).setOnClickListener(v -> openAuthor());
        view.findViewById(R.id.about_share).setOnClickListener(v ->
                AppOpener.shareText(requireActivity(), getString(R.string.cookapk_download_url)));
        view.findViewById(R.id.about_feedback).setOnClickListener(v ->
                IssuesActivity.showForRepo(requireActivity(),
                        getString(R.string.author_login_id), getString(R.string.app_name)));
    }

    private void openAuthor() {
        ProfileActivity.show(requireActivity(), getString(R.string.author_login_id),
                getString(R.string.author_avatar_url));
    }

    private void twoLines(View root, int id, int title, String subtitle) {
        SpannableStringBuilder text = new SpannableStringBuilder(getString(title));
        if (!subtitle.isEmpty()) {
            int start = text.length();
            text.append('\n').append(subtitle);
            text.setSpan(new RelativeSizeSpan(0.85f), start, text.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        ((TextView) root.findViewById(id)).setText(text);
    }
}