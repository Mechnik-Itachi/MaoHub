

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

    TextView location;
    TextView joined;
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
        ((View) location.getParent().getParent()).setVisibility(View.VISIBLE);
        ViewUtils.setTextView(location, user.getLocation());
        joined.setText(getString(R.string.joined_at).concat(" ")
                .concat(StringUtils.getDateStr(user.getCreatedAt())));
        ViewUtils.setTextView(company, user.getCompany());
        ViewUtils.setTextView(email, user.getEmail());
        ViewUtils.setTextView(link, user.getBlog());
    }

    @Override
    public void showUserOrgs(ArrayList<User> orgs) {
        orgsLay.setVisibility(View.VISIBLE);
        float dp = getResources().getDisplayMetrics().density;
        orgsRecyclerView.setLayoutManager(
                new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        orgsRecyclerView.setPadding(Math.round(16 * dp), Math.round(8 * dp), Math.round(8 * dp), 0);
        orgsRecyclerView.setClipToPadding(false);
        orgsRecyclerView.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @NonNull
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull android.view.ViewGroup parent, int viewType) {
                CardView card = new CardView(parent.getContext());
                card.setRadius(14 * dp);
                card.setCardElevation(0);
                RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(
                        Math.round(56 * dp), Math.round(56 * dp));
                lp.setMarginEnd(Math.round(12 * dp));
                card.setLayoutParams(lp);
                android.widget.ImageView image = new android.widget.ImageView(parent.getContext());
                image.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
                card.addView(image, -1, -1);
                return new RecyclerView.ViewHolder(card) {};
            }

            @Override
            public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
                User org = orgs.get(position);
                android.widget.ImageView avatar =
                        (android.widget.ImageView) ((CardView) holder.itemView).getChildAt(0);
                com.maohub.common.GlideApp.with(ProfileInfoFragment.this)
                        .load(org.getAvatarUrl())
                        .onlyRetrieveFromCache(!com.maohub.util.PrefUtils.isLoadImageEnable())
                        .into(avatar);
                avatar.setContentDescription(org.getLogin());
                holder.itemView.setOnClickListener(v -> ProfileActivity.show(getActivity(), avatar,
                        org.getLogin(), org.getAvatarUrl()));
            }

            @Override
            public int getItemCount() {
                return orgs.size();
            }
        });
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

    @Override
    public void showPinned(com.google.gson.JsonArray repos) {
        if (getView() == null || repos.size() == 0) return;
        FragmentProfileInfoBinding binding = FragmentProfileInfoBinding.bind(getView());
        binding.pinnedLay.setVisibility(View.VISIBLE);
        binding.pinnedList.removeAllViews();
        float dp = getResources().getDisplayMetrics().density;
        android.content.res.TypedArray a = getContext().obtainStyledAttributes(new int[]{R.attr.card_background});
        int background = a.getColor(0, 0);
        a.recycle();

        for (com.google.gson.JsonElement element : repos) {
            com.google.gson.JsonObject repo = element.getAsJsonObject();
            String name = repo.get("name").getAsString();
            String owner = repo.getAsJsonObject("owner").get("login").getAsString();
            String about = repo.get("description").isJsonNull() ? "" : repo.get("description").getAsString();
            String lang = repo.get("primaryLanguage").isJsonNull() ? ""
                    : "● " + repo.getAsJsonObject("primaryLanguage").get("name").getAsString() + "   ";

            android.widget.LinearLayout column = new android.widget.LinearLayout(getContext());
            column.setOrientation(android.widget.LinearLayout.VERTICAL);
            int pad = Math.round(14 * dp);
            column.setPadding(pad, pad, pad, pad);

            TextView title = new TextView(getContext());
            title.setText(name);
            title.setTypeface(null, android.graphics.Typeface.BOLD);
            title.setSingleLine(true);
            TextView desc = new TextView(getContext());
            desc.setText(about);
            desc.setTextSize(13);
            desc.setLines(2);
            desc.setEllipsize(android.text.TextUtils.TruncateAt.END);
            TextView meta = new TextView(getContext());
            meta.setText(lang + "★ " + repo.get("stargazerCount").getAsInt());
            meta.setTextSize(12);
            column.addView(title);
            column.addView(desc);
            column.addView(meta);

            CardView card = new CardView(getContext());
            card.setCardBackgroundColor(background);
            card.setRadius(getResources().getDimension(R.dimen.card_view_corner_radius));
            card.addView(column);
            card.setOnClickListener(v -> com.maohub.ui.activity.RepositoryActivity.show(getContext(), owner, name));

            android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(
                    Math.round(220 * dp), android.view.ViewGroup.LayoutParams.MATCH_PARENT);
            lp.setMarginEnd(Math.round(8 * dp));
            binding.pinnedList.addView(card, lp);
        }
    }

    @Override
    public void showSocials(java.util.ArrayList<com.google.gson.JsonObject> accounts) {
        if (getView() == null) return;
        FragmentProfileInfoBinding binding = FragmentProfileInfoBinding.bind(getView());
        binding.socials.removeAllViews();
        for (com.google.gson.JsonObject account : accounts) {
            String url = account.get("url").getAsString();
            TextView row = (TextView) getLayoutInflater().inflate(
                    android.R.layout.simple_list_item_1, binding.socials, false);
            row.setText(url.replaceFirst("^https?://(www\\.)?", ""));
            row.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,
                    getResources().getDimension(R.dimen.text_small));
            row.setTextColor(binding.link.getCurrentTextColor());
            row.setMinHeight(0);
            row.setPadding(binding.link.getPaddingStart(), binding.link.getPaddingTop(),
                    binding.link.getPaddingEnd(), binding.link.getPaddingBottom());
            row.setCompoundDrawablePadding(binding.link.getCompoundDrawablePadding());
            row.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_link_secondary, 0, 0, 0);
            row.setSingleLine(true);
            row.setOnClickListener(v -> AppOpener.openInCustomTabsOrBrowser(getActivity(), url));
            binding.socials.addView(row);
        }
    }

    public void updateProfileInfo(User user){
        mPresenter.setUser(user);
        showProfileInfo(user);
    }


    @Override
    protected void onBindViews(android.view.View root) {
        super.onBindViews(root);
        FragmentProfileInfoBinding binding = FragmentProfileInfoBinding.bind(root);
        location = binding.location;
        joined = binding.joined;
        company = binding.company;
        email = binding.email;
        link = binding.link;
        orgsLay = binding.orgsLay;
        orgsRecyclerView = binding.orgsRecyclerView;
        binding.email.setOnClickListener(v -> onViewClicked(v));
        binding.link.setOnClickListener(v -> onViewClicked(v));
    }
}
