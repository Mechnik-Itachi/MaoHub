package com.maohub.ui.fragment;

import android.app.Activity;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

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
import com.maohub.mvp.model.RepositoryPermissions;
import com.maohub.mvp.presenter.ActionsPresenter;
import com.maohub.ui.activity.CodeEditorActivity;
import com.maohub.ui.activity.RepositoryActivity;
import com.maohub.ui.activity.RunActivity;
import com.maohub.ui.activity.ViewerActivity;
import com.maohub.ui.adapter.WorkflowRunAdapter;
import com.maohub.ui.fragment.base.ListFragment;
import com.maohub.util.BundleHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

/**
 * GitHub Actions tab of the repository: top bar (workflow picker, run, sort) and list of runs.
 */
public class ActionsFragment extends ListFragment<ActionsPresenter, WorkflowRunAdapter>
        implements IActionsContract.View, RepositoryActivity.RepositoryListener {

    private static final int NEW_WORKFLOW_REQUEST_CODE = 104;

    private String branchName;
    private String newWorkflowPath;

    private ArrayList<Workflow> workflows = new ArrayList<>();
    private Workflow selectedWorkflow;
    private ArrayList<WorkflowRun> loadedRuns = new ArrayList<>();
    private int sortMode; // 0 - новые, 1 - старые, 2 - сначала ошибки

    private TextView pillText;
    private View runButton;
    private ImageView runIcon;
    private TextView runText;
    private View workflowsPanel;
    private View workflowsScrim;
    private View panelProgress;
    private LinearLayout panelRows;
    private boolean canWrite;
    private View newRow;
    private View newDivider;

    private final Handler pollHandler = new Handler(Looper.getMainLooper());

    private final Runnable pollRunnable = new Runnable() {
        @Override
        public void run() {
            if (mPresenter != null) mPresenter.refreshWorkflowRuns();
        }
    };

    public static ActionsFragment create(@NonNull Repository repository) {
        ActionsFragment fragment = new ActionsFragment();
        fragment.setArguments(BundleHelper.builder()
                .put("user", repository.getOwner().getLogin())
                .put("repo", repository.getName())
                .put("info", repository).build());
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
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        pillText = view.findViewById(R.id.workflows_pill_text);
        runButton = view.findViewById(R.id.workflows_run);
        runIcon = view.findViewById(R.id.workflows_run_icon);
        runText = view.findViewById(R.id.workflows_run_text);
        workflowsPanel = view.findViewById(R.id.workflows_panel);
        workflowsScrim = view.findViewById(R.id.workflows_scrim);
        panelProgress = view.findViewById(R.id.workflows_progress);
        panelRows = view.findViewById(R.id.workflows_rows);

        view.findViewById(R.id.workflows_pill).setOnClickListener(v -> togglePanel());
        view.findViewById(R.id.runs_sort).setOnClickListener(v -> showSortDialog());
        view.findViewById(R.id.workflows_new_row).setOnClickListener(v -> {
            hidePanel();
            askNewWorkflowName();
        });
        workflowsScrim.setOnClickListener(v -> hidePanel());
        runButton.setOnClickListener(v -> {
            if (selectedWorkflow != null) mPresenter.prepareRun(selectedWorkflow);
        });
        newRow = view.findViewById(R.id.workflows_new_row);
        newDivider = view.findViewById(R.id.workflows_new_divider);
        updateCanWrite((Repository) getArguments().getParcelable("info"));
        updateBar();
    }

    // ---------- верхняя строка и панель workflows ----------

    private int themeColor(int attr) {
        TypedValue value = new TypedValue();
        getActivity().getTheme().resolveAttribute(attr, value, true);
        return value.resourceId != 0
                ? ContextCompat.getColor(getActivity(), value.resourceId) : value.data;
    }

    private void updateBar() {
        if (pillText == null || getActivity() == null) return;
        boolean selected = selectedWorkflow != null;
        pillText.setText(selected ? selectedWorkflow.getName() : getString(R.string.workflows_all));
        pillText.setTextColor(themeColor(selected
                ? android.R.attr.textColorPrimary : android.R.attr.textColorSecondary));
        runButton.setEnabled(selected);
        runButton.setAlpha(selected ? 1f : 0.55f);
        runButton.setBackgroundResource(selected ? R.drawable.bg_run_enabled : R.drawable.bg_run_disabled);
        int color = selected ? 0xFF06210F : 0xFFA0A4AB;
        runText.setTextColor(color);
        runIcon.setColorFilter(color);
    }

    private void updateCanWrite(Repository r) {
        RepositoryPermissions p = r == null ? null : r.getPermissions();
        if (p != null && (p.isAdmin() || p.isPush())) canWrite = true;
        if (runButton == null) return;
        int visibility = canWrite ? View.VISIBLE : View.GONE;
        runButton.setVisibility(visibility);
        newRow.setVisibility(visibility);
        newDivider.setVisibility(visibility);
        adapter.setCanWrite(canWrite);
    }

    private void togglePanel() {
        if (workflowsPanel.getVisibility() == View.VISIBLE) hidePanel();
        else showPanel();
    }

    private void showPanel() {
        workflowsPanel.setVisibility(View.VISIBLE);
        workflowsScrim.setVisibility(View.VISIBLE);
        panelProgress.setVisibility(workflows.isEmpty() ? View.VISIBLE : View.GONE);
        renderPanel();
        mPresenter.loadWorkflows();
    }

    private void hidePanel() {
        if (workflowsPanel == null) return;
        workflowsPanel.setVisibility(View.GONE);
        workflowsScrim.setVisibility(View.GONE);
    }

    private void renderPanel() {
        panelRows.removeAllViews();
        addPanelRow(getString(R.string.workflows_all), null, selectedWorkflow == null, null);
        for (Workflow workflow : workflows) {
            String sub = workflow.getPath()
                    + ("active".equals(workflow.getState()) ? "" : " \u00B7 " + workflow.getState());
            boolean checked = selectedWorkflow != null && selectedWorkflow.getId() == workflow.getId();
            addPanelRow(workflow.getName(), sub, checked, workflow);
        }
    }

    private void addPanelRow(String title, String sub, boolean checked, final Workflow workflow) {
        View row = LayoutInflater.from(getActivity()).inflate(R.layout.layout_workflow_row, panelRows, false);
        TextView titleView = row.findViewById(R.id.row_title);
        titleView.setText(title);
        titleView.setTextColor(themeColor(checked ? R.attr.colorAccent : android.R.attr.textColorPrimary));
        TextView subView = row.findViewById(R.id.row_sub);
        subView.setText(sub);
        subView.setVisibility(sub == null ? View.GONE : View.VISIBLE);
        row.findViewById(R.id.row_check).setVisibility(checked ? View.VISIBLE : View.INVISIBLE);
        row.setOnClickListener(v -> selectWorkflow(workflow));
        if (workflow != null) {
            // долгий тап: открыть файл workflow на редактирование
            row.setOnLongClickListener(v -> {
                hidePanel();
                mPresenter.openWorkflowFile(workflow, branchName);
                return true;
            });
        }
        panelRows.addView(row);
    }

    private void selectWorkflow(Workflow workflow) {
        selectedWorkflow = workflow;
        hidePanel();
        updateBar();
        mPresenter.setWorkflowFilter(workflow == null ? 0 : workflow.getId());
        mPresenter.loadWorkflowRuns(true, 1);
    }

    @Override
    public void showWorkflows(ArrayList<Workflow> list) {
        if (list == null) {
            hidePanel();
            return;
        }
        workflows = list;
        if (workflowsPanel != null && workflowsPanel.getVisibility() == View.VISIBLE) {
            panelProgress.setVisibility(View.GONE);
            renderPanel();
        }
    }

    // ---------- сортировка и список запусков ----------

    private void showSortDialog() {
        String[] items = {
                getString(R.string.sort_newest),
                getString(R.string.sort_oldest),
                getString(R.string.sort_failed)
        };
        new AlertDialog.Builder(getActivity())
                .setTitle(R.string.sort_title)
                .setSingleChoiceItems(items, sortMode, (dialog, which) -> {
                    sortMode = which;
                    dialog.dismiss();
                    applyRuns();
                })
                .show();
    }

    private int rank(WorkflowRun run) {
        String conclusion = run.getConclusion();
        if ("failure".equals(conclusion) || "timed_out".equals(conclusion)
                || "startup_failure".equals(conclusion)) return 0;
        if (!"completed".equals(run.getStatus())) return 1;
        return 2;
    }

    private void applyRuns() {
        ArrayList<WorkflowRun> list = new ArrayList<>(loadedRuns);
        if (sortMode == 1) {
            Collections.reverse(list);
        } else if (sortMode == 2) {
            Collections.sort(list, new Comparator<WorkflowRun>() {
                @Override
                public int compare(WorkflowRun a, WorkflowRun b) {
                    return rank(a) - rank(b);
                }
            });
        }
        adapter.setData(list);
        postNotifyDataSetChanged();
    }

    @Override
    public void showWorkflowRuns(ArrayList<WorkflowRun> runs) {
        loadedRuns = runs;
        applyRuns();
        pollHandler.removeCallbacks(pollRunnable);
        for (WorkflowRun run : runs) {
            if (!"completed".equals(run.getStatus())) {
                pollHandler.postDelayed(pollRunnable, 7000);
                break;
            }
        }
    }

    // ---------- запуск, ветки, файлы ----------

    @Override
    public void showRunDialog(final Workflow workflow, ArrayList<Branch> branches) {
        ArrayList<String> names = new ArrayList<>();
        for (Branch branch : branches) names.add(branch.getName());
        if (branchName != null && !names.contains(branchName)) names.add(0, branchName);

        final Spinner spinner = new Spinner(getActivity());
        spinner.setAdapter(new ArrayAdapter<>(getActivity(),
                android.R.layout.simple_spinner_dropdown_item, names));
        spinner.setPopupBackgroundDrawable(new ColorDrawable(themeColor(R.attr.card_background)));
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

    @Override
    public void showWorkflowFile(FileModel file) {
        ViewerActivity.show(getActivity(), file, mPresenter.getRepo());
    }

    @Override
    public void onRepositoryInfoUpdated(Repository repository) {
        if (branchName == null) branchName = repository.getDefaultBranch();
        updateCanWrite(repository);
    }

    @Override
    public void onBranchChanged(Branch branch) {
        branchName = branch.getName();
    }

    // ---------- новый workflow ----------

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

    // ---------- отмена и удаление запусков ----------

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

    // ---------- каркас фрагмента ----------

    @Override
    protected int getLayoutId() {
        return R.layout.fragment_actions;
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
    }

    @Override
    public void onFragmentHided() {
        super.onFragmentHided();
        pollHandler.removeCallbacks(pollRunnable);
        hidePanel();
    }

    @Override
    public void onDestroyView() {
        pollHandler.removeCallbacks(pollRunnable);
        super.onDestroyView();
    }

    @Override
    public void onItemClick(int position, @NonNull View view) {
        super.onItemClick(position, view);
        WorkflowRun run = adapter.getData().get(position);
        RunActivity.show(getActivity(), mPresenter.getUser(), mPresenter.getRepo(), run, canWrite);
    }
}