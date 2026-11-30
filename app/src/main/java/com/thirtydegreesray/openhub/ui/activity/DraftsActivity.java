package com.thirtydegreesray.openhub.ui.activity;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.support.annotation.NonNull;

import com.thirtydegreesray.openhub.R;
import com.thirtydegreesray.openhub.mvp.contract.base.IBaseContract;
import com.thirtydegreesray.openhub.ui.activity.base.SingleFragmentActivity;
import com.thirtydegreesray.openhub.ui.fragment.DraftsFragment;

public class DraftsActivity extends SingleFragmentActivity<IBaseContract.Presenter, DraftsFragment> {

    public static void show(@NonNull Activity activity){
        Intent intent = new Intent(activity, DraftsActivity.class);
        activity.startActivity(intent);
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
