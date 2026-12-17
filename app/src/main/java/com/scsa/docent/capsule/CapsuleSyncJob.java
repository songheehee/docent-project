package com.scsa.docent.capsule;

import android.app.job.JobParameters;
import android.app.job.JobService;

public class CapsuleSyncJob extends JobService {
    @Override
    public boolean onStartJob(JobParameters params) {
        CapsuleAlarms.sync(() -> jobFinished(params, false));
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return false;
    }
}
