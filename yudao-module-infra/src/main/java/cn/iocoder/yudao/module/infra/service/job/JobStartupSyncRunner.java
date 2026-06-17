package cn.iocoder.yudao.module.infra.service.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.SchedulerException;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Syncs persisted job definitions to Quartz when the application starts.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JobStartupSyncRunner implements ApplicationRunner {

    private final JobService jobService;

    @Override
    public void run(ApplicationArguments args) throws SchedulerException {
        jobService.syncJob();
        log.info("[run][定时任务已同步到 Quartz]");
    }

}
