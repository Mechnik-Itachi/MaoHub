package com.maohub.ui.activity;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import androidx.annotation.NonNull;

import com.maohub.util.AutoAccess;
import com.maohub.R;
import com.maohub.mvp.contract.base.IBaseContract;
import com.maohub.ui.activity.base.SingleFragmentActivity;
import com.maohub.ui.fragment.WikiFragment;
import com.maohub.util.BundleHelper;

/**
 * Created by ThirtyDegreesRay on 2017/12/6 16:22:02
 */

public class WikiActivity extends SingleFragmentActivity<IBaseContract.Presenter, WikiFragment> {

    public static void show(@NonNull Activity activity, @NonNull String owner,
                            @NonNull String repo){
        if (activity instanceof MainActivity) {
            ((MainActivity) activity).pushScreen(com.maohub.ui.fragment.SimpleScreenFragment
                    .create(R.string.recent_wiki_updates, WikiFragment.create(owner, repo))
                    .withSubtitle(owner + "/" + repo), "sub");
            return;
        }
        Intent intent = new Intent(activity, WikiActivity.class);
        intent.putExtras(BundleHelper.builder().put("owner", owner).put("repo", repo).build());
        activity.startActivity(intent);
    }

    @AutoAccess String owner;
    @AutoAccess String repo;

    @Override
    protected void initView(Bundle savedInstanceState) {
        super.initView(savedInstanceState);
        setToolbarTitle(getString(R.string.recent_wiki_updates), owner.concat("/").concat(repo));
        setToolbarScrollAble(true);
    }

    @Override
    protected WikiFragment createFragment() {
        return WikiFragment.create(owner, repo);
    }
}
