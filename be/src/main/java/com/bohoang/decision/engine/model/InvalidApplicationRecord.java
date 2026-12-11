package com.bohoang.decision.engine.model;

import java.util.List;

public record InvalidApplicationRecord(
        int applicationId,
        String studentId,
        String fullName,
        List<String> reasons
) {
}
