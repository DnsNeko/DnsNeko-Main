package com.dnsneko.backend.task;

import com.dnsneko.backend.service.ContentReviewService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ContentReviewTaskRunner {

    private final ContentReviewService contentReviewService;

    @Scheduled(fixedDelay = 5000)
    public void scheduleTasks() {
        if (!contentReviewService.isAutoScheduleEnabled()) {
            return;
        }
        log.info("[内容审查] 自动扫描调度开始: action=schedule_more_tasks");
        try {
            contentReviewService.scheduleMoreTasksIfNecessary();
            log.info("[内容审查] 自动扫描调度结束: action=schedule_more_tasks, status=success");
        } catch (Exception ex) {
            log.error("[内容审查] 自动扫描调度结束: action=schedule_more_tasks, status=failed, reason={}", ex.getMessage(), ex);
            throw ex;
        }
    }

    @Scheduled(fixedDelay = 3000)
    public void runTask() {
        if (!contentReviewService.hasRunnableTask()) {
            return;
        }
        log.info("[内容审查] 扫描任务执行开始: action=run_next_task");
        try {
            contentReviewService.runNextTask();
            log.info("[内容审查] 扫描任务执行结束: action=run_next_task, status=success");
        } catch (Exception ex) {
            log.error("[内容审查] 扫描任务执行结束: action=run_next_task, status=failed, reason={}", ex.getMessage(), ex);
            throw ex;
        }
    }
}
