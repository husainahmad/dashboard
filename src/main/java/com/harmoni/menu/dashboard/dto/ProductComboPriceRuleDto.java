package com.harmoni.menu.dashboard.dto;

import com.harmoni.menu.dashboard.model.ComboPriceRuleType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductComboPriceRuleDto {
    private Integer id;
    private Integer groupId;
    private Integer itemId;

    @NotNull(message = "validation.combo.rule.type.NotNull")
    private ComboPriceRuleType ruleType;

    @NotNull(message = "validation.combo.rule.amount.NotNull")
    private BigDecimal amount;

    private Integer priority;
}