package com.codealpha.smartgrade.ui;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Formats academic values consistently for labels and tables.
 */
public final class UiFormat {
    private UiFormat() {
    }

    /**
     * Formats an optional percentage using a neutral N/A marker for empty data.
     *
     * @param value percentage
     * @return formatted percentage
     */
    public static String percentage(Optional<BigDecimal> value) {
        return value.map(number -> number.toPlainString() + "%").orElse("N/A");
    }

    /**
     * Formats an optional decimal without implying a value for empty data.
     *
     * @param value decimal
     * @return formatted number or N/A
     */
    public static String number(Optional<BigDecimal> value) {
        return value.map(BigDecimal::stripTrailingZeros).map(BigDecimal::toPlainString).orElse("N/A");
    }
}
