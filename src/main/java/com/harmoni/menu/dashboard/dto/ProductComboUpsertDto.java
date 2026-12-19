package com.harmoni.menu.dashboard.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import lombok.Data;
import java.util.ArrayList;
import java.util.List;

@Data
public class ProductComboUpsertDto {
    @JsonProperty("groups")
    private @Valid List<ProductComboGroupDto> groups = new ArrayList<>();

    @JsonProperty("priceRules")
    private @Valid List<ProductComboPriceRuleDto> priceRules = new ArrayList<>();
}