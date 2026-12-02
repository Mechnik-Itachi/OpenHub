package com.thirtydegreesray.openhub.util;

import com.thirtydegreesray.openhub.AppData;

import java.io.IOException;
import java.util.regex.Pattern;

import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import rx.Observable;


/**
 * Loads GitHub Actions job logs without forwarding the OAuth token to the
 * temporary download host returned by GitHub.
 */
public final class WorkflowJobLogsClient {

    private static final Pattern ANSI_CSI =
            Pattern.compile("\\u001B\\\\[[0-?]*[ -/]*[@-~]");
    private static final Pattern ANSI_OSC =
            Pattern.compile("\\u001B\\\\][^\\u0007]*(?:\\u0007|\\u001B\\\\\\\\)");

    private WorkflowJobLogsClient() {}

    public static Observable<retrofit2.Response<String>> getLogs(
            final String owner, final String repo, final long jobId) {
        return Observable.create(subscriber -> {
            try {
                String token = AppData.INSTANCE.getAccessToken();
                HttpUrl apiUrl = HttpUrl.parse("https://api.github.com/").newBuilder()
                        .addPathSegment("repos")
                        .addPathSegment(owner)
                        .addPathSegment(repo)
                        .addPathSegment("actions")
                        .addPathSegment("jobs")
                        .addPathSegment(String.valueOf(jobId))
                        .addPathSegment("logs")
                        .build();

                OkHttpClient apiClient = new OkHttpClient.Builder()
                        .followRedirects(false)
                        .followSslRedirects(false)
                        .build();

                Request.Builder apiRequest = new Request.Builder()
                        .url(apiUrl)
                        .get()
                        .header("Accept", "application/vnd.github+json")
                        .header("User-Agent", "OpenHub");
                if (token != null && !token.trim().isEmpty()) {
                    apiRequest.header("Authorization",
                            token.startsWith("Basic") ? token : "token " + token);
                }

                String logText;
                Response apiResponse = apiClient.newCall(apiRequest.build()).execute();
                try {
                    if (apiResponse.code() >= 300 && apiResponse.code() < 400) {
                        String location = apiResponse.header("Location");
                        if (location == null) throw new IOException("GitHub did not return a log URL");
                        HttpUrl downloadUrl = HttpUrl.parse(location);
                        if (downloadUrl == null || !"https".equals(downloadUrl.scheme())) {
                            throw new IOException("GitHub returned an invalid log URL");
                        }

                        // Deliberately use a request without Authorization.
                        OkHttpClient downloadClient = new OkHttpClient();
                        Request downloadRequest = new Request.Builder()
                                .url(downloadUrl)
                                .get()
                                .header("User-Agent", "OpenHub")
                                .build();
                        Response downloadResponse = downloadClient.newCall(downloadRequest).execute();
                        try {
                            if (!downloadResponse.isSuccessful() || downloadResponse.body() == null) {
                                throw new IOException("Unable to download job logs: "
                                        + downloadResponse.code());
                            }
                            logText = downloadResponse.body().string();
                        } finally {
                            downloadResponse.close();
                        }
                    } else if (apiResponse.isSuccessful() && apiResponse.body() != null) {
                        logText = apiResponse.body().string();
                    } else {
                        throw new IOException("Unable to load job logs: " + apiResponse.code());
                    }
                } finally {
                    apiResponse.close();
                }

                logText = ANSI_CSI.matcher(logText).replaceAll("");
                logText = ANSI_OSC.matcher(logText).replaceAll("");
                if (!subscriber.isUnsubscribed()) {
                    subscriber.onNext(retrofit2.Response.success(logText));
                    subscriber.onCompleted();
                }
            } catch (Throwable error) {
                if (!subscriber.isUnsubscribed()) subscriber.onError(error);
            }
        });
    }
}
