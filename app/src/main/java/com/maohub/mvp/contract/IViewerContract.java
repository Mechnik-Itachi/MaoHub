

package com.maohub.mvp.contract;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.maohub.mvp.model.Branch;
import com.maohub.mvp.contract.base.IBaseContract;

import java.util.ArrayList;

/**
 * Created by ThirtyDegreesRay on 2017/8/19 15:57:16
 */

public interface IViewerContract {

    interface View extends IBaseContract.View{
        void loadImageUrl(@NonNull String url);
        void loadMdText(@NonNull String text, @Nullable String baseUrl);
        void loadCode(@NonNull String text, @Nullable String extension);
        void loadDiffFile(@NonNull String text);
        void loadHtmlSource(@NonNull String htmlSource);
        void showEditor(@NonNull String text);
        void onCommitResult(boolean success, @NonNull String text);
        void onDeleteSuccess();
        void onPullRequestCreated(@Nullable String url);
        void onRefSwitched(@Nullable String ref);
        void onRenameSuccess();
        void onWritePermissionLoaded();
        void showBranches(@NonNull ArrayList<Branch> list, @Nullable String curRef);
    }

    interface Presenter extends IBaseContract.Presenter<IViewerContract.View>{
        void load(boolean isReload);
    }

}
