package com.codealpha.smartgrade.service;

import com.codealpha.smartgrade.domain.ExamResult;
import com.codealpha.smartgrade.domain.ExamResultStatus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

/**
 * Ranks passing results using competition ranking and preserves cut-off ties.
 */
public final class RankingService {
    /**
     * Returns results in descending percentage order, with ranks for PASS only.
     *
     * @param results examination results
     * @return sorted results with competition ranks
     */
    public List<RankedResult> rank(List<ExamResult> results) {
        Objects.requireNonNull(results, "results");
        List<ExamResult> sorted = results.stream()
                .sorted(Comparator
                        .comparing((ExamResult result) -> result.percentage().orElse(null),
                                Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(result -> result.student().rollNumber()))
                .toList();

        List<RankedResult> ranked = new ArrayList<>(sorted.size());
        int eligibleBefore = 0;
        int currentRank = 0;
        java.math.BigDecimal previousPercentage = null;
        for (ExamResult result : sorted) {
            if (result.status() != ExamResultStatus.PASS) {
                ranked.add(new RankedResult(result, OptionalInt.empty()));
                continue;
            }
            java.math.BigDecimal percentage = result.percentage().orElseThrow();
            if (previousPercentage == null || percentage.compareTo(previousPercentage) != 0) {
                currentRank = eligibleBefore + 1;
                previousPercentage = percentage;
            }
            ranked.add(new RankedResult(result, OptionalInt.of(currentRank)));
            eligibleBefore++;
        }
        return List.copyOf(ranked);
    }

    /**
     * One result and its optional competition rank.
     *
     * @param result calculated examination result
     * @param rank empty for failed and incomplete results
     */
    public record RankedResult(ExamResult result, OptionalInt rank) {
        /**
         * Validates the ranked result wrapper.
         */
        public RankedResult {
            Objects.requireNonNull(result, "result");
            Objects.requireNonNull(rank, "rank");
        }
    }
}
