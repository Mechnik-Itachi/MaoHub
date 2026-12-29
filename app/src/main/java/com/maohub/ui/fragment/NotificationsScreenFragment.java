package com.maohub.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;
import androidx.viewpager.widget.ViewPager;

import com.google.android.material.tabs.TabLayout;
import com.maohub.R;
import com.maohub.ui.adapter.base.FragmentPagerModel;
import com.maohub.ui.adapter.base.FragmentViewPagerAdapter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class NotificationsScreenFragment extends Fragment {

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.activity_view_pager, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        ArrayList<Fragment> fragments = new ArrayList<>(Arrays.asList(null, null, null));
        for (Fragment f : getChildFragmentManager().getFragments()) {
            if (f instanceof NotificationsFragment) {
                NotificationsFragment.NotificationsType type = (NotificationsFragment.NotificationsType)
                        f.getArguments().get("type");
                fragments.set(type.ordinal(), f);
            }
        }
        List<FragmentPagerModel> pages =
                FragmentPagerModel.createNotificationsPagerList(requireContext(), fragments);

        Toolbar toolbar = view.findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.notifications);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> getParentFragmentManager().popBackStack());
        toolbar.inflateMenu(R.menu.menu_notifications);
        toolbar.setOnMenuItemClickListener(item ->
                pages.get(0).getFragment().onOptionsItemSelected(item));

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