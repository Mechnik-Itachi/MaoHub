package com.maohub.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;

import com.google.android.material.navigation.NavigationView;
import com.maohub.AppConfig;
import com.maohub.R;
import com.maohub.mvp.model.Collection;
import com.maohub.mvp.model.Topic;
import com.maohub.mvp.model.filter.RepositoriesFilter;
import com.maohub.ui.widget.FilterPopupWindow;
import com.maohub.util.AppOpener;
import com.maohub.util.PrefUtils;
import com.maohub.util.ViewUtils;

public class RepoListScreenFragment extends Fragment {

    public static RepoListScreenFragment create(Bundle args) {
        RepoListScreenFragment f = new RepoListScreenFragment();
        f.setArguments(args);
        return f;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.activity_single_fragment, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        Bundle args = requireArguments();
        RepositoriesFragment.RepositoriesType type =
                (RepositoriesFragment.RepositoriesType) args.get("type");
        String user = args.getString("user");
        String repo = args.getString("repo");
        Collection collection = args.getParcelable("collection");
        Topic topic = args.getParcelable("topic");
        boolean filterEnable = type == RepositoriesFragment.RepositoriesType.OWNED
                || type == RepositoriesFragment.RepositoriesType.PUBLIC;
        String key = "LIST_" + type.name();

        Toolbar toolbar = view.findViewById(R.id.toolbar);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> getParentFragmentManager().popBackStack());
        if (type == RepositoriesFragment.RepositoriesType.COLLECTION) {
            toolbar.setTitle(collection.getName());
        } else if (type == RepositoriesFragment.RepositoriesType.TOPIC) {
            toolbar.setTitle(topic.getName());
        } else {
            toolbar.setTitle(type == RepositoriesFragment.RepositoriesType.PUBLIC
                    ? R.string.public_repositories
                    : type == RepositoriesFragment.RepositoriesType.STARRED
                    ? R.string.starred_repositories
                    : type == RepositoriesFragment.RepositoriesType.FORKS
                    ? R.string.forks : R.string.repositories);
            toolbar.setSubtitle(repo == null ? user : user + "/" + repo);
        }

        Fragment current = getChildFragmentManager().findFragmentById(R.id.container);
        if (current == null) {
            if (type == RepositoriesFragment.RepositoriesType.COLLECTION) {
                current = RepositoriesFragment.createForCollection(collection);
            } else if (type == RepositoriesFragment.RepositoriesType.TOPIC) {
                current = RepositoriesFragment.createForTopic(topic);
            } else if (type == RepositoriesFragment.RepositoriesType.FORKS) {
                current = RepositoriesFragment.createForForks(user, repo);
            } else {
                current = RepositoriesFragment.create(type, user);
                if (filterEnable) RepositoriesFilter.applySaved(current, key);
            }
            getChildFragmentManager().beginTransaction().add(R.id.container, current).commit();
        }
        RepositoriesFragment list = (RepositoriesFragment) current;

        if (type == RepositoriesFragment.RepositoriesType.COLLECTION
                || type == RepositoriesFragment.RepositoriesType.TOPIC) {
            String url = AppConfig.GITHUB_BASE_URL
                    + (collection != null ? "collections/" + collection.getId()
                    : "topics/" + topic.getId());
            toolbar.inflateMenu(R.menu.menu_open_in_browser);
            toolbar.setOnMenuItemClickListener(item -> {
                AppOpener.openInCustomTabsOrBrowser(requireActivity(), url);
                return true;
            });
        } else if (filterEnable) {
            NavigationView filters = new NavigationView(requireContext());
            filters.inflateMenu(R.menu.menu_repositories_filter);
            RepositoriesFilter.initDrawer(filters, type);
            for (int i = 0; i < 2; i++) {
                int id = PrefUtils.getSavedMenuId(PrefUtils.getFilterPrefKey(key, i == 1));
                if (id != 0 && filters.getMenu().findItem(id) != null) {
                    ViewUtils.selectMenuItem(filters.getMenu(), id, true);
                }
            }
            toolbar.inflateMenu(R.menu.menu_sort);
            toolbar.setOnMenuItemClickListener(clicked -> {
                View anchor = toolbar.findViewById(R.id.nav_sort);
                new FilterPopupWindow(requireActivity(), filters.getMenu(), item -> {
                    ViewUtils.selectMenuItem(filters.getMenu(), item.getItemId(), true);
                    save(filters, key);
                    list.onDrawerSelected(filters, item);
                }).show(anchor != null ? anchor : toolbar);
                return true;
            });
        }
    }

    private void save(NavigationView filters, String key) {
        int[] groups = {R.id.nav_type_chooser, R.id.nav_sort};
        for (int i = 0; i < groups.length; i++) {
            android.view.MenuItem group = filters.getMenu().findItem(groups[i]);
            if (group == null || !group.isVisible()) continue;
            android.view.MenuItem selected = ViewUtils.getSelectedMenu(group);
            if (selected != null) {
                PrefUtils.setSavedMenuId(
                        PrefUtils.getFilterPrefKey(key, i == 1), selected.getItemId());
            }
        }
    }
}
