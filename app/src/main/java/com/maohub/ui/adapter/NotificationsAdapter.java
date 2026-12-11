

package com.maohub.ui.adapter;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatImageView;
import androidx.recyclerview.widget.RecyclerView;
import android.view.View;
import android.widget.TextView;

import com.maohub.R;
import com.maohub.common.GlideApp;
import com.maohub.mvp.model.Notification;
import com.maohub.mvp.model.NotificationSubject;
import com.maohub.mvp.model.Repository;
import com.maohub.ui.activity.ProfileActivity;
import com.maohub.ui.activity.RepositoryActivity;
import com.maohub.ui.adapter.base.BaseAdapter;
import com.maohub.ui.adapter.base.BaseViewHolder;
import com.maohub.ui.adapter.base.DoubleTypesModel;
import com.maohub.ui.fragment.base.BaseFragment;
import com.maohub.ui.widget.ToastAbleImageButton;
import com.maohub.util.PrefUtils;
import com.maohub.util.StringUtils;
import com.maohub.util.ViewUtils;
import com.maohub.util.WindowUtil;

import javax.inject.Inject;

import de.hdodenhof.circleimageview.CircleImageView;

/**
 * Created by ThirtyDegreesRay on 2017/11/6 20:05:32
 */

public class NotificationsAdapter extends BaseAdapter<BaseViewHolder,
        DoubleTypesModel<Repository, Notification>> {

    private NotificationAdapterListener listener;

    @Inject
    public NotificationsAdapter(Context context, BaseFragment fragment) {
        super(context, fragment);
    }

    public void setListener(NotificationAdapterListener listener) {
        this.listener = listener;
    }

    @Override
    protected int getLayoutId(int viewType) {
        if (viewType == 0) {
            return R.layout.layout_item_notification_repo;
        } else {
            return R.layout.layout_item_notification;
        }
    }

    @Override
    protected BaseViewHolder getViewHolder(View itemView, int viewType) {
        if(viewType == 0){
            return new RepoViewHolder(itemView);
        } else {
            return new NotificationViewHolder(itemView);
        }
    }

    @Override
    public int getItemViewType(int position) {
        return data.get(position).getTypePosition();
    }

    @Override
    public void onBindViewHolder(@NonNull BaseViewHolder viewHolder, int position) {
        super.onBindViewHolder(viewHolder, position);
        if(viewHolder instanceof RepoViewHolder){
            RepoViewHolder holder = (RepoViewHolder) viewHolder;
            Repository model = data.get(position).getM1();
            holder.repoName.setText(model.getFullName());
            GlideApp.with(fragment)
                    .load(model.getOwner().getAvatarUrl())
                    .onlyRetrieveFromCache(!PrefUtils.isLoadImageEnable())
                    .into(holder.userAvatar);
        } else {
            NotificationViewHolder holder = (NotificationViewHolder) viewHolder;
            Notification model = data.get(position).getM2();
            holder.title.setText(model.getSubject().getTitle());
            if(model.isUnread()){
                holder.status.setImageResource(R.drawable.ic_mark_unread);
                holder.status.setImageTintList(ColorStateList.valueOf(ViewUtils.getAccentColor(context)));
            } else {
                holder.status.setVisibility(View.INVISIBLE);
//                holder.status.setImageResource(R.drawable.ic_mark_readed);
//                holder.status.setImageTintList(ColorStateList.valueOf(ViewUtils.getSecondaryTextColor(context)));
            }
            holder.time.setText(StringUtils.getNewsTimeStr(context, model.getUpdateAt()));

            int padding = WindowUtil.dipToPx(context, 2);
            if(NotificationSubject.Type.Issue.equals(model.getSubject().getType())){
                holder.typeIcon.setImageResource(R.drawable.ic_issues);
                padding = 0;
            } else if(NotificationSubject.Type.Commit.equals(model.getSubject().getType())){
                holder.typeIcon.setImageResource(R.drawable.ic_commit);
            } else {
                holder.typeIcon.setImageResource(R.drawable.ic_pull);
            }
            holder.typeIcon.setPadding(padding, padding, padding, padding);

        }
    }

    class NotificationViewHolder extends BaseViewHolder {

        AppCompatImageView typeIcon;
        TextView title;
        TextView time;
        AppCompatImageView status;

        public NotificationViewHolder(@NonNull View itemView) {
            super(itemView);
            typeIcon = itemView.findViewById(R.id.type_icon);
            title = itemView.findViewById(R.id.title);
            time = itemView.findViewById(R.id.time);
            status = itemView.findViewById(R.id.status);
        }

    }

    class RepoViewHolder extends BaseViewHolder {

        CircleImageView userAvatar;
        TextView repoName;
        ToastAbleImageButton markAsReadBn;

        public RepoViewHolder(@NonNull View itemView) {
            super(itemView);
            userAvatar = itemView.findViewById(R.id.user_avatar);
            repoName = itemView.findViewById(R.id.repo_name);
            markAsReadBn = itemView.findViewById(R.id.mark_as_read_bn);
            android.view.View click1 = itemView.findViewById(R.id.user_avatar);
            if (click1 != null) click1.setOnClickListener(clicked -> onUserClicked());
            android.view.View click2 = itemView.findViewById(R.id.repo_name);
            if (click2 != null) click2.setOnClickListener(clicked -> onRepoClicked());
            android.view.View click3 = itemView.findViewById(R.id.mark_as_read_bn);
            if (click3 != null) click3.setOnClickListener(clicked -> onMarkAsReadClicked());
        }

        public void onUserClicked() {
            if(getAdapterPosition() != RecyclerView.NO_POSITION) {
                ProfileActivity.show((Activity) context, userAvatar,
                        getRepository().getOwner().getLogin(), getRepository().getOwner().getAvatarUrl());
            }
        }

        public void onRepoClicked() {
            if(getAdapterPosition() != RecyclerView.NO_POSITION) {
                RepositoryActivity.show(context, getRepository().getOwner().getLogin(),
                        getRepository().getName());
            }
        }

        public void onMarkAsReadClicked() {
            if(getAdapterPosition() != RecyclerView.NO_POSITION) {
                listener.onRepoMarkAsReadClicked(data.get(getAdapterPosition()).getM1());
            }
        }

        private Repository getRepository(){
            return data.get(getAdapterPosition()).getM1();
        }

    }

    public interface NotificationAdapterListener{
        void onRepoMarkAsReadClicked(@NonNull Repository repository);
    }

}
