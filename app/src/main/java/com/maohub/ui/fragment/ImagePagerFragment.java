package com.maohub.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentStatePagerAdapter;
import androidx.viewpager.widget.ViewPager;

import com.maohub.R;
import com.maohub.ui.activity.MainActivity;

import java.util.ArrayList;

public class ImagePagerFragment extends Fragment {

    private Toolbar toolbar;
    private TextView info;
    private ImageViewerFragment current;

    public static ImagePagerFragment create(@NonNull Bundle args) {
        ImagePagerFragment fragment = new ImagePagerFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.fragment_image_pager, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        ArrayList<Bundle> items = requireArguments().getParcelableArrayList("items");
        toolbar = view.findViewById(R.id.image_toolbar);
        info = view.findViewById(R.id.image_info);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> close());
        toolbar.inflateMenu(R.menu.menu_image_viewer);
        toolbar.setOnMenuItemClickListener(
                item -> current != null && current.onMenuClick(item));

        ViewPager pager = view.findViewById(R.id.image_pager);
        pager.setAdapter(new FragmentStatePagerAdapter(getChildFragmentManager(),
                FragmentStatePagerAdapter.BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT) {
            @NonNull
            @Override
            public Fragment getItem(int position) {
                return ImageViewerFragment.create(items.get(position));
            }

            @Override
            public int getCount() {
                return items.size();
            }

            @Override
            public void setPrimaryItem(@NonNull ViewGroup container, int position,
                                       @NonNull Object object) {
                super.setPrimaryItem(container, position, object);
                current = (ImageViewerFragment) object;
                refresh(current);
            }
        });
        pager.setCurrentItem(requireArguments().getInt("index"));
        setBottomBar(View.GONE);
    }

    @Override
    public void onDestroyView() {
        setBottomBar(View.VISIBLE);
        current = null;
        super.onDestroyView();
    }

    void refresh(ImageViewerFragment page) {
        if (page != current) return;
        Bundle args = page.requireArguments();
        toolbar.setTitle(args.getString("name"));
        toolbar.getMenu().findItem(R.id.action_delete_file)
                .setVisible(args.getBoolean("canDelete"));
        info.setText(page.infoText);
    }

    void togglePanels() {
        int visibility = toolbar.getVisibility() == View.VISIBLE ? View.INVISIBLE : View.VISIBLE;
        toolbar.setVisibility(visibility);
        info.setVisibility(visibility);
    }

    void close() {
        if (requireActivity() instanceof MainActivity) getParentFragmentManager().popBackStack();
        else requireActivity().finish();
    }

    private void setBottomBar(int visibility) {
        View bar = requireActivity().findViewById(R.id.bottom_bar);
        if (bar != null) bar.setVisibility(visibility);
    }
}