package com.harmoni.menu.dashboard.dto;

import jakarta.validation.Valid;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class ProductComboGroupDto {
    private Integer id;

    @NotBlank(message = "validation.combo.group.name.NotBlank")
    private String name;

    @NotNull(message = "validation.combo.group.required.NotNull")
    private Boolean required;

    @NotNull(message = "validation.combo.group.minSelect.NotNull")
    private Integer minSelect;

    @NotNull(message = "validation.combo.group.maxSelect.NotNull")
    private Integer maxSelect;

    private Integer sortOrder;

    @JsonProperty("items")
    private @Valid List<ProductComboGroupItemDto> items = new ArrayList<>();
}