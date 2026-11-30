package com.thirtydegreesray.openhub.ui.fragment;

import android.net.Uri;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.text.format.DateUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

import com.afollestad.materialdialogs.MaterialDialog;
import com.thirtydegreesray.openhub.R;
import com.thirtydegreesray.openhub.dao.DaoSession;
import com.thirtydegreesray.openhub.dao.EditDraft;
import com.thirtydegreesray.openhub.dao.EditDraftDao;
import com.thirtydegreesray.openhub.inject.component.AppComponent;
import com.thirtydegreesray.openhub.mvp.contract.base.IBaseContract;
import com.thirtydegreesray.openhub.mvp.model.FileModel;
import com.thirtydegreesray.openhub.ui.activity.ViewerActivity;
import com.thirtydegreesray.openhub.ui.fragment.base.BaseFragment;
import com.thirtydegreesray.openhub.util.AppOpener;

import java.util.ArrayList;
import java.util.List;

import butterknife.BindView;

public class DraftsFragment extends BaseFragment<IBaseContract.Presenter> {

    public static DraftsFragment create(){
        return new DraftsFragment();
    }

    @BindView(R.id.list_view) ListView listView;
    @BindView(R.id.empty_text) TextView emptyText;

    private DaoSession daoSession;
    private final List<EditDraft> drafts = new ArrayList<>();
    private ArrayAdapter<EditDraft> adapter;

    @Override
    protected int getLayoutId() {
        return R.layout.fragment_drafts;
    }

    @Override
    protected void setupFragmentComponent(AppComponent appComponent) {
        daoSession = appComponent.getDaoSession();
    }

    @Override
    protected void initFragment(Bundle savedInstanceState) {
        adapter = new ArrayAdapter<EditDraft>(getActivity(),
                android.R.layout.simple_list_item_2, android.R.id.text1, drafts) {
            @NonNull
            @Override
            public View getView(int position, View convertView, @NonNull ViewGroup parent) {
                View v = super.getView(position, convertView, parent);
                EditDraft d = getItem(position);
                ((TextView) v.findViewById(android.R.id.text1)).setText(
                        d.getOwner() + "/" + d.getRepo() + "  " + d.getPath());
                ((TextView) v.findViewById(android.R.id.text2)).setText(
                        (d.getBranch() == null ? "" : d.getBranch() + " · ")
                                + DateUtils.getRelativeTimeSpanString(d.getUpdateTime().getTime()));
                return v;
            }
        };
        listView.setAdapter(adapter);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                showActions(drafts.get(position));
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadDrafts();
    }

    private void loadDrafts(){
        drafts.clear();
        drafts.addAll(daoSession.getEditDraftDao().queryBuilder()
                .orderDesc(EditDraftDao.Properties.UpdateTime).list());
        adapter.notifyDataSetChanged();
        emptyText.setVisibility(drafts.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showActions(final EditDraft draft){
        new MaterialDialog.Builder(getActivity())
                .title(draft.getPath())
                .items(getString(R.string.open), getString(R.string.share), getString(R.string.delete))
                .itemsCallback(new MaterialDialog.ListCallback() {
                    @Override
                    public void onSelection(MaterialDialog dialog, View itemView,
                                            int position, CharSequence text) {
                        if(position == 0){
                            ViewerActivity.show(getActivity(), toFileModel(draft));
                        } else if(position == 1){
                            AppOpener.shareText(getActivity(), draft.getContent());
                        } else {
                            daoSession.getEditDraftDao().delete(draft);
                            loadDrafts();
                        }
                    }
                })
                .show();
    }

    private FileModel toFileModel(EditDraft d){
        String branch = d.getBranch();
        FileModel f = new FileModel();
        f.setName(d.getPath().substring(d.getPath().lastIndexOf('/') + 1));
        f.setPath(d.getPath());
        f.setSha(d.getBaseSha());
        f.setUrl("https://api.github.com/repos/" + d.getOwner() + "/" + d.getRepo()
                + "/contents/" + Uri.encode(d.getPath(), "/")
                + (branch == null ? "" : "?ref=" + Uri.encode(branch)));
        f.setHtmlUrl("https://github.com/" + d.getOwner() + "/" + d.getRepo() + "/blob/"
                + (branch == null ? "HEAD" : branch) + "/" + d.getPath());
        return f;
    }
}
