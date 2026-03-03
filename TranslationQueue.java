package com.example.family_wallet.utils;

import android.util.Log;
import java.util.LinkedList;
import java.util.Queue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class TranslationQueue {
    private static final String TAG = "TranslationQueue";

    private final Queue<TranslationTask> taskQueue = new LinkedList<>();
    private final ExecutorService executor;
    private final int maxConcurrentRequests;
    private final long delayBetweenRequests;
    private int activeRequests = 0;
    private boolean isRunning = false;
    private TranslationManager.ActivityTranslationCallback activityCallback;

    private static class TranslationTask {
        final String text;
        final String targetLang;
        final TranslationManager.TranslationCallback callback;

        TranslationTask(String text, String targetLang, TranslationManager.TranslationCallback callback) {
            this.text = text;
            this.targetLang = targetLang;
            this.callback = callback;
        }
    }

    public TranslationQueue(int maxConcurrentRequests, long delayBetweenRequestsMs) {
        this.maxConcurrentRequests = maxConcurrentRequests;
        this.delayBetweenRequests = delayBetweenRequestsMs;
        this.executor = Executors.newSingleThreadExecutor();
    }

    public void addRequest(String text, String targetLang, TranslationManager.TranslationCallback callback) {
        synchronized (taskQueue) {
            taskQueue.add(new TranslationTask(text, targetLang, callback));
        }
    }

    public void start(TranslationManager.ActivityTranslationCallback callback) {
        this.activityCallback = callback;
        this.isRunning = true;

        executor.execute(() -> {
            while (isRunning || !taskQueue.isEmpty()) {
                synchronized (taskQueue) {
                    // Check if we can process more requests
                    if (activeRequests < maxConcurrentRequests && !taskQueue.isEmpty()) {
                        TranslationTask task = taskQueue.poll();
                        if (task != null) {
                            activeRequests++;
                            processTask(task);

                            // Add delay between starting requests
                            try {
                                Thread.sleep(delayBetweenRequests);
                            } catch (InterruptedException e) {
                                Thread.currentThread().interrupt();
                            }
                        }
                    }
                }

                // Sleep briefly to avoid busy-waiting
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }

            // All tasks completed
            if (activityCallback != null) {
                activityCallback.onComplete();
            }
        });
    }

    private void processTask(TranslationTask task) {
        TranslationManager.getInstance(null).translate(
                task.text,
                task.targetLang,
                new TranslationManager.TranslationCallback() {
                    @Override
                    public void onSuccess(String translatedText) {
                        Log.d(TAG, "Translation successful: " + task.text.substring(0, Math.min(20, task.text.length())) + "...");
                        task.callback.onSuccess(translatedText);
                        completeRequest();
                    }

                    @Override
                    public void onFailure(String error) {
                        Log.w(TAG, "Translation failed: " + task.text + " -> " + error);
                        task.callback.onFailure(error);
                        completeRequest();

                        // If it's a 429 rate limit error, pause for a while
                        if (error.contains("429")) {
                            pauseQueue(30000); // Pause for 30 seconds on rate limit
                        }
                    }
                }
        );
    }

    private void completeRequest() {
        synchronized (taskQueue) {
            activeRequests--;
        }
    }

    private void pauseQueue(long pauseTimeMs) {
        isRunning = false;
        Log.w(TAG, "Pausing queue for " + pauseTimeMs + "ms due to rate limiting");

        executor.execute(() -> {
            try {
                Thread.sleep(pauseTimeMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            isRunning = true;
            Log.i(TAG, "Queue resumed after pause");
        });
    }

    public void stop() {
        isRunning = false;
        executor.shutdown();
    }

    public int getQueueSize() {
        synchronized (taskQueue) {
            return taskQueue.size();
        }
    }
}