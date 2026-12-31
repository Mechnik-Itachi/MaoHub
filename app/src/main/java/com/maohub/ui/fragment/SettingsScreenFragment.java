package com.maohub.ui.fragment;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;

import com.maohub.R;
import com.maohub.dao.AuthUser;
import com.maohub.inject.component.AppComponent;
import com.maohub.inject.component.DaggerFragmentComponent;
import com.maohub.inject.module.FragmentModule;
import com.maohub.mvp.contract.ISettingsContract;
import com.maohub.mvp.presenter.SettingsPresenter;
import com.maohub.ui.activity.SplashActivity;
import com.maohub.ui.fragment.base.BaseFragment;
import com.maohub.ui.widget.colorChooser.ColorChooserDialog;

import java.util.List;

public class SettingsScreenFragment extends BaseFragment<SettingsPresenter>
        implements ISettingsContract.View, SettingsFragment.SettingsCallBack {

    @Override
    protected int getLayoutId() {
        return R.layout.activity_single_fragment;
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
        Toolbar toolbar = getView() != null ? getView().findViewById(R.id.toolbar) : null;
        if (toolbar != null) setupToolbar(toolbar);
        if (getChildFragmentManager().findFragmentById(R.id.container) == null) {
            getChildFragmentManager().beginTransaction()
                    .add(R.id.container, new SettingsFragment())
                    .commit();
        }
    }

    @Override
    public void onViewCreated(android.view.View view, Bundle state) {
        super.onViewCreated(view, state);
        setupToolbar(view.findViewById(R.id.toolbar));
    }

    private void setupToolbar(Toolbar toolbar) {
        toolbar.setTitle(R.string.settings);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> getParentFragmentManager().popBackStack());
    }

    @Override
    public void onLogout() {
        mPresenter.logout();
    }

    @Override
    public void onRecreate() {
        requireActivity().recreate();
    }

    @Override
    public void onAccounts() {
        List<AuthUser> users = mPresenter.getOtherAccounts();
        String[] names = new String[users.size() + 1];
        for (int i = 0; i < users.size(); i++) names[i] = users.get(i).getLoginId();
        names[users.size()] = getString(R.string.add_account);
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.accounts)
                .setItems(names, (d, which) -> {
                    if (which == users.size()) {
                        showLoginPage();
                        return;
                    }
                    mPresenter.toggleAccount(names[which]);
                    requireActivity().finishAffinity();
                    startActivity(new Intent(requireContext(), SplashActivity.class));
                })
                .show();
    }

    @Override
    public void onPause() {
        // диалог выбора цвета не сериализуется, иначе краш при сворачивании
        Fragment dialog = requireActivity().getSupportFragmentManager()
                .findFragmentByTag(ColorChooserDialog.TAG_ACCENT);
        if (dialog != null) {
            requireActivity().getSupportFragmentManager().beginTransaction()
                    .remove(dialog).commitNowAllowingStateLoss();
        }
        super.onPause();
    }
}