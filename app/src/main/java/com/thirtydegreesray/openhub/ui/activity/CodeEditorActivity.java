package com.thirtydegreesray.openhub.ui.activity;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import android.view.Menu;
import android.view.MenuItem;

import com.thirtydegreesray.dataautoaccess.annotation.AutoAccess;
import com.thirtydegreesray.openhub.R;
import com.thirtydegreesray.openhub.dao.DaoSession;
import com.thirtydegreesray.openhub.dao.EditDraft;
import com.thirtydegreesray.openhub.inject.component.AppComponent;
import com.thirtydegreesray.openhub.mvp.contract.base.IBaseContract;
import com.thirtydegreesray.openhub.mvp.model.CommitFile;
import com.thirtydegreesray.openhub.ui.activity.base.BaseActivity;
import com.thirtydegreesray.openhub.util.AppUtils;
import com.thirtydegreesray.openhub.util.LineDiff;
import com.thirtydegreesray.openhub.util.PrefUtils;

import io.github.rosemoe.sora.widget.CodeEditor;
import io.github.rosemoe.sora.widget.schemes.SchemeDarcula;
import io.github.rosemoe.sora.widget.schemes.SchemeGitHub;

import java.util.Date;

import butterknife.BindView;

public class CodeEditorActivity extends BaseActivity<IBaseContract.Presenter>
        implements IBaseContract.View {

    public static Intent createIntent(@NonNull Context context, @StringRes int title,
                                      @Nullable String text, @Nullable EditDraft draftInfo) {
        Intent intent = new Intent(context, CodeEditorActivity.class);
        intent.putExtra("title", title);
        intent.putExtra("text", text);
        if (draftInfo != null) {
            intent.putExtra("draftKey", draftInfo.getKey());
            intent.putExtra("draftOwner", draftInfo.getOwner());
            intent.putExtra("draftRepo", draftInfo.getRepo());
            intent.putExtra("draftBranch", draftInfo.getBranch());
            intent.putExtra("draftPath", draftInfo.getPath());
            intent.putExtra("draftBaseSha", draftInfo.getBaseSha());
        }
        return intent;
    }

    @BindView(R.id.code_edit) CodeEditor codeEdit;

    @AutoAccess String text;
    @AutoAccess @StringRes int title;
    @AutoAccess String draftKey;
    @AutoAccess String draftOwner;
    @AutoAccess String draftRepo;
    @AutoAccess String draftBranch;
    @AutoAccess String draftPath;
    @AutoAccess String draftBaseSha;

    private DaoSession daoSession;
    private String initialText = "";

    @Override
    protected void setupActivityComponent(AppComponent appComponent) {
        daoSession = appComponent.getDaoSession();
    }

    @Override
    protected int getContentView() {
        return R.layout.activity_code_editor;
    }

    @Override
    protected void initView(Bundle savedInstanceState) {
        super.initView(savedInstanceState);
        setToolbarBackEnable();
        setToolbarTitle(getString(title));
        initialText = text == null ? "" : text;
        codeEdit.setText(initialText);
        codeEdit.setTextSize(PrefUtils.getCodeFontSize());
        codeEdit.setWordwrap(PrefUtils.isCodeWrap());
        codeEdit.setLineNumberEnabled(PrefUtils.isCodeLineNumbers());
        codeEdit.setPinLineNumber(PrefUtils.isCodeLineNumbersPin());
        codeEdit.setColorScheme(AppUtils.isNightMode() ? new SchemeDarcula() : new SchemeGitHub());

    }
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_code_editor, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_commit) {
            Intent data = new Intent();
            data.putExtra("text", codeEdit.getText().toString());
            setResult(RESULT_OK, data);
            finish();
            return true;
        }
        if (item.getItemId() == R.id.action_changes) {
            String patch = LineDiff.unified(initialText, codeEdit.getText().toString());
            if (patch.isEmpty()) {
                showInfoToast(getString(R.string.no_changes));
            } else {
                CommitFile file = new CommitFile();
                file.setFileName(draftPath != null ? draftPath : getString(R.string.changes));
                file.setPatch(patch);
                ViewerActivity.showForDiff(getActivity(), file);
            }
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private boolean saveDraftIfChanged() {
        if (draftKey == null) return false;
        String now = codeEdit.getText().toString();
        if (now.equals(initialText)) return false;
        daoSession.getEditDraftDao().insertOrReplace(new EditDraft(draftKey, draftOwner,
                draftRepo, draftBranch, draftPath, draftBaseSha, now, new Date()));
        return true;
    }

    @Override
    protected void onPause() {
        super.onPause();
        saveDraftIfChanged();
    }

    @Override
    public void onBackPressed() {
        if (saveDraftIfChanged()) {
            showSuccessToast(getString(R.string.draft_saved));
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        codeEdit.release();
        super.onDestroy();
    }
}
