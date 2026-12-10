package com.bohoang.decision.engine.model;

import java.util.List;

public record PolicyParameters(
        double academicWeight,
        double hardshipWeight,
        double distanceWeight,
        double freshmanWeight,
        double renewalWeight,
        double suitabilityWeight,
        double minFreshmanRatio,
        double minHardshipRatio,
        boolean enableSuitabilityTieBreaker,
        int timeLimitSeconds
) {
    public static final double WEIGHT_TOLERANCE = 1e-4;

    public PolicyParameters(
            double academicWeight,
            double hardshipWeight,
            double distanceWeight,
            double freshmanWeight,
            double renewalWeight,
            double suitabilityWeight,
            double minFreshmanRatio,
            double minHardshipRatio
    ) {
        this(academicWeight, hardshipWeight, distanceWeight, freshmanWeight, renewalWeight, suitabilityWeight,
                minFreshmanRatio, minHardshipRatio, true, 30);
    }

    public void validate() {
        List<Double> weights = List.of(
                academicWeight, hardshipWeight, distanceWeight,
                freshmanWeight, renewalWeight, suitabilityWeight
        );
        for (double w : weights) {
            if (Double.isNaN(w) || w < -1e-9 || w > 1.0 + 1e-9) {
                throw new IllegalArgumentException("All policy weights must be in [0, 1].");
            }
        }
        double sum = academicWeight + hardshipWeight + distanceWeight
                + freshmanWeight + renewalWeight + suitabilityWeight;
        if (Math.abs(sum - 1.0) > WEIGHT_TOLERANCE) {
            throw new IllegalArgumentException(
                    String.format("Sum of six policy weights must equal 1.0 (got %.6f).", sum));
        }
        if (minFreshmanRatio < 0.0 || minFreshmanRatio > 1.0) {
            throw new IllegalArgumentException("minFreshmanRatio must be in [0, 1].");
        }
        if (minHardshipRatio < 0.0 || minHardshipRatio > 1.0) {
            throw new IllegalArgumentException("minHardshipRatio must be in [0, 1].");
        }
        if (timeLimitSeconds <= 0) {
            throw new IllegalArgumentException("timeLimitSeconds must be positive.");
        }
    }

    public boolean hasQuotas() {
        return minFreshmanRatio > 1e-9 || minHardshipRatio > 1e-9;
    }

    public double computeQi(ScoredApplication app) {
        return academicWeight * app.academicScore()
                + hardshipWeight * app.hardshipScore()
                + distanceWeight * app.distanceScore()
                + freshmanWeight * app.freshmanScore()
                + renewalWeight * app.renewalScore();
    }

    public Double computeDisplayPriorityScore(ScoredApplication app) {
        if (suitabilityWeight >= 1.0 - 1e-9) {
            return null;
        }
        return computeQi(app) / (1.0 - suitabilityWeight);
    }
}
