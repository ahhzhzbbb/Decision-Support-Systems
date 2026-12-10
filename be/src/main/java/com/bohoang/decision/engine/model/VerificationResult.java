package com.bohoang.decision.engine.model;

import java.util.List;

public record VerificationResult(
        boolean valid,
        List<String> violations
) {
    public static VerificationResult ok() {
        return new VerificationResult(true, List.of());
    }
}
