package com.maohub.ui.activity;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import androidx.annotation.NonNull;

import com.maohub.R;
import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.ui.activity.base.SingleFragmentActivity;
import com.maohub.ui.fragment.DraftsFragment;

public class DraftsActivity extends SingleFragmentActivity<IBaseContract.Presenter, DraftsFragment> {

    public static void show(@NonNull Activity activity){
        if (activity instanceof MainActivity) {
            ((MainActivity) activity).openScreen(
                    com.maohub.ui.fragment.SimpleScreenFragment.create(
                            R.string.drafts, com.maohub.ui.fragment.DraftsFragment.create()), "drafts");
            return;
        }
        activity.startActivity(new Intent(activity, DraftsActivity.class));
    }

    @Override
    protected void initView(Bundle savedInstanceState) {
        super.initView(savedInstanceState);
        setToolbarTitle(getString(R.string.drafts));
    }

    @Override
    protected DraftsFragment createFragment() {
        return DraftsFragment.create();
    }
}
