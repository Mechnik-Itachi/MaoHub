package com.maohub.ui.activity;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import androidx.annotation.NonNull;
import android.view.View;
import com.maohub.databinding.ActivitySingleFragmentBinding;

import com.thirtydegreesray.dataautoaccess.annotation.AutoAccess;
import com.maohub.R;
import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.ui.activity.base.SingleFragmentActivity;
import com.maohub.ui.fragment.LabelManageFragment;
import com.maohub.util.BundleHelper;


/**
 * Created by ThirtyDegreesRay on 2018/1/11 10:50:09
 */

public class LabelManageActivity extends SingleFragmentActivity<IBaseContract.Presenter, LabelManageFragment> {

    public static void show(@NonNull Activity activity, @NonNull String owner, @NonNull String repo){
        Intent intent = new Intent(activity, LabelManageActivity.class);
        intent.putExtras(BundleHelper.builder().put("owner", owner).put("repo", repo).build());
        activity.startActivity(intent);
    }

    @AutoAccess String owner;
    @AutoAccess String repo;


    @Override
    protected LabelManageFragment createFragment() {
        return LabelManageFragment.create(owner, repo);
    }

    @Override
    protected void initView(Bundle savedInstanceState) {
        super.initView(savedInstanceState);
        ActivitySingleFragmentBinding binding =
                ActivitySingleFragmentBinding.bind(findViewById(R.id.root_layout));
        setToolbarTitle(getString(R.string.labels), owner + "/" + repo);
        binding.floatActionBn.setVisibility(View.VISIBLE);
        binding.floatActionBn.setOnClickListener(v -> getFragment().onCreateLabelClick());
        setToolbarScrollAble(true);
    }

}
