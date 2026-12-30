package com.maohub.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.PopupMenu;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;
import androidx.viewpager.widget.ViewPager;

import com.google.android.material.tabs.TabLayout;
import com.maohub.R;
import com.maohub.mvp.model.filter.IssuesFilter;
import com.maohub.ui.activity.IssuesActivity;
import com.maohub.ui.adapter.base.FragmentPagerModel;
import com.maohub.ui.adapter.base.FragmentViewPagerAdapter;
import com.maohub.ui.widget.FilterPopupWindow;
import com.maohub.util.PrefUtils;
import com.maohub.util.ViewUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class IssuesScreenFragment extends Fragment {

    private String KEY = "ISSUES_USER";
    private IssuesFilter.Type type = IssuesFilter.Type.User;
    private List<FragmentPagerModel> repoPages;
    
    public static IssuesScreenFragment createForRepo(String userId, String repoName) {
        IssuesScreenFragment f = new IssuesScreenFragment();
        Bundle args = new Bundle();
        args.putString("userId", userId);
        args.putString("repoName", repoName);
        f.setArguments(args);
        return f;
    }
    
    @Override
    public void onActivityResult(int requestCode, int resultCode, android.content.Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != 100 || resultCode != android.app.Activity.RESULT_OK || repoPages == null) return;
        ((IssuesActivity.IssuesListListener) repoPages.get(0).getFragment())
                .onCreateIssue(data.getParcelableExtra("issue"));
    }
    private static final int[] GROUPS = {R.id.nav_type_chooser, R.id.nav_sort};

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.activity_view_pager, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        ArrayList<Fragment> fragments = new ArrayList<>(Arrays.asList(null, null));
        for (Fragment f : getChildFragmentManager().getFragments()) {
            if (f instanceof IssuesFragment) {
                IssuesFilter filter = f.getArguments().getParcelable("issuesFilter");
                if (filter != null) {
                    fragments.set("open".equals(filter.getIssueState().name()) ? 0 : 1, f);
                }
            }
        }
        Bundle args = getArguments();
        if (args != null) {
            KEY = "ISSUES_REPO";
            type = IssuesFilter.Type.Repo;
        }
        List<FragmentPagerModel> pages = args == null
                ? FragmentPagerModel.createUserIssuesPagerList(requireContext(), fragments)
                : FragmentPagerModel.createRepoIssuesPagerList(requireContext(),
                        args.getString("userId"), args.getString("repoName"), fragments);
        repoPages = pages;

        Toolbar toolbar = view.findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.issues);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> getParentFragmentManager().popBackStack());

        Menu filters = new PopupMenu(requireContext(), toolbar).getMenu();
        requireActivity().getMenuInflater().inflate(R.menu.drawer_menu_issues, filters);
        if (args != null) filters.findItem(R.id.nav_type_chooser).setVisible(false);
        boolean restored = false;
        for (int i = 0; i < GROUPS.length; i++) {
            int id = PrefUtils.getSavedMenuId(PrefUtils.getFilterPrefKey(KEY, i == 1));
            if (id != 0 && filters.findItem(id) != null) {
                ViewUtils.selectMenuItem(filters, id, true);
                restored = true;
            }
        }
        if (restored) {
            for (int i = 0; i < pages.size(); i++) {
                pages.get(i).getFragment().getArguments().putParcelable("issuesFilter",
                        IssuesActivity.getIssuesFilter(filters, type, i == 0));
            }
        }

        toolbar.inflateMenu(R.menu.menu_sort);
        if (args != null) {
            toolbar.setSubtitle(args.getString("userId") + "/" + args.getString("repoName"));
            toolbar.getMenu().add(0, R.id.add_issue_bn, 0, "+")
                    .setIcon(R.drawable.ic_add)
                    .setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        }
        toolbar.setOnMenuItemClickListener(clicked -> {
            if (clicked.getItemId() == R.id.add_issue_bn) {
                android.content.Intent add = new android.content.Intent(requireContext(),
                        com.maohub.ui.activity.EditIssueActivity.class);
                add.putExtra("addMode", true);
                add.putExtra("userId", args.getString("userId"));
                add.putExtra("repoName", args.getString("repoName"));
                startActivityForResult(add, 100);
                return true;
            }
            View anchor = toolbar.findViewById(R.id.nav_sort);
            new FilterPopupWindow(requireActivity(), filters, item -> {
                ViewUtils.selectMenuItem(filters, item.getItemId(), true);
                for (int i = 0; i < GROUPS.length; i++) {
                    MenuItem selected = ViewUtils.getSelectedMenu(filters.findItem(GROUPS[i]));
                    if (selected != null) {
                        PrefUtils.setSavedMenuId(
                                PrefUtils.getFilterPrefKey(KEY, i == 1), selected.getItemId());
                    }
                }
                for (int i = 0; i < pages.size(); i++) {
                    ((IssuesActivity.IssuesListListener) pages.get(i).getFragment())
                            .onIssuesFilterChanged(IssuesActivity.getIssuesFilter(
                                    filters, type, i == 0));
                }
            }).show(anchor != null ? anchor : toolbar);
            return true;
        });

        FragmentViewPagerAdapter adapter = new FragmentViewPagerAdapter(getChildFragmentManager());
        adapter.setPagerList(pages);
        ViewPager pager = view.findViewById(R.id.view_pager);
        pager.setAdapter(adapter);
        TabLayout tabs = view.findViewById(R.id.tab_layout);
        tabs.setVisibility(View.VISIBLE);
        tabs.setupWithViewPager(pager);

        pager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener() {
            @Override
            public void onPageSelected(int position) {
                pages.get(position).getFragment().onFragmentShowed();
            }
        });
        pager.postDelayed(() -> pages.get(pager.getCurrentItem()).getFragment().onFragmentShowed(), 100);
    }
}