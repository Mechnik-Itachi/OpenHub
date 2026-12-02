package com.thirtydegreesray.openhub.mvp.presenter;

import com.thirtydegreesray.dataautoaccess.annotation.AutoAccess;
import com.thirtydegreesray.openhub.dao.DaoSession;
import com.thirtydegreesray.openhub.http.core.HttpObserver;
import com.thirtydegreesray.openhub.http.core.HttpResponse;
import com.thirtydegreesray.openhub.http.core.HttpSubscriber;
import com.thirtydegreesray.openhub.mvp.contract.IWorkflowRunDetailContract;
import com.thirtydegreesray.openhub.mvp.model.WorkflowArtifact;
import com.thirtydegreesray.openhub.mvp.model.WorkflowArtifactAnnotation;
import com.thirtydegreesray.openhub.mvp.model.WorkflowArtifactsResponse;
import com.thirtydegreesray.openhub.mvp.model.WorkflowJob;
import com.thirtydegreesray.openhub.mvp.model.WorkflowJobsResponse;
import com.thirtydegreesray.openhub.mvp.model.WorkflowRun;
import com.thirtydegreesray.openhub.mvp.presenter.base.BasePresenter;
import com.thirtydegreesray.openhub.util.WorkflowJobLogsClient;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import retrofit2.Response;
import okhttp3.ResponseBody;
import rx.Observable;

