package com.harmoni.menu.dashboard.dto;

import com.harmoni.menu.dashboard.layout.enums.PromotionScopeType;
import com.harmoni.menu.dashboard.layout.enums.PromotionStatus;
import com.harmoni.menu.dashboard.layout.enums.PromotionTargetType;
import com.harmoni.menu.dashboard.layout.enums.PromotionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Master definition of a promotion, used both as the create/update payload and as
 * the response body of the {@code /api/v1/promotion} endpoints.
 * <p>
 * On update an omitted child collection leaves the stored rows untouched, while an
 * empty list clears them, so the form always submits every collection it manages.
 * <p>
 * The promotion can be scoped to apply at different organizational levels:
 * <ul>
 *   <li>{@code All Stores} - applies to all stores</li>
 *   <li>{@code Brand} - applies to a specific brand</li>
 *   <li>{@code Chain} - applies to a specific chain</li>
 *   <li>{@code Store} - applies to specific stores selected by the operator</li>
 * </ul>
 * <p>
 * When {@code scope} is set, the {@link #targets} field describes what products,
 * SKUs, or categories the promotion applies to within that scope.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PromotionDto {

    /** The database id, or {@code null} when the promotion has not been saved yet. */

    private Long id;

    /** The brand that owns the promotion. */

    private Integer brandId;

    /** The unique short code an order references to claim the discount. */

    private String code;

    /** The operator-facing name. */

    private String name;

    /** Optional free-text description. */

    private String description;

    /** The mechanism the promotion applies. */

    private PromotionType promotionType;

    /** The lifecycle state. */

    private PromotionStatus status;

    /** Lower numbers win when several promotions could apply to one basket. */

    private Integer priority;

    /** Optional inclusive first day the promotion may be redeemed on. */

    private LocalDate startDate;

    /** Optional inclusive last day the promotion may be redeemed on. */

    private LocalDate endDate;

    /** The weekly time windows the promotion is live in. */

    private List<PromotionScheduleDto> schedules;

    /** The products, SKUs and categories the promotion applies to. */

    private List<PromotionTargetDto> targets;

    /** The organizational scopes the promotion is limited to. */
    private List<PromotionScopeDto> scopes;

    /** The constraints a basket must satisfy. */

    private List<PromotionRuleDto> rules;

    /** The replacement prices, only used by a {@code SPECIAL_PRICE} promotion. */

    private List<PromotionSpecialPriceDto> specialPrices;

    // Simplified form fields (UI-only)
    private BigDecimal discountValue;
    private PromotionTargetType applyToType;
    private Long targetId;
    private Boolean active;
    private LocalTime startTime;
    private LocalTime endTime;
    private Boolean stackable;
    private PromotionScopeType scope;

}
