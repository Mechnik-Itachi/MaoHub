package com.maohub.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;

import com.maohub.R;

public class SimpleScreenFragment extends Fragment {

    public static SimpleScreenFragment create(int title, Fragment content) {
        SimpleScreenFragment screen = new SimpleScreenFragment();
        Bundle args = new Bundle();
        args.putInt("title", title);
        screen.setArguments(args);
        screen.content = content;
        return screen;
    }

    private Fragment content;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.activity_single_fragment, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        Toolbar toolbar = view.findViewById(R.id.toolbar);
        toolbar.setTitle(requireArguments().getInt("title"));
        String titleText = requireArguments().getString("titleText");
        if (titleText != null) toolbar.setTitle(titleText);
        toolbar.setSubtitle(requireArguments().getString("subtitle"));
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> getParentFragmentManager().popBackStack());

        if (content != null && getChildFragmentManager().findFragmentById(R.id.container) == null) {
            getChildFragmentManager().beginTransaction()
                    .add(R.id.container, content)
                    .commit();
        }
        
        int menu = requireArguments().getInt("menu");
        if (menu != 0) {
            toolbar.inflateMenu(menu);
            toolbar.setOnMenuItemClickListener(item -> {
                Fragment child = getChildFragmentManager().findFragmentById(R.id.container);
                return child != null && child.onOptionsItemSelected(item);
            });
        }
    }

    public SimpleScreenFragment withMenu(int menu) {
        requireArguments().putInt("menu", menu);
        return this;
    }
    
    public SimpleScreenFragment withSubtitle(String subtitle) {
        requireArguments().putString("subtitle", subtitle);
        return this;
    }
    
    public SimpleScreenFragment withTitle(String title) {
        requireArguments().putString("titleText", title);
        return this;
    }
}