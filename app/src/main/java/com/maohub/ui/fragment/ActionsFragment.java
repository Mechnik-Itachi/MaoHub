package com.maohub.ui.fragment;

import android.app.Activity;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.FrameLayout;
import android.util.TypedValue;
import android.widget.Spinner;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import com.afollestad.materialdialogs.MaterialDialog;

import com.maohub.R;
import com.maohub.inject.component.AppComponent;
import com.maohub.inject.component.DaggerFragmentComponent;
import com.maohub.inject.module.FragmentModule;
import com.maohub.mvp.contract.IActionsContract;
import com.maohub.mvp.model.Branch;
import com.maohub.mvp.model.FileModel;
import com.maohub.mvp.model.Repository;
import com.maohub.mvp.model.Workflow;
import com.maohub.mvp.model.WorkflowRun;
import com.maohub.mvp.presenter.ActionsPresenter;
import com.maohub.ui.activity.CodeEditorActivity;
import com.maohub.ui.activity.RunActivity;
import com.maohub.ui.activity.RepositoryActivity;
import com.maohub.ui.activity.ViewerActivity;
import com.maohub.ui.adapter.WorkflowRunAdapter;
import com.maohub.ui.fragment.base.ListFragment;
import com.maohub.ui.widget.WorkflowsSheet;
import com.maohub.util.AppOpener;
import com.maohub.util.BundleHelper;

import java.util.ArrayList;

/**
 * GitHub Actions tab of the repository: list of workflow runs.
 */
