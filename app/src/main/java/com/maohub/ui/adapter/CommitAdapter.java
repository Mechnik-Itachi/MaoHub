

package com.maohub.ui.adapter;

import android.app.Activity;
import android.content.Context;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import android.view.View;
import android.widget.TextView;

import com.maohub.R;
import com.maohub.common.GlideApp;
import com.maohub.mvp.model.RepoCommit;
import com.maohub.ui.activity.ProfileActivity;
import com.maohub.ui.adapter.base.BaseAdapter;
import com.maohub.ui.adapter.base.BaseViewHolder;
import com.maohub.ui.fragment.base.BaseFragment;
import com.maohub.util.PrefUtils;
import com.maohub.util.StringUtils;

import javax.inject.Inject;

import de.hdodenhof.circleimageview.CircleImageView;

/**
 * Created by ThirtyDegreesRay on 2017/10/17 15:04:24
 */

public class CommitAdapter extends BaseAdapter<CommitAdapter.ViewHolder, RepoCommit> {

    @Inject
    public CommitAdapter(Context context, BaseFragment fragment) {
        super(context, fragment);
    }

    @Override
    protected int getLayoutId(int viewType) {
        return R.layout.layout_item_commit;
    }

    @Override
    protected ViewHolder getViewHolder(View itemView, int viewType) {
        return new ViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        super.onBindViewHolder(holder, position);
        RepoCommit model = data.get(position);
        if(model.getAuthor() != null){
            GlideApp.with(fragment)
                    .load(model.getAuthor().getAvatarUrl())
                    .onlyRetrieveFromCache(!PrefUtils.isLoadImageEnable())
                    .into(holder.userAvatar);
        } else {
            holder.userAvatar.setImageResource(R.drawable.ic_question);
        }

        holder.userName.setText(model.getAuthor() == null ?
                model.getCommit().getAuthor().getName() : model.getAuthor().getLogin());
        holder.time.setText(StringUtils.getNewsTimeStr(context, model.getCommit().getAuthor().getDate()));
        holder.commitMessage.setText(model.getCommit().getMessage());
        holder.commitBriefSha.setText(model.getSha().substring(0, 7));
        holder.commentNum.setText(String.valueOf(model.getCommit().getCommentCount()));
    }

    class ViewHolder extends BaseViewHolder {

        CircleImageView userAvatar;
        TextView userName;
        TextView time;
        TextView commitMessage;
        TextView commitBriefSha;
        TextView commentNum;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            userAvatar = itemView.findViewById(R.id.user_avatar);
            userName = itemView.findViewById(R.id.user_name);
            time = itemView.findViewById(R.id.time);
            commitMessage = itemView.findViewById(R.id.commit_message);
            commitBriefSha = itemView.findViewById(R.id.commit_brief_sha);
            commentNum = itemView.findViewById(R.id.comment_num);
            android.view.View click1 = itemView.findViewById(R.id.user_avatar);
            if (click1 != null) click1.setOnClickListener(clicked -> onUserClick());
            android.view.View click2 = itemView.findViewById(R.id.user_name);
            if (click2 != null) click2.setOnClickListener(clicked -> onUserClick());
        }

        void onUserClick() {
            if(getAdapterPosition() != RecyclerView.NO_POSITION) {
                RepoCommit commit = data.get(getAdapterPosition());
                String loginId = commit.getAuthor() == null ?
                        commit.getCommit().getAuthor().getName() : commit.getAuthor().getLogin();
                String userAvatar = commit.getAuthor() == null ?
                        null : commit.getAuthor().getAvatarUrl();
                ProfileActivity.show((Activity) context, ViewHolder.this.userAvatar, loginId, userAvatar);
            }
        }

    }

}
