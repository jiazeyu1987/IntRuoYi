package cn.iocoder.yudao.module.infra.service.job;

import org.junit.jupiter.api.Test;
import org.quartz.SchedulerException;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class JobStartupSyncRunnerTest {

    @Test
    void run_syncsJobsToQuartzOnStartup() throws Exception {
        JobService jobService = mock(JobService.class);
        JobStartupSyncRunner runner = new JobStartupSyncRunner(jobService);

        runner.run(null);

        verify(jobService).syncJob();
    }

    @Test
    void run_propagatesSyncFailure() throws Exception {
        JobService jobService = mock(JobService.class);
        SchedulerException failure = new SchedulerException("quartz unavailable");
        doThrow(failure).when(jobService).syncJob();
        JobStartupSyncRunner runner = new JobStartupSyncRunner(jobService);

        SchedulerException thrown = assertThrows(SchedulerException.class, () -> runner.run(null));

        assertSame(failure, thrown);
    }

}
