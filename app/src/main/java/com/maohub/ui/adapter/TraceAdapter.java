package com.maohub.ui.adapter;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.maohub.R;
import com.maohub.common.GlideApp;
import com.maohub.mvp.model.Repository;
import com.maohub.mvp.model.TraceExt;
import com.maohub.mvp.model.User;
import com.maohub.ui.activity.ProfileActivity;
import com.maohub.ui.adapter.base.BaseAdapter;
import com.maohub.ui.adapter.base.BaseViewHolder;
import com.maohub.ui.fragment.base.BaseFragment;
import com.maohub.util.LanguageColorsHelper;
import com.maohub.util.PrefUtils;
import com.maohub.util.StringUtils;
import com.maohub.util.ViewUtils;
import com.timehop.stickyheadersrecyclerview.StickyRecyclerHeadersAdapter;

import java.util.Date;

import javax.inject.Inject;


/**
 * Created by ThirtyDegreesRay on 2017/11/23 10:35:13
 */

public class TraceAdapter extends BaseAdapter<BaseViewHolder, TraceExt>
        implements StickyRecyclerHeadersAdapter<TraceAdapter.HeadViewHolder>{

    @Inject
    public TraceAdapter(Context context, BaseFragment fragment) {
        super(context, fragment);
    }

    @Override
    protected int getLayoutId(int viewType) {
        if(viewType == 0){
            return R.layout.layout_item_user;
        } else {
            return R.layout.layout_item_repository;
        }
    }

    @Override
    public void onBindViewHolder(@NonNull BaseViewHolder holder, int position) {
        super.onBindViewHolder(holder, position);
        TraceExt model = data.get(position);
        if(getItemViewType(position) == 0){
            User user = model.getUser();
            UserViewHolder userViewHolder = (UserViewHolder) holder;
            GlideApp.with(fragment)
                    .load(user.getAvatarUrl())
                    .onlyRetrieveFromCache(!PrefUtils.isLoadImageEnable())
                    .into(userViewHolder.avatar);
            userViewHolder.name.setText(user.getLogin());
            userViewHolder.name.setTextColor(ViewUtils.getAccentColor(context));
        } else {
            Repository repository = model.getRepository();
            RepoViewHolder repoViewHolder = (RepoViewHolder) holder;
            repoViewHolder.tvRepoName.setText(repository.getName());
            repoViewHolder.tvRepoDescription.setText(repository.getDescription());
            repoViewHolder.tvStarNum.setText(String.valueOf(repository.getStargazersCount()));
            repoViewHolder.tvForkNum.setText(String.valueOf(repository.getForksCount()));
            repoViewHolder.tvOwnerName.setText(repository.getOwner().getLogin());
            GlideApp.with(fragment)
                    .load(repository.getOwner().getAvatarUrl())
                    .onlyRetrieveFromCache(!PrefUtils.isLoadImageEnable())
                    .into(repoViewHolder.ivUserAvatar);
            repoViewHolder.forkMark.setVisibility(repository.isFork() ? View.VISIBLE : View.GONE);

            if(StringUtils.isBlank(repository.getLanguage())){
                repoViewHolder.tvLanguage.setText("");
                repoViewHolder.languageColor.setVisibility(View.INVISIBLE);
            } else {
                repoViewHolder.languageColor.setVisibility(View.VISIBLE);
                repoViewHolder.tvLanguage.setText(repository.getLanguage());
                int languageColor = LanguageColorsHelper.INSTANCE.getColor(context, repository.getLanguage());
                repoViewHolder.languageColor.setImageTintList(ColorStateList.valueOf(languageColor));
            }
        }
    }

    @Override
    public int getItemViewType(int position) {
        if("user".equals(data.get(position).getType())){
            return 0;
        }else {
            return 1;
        }
    }

    @Override
    protected BaseViewHolder getViewHolder(View itemView, int viewType) {
        if(viewType == 0){
            return new UserViewHolder(itemView);
        } else {
            return new RepoViewHolder(itemView);
        }
    }

    @Override
    public long getHeaderId(int position) {
        return data.get(position).getLatestDate().getTime();
    }

    @Override
    public HeadViewHolder onCreateHeaderViewHolder(ViewGroup parent) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.layout_item_trace_head, parent, false);
        return new HeadViewHolder(view);
    }

    @Override
    public void onBindHeaderViewHolder(HeadViewHolder holder, int position) {
        Date date = data.get(position).getLatestDate();
        String dateStr ;
        Date today = StringUtils.getTodayDate();
        long oneDay = 24 * 60 * 60 * 1000;
        if(date.getTime() == today.getTime()){
            dateStr = getString(R.string.today);
        } else if(date.getTime() == today.getTime() - oneDay){
            dateStr = getString(R.string.yesterday);
        } else {
            dateStr = StringUtils.getDateStr(date);
        }
        holder.headText.setText(dateStr);
        holder.itemView.setTag(date.getTime());
    }

    class HeadViewHolder extends BaseViewHolder{
        TextView headText;
        public HeadViewHolder(@NonNull View itemView) {
            super(itemView);
            headText = itemView.findViewById(R.id.head_text);
        }
    }

    class UserViewHolder extends BaseViewHolder {
        ImageView avatar;
        TextView name;
        public UserViewHolder(@NonNull View itemView) {
            super(itemView);
            avatar = itemView.findViewById(R.id.avatar);
            name = itemView.findViewById(R.id.name);
        }
    }

    public class RepoViewHolder extends BaseViewHolder {

        ImageView ivUserAvatar;
        ImageView languageColor;
        TextView tvRepoName;
        TextView tvLanguage;
        TextView tvRepoDescription;
        TextView tvStarNum;
        TextView tvForkNum;
        TextView tvOwnerName;
        View forkMark;

        public RepoViewHolder(@NonNull View itemView) {
            super(itemView);
            ivUserAvatar = itemView.findViewById(R.id.iv_user_avatar);
            languageColor = itemView.findViewById(R.id.language_color);
            tvRepoName = itemView.findViewById(R.id.tv_repo_name);
            tvLanguage = itemView.findViewById(R.id.tv_language);
            tvRepoDescription = itemView.findViewById(R.id.tv_repo_description);
            tvStarNum = itemView.findViewById(R.id.tv_star_num);
            tvForkNum = itemView.findViewById(R.id.tv_fork_num);
            tvOwnerName = itemView.findViewById(R.id.tv_owner_name);
            forkMark = itemView.findViewById(R.id.fork_mark);
            android.view.View click1 = itemView.findViewById(R.id.iv_user_avatar);
            if (click1 != null) click1.setOnClickListener(clicked -> onUserClick());
        }

        public void onUserClick(){
            if(getAdapterPosition() != RecyclerView.NO_POSITION) {
                ProfileActivity.show((Activity) context, ivUserAvatar,
                        data.get(getAdapterPosition()).getRepository().getOwner().getLogin(),
                        data.get(getAdapterPosition()).getRepository().getOwner().getAvatarUrl());
            }
        }
    }

}