public class WorkflowRunDetailPresenter extends BasePresenter<IWorkflowRunDetailContract.View>
        implements IWorkflowRunDetailContract.Presenter {

    private static final int PER_PAGE = 100;

    @AutoAccess String owner;
    @AutoAccess String repo;
    @AutoAccess long runId;

    private int annotationRequestsRemaining;
    private final ArrayList<WorkflowArtifactAnnotation> annotations = new ArrayList<>();

    @Inject
    public WorkflowRunDetailPresenter(DaoSession daoSession) {
        super(daoSession);
    }

    @Override
    public void onViewInitialized() {
        super.onViewInitialized();
        loadDetails();
    }

    @Override
    public void loadDetails() {
        mView.showLoading();
        HttpObserver<WorkflowRun> runObserver = new HttpObserver<WorkflowRun>() {
            @Override public void onError(Throwable error) {
                mView.hideLoading();
                mView.showErrorToast(getErrorTip(error));
            }
            @Override public void onSuccess(HttpResponse<WorkflowRun> response) {
                mView.showRun(response.body());
                loadJobs();
                loadArtifacts();
            }
        };
        generalRxHttpExecute(new IObservableCreator<WorkflowRun>() {
            @Override public Observable<Response<WorkflowRun>> createObservable(boolean forceNetWork) {
                return getActionsService().getWorkflowRun(forceNetWork, owner, repo, runId);
            }
        }, runObserver, false);
    }


    /** Refreshes only run status and jobs while the workflow is active. */
    public void refreshProgress() {
        if (mView == null) return;
        HttpObserver<WorkflowRun> runObserver = new HttpObserver<WorkflowRun>() {
            @Override public void onError(Throwable error) {
                // Keep the current screen usable; the next polling cycle will retry.
            }

            @Override public void onSuccess(HttpResponse<WorkflowRun> response) {
                if (mView == null || response.body() == null) return;
                mView.showRun(response.body());
                loadJobsForProgress();
            }
        };
        generalRxHttpExecute(new IObservableCreator<WorkflowRun>() {
            @Override public Observable<Response<WorkflowRun>> createObservable(boolean forceNetWork) {
                return getActionsService().getWorkflowRun(true, owner, repo, runId);
            }
        }, runObserver, false);
    }

    private void loadJobsForProgress() {
        HttpObserver<WorkflowJobsResponse> observer = new HttpObserver<WorkflowJobsResponse>() {
            @Override public void onError(Throwable error) {
                // Retain the last successfully loaded jobs.
            }

            @Override public void onSuccess(HttpResponse<WorkflowJobsResponse> response) {
                if (mView == null || response.body() == null) return;
                ArrayList<WorkflowJob> jobs = response.body().getJobs();
                mView.showJobs(jobs == null ? new ArrayList<WorkflowJob>() : jobs);
            }
        };
        generalRxHttpExecute(new IObservableCreator<WorkflowJobsResponse>() {
            @Override public Observable<Response<WorkflowJobsResponse>> createObservable(boolean forceNetWork) {
                return getActionsService().getWorkflowRunJobs(true, owner, repo,
                        runId, 1, PER_PAGE, "latest");
            }
        }, observer, false);
    }


    public void rerunWorkflow() {
        executeRunAction("rerun", "Workflow run queued for rerun");
    }

    public void rerunFailedJobs() {
        executeRunAction("rerun-failed", "Failed jobs queued for rerun");
    }

    public void cancelWorkflow() {
        executeRunAction("cancel", "Workflow cancellation requested");
    }

    public void deleteWorkflowRun() {
        executeRunAction("delete-run", "Workflow run deleted");
    }

    public void deleteWorkflowRunLogs() {
        executeRunAction("delete-logs", "Workflow logs deleted");
    }

    public void deleteArtifact(final long artifactId) {
        HttpObserver<ResponseBody> observer = new HttpObserver<ResponseBody>() {
            @Override public void onError(Throwable error) {
                if (mView != null) mView.showErrorToast(getErrorTip(error));
            }
            @Override public void onSuccess(HttpResponse<ResponseBody> response) {
                if (mView != null) {
                    mView.showSuccessToast("Artifact deleted");
                    loadArtifacts();
                }
            }
        };
        generalRxHttpExecute(new IObservableCreator<ResponseBody>() {
            @Override public Observable<Response<ResponseBody>> createObservable(boolean forceNetWork) {
                return getActionsService().deleteWorkflowArtifact(true, owner, repo, artifactId);
            }
        }, observer, false);
    }

    private void executeRunAction(final String action, final String successMessage) {
        HttpObserver<ResponseBody> observer = new HttpObserver<ResponseBody>() {
            @Override public void onError(Throwable error) {
                if (mView != null) mView.showErrorToast(getErrorTip(error));
            }
            @Override public void onSuccess(HttpResponse<ResponseBody> response) {
                if (mView == null) return;
                mView.showSuccessToast(successMessage);
                if ("delete-run".equals(action)) {
                    mView.onRunDeleted();
                } else if ("delete-logs".equals(action)) {
                    // Logs are not part of the detail response; no screen refresh needed.
                } else {
                    refreshProgress();
                }
            }
        };
        generalRxHttpExecute(new IObservableCreator<ResponseBody>() {
            @Override public Observable<Response<ResponseBody>> createObservable(boolean forceNetWork) {
                if ("rerun".equals(action)) {
                    return getActionsService().rerunWorkflow(true, owner, repo, runId);
                } else if ("rerun-failed".equals(action)) {
                    return getActionsService().rerunFailedJobs(true, owner, repo, runId);
                } else if ("cancel".equals(action)) {
                    return getActionsService().cancelWorkflow(true, owner, repo, runId);
                } else if ("delete-run".equals(action)) {
                    return getActionsService().deleteWorkflowRun(true, owner, repo, runId);
                }
                return getActionsService().deleteWorkflowRunLogs(true, owner, repo, runId);
            }
        }, observer, false);
    }


    public void loadJobLogs(long jobId) {
        HttpObserver<String> observer = new HttpObserver<String>() {
            @Override public void onError(Throwable error) {
                if (mView != null) mView.showErrorToast(getErrorTip(error));
            }

            @Override public void onSuccess(HttpResponse<String> response) {
                if (mView != null && response.body() != null) {
                    mView.showJobLogs(response.body());
                }
            }
        };
        generalRxHttpExecute(WorkflowJobLogsClient.getLogs(owner, repo, jobId),
                new HttpSubscriber<>(observer));
    }

    private void loadJobs() {
        HttpObserver<WorkflowJobsResponse> observer = new HttpObserver<WorkflowJobsResponse>() {
            @Override public void onError(Throwable error) {
                mView.hideLoading();
                mView.showErrorToast(getErrorTip(error));
            }
            @Override public void onSuccess(HttpResponse<WorkflowJobsResponse> response) {
                ArrayList<WorkflowJob> jobs = response.body().getJobs();
                if (jobs == null) jobs = new ArrayList<>();
                mView.showJobs(jobs);
                loadAnnotations(jobs);
                mView.hideLoading();
            }
        };
        generalRxHttpExecute(new IObservableCreator<WorkflowJobsResponse>() {
            @Override public Observable<Response<WorkflowJobsResponse>> createObservable(boolean forceNetWork) {
                return getActionsService().getWorkflowRunJobs(forceNetWork, owner, repo,
                        runId, 1, PER_PAGE, "latest");
            }
        }, observer, false);
    }

    private void loadArtifacts() {
        HttpObserver<WorkflowArtifactsResponse> observer = new HttpObserver<WorkflowArtifactsResponse>() {
            @Override public void onError(Throwable error) {
                mView.showErrorToast(getErrorTip(error));
            }
            @Override public void onSuccess(HttpResponse<WorkflowArtifactsResponse> response) {
                ArrayList<WorkflowArtifact> artifacts = response.body().getArtifacts();
                mView.showArtifacts(artifacts == null ? new ArrayList<WorkflowArtifact>() : artifacts);
            }
        };
        generalRxHttpExecute(new IObservableCreator<WorkflowArtifactsResponse>() {
            @Override public Observable<Response<WorkflowArtifactsResponse>> createObservable(boolean forceNetWork) {
                return getActionsService().getWorkflowArtifacts(forceNetWork, owner, repo,
                        runId, 1, PER_PAGE);
            }
        }, observer, false);
    }

    private void loadAnnotations(final ArrayList<WorkflowJob> jobs) {
        annotations.clear();
        annotationRequestsRemaining = jobs.size();
        if (jobs.isEmpty()) {
            mView.showAnnotations(annotations);
            return;
        }
        for (final WorkflowJob job : jobs) {
            HttpObserver<List<WorkflowArtifactAnnotation>> observer =
                    new HttpObserver<List<WorkflowArtifactAnnotation>>() {
                @Override public void onError(Throwable error) {
                    finishAnnotationRequest();
                }
                @Override public void onSuccess(HttpResponse<List<WorkflowArtifactAnnotation>> response) {
                    if (response.body() != null) annotations.addAll(response.body());
                    finishAnnotationRequest();
                }
            };
            generalRxHttpExecute(new IObservableCreator<List<WorkflowArtifactAnnotation>>() {
                @Override public Observable<Response<List<WorkflowArtifactAnnotation>>> createObservable(boolean forceNetWork) {
                    return getActionsService().getCheckRunAnnotations(forceNetWork, owner, repo,
                            job.getId(), 1, PER_PAGE);
                }
            }, observer, false);
        }
    }

    private void finishAnnotationRequest() {
        annotationRequestsRemaining--;
        if (annotationRequestsRemaining <= 0 && mView != null) {
            mView.showAnnotations(annotations);
        }
    }
}
