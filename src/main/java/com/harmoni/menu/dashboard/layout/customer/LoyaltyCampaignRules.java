package com.harmoni.menu.dashboard.layout.customer;

import com.harmoni.menu.dashboard.dto.LoyaltyCampaignDto;
import com.harmoni.menu.dashboard.layout.util.UiUtil;
import com.harmoni.menu.dashboard.util.Messages;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Presentation and validation rules for loyalty campaigns.
 *
 * <p>Keeping the rules here lets the page, the dialog and the customer detail
 * card render the same labels and reject the same values, and makes the rules
 * testable without a Vaadin session.</p>
 */
public final class LoyaltyCampaignRules {

    public static final String PERCENTAGE = "PERCENTAGE";
    public static final String FIXED_AMOUNT = "FIXED_AMOUNT";

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault());

    private LoyaltyCampaignRules() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * Returns the CSS-safe key for a campaign status.
     *
     * @param status the raw status from the service, may be {@code null}
     * @return a lower-case key such as {@code active}, or {@code unknown}
     */
    public static String statusKey(String status) {
        if (status == null || status.isBlank()) {
            return "unknown";
        }
        return status.trim().toLowerCase(Locale.ROOT).replace(' ', '-');
    }

    /**
     * Returns the translated label of a campaign status. Unknown values are
     * humanised instead of shown as raw wire values.
     *
     * @param status the raw status from the service, may be {@code null}
     * @return a human-readable label
     */
    public static String statusLabel(String status) {
        if (status == null || status.isBlank()) {
            return "-";
        }
        return switch (status.trim().toUpperCase(Locale.ROOT)) {
            case "ACTIVE" -> Messages.get("loyalty.status.active");
            case "DRAFT" -> Messages.get("loyalty.status.draft");
            case "SCHEDULED" -> Messages.get("loyalty.status.scheduled");
            case "PAUSED" -> Messages.get("loyalty.status.paused");
            case "EXPIRED" -> Messages.get("loyalty.status.expired");
            case "CANCELLED" -> Messages.get("loyalty.status.cancelled");
            default -> humanize(status);
        };
    }

    /**
     * Returns the translated label of a discount type.
     *
     * @param type the wire value, e.g. {@code PERCENTAGE}
     * @return a human-readable label
     */
    public static String discountTypeLabel(String type) {
        if (isPercentage(type)) {
            return Messages.get("loyalty.discount.percentage");
        }
        if (isFixedAmount(type)) {
            return Messages.get("loyalty.discount.fixed");
        }
        return type == null || type.isBlank() ? "-" : humanize(type);
    }

    /**
     * Formats the discount a campaign or voucher grants, without the trailing
     * "off" text so it can be reused in more than one label.
     *
     * @param type  the discount type, e.g. {@code PERCENTAGE}
     * @param value the discount amount, may be {@code null}
     * @return a short value such as {@code 10%} or {@code Rp5.000}
     */
    public static String discountText(String type, BigDecimal value) {
        if (value == null) {
            return "-";
        }
        if (isPercentage(type)) {
            return stripZeros(value) + "%";
        }
        if (isFixedAmount(type)) {
            return UiUtil.rupiah(value);
        }
        return stripZeros(value) + (type == null || type.isBlank() ? "" : " " + type);
    }

    /**
     * Returns the reward text for a discount type and value.
     *
     * @param type  the discount type, e.g. {@code PERCENTAGE}
     * @param value the discount amount, may be {@code null}
     * @return the translated reward label, or {@code -} when there is no value
     */
    public static String rewardText(String type, BigDecimal value) {
        return value == null ? "-" : Messages.get("loyalty.reward.off",
                discountText(type, value));
    }

    /**
     * Returns the reward column text for a campaign.
     *
     * @param campaign the campaign, may be {@code null}
     * @return the translated reward label
     */
    public static String rewardLabel(LoyaltyCampaignDto campaign) {
        return campaign == null ? "-"
                : rewardText(campaign.getDiscountType(), campaign.getDiscountValue());
    }

    /**
     * Returns the threshold column text for a campaign.
     *
     * @param threshold the number of paid orders, may be {@code null}
     * @return the translated threshold label
     */
    public static String thresholdLabel(Integer threshold) {
        return threshold == null
                ? "-"
                : Messages.get("loyalty.threshold.paidOrders", threshold);
    }

    /**
     * Returns the schedule column text for a campaign.
     *
     * @param campaign the campaign, may be {@code null}
     * @return a human-readable schedule, never {@code null}
     */
    public static String scheduleLabel(LoyaltyCampaignDto campaign) {
        if (campaign == null) {
            return "-";
        }
        LocalDate start = toLocalDate(campaign.getStartAt());
        LocalDate end = toLocalDate(campaign.getEndAt());
        if (start == null && end == null) {
            return Messages.get("loyalty.schedule.always");
        }
        if (start == null) {
            return Messages.get("loyalty.schedule.until", format(end));
        }
        if (end == null) {
            return Messages.get("loyalty.schedule.from", format(start));
        }
        return Messages.get("loyalty.schedule.range", format(start), format(end));
    }

    /**
     * Whether a campaign matches a free-text search over its code and name.
     *
     * @param campaign the campaign to test, may be {@code null}
     * @param term     the search term, may be {@code null}
     * @return {@code true} when the campaign should stay visible
     */
    public static boolean matches(LoyaltyCampaignDto campaign, String term) {
        if (term == null || term.isBlank()) {
            return true;
        }
        if (campaign == null) {
            return false;
        }
        String needle = term.trim().toLowerCase(Locale.ROOT);
        return contains(campaign.getCode(), needle) || contains(campaign.getName(), needle);
    }

    /**
     * Whether a percentage discount is within the accepted range.
     *
     * @param value the percentage, may be {@code null}
     * @return {@code true} for a value in {@code (0, 100]}
     */
    public static boolean percentageInRange(BigDecimal value) {
        return value != null
                && value.compareTo(BigDecimal.ZERO) > 0
                && value.compareTo(BigDecimal.valueOf(100)) <= 0;
    }

    /**
     * Whether a fixed-amount discount is positive.
     *
     * @param value the amount, may be {@code null}
     * @return {@code true} for a value greater than zero
     */
    public static boolean amountValid(BigDecimal value) {
        return value != null && value.compareTo(BigDecimal.ZERO) > 0;
    }

    /**
     * Whether the paid-order threshold is usable.
     *
     * @param threshold the threshold, may be {@code null}
     * @return {@code true} for a value of at least one
     */
    public static boolean thresholdValid(Integer threshold) {
        return threshold != null && threshold >= 1;
    }

    /**
     * Whether an optional start/end date pair is ordered correctly.
     *
     * @param start the start date, may be {@code null}
     * @param end   the end date, may be {@code null}
     * @return {@code false} only when the end date precedes the start date
     */
    public static boolean dateRangeValid(LocalDate start, LocalDate end) {
        return start == null || end == null || !end.isBefore(start);
    }

    private static boolean isPercentage(String type) {
        return PERCENTAGE.equalsIgnoreCase(type);
    }

    private static boolean isFixedAmount(String type) {
        return FIXED_AMOUNT.equalsIgnoreCase(type);
    }

    private static String stripZeros(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    private static LocalDate toLocalDate(Instant instant) {
        return instant == null ? null : instant.atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private static String format(LocalDate date) {
        return date == null ? "-" : DATE_FORMAT.format(date);
    }

    private static boolean contains(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }

    private static String humanize(String value) {
        String trimmed = value.trim().replace('_', ' ');
        if (trimmed.isEmpty()) {
            return "-";
        }
        return Character.toUpperCase(trimmed.charAt(0))
                + trimmed.substring(1).toLowerCase(Locale.ROOT);
    }
}
