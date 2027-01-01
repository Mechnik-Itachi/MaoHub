package com.maohub.ui.activity;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;

import com.maohub.R;
import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.ui.activity.base.SingleFragmentActivity;
import com.maohub.ui.fragment.TileEditFragment;

public class TileEditActivity extends
        SingleFragmentActivity<IBaseContract.Presenter, TileEditFragment> {

    public static void show(Activity activity) {
        if (activity instanceof MainActivity) {
            ((MainActivity) activity).openScreen(com.maohub.ui.fragment.SimpleScreenFragment
                    .create(R.string.home_tiles_edit, new com.maohub.ui.fragment.TileEditFragment())
                    .withMenu(R.menu.menu_tile_edit), "tiles");
            return;
        }
        activity.startActivity(new Intent(activity, TileEditActivity.class));
    }

    @Override
    protected void initView(Bundle savedInstanceState) {
        super.initView(savedInstanceState);
        setToolbarTitle(getString(R.string.home_tiles_edit));
    }

    @Override
    protected TileEditFragment createFragment() {
        return new TileEditFragment();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_tile_edit, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_save) {
            getFragment().save();
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}