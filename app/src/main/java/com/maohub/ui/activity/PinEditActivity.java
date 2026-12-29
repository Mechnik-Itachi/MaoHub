package com.maohub.ui.activity;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;

import com.maohub.R;
import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.ui.activity.base.SingleFragmentActivity;
import com.maohub.ui.fragment.PinEditFragment;

public class PinEditActivity extends
        SingleFragmentActivity<IBaseContract.Presenter, PinEditFragment> {

    public static void show(Activity activity) {
        if (activity instanceof MainActivity) {
            ((MainActivity) activity).openScreen(com.maohub.ui.fragment.SimpleScreenFragment
                    .create(R.string.home_pinned_edit_title, new com.maohub.ui.fragment.PinEditFragment())
                    .withMenu(R.menu.menu_pin_edit), "pinned");
            return;
        }
        activity.startActivity(new Intent(activity, PinEditActivity.class));
    }

    @Override
    protected void initView(Bundle savedInstanceState) {
        super.initView(savedInstanceState);
        setToolbarTitle(getString(R.string.home_pinned_edit_title));
    }

    @Override
    protected PinEditFragment createFragment() {
        return new PinEditFragment();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_pin_edit, menu);
        return true;
    }

    private boolean editing;
    
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_edit) {
            editing = !editing;
            if (!editing) getFragment().save();
            getFragment().setEditing(editing);
            item.setIcon(editing ? R.drawable.ic_done_title : R.drawable.ic_edit);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}