package com.dnsneko.backend.util;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 将 Runnable 注册到当前事务的 afterCommit 阶段执行。
 * 若当前没有活动事务，则立即执行。
 *
 * 用途：把对外部系统（DNS云厂商等）的调用从业务事务中解耦出来，
 * 避免长事务占用数据库连接，以及上游失败回滚本地写入导致状态不一致。
 * afterCommit 阶段抛出的异常仍会传播到调用方，因此用户侧仍能感知上游失败，
 * 但此时本地 DB 变更已落盘（与上游调用失败时的 syncStatus=2 标记保持一致）。
 */
@Component
public class AfterCommitExecutor {

    public void execute(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}
