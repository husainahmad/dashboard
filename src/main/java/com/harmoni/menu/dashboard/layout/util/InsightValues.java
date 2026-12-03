package com.harmoni.menu.dashboard.layout.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Small arithmetic helpers shared by the dashboard and report insight rules.
 * Values are display-ready strings so the AI prompt can quote them verbatim.
 */
public final class InsightValues {

    private InsightValues() {
    }

    /**
     * Formats an amount as Indonesian rupiah, e.g. {@code Rp5.000}.
     *
     * @param value the amount, may be {@code null}
     * @return the formatted amount
     */
    public static String money(BigDecimal value) {
        return UiUtil.rupiah(value == null ? BigDecimal.ZERO : value);
    }

    /**
     * Expresses {@code part} as a percentage of {@code whole}, e.g. {@code 12.5%}.
     *
     * @param part  the numerator
     * @param whole the denominator
     * @return the percentage, or {@code null} when the denominator is zero or missing
     */
    public static String percent(BigDecimal part, BigDecimal whole) {
        if (part == null || whole == null || whole.signum() <= 0) {
            return null;
        }
        BigDecimal ratio = part.multiply(BigDecimal.valueOf(100))
                .divide(whole, 1, RoundingMode.HALF_UP)
                .stripTrailingZeros();
        return ratio.toPlainString() + "%";
    }

    /**
     * Expresses an integer {@code part} as a percentage of {@code whole}.
     *
     * @param part  the numerator
     * @param whole the denominator
     * @return the percentage, or {@code null} when the denominator is zero
     */
    public static String percent(int part, int whole) {
        return percent(BigDecimal.valueOf(part), BigDecimal.valueOf(whole));
    }

    /**
     * Divides a total across a count, e.g. an average order value.
     *
     * @param total the total amount
     * @param count the number of items
     * @return the average as currency, or {@code null} when there is nothing to average
     */
    public static String average(BigDecimal total, int count) {
        if (total == null || count <= 0) {
            return null;
        }
        return money(total.divide(BigDecimal.valueOf(count), 0, RoundingMode.HALF_UP));
    }

    /**
     * Returns a count, defaulting to zero when the source omitted it.
     *
     * @param value the reported count, may be {@code null}
     * @return the count, or zero
     */
    public static int intOrZero(Integer value) {
        return value == null ? 0 : value;
    }
}
