package com.thirtydegreesray.openhub.ui.activity;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.MenuItem;
import android.widget.PopupMenu;
import android.content.DialogInterface;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.thirtydegreesray.openhub.R;
import com.thirtydegreesray.openhub.inject.component.AppComponent;
import com.thirtydegreesray.openhub.inject.component.DaggerActivityComponent;
import com.thirtydegreesray.openhub.inject.module.ActivityModule;
import com.thirtydegreesray.openhub.mvp.contract.IWorkflowRunDetailContract;
import com.thirtydegreesray.openhub.mvp.model.WorkflowArtifact;
import com.thirtydegreesray.openhub.mvp.model.WorkflowArtifactAnnotation;
import com.thirtydegreesray.openhub.mvp.model.WorkflowJob;
import com.thirtydegreesray.openhub.mvp.model.WorkflowRun;
import com.thirtydegreesray.openhub.mvp.model.WorkflowStep;
import com.thirtydegreesray.openhub.mvp.presenter.WorkflowRunDetailPresenter;
import com.thirtydegreesray.openhub.ui.activity.base.BaseActivity;
import com.thirtydegreesray.openhub.util.BundleHelper;
import com.thirtydegreesray.openhub.util.StringUtils;

import java.util.ArrayList;

import butterknife.BindView;

