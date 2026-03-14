package com.example.transaction.application.port;

import java.util.UUID;

public interface AdvisoryLockPort {
    void lockAccount(UUID accountId);
}
