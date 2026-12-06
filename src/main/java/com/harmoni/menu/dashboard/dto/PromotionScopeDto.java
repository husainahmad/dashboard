package com.harmoni.menu.dashboard.dto;

import com.harmoni.menu.dashboard.layout.enums.PromotionScopeType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * One organizational scope a promotion applies to, as the menu service stores it in
 * {@code promotion_scope}.
 *
 * <p>Unlike the dashboard's scope selection, a scope row names a single entity: a
 * brand, a chain or one store. A promotion limited to several stores therefore
 * carries one {@code STORE} row per store.</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PromotionScopeDto {

    /** The level this scope points at. */
    private PromotionScopeType scopeType;

    /** The id of the brand, chain or store named by {@link #scopeType}. */
    private Long scopeId;
}
