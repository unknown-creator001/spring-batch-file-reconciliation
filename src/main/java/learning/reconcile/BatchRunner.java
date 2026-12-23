package learning.reconcile;

import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Opt-in CLI runner. An unsuccessful execution exits with a non-zero application status. */
@Component
@ConditionalOnProperty(name="app.run",havingValue="true")
class BatchRunner implements CommandLineRunner {
    private final Job job;
    private final JobLauncher launcher;
    @Value("${app.input}") String file;
    @Value("${app.run-key}") String runKey;
    BatchRunner(Job job,JobLauncher launcher){this.job=job;this.launcher=launcher;}
    @Override public void run(String... args) throws Exception {
        var execution=launcher.run(job,new JobParametersBuilder().addString("input",file).addString("runKey",runKey).toJobParameters());
        if(!execution.getStatus().name().equals("COMPLETED")) throw new IllegalStateException("Job status: "+execution.getStatus());
    }
}
