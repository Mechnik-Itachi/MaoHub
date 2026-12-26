

package com.maohub.ui.fragment;

import com.maohub.databinding.FragmentProfileInfoBinding;

import android.app.Activity;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.view.View;
import android.widget.TextView;

import com.maohub.R;
import com.maohub.inject.component.AppComponent;
import com.maohub.inject.component.DaggerFragmentComponent;
import com.maohub.inject.module.FragmentModule;
import com.maohub.mvp.contract.IProfileInfoContract;
import com.maohub.mvp.model.User;
import com.maohub.mvp.presenter.ProfileInfoPresenter;
import com.maohub.ui.activity.ProfileActivity;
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
        if (view.getId() == R.id.email) {
            AppOpener.launchEmail(getActivity(), mPresenter.getUser().getEmail());
        } else if (view.getId() == R.id.link) {
            AppOpener.openInCustomTabsOrBrowser(getActivity(), mPresenter.getUser().getBlog());
        }
    }

    @Override
    public void showProfileInfo(User user) {

        String nameStr = StringUtils.isBlank(user.getName()) ? user.getLogin() : user.getName();
        nameStr = user.isUser() ? nameStr : nameStr.concat("(ORG)");
        name.setText(nameStr);

        bio.setText(user.getBio());
        bio.setVisibility(StringUtils.isBlank(user.getBio()) ? View.GONE :View.VISIBLE);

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
    
    @Override
    public void showReadme(String source, String baseUrl) {
        FragmentProfileInfoBinding binding = FragmentProfileInfoBinding.bind(getView());
        binding.readmeLay.setVisibility(View.VISIBLE);
        binding.webView.setMdSource(source, baseUrl, true);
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
        orgsLay = binding.orgsLay;
        orgsRecyclerView = binding.orgsRecyclerView;
        binding.email.setOnClickListener(v -> onViewClicked(v));
        binding.link.setOnClickListener(v -> onViewClicked(v));
    }
}
