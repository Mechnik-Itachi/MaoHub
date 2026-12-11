

package com.maohub.ui.fragment;

import com.maohub.databinding.FragmentProfileInfoBinding;

import android.app.Activity;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.maohub.AppData;
import com.maohub.R;
import com.maohub.inject.component.AppComponent;
import com.maohub.inject.component.DaggerFragmentComponent;
import com.maohub.inject.module.FragmentModule;
import com.maohub.mvp.contract.IProfileInfoContract;
import com.maohub.mvp.model.User;
import com.maohub.mvp.presenter.ProfileInfoPresenter;
import com.maohub.ui.activity.ProfileActivity;
import com.maohub.ui.activity.RepoListActivity;
import com.maohub.ui.activity.UserListActivity;
import com.maohub.ui.adapter.UsersAdapter;
import com.maohub.ui.adapter.base.BaseViewHolder;
import com.maohub.ui.fragment.base.BaseFragment;
import com.maohub.util.AppOpener;
import com.maohub.util.BundleHelper;
import com.maohub.util.StringUtils;
import com.maohub.util.ViewUtils;

import java.util.ArrayList;

import javax.inject.Inject;


/**
 * Created by ThirtyDegreesRay on 2017/8/23 14:39:19
 */

public class ProfileInfoFragment extends BaseFragment<ProfileInfoPresenter>
        implements IProfileInfoContract.View,
        BaseViewHolder.OnItemClickListener{

    TextView name;
    TextView bio;
    TextView company;
    TextView email;
    TextView link;

    LinearLayout membersLay;
    LinearLayout followersLay;
    LinearLayout followingLay;
    LinearLayout gistsLay;
    TextView followersNumText;
    TextView followingNumText;
    TextView reposNumText;
    TextView gistsNumText;

    CardView orgsLay;
    RecyclerView orgsRecyclerView;

    @Inject UsersAdapter orgsAdapter;

    public static ProfileInfoFragment create(User user) {
        ProfileInfoFragment fragment = new ProfileInfoFragment();
        fragment.setArguments(BundleHelper.builder().put("user", user).build());
        return fragment;
    }

    @Override
    protected int getLayoutId() {
        return R.layout.fragment_profile_info;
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
        ViewUtils.setLongClickCopy(email);
        ViewUtils.setLongClickCopy(link);
        orgsLay.setVisibility(View.GONE);
    }

    public void onViewClicked(View view) {
        switch (view.getId()) {
            case R.id.followers_lay:
                if(mPresenter.getUser().getFollowers() == 0) return;
                UserListActivity.show(getActivity(), UserListFragment.UserListType.FOLLOWERS,
                        mPresenter.getUser().getLogin());
                break;
            case R.id.following_lay:
                if(mPresenter.getUser().getFollowing() == 0) return;
                UserListActivity.show(getActivity(), UserListFragment.UserListType.FOLLOWING,
                        mPresenter.getUser().getLogin());
                break;
            case R.id.repos_lay:
                if(mPresenter.getUser().getPublicRepos() == 0) return;
                RepositoriesFragment.RepositoriesType type =
                        AppData.INSTANCE.getLoggedUser().getLogin().equals(mPresenter.getUser().getLogin()) ?
                        RepositoriesFragment.RepositoriesType.OWNED : RepositoriesFragment.RepositoriesType.PUBLIC;
                RepoListActivity.show(getContext(), type, mPresenter.getUser().getLogin());
                break;
            case R.id.gists_lay:
//                if(mPresenter.getUser().getPublicGists() == 0) return;
                showInfoToast(getString(R.string.developing));
                break;
            case R.id.email:
                AppOpener.launchEmail(getActivity(), mPresenter.getUser().getEmail());
                break;
            case R.id.link:
                AppOpener.openInCustomTabsOrBrowser(getActivity(), mPresenter.getUser().getBlog());
                break;
            case R.id.members_lay:
                UserListActivity.show(getActivity(), UserListFragment.UserListType.ORG_MEMBERS,
                        mPresenter.getUser().getLogin());
                break;
        }
    }

    @Override
    public void showProfileInfo(User user) {

        String nameStr = StringUtils.isBlank(user.getName()) ? user.getLogin() : user.getName();
        nameStr = user.isUser() ? nameStr : nameStr.concat("(ORG)");
        name.setText(nameStr);

        bio.setText(user.getBio());
        bio.setVisibility(StringUtils.isBlank(user.getBio()) ? View.GONE :View.VISIBLE);

        followersNumText.setText(String.valueOf(user.getFollowers()));
        followingNumText.setText(String.valueOf(user.getFollowing()));
        reposNumText.setText(String.valueOf(user.getPublicRepos()));
        gistsNumText.setText(String.valueOf(user.getPublicGists()));
        if(!user.isUser()){
            membersLay.setVisibility(View.VISIBLE);
            followersLay.setVisibility(View.GONE);
            followingLay.setVisibility(View.GONE);
            gistsLay.setVisibility(View.GONE);
        }else {
            membersLay.setVisibility(View.GONE);
        }

        ViewUtils.setTextView(company, user.getCompany());
        ViewUtils.setTextView(email, user.getEmail());
        ViewUtils.setTextView(link, user.getBlog());
    }

    @Override
    public void showUserOrgs(ArrayList<User> orgs) {
        if(orgsRecyclerView.getAdapter() == null){
            orgsLay.setVisibility(View.VISIBLE);
            orgsRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
            orgsRecyclerView.setAdapter(orgsAdapter);
            orgsAdapter.setOnItemClickListener(this);
            orgsAdapter.setCardEnable(false);
        }
        orgsAdapter.setData(orgs);
        orgsAdapter.notifyDataSetChanged();
    }

    @Override
    public void onItemClick(int position, @NonNull View view) {
        View userAvatar = view.findViewById(R.id.avatar);
        ProfileActivity.show((Activity) getContext(), userAvatar, orgsAdapter.getData().get(position).getLogin(),
                orgsAdapter.getData().get(position).getAvatarUrl());
    }

    @Override
    public void onFragmentShowed() {
        super.onFragmentShowed();
        if(mPresenter != null) mPresenter.prepareLoadData();
    }

    public void updateProfileInfo(User user){
        mPresenter.setUser(user);
        showProfileInfo(user);
    }


    @Override
    protected void onBindViews(android.view.View root) {
        super.onBindViews(root);
        FragmentProfileInfoBinding binding = FragmentProfileInfoBinding.bind(root);
        name = binding.name;
        bio = binding.bio;
        company = binding.company;
        email = binding.email;
        link = binding.link;
        membersLay = binding.membersLay;
        followersLay = binding.followersLay;
        followingLay = binding.followingLay;
        gistsLay = binding.gistsLay;
        followersNumText = binding.followersNumText;
        followingNumText = binding.followingNumText;
        reposNumText = binding.reposNumText;
        gistsNumText = binding.gistsNumText;
        orgsLay = binding.orgsLay;
        orgsRecyclerView = binding.orgsRecyclerView;
        binding.followersLay.setOnClickListener(v -> onViewClicked(v));
        binding.followingLay.setOnClickListener(v -> onViewClicked(v));
        binding.reposLay.setOnClickListener(v -> onViewClicked(v));
        binding.gistsLay.setOnClickListener(v -> onViewClicked(v));
        binding.email.setOnClickListener(v -> onViewClicked(v));
        binding.link.setOnClickListener(v -> onViewClicked(v));
        binding.membersLay.setOnClickListener(v -> onViewClicked(v));
    }
}
