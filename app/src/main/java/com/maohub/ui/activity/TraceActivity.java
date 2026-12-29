package com.maohub.ui.activity;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import com.maohub.R;
import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.ui.activity.base.SingleFragmentActivity;
import com.maohub.ui.fragment.TraceFragment;

public class TraceActivity extends
        SingleFragmentActivity<IBaseContract.Presenter, TraceFragment> {

    public static void show(@NonNull Activity activity) {
        if (activity instanceof MainActivity) {
            ((MainActivity) activity).openScreen(com.maohub.ui.fragment.SimpleScreenFragment
                    .create(R.string.trace, com.maohub.ui.fragment.TraceFragment.create())
                    .withMenu(R.menu.menu_history), "history");
            return;
        }
        activity.startActivity(new Intent(activity, TraceActivity.class));
    }

    @Override
    protected void initView(Bundle savedInstanceState) {
        super.initView(savedInstanceState);
        setToolbarTitle(getString(R.string.trace));
    }

    @Override
    protected TraceFragment createFragment() {
        return TraceFragment.create();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_history, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_clear) {
            new AlertDialog.Builder(this)
                    .setMessage(R.string.history_clear_confirm)
                    .setPositiveButton(R.string.history_clear,
                            (d, w) -> getFragment().clearHistory())
                    .setNegativeButton(R.string.cancel, null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}