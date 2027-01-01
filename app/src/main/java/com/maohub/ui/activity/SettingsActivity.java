

package com.maohub.ui.activity;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import androidx.annotation.NonNull;
import android.view.View;
import android.view.ViewAnimationUtils;

import com.maohub.util.AutoAccess;
import com.maohub.R;
import com.maohub.inject.component.AppComponent;
import com.maohub.inject.component.DaggerActivityComponent;
import com.maohub.inject.module.ActivityModule;
import com.maohub.mvp.contract.ISettingsContract;
import com.maohub.mvp.presenter.SettingsPresenter;
import com.maohub.ui.activity.base.SingleFragmentActivity;
import com.maohub.ui.fragment.SettingsFragment;


/**
 * Created on 2017/8/1.
 *
 * @author ThirtyDegreesRay
 */

public class SettingsActivity extends SingleFragmentActivity<SettingsPresenter, SettingsFragment>
        implements ISettingsContract.View ,
        SettingsFragment.SettingsCallBack{

    public static void show(@NonNull Activity activity, int requestCode){
        if (activity instanceof MainActivity) {
            ((MainActivity) activity).pushScreen(
                    new com.maohub.ui.fragment.SettingsScreenFragment(), "sub");
            return;
        }
        Intent intent = new Intent(activity, SettingsActivity.class);
        activity.startActivityForResult(intent, requestCode);
    }

    View rootLayout;
    @AutoAccess boolean recreated = false;

    @Override
    protected void setupActivityComponent(AppComponent appComponent) {
        DaggerActivityComponent.builder()
                .appComponent(appComponent)
                .activityModule(new ActivityModule(getActivity()))
                .build()
                .inject(this);
    }

    @Override
    protected void initView(Bundle savedInstanceState) {
        super.initView(savedInstanceState);
        setToolbarTitle(getString(R.string.settings));
        if(recreated){
            rootLayout.post(new Runnable() {
                @Override
                public void run() {
                    startAnimation();
                }
            });
            setResult(Activity.RESULT_OK);
            recreated = false;
        }

    }

    @Override
    protected SettingsFragment createFragment() {
        return new SettingsFragment();
    }

    private void startAnimation(){
        int cx = rootLayout.getWidth() / 2;
        int cy = rootLayout.getHeight() / 2;
        float finalRadius = (float) Math.hypot(cx, cy);
        Animator anim = ViewAnimationUtils.createCircularReveal(rootLayout, cx, cy, 0f, finalRadius);
        anim.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                super.onAnimationEnd(animation);
            }
        });
        rootLayout.setVisibility(View.VISIBLE);
        anim.start();
    }


    @Override
    public void onLogout() {
        /*
         * if set RESULT_OK, then called finishAffinity(), will caused crash:
         *      IllegalStateException Can not be called to deliver a result
         * set RESULT_CANCELED can solve the problem
         */
        setResult(Activity.RESULT_CANCELED);
        mPresenter.logout();
    }

    @Override
    public void onRecreate() {
        recreated = true;
        recreate();
    }

    @Override
    public void finishActivity() {
        super.finishActivity();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
//      finish setting activity to avoid  java.io.NotSerializableException
//      com.maohub.ui.widget.colorChooser.ColorChooserPreference
//      android.os.Parcel.writeSerializable(Parcel.java:1761)
        if(recreated){
            super.onSaveInstanceState(outState);
        } else {
            finish();
        }
    }

    @Override
    protected void onBindViews() {
        super.onBindViews();
        android.view.View root = getWindow().getDecorView();
        rootLayout = root.findViewById(R.id.root_layout);
    }
    
    @Override
    public void onAccounts() {
        java.util.List<com.maohub.dao.AuthUser> users = mPresenter.getOtherAccounts();
        String[] names = new String[users.size() + 1];
        for (int i = 0; i < users.size(); i++) names[i] = users.get(i).getLoginId();
        names[users.size()] = getString(R.string.add_account);
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(R.string.accounts)
                .setItems(names, (d, which) -> {
                    if (which == users.size()) {
                        showLoginPage();
                        return;
                    }
                    mPresenter.toggleAccount(names[which]);
                    finishAffinity();
                    startActivity(new Intent(this, SplashActivity.class));
                })
                .show();
    }
}
