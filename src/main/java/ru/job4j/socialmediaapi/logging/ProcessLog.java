package ru.job4j.socialmediaapi.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.UUID;

@Component
public class ProcessLog {
    private static final Logger LOG = LoggerFactory.getLogger("process");

    public void info(String event, String operation, String result,
                     UUID actorId, UUID friendRequestId) {
        Runnable write = () -> LOG.atInfo()
                .addKeyValue("event", event)
                .addKeyValue("operation", operation)
                .addKeyValue("result", result)
                .addKeyValue("actor_id", actorId)
                .addKeyValue("friend_request_id", friendRequestId)
                .log(event);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            write.run();
                        }
                    });
        } else {
            write.run();
        }
    }
}