public class ActionsFragment extends ListFragment<ActionsPresenter, WorkflowRunAdapter>
        implements IActionsContract.View, RepositoryActivity.RepositoryListener{

    private String branchName;

    @Override
    public void onRepositoryInfoUpdated(Repository repository) {
        if (branchName == null) branchName = repository.getDefaultBranch();
    }

    @Override
    public void onBranchChanged(Branch branch) {
        branchName = branch.getName();
    }

    @Override
    public void onWorkflowDispatched() {
        showInfoToast(getString(R.string.workflow_dispatched));
        if (getView() != null) {
            getView().postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (mPresenter != null) mPresenter.loadWorkflowRuns(true, 1);
                }
            }, 3000);
        }
    }
                
    public static ActionsFragment create(@NonNull String user, @NonNull String repo) {
        ActionsFragment fragment = new ActionsFragment();
        fragment.setArguments(BundleHelper.builder()
                .put("user", user).put("repo", repo).build());
        return fragment;
    }

    @Override
    protected void initFragment(Bundle savedInstanceState) {
        super.initFragment(savedInstanceState);
        setLoadMoreEnable(true);
        adapter.setMenuListener(new WorkflowRunAdapter.MenuListener() {
            @Override
            public void onCancelRun(final WorkflowRun run) {
                confirmRunAction(R.string.run_cancel_confirm, new Runnable() {
                    @Override
                    public void run() {
                        mPresenter.cancelRun(run);
                    }
                });
            }

            @Override
            public void onDeleteRun(final WorkflowRun run) {
                confirmRunAction(R.string.run_delete_confirm, new Runnable() {
                    @Override
                    public void run() {
                        mPresenter.deleteRun(run);
                    }
                });
            }
        });
    }

    @Override
    public void showWorkflowRuns(ArrayList<WorkflowRun> runs) {
        adapter.setData(runs);
        postNotifyDataSetChanged();
        pollHandler.removeCallbacks(pollRunnable);
        for (WorkflowRun run : runs) {
            if (!"completed".equals(run.getStatus())) {
                pollHandler.postDelayed(pollRunnable, 7000);
                break;
            }
        }
    }

    @Override
    protected int getLayoutId() {
        return R.layout.fragment_list;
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
    protected void onReLoadData() {
        mPresenter.loadWorkflowRuns(true, 1);
    }

    @Override
    protected String getEmptyTip() {
        return getString(R.string.no_workflow_runs);
    }

    @Override
    protected void onLoadMore(int page) {
        super.onLoadMore(page);
        mPresenter.loadWorkflowRuns(false, page);
    }

    @Override
    public void onFragmentShowed() {
        super.onFragmentShowed();
        if (mPresenter != null) mPresenter.prepareLoadData();
        View fab = getActivity() == null ? null : getActivity().findViewById(R.id.workflows_fab);
        if (fab != null) {
            fab.setVisibility(View.VISIBLE);
            fab.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openWorkflowsSheet();
                }
            });
        }
    }

    @Override
    public void onItemClick(int position, @NonNull View view) {
        super.onItemClick(position, view);
        WorkflowRun run = adapter.getData().get(position);
        RunActivity.show(getActivity(), mPresenter.getUser(), mPresenter.getRepo(), run);
    }

    private WorkflowsSheet workflowsSheet;

    private void openWorkflowsSheet() {
        workflowsSheet = new WorkflowsSheet(getActivity(), new WorkflowsSheet.Listener() {
            @Override
            public void onWorkflowClick(final Workflow workflow) {
                new AlertDialog.Builder(getActivity())
                        .setTitle(workflow.getName())
                        .setItems(new CharSequence[]{
                                getString(R.string.workflow_run),
                                getString(R.string.workflow_edit)
                        }, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                if (which == 0) mPresenter.prepareRun(workflow);
                                else mPresenter.openWorkflowFile(workflow, branchName);
                            }
                        })
                        .show();
            }

            @Override
            public void onNewWorkflow() {
                askNewWorkflowName();
            }
        });
        workflowsSheet.show();
        mPresenter.loadWorkflows();
    }

    @Override
    public void showWorkflows(ArrayList<Workflow> workflows) {
        if (workflowsSheet == null || !workflowsSheet.isShowing()) return;
        if (workflows == null) workflowsSheet.dismiss();
        else workflowsSheet.setWorkflows(workflows);
    }

	@Override
    public void showWorkflowFile(FileModel file) {
        ViewerActivity.show(getActivity(), file, mPresenter.getRepo());
    }

    @Override
    public void showRunDialog(final Workflow workflow, ArrayList<Branch> branches) {
        ArrayList<String> names = new ArrayList<>();
        for (Branch branch : branches) names.add(branch.getName());
        if (branchName != null && !names.contains(branchName)) names.add(0, branchName);

        final Spinner spinner = new Spinner(getActivity());
        spinner.setAdapter(new ArrayAdapter<>(getActivity(),
                android.R.layout.simple_spinner_dropdown_item, names));
        TypedValue typedValue = new TypedValue();
        getActivity().getTheme().resolveAttribute(R.attr.card_background, typedValue, true);
        spinner.setPopupBackgroundDrawable(new ColorDrawable(typedValue.data));
        int index = names.indexOf(branchName);
        if (index >= 0) spinner.setSelection(index);

        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        FrameLayout container = new FrameLayout(getActivity());
        container.setPadding(pad, pad / 2, pad, 0);
        container.addView(spinner);

        new AlertDialog.Builder(getActivity())
                .setTitle(workflow.getName())
                .setMessage(R.string.workflow_run_from)
                .setView(container)
                .setPositiveButton(R.string.workflow_run, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String ref = (String) spinner.getSelectedItem();
                        if (ref != null) mPresenter.runWorkflow(workflow.getId(), ref);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static final int NEW_WORKFLOW_REQUEST_CODE = 104;
    private String newWorkflowPath;

    private void askNewWorkflowName() {
        new MaterialDialog.Builder(getActivity())
                .title(R.string.workflow_new)
                .input(getString(R.string.workflow_file_name_hint), "", false,
                        (dialog, input) -> {
                            String name = input.toString().trim();
                            if (name.isEmpty() || name.contains("/")) {
                                showWarningToast(getString(R.string.workflow_file_name_hint));
                                return;
                            }
                            if (!name.endsWith(".yml") && !name.endsWith(".yaml")) name += ".yml";
                            newWorkflowPath = ".github/workflows/" + name;
                            startActivityForResult(CodeEditorActivity.createIntent(getActivity(),
                                    R.string.new_file, workflowTemplate(name), null),
                                    NEW_WORKFLOW_REQUEST_CODE);
                        })
                .positiveText(android.R.string.ok)
                .negativeText(android.R.string.cancel)
                .show();
    }

    private String workflowTemplate(String fileName) {
        String title = fileName.substring(0, fileName.lastIndexOf('.'));
        return "name: " + title + "\n"
                + "on:\n"
                + "  workflow_dispatch:\n\n"
                + "jobs:\n"
                + "  build:\n"
                + "    runs-on: ubuntu-latest\n"
                + "    steps:\n"
                + "      - uses: actions/checkout@v4\n"
                + "      - run: echo \"Hello\"\n";
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != NEW_WORKFLOW_REQUEST_CODE
                || resultCode != Activity.RESULT_OK || data == null) return;
        final String text = data.getStringExtra("text");
        final String path = newWorkflowPath;
        new MaterialDialog.Builder(getActivity())
                .title(R.string.commit_message)
                .input(getString(R.string.commit_message), "Create " + path, false,
                        (dialog, input) -> mPresenter.createWorkflowFile(
                                path, text, input.toString(), branchName))
                .positiveText(android.R.string.ok)
                .negativeText(android.R.string.cancel)
                .show();
    }

    @Override
    public void onWorkflowFileCreated() {
        showSuccessToast(getString(R.string.file_created));
    }

    @Override
    public void onFragmentHided() {
        super.onFragmentHided();
        pollHandler.removeCallbacks(pollRunnable);
        View fab = getActivity() == null ? null : getActivity().findViewById(R.id.workflows_fab);
        if (fab != null) fab.setVisibility(View.GONE);
    }
    
    private final Handler pollHandler = new Handler(Looper.getMainLooper());

    private final Runnable pollRunnable = new Runnable() {
        @Override
        public void run() {
            if (mPresenter != null) mPresenter.refreshWorkflowRuns();
        }
    };

    @Override
    public void onDestroyView() {
        pollHandler.removeCallbacks(pollRunnable);
        super.onDestroyView();
    }
    
    private void confirmRunAction(int message, final Runnable action) {
        new AlertDialog.Builder(getActivity())
                .setMessage(message)
                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        action.run();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    @Override
    public void onRunChanged(boolean cancelled) {
        showInfoToast(getString(cancelled
                ? R.string.run_cancel_requested : R.string.run_deleted));
        if (getView() != null) {
            getView().postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (mPresenter != null) mPresenter.refreshWorkflowRuns();
                }
            }, 1500);
        }
    }
}