public class WorkflowRunDetailActivity extends BaseActivity<WorkflowRunDetailPresenter>
        implements IWorkflowRunDetailContract.View {

    public static void show(@NonNull Activity activity, @NonNull String owner,
                            @NonNull String repo, long runId) {
        Intent intent = new Intent(activity, WorkflowRunDetailActivity.class);
        intent.putExtras(BundleHelper.builder().put("owner", owner).put("repo", repo)
                .put("runId", runId).build());
        activity.startActivity(intent);
    }

    @BindView(R.id.loader) ProgressBar loader;
    @BindView(R.id.run_detail_title) TextView runTitle;
    @BindView(R.id.run_detail_status) TextView runStatus;
    @BindView(R.id.run_detail_info) TextView runInfo;
    @BindView(R.id.jobs_container) LinearLayout jobsContainer;
    @BindView(R.id.artifacts_container) LinearLayout artifactsContainer;
    @BindView(R.id.annotations_container) LinearLayout annotationsContainer;

    private final Handler progressHandler = new Handler(Looper.getMainLooper());
    private boolean workflowActive = true;

    private final Runnable progressPoll = new Runnable() {
        @Override public void run() {
            if (!workflowActive || isFinishing()) return;
            if (mPresenter != null) mPresenter.refreshProgress();
            progressHandler.postDelayed(this, 5000);
        }
    };

    @Override protected void setupActivityComponent(AppComponent appComponent) {
        DaggerActivityComponent.builder().appComponent(appComponent)
                .activityModule(new ActivityModule(this)).build().inject(this);
    }

    @Nullable @Override protected int getContentView() {
        return R.layout.activity_workflow_run_detail;
    }

    @Override protected void initView(Bundle savedInstanceState) {
        super.initView(savedInstanceState);
        setToolbarBackEnable();
        setToolbarTitle(getString(R.string.workflow_run));
        getSupportActionBar().setDisplayShowTitleEnabled(true);
        runStatus.setOnClickListener(v -> showRunActionsMenu());
    }

    @Override protected void onResume() {
        super.onResume();
        if (workflowActive) progressHandler.postDelayed(progressPoll, 5000);
    }

    @Override protected void onPause() {
        progressHandler.removeCallbacks(progressPoll);
        super.onPause();
    }

    @Override protected void onDestroy() {
        progressHandler.removeCallbacks(progressPoll);
        super.onDestroy();
    }

    private void showRunActionsMenu() {
        PopupMenu menu = new PopupMenu(this, runStatus);
        menu.getMenu().add(0, 1, 0, R.string.action_rerun_all);
        menu.getMenu().add(0, 2, 1, R.string.action_rerun_failed);
        menu.getMenu().add(0, 3, 2, R.string.action_cancel_run);
        menu.getMenu().add(0, 4, 3, R.string.action_delete_logs);
        menu.getMenu().add(0, 5, 4, R.string.action_delete_run);
        menu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == 1) confirmAction(R.string.confirm_rerun_all, () -> mPresenter.rerunWorkflow());
            else if (id == 2) confirmAction(R.string.confirm_rerun_failed, () -> mPresenter.rerunFailedJobs());
            else if (id == 3) confirmAction(R.string.confirm_cancel_run, () -> mPresenter.cancelWorkflow());
            else if (id == 4) confirmAction(R.string.confirm_delete_logs, () -> mPresenter.deleteWorkflowRunLogs());
            else if (id == 5) confirmAction(R.string.confirm_delete_run, () -> mPresenter.deleteWorkflowRun());
            return true;
        });
        menu.show();
    }

    private void confirmAction(int messageRes, final Runnable action) {
        showConfirmDialog(getString(messageRes), getString(R.string.workflow_run),
                getString(R.string.confirm), (dialog, which) -> action.run());
    }

    @Override public void onRunDeleted() {
        finish();
    }

    @Override public void showRun(WorkflowRun run) {
        String title = StringUtils.isBlank(run.getDisplayTitle()) ? run.getName() : run.getDisplayTitle();
        runTitle.setText(title == null ? getString(R.string.workflow_run) : title);
        String status = run.getStatus();
        workflowActive = "queued".equals(status) || "in_progress".equals(status);
        if (!workflowActive) progressHandler.removeCallbacks(progressPoll);
        if (run.getConclusion() != null) status += " · " + run.getConclusion();
        runStatus.setText(status == null ? "" : status);
        StringBuilder info = new StringBuilder("#").append(run.getRunNumber());
        if (run.getEvent() != null) info.append(" · ").append(run.getEvent());
        if (run.getHeadBranch() != null) info.append(" · ").append(run.getHeadBranch());
        if (run.getCreatedAt() != null) info.append(" · ")
                .append(StringUtils.getNewsTimeStr(this, run.getCreatedAt()));
        runInfo.setText(info.toString());
    }

    @Override public void showJobs(ArrayList<WorkflowJob> jobs) {
        jobsContainer.removeAllViews();
        if (jobs.isEmpty()) {
            addText(jobsContainer, getString(R.string.no_workflow_jobs));
            return;
        }
        for (final WorkflowJob job : jobs) {
            final LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            cardParams.setMargins(dp(12), dp(4), dp(12), dp(4));
            card.setBackgroundColor(0x10888888);
            jobsContainer.addView(card, cardParams);

            TextView heading = makeText((job.getName() == null ? "Job" : job.getName())
                    + "  ·  " + statusLabel(job.getStatus(), job.getConclusion()), 16, true);
            card.addView(heading);
            String runner = job.getRunnerName();
            if (runner != null) card.addView(makeText("Runner: " + runner, 12, false));
            String duration = formatDuration(job.getStartedAt(), job.getCompletedAt());
            if (duration.length() > 0) card.addView(makeText(duration, 12, false));

            final LinearLayout steps = new LinearLayout(this);
            steps.setOrientation(LinearLayout.VERTICAL);
            steps.setVisibility(View.GONE);
            ArrayList<WorkflowStep> stepList = job.getSteps();
            if (stepList != null) {
                for (WorkflowStep step : stepList) {
                    String line = statusIcon(step.getStatus(), step.getConclusion()) + "  "
                            + step.getNumber() + ". " + step.getName();
                    String stepDuration = formatDuration(step.getStartedAt(), step.getCompletedAt());
                    if (stepDuration.length() > 0) line += "  ·  " + stepDuration;
                    TextView stepView = makeText(line, 13, false);
                    stepView.setPadding(dp(8), dp(7), dp(2), dp(7));
                    steps.addView(stepView);
                }
            }
            card.addView(steps);

            TextView logsLink = makeText(getString(R.string.view_job_logs), 13, true);
            logsLink.setPadding(dp(8), dp(9), dp(2), dp(4));
            logsLink.setTextColor(0xFF388BFD);
            logsLink.setOnClickListener(v -> mPresenter.loadJobLogs(job.getId()));
            card.addView(logsLink);

            card.setOnClickListener(v -> steps.setVisibility(
                    steps.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));
        }
    }

    @Override public void showArtifacts(ArrayList<WorkflowArtifact> artifacts) {
        artifactsContainer.removeAllViews();
        if (artifacts.isEmpty()) {
            addText(artifactsContainer, getString(R.string.no_workflow_artifacts));
            return;
        }
        for (WorkflowArtifact artifact : artifacts) {
            String line = (artifact.getName() == null ? "Artifact" : artifact.getName())
                    + "  ·  " + StringUtils.getSizeString(artifact.getSizeInBytes());
            if (artifact.isExpired()) line += "  ·  " + getString(R.string.expired);
            TextView artifactView = makeText(line, 14, false);
            artifactView.setPadding(dp(16), dp(8), dp(16), dp(8));
            artifactView.setOnLongClickListener(v -> {
                confirmAction(R.string.confirm_delete_artifact,
                        () -> mPresenter.deleteArtifact(artifact.getId()));
                return true;
            });
            artifactsContainer.addView(artifactView);
        }
    }

    @Override public void showAnnotations(ArrayList<WorkflowArtifactAnnotation> annotations) {
        annotationsContainer.removeAllViews();
        if (annotations.isEmpty()) {
            addText(annotationsContainer, getString(R.string.no_workflow_annotations));
            return;
        }
        for (WorkflowArtifactAnnotation annotation : annotations) {
            String level = annotation.getAnnotationLevel() == null ? "notice"
                    : annotation.getAnnotationLevel().toUpperCase();
            String title = annotation.getTitle() == null ? level : annotation.getTitle();
            TextView item = makeText(level + " · " + title + "\n"
                    + (annotation.getPath() == null ? "" : annotation.getPath())
                    + (annotation.getStartLine() > 0 ? ":" + annotation.getStartLine() : "")
                    + "\n" + (annotation.getMessage() == null ? "" : annotation.getMessage()), 13, false);
            annotationsContainer.addView(item);
        }
    }

    @Override public void showJobLogs(String logs) {
        startActivity(CodeEditorActivity.createReadOnlyIntent(this,
                R.string.workflow_job_logs, logs, "job.log"));
    }

    @Override public void showLoading() {
        super.showLoading();
        if (loader != null) loader.setVisibility(View.VISIBLE);
    }

    @Override public void hideLoading() {
        super.hideLoading();
        if (loader != null) loader.setVisibility(View.GONE);
    }

    private void addText(LinearLayout parent, String text) {
        TextView view = makeText(text, 14, false);
        view.setPadding(dp(16), dp(8), dp(16), dp(8));
        parent.addView(view);
    }

    private TextView makeText(String text, int size, boolean bold) {
        TextView view = new TextView(this);
        view.setText(text == null ? "" : text);
        view.setTextSize(size);
        view.setTextColor(0xFF8B949E);
        if (bold) {
            view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            view.setTextColor(0xFF222222);
        }
        return view;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private String statusLabel(String status, String conclusion) {
        return conclusion == null ? (status == null ? "" : status) : conclusion;
    }

    private String statusIcon(String status, String conclusion) {
        String value = conclusion == null ? status : conclusion;
        if ("success".equals(value)) return "✓";
        if ("failure".equals(value) || "timed_out".equals(value)) return "✕";
        if ("in_progress".equals(status)) return "◌";
        if ("skipped".equals(value) || "cancelled".equals(value)) return "–";
        return "•";
    }

    private String formatDuration(java.util.Date start, java.util.Date end) {
        if (start == null) return "";
        long seconds = Math.max(0, ((end == null ? System.currentTimeMillis() : end.getTime())
                - start.getTime()) / 1000);
        if (seconds < 60) return seconds + "s";
        return (seconds / 60) + "m " + (seconds % 60) + "s";
    }
}
