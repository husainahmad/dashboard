package com.harmoni.menu.dashboard.layout.menu.product;

import com.harmoni.menu.dashboard.dto.CategoryDto;
import com.harmoni.menu.dashboard.dto.ProductDto;
import com.harmoni.menu.dashboard.dto.SkuDto;
import com.harmoni.menu.dashboard.dto.SkuTierPriceDto;
import com.harmoni.menu.dashboard.dto.TierDto;
import com.harmoni.menu.dashboard.model.ProductType;
import com.harmoni.menu.dashboard.service.data.rest.AsyncRestClientMenuService;
import com.harmoni.menu.dashboard.util.Messages;
import com.vaadin.flow.component.button.Button;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class ComboComponentSelectorDialogTest {

    @Test
    void loadsCategoriesFromTheCategoryApiForTheBrand() {
        AsyncRestClientMenuService service = mock(AsyncRestClientMenuService.class);
        ComboComponentSelectorDialog dialog = dialog(service, Set.of());

        dialog.loadCategories();

        verify(service).getAllCategoryAsync(any(), any(), eq(42));
    }

    @Test
    void selectingACategoryListsItsProductsFromTheProductApi() {
        AsyncRestClientMenuService service = mock(AsyncRestClientMenuService.class);
        ComboComponentSelectorDialog dialog = dialog(service, Set.of());
        CategoryDto main = category(301, "Main Course");
        CategoryDto drinks = category(302, "Drinks");

        dialog.applyCategories(List.of(main, drinks));

        assertEquals(2, dialog.allCategories().size());
        assertEquals(main, dialog.categoryFilter().getValue());
        verify(service).getAllProductCategoryBrandAsync(any(), any(),
                eq(301), eq(42), eq(0), eq(1000), eq(""));
    }

    @Test
    void noCategoriesDoesNotRequestProducts() {
        AsyncRestClientMenuService service = mock(AsyncRestClientMenuService.class);
        ComboComponentSelectorDialog dialog = dialog(service, Set.of());

        dialog.applyCategories(List.of());

        assertTrue(text(dialog.optionList()).contains(Messages.get("dialog.comboComponent.noCategories")));
        verify(service, never()).getAllProductCategoryBrandAsync(any(), any(),
                any(), any(), eq(0), eq(1000), any());
    }

    @Test
    void mapsApiProductsAndSkipsCombosAndAlreadySelectedProducts() {
        AsyncRestClientMenuService service = mock(AsyncRestClientMenuService.class);
        ComboComponentSelectorDialog dialog = dialog(service, Set.of(3));
        CategoryDto drinks = category(302, "Drinks");
        ProductDto tea = product(1, "Es Teh", ProductType.SIMPLE, "DR-EST-01", 6_000);
        ProductDto combo = product(2, "Paket Hemat", ProductType.COMBO, "CB-PHT-01", 45_000);
        ProductDto excluded = product(3, "Milo", ProductType.SIMPLE, "DR-MLO-03", 11_000);

        dialog.applyProducts(Map.of("data", List.of(tea, combo, excluded)), drinks);

        assertEquals(1, dialog.currentOptions().size());
        ComboProductOption option = dialog.currentOptions().get(0);
        assertEquals(1, option.productId());
        assertEquals(1001, option.skuId());
        assertEquals("Es Teh", option.name());
        assertEquals("DR-EST-01", option.sku());
        assertEquals("Drinks", option.categoryName());
        assertEquals(Map.of(1, 6_000.0, 2, 5_500.0), option.tierPrices());
        assertEquals(6_000, option.priceForTier(1));
        assertTrue(text(dialog.optionList()).contains("Rp6.000"),
                "the dialog shows the price for the reference tier");
    }

    @Test
    void skipsSyntheticAllTierWhenResolvingTheReferenceTier() {
        AsyncRestClientMenuService service = mock(AsyncRestClientMenuService.class);
        ComboComponentSelectorDialog dialog = new ComboComponentSelectorDialog(
                service, 42, List.of(tier(-1, "All"), tier(1, "Retail")),
                null, Set.of(), null);
        CategoryDto drinks = category(302, "Drinks");

        dialog.applyProducts(Map.of("data", List.of(
                product(1, "Es Teh", ProductType.SIMPLE, "DR-EST-01", 6_000))), drinks);

        assertEquals(6_000, dialog.currentOptions().get(0).priceForTier(1));
        assertTrue(text(dialog.optionList()).contains("Rp6.000"));
    }

    @Test
    void fetchesMissingReferenceTierPriceFromTheTierPriceApi() {
        AsyncRestClientMenuService service = mock(AsyncRestClientMenuService.class);
        doAnswer(invocation -> {
            AsyncRestClientMenuService.AsyncRestCallback<List<SkuTierPriceDto>> callback = invocation.getArgument(0);
            SkuTierPriceDto price = new SkuTierPriceDto();
            price.setSkuId(1001);
            price.setTierId(1);
            price.setPrice(7_000.0);
            callback.operationFinished(List.of(price));
            return null;
        }).when(service).getDetailSkuTierPriceAsync(any(), eq(List.of(1001)), eq(1));
        ComboComponentSelectorDialog dialog = new ComboComponentSelectorDialog(
                service, 42, List.of(tier(1, "Retail")), null, Set.of(), null);
        CategoryDto drinks = category(302, "Drinks");
        ProductDto tea = product(1, "Es Teh", ProductType.SIMPLE, "DR-EST-01", 0);
        tea.getSkuDtos().get(0).setSkuTierPriceDtos(List.of());

        dialog.applyProducts(Map.of("data", List.of(tea)), drinks);

        verify(service).getDetailSkuTierPriceAsync(any(), eq(List.of(1001)), eq(1));
        assertEquals(7_000, dialog.currentOptions().get(0).priceForTier(1));
        assertTrue(text(dialog.optionList()).contains("Rp7.000"));
    }

    @Test
    void searchMatchesNameOrSku() {
        AsyncRestClientMenuService service = mock(AsyncRestClientMenuService.class);
        ComboComponentSelectorDialog dialog = dialog(service, Set.of());
        CategoryDto drinks = category(302, "Drinks");
        dialog.applyProducts(Map.of("data", List.of(
                product(1, "Es Teh", ProductType.SIMPLE, "DR-EST-01", 6_000),
                product(2, "Milo", ProductType.SIMPLE, "DR-MLO-03", 11_000))), drinks);

        dialog.searchField().setValue("milo");
        assertEquals(List.of("Milo"), dialog.visibleOptions().stream().map(ComboProductOption::name).toList());

        dialog.searchField().setValue("DR-EST-01");
        assertEquals(List.of("Es Teh"), dialog.visibleOptions().stream().map(ComboProductOption::name).toList());
    }

    @Test
    void clickOnSelectCallsBackWithThePickedOption() {
        AsyncRestClientMenuService service = mock(AsyncRestClientMenuService.class);
        AtomicReference<ComboProductOption> picked = new AtomicReference<>();
        ComboComponentSelectorDialog dialog = new ComboComponentSelectorDialog(
                service, 42, List.of(tier(1, "Retail")), null, Set.of(), picked::set);
        CategoryDto drinks = category(302, "Drinks");
        dialog.applyProducts(Map.of("data", List.of(
                product(1, "Es Teh", ProductType.SIMPLE, "DR-EST-01", 6_000))), drinks);

        Button select = findButtons(dialog.optionList()).stream()
                .filter(button -> Messages.get("dialog.comboComponent.select").equals(button.getText()))
                .findFirst()
                .orElseThrow();
        select.click();

        assertEquals("Es Teh", picked.get().name());
        assertEquals(6_000, picked.get().priceForTier(1));
    }

    private static ComboComponentSelectorDialog dialog(AsyncRestClientMenuService service,
                                                       Set<Integer> excluded) {
        return new ComboComponentSelectorDialog(service, 42, List.of(tier(1, "Retail")),
                null, excluded, null);
    }

    private static CategoryDto category(int id, String name) {
        CategoryDto category = new CategoryDto();
        category.setId(id);
        category.setName(name);
        return category;
    }

    private static ProductDto product(int id, String name, ProductType type, String skuName,
                                      double price) {
        CategoryDto category = category(302, "Drinks");
        SkuTierPriceDto retailPrice = new SkuTierPriceDto();
        retailPrice.setTierId(1);
        retailPrice.setPrice(price);
        SkuTierPriceDto wholesalePrice = new SkuTierPriceDto();
        wholesalePrice.setTierId(2);
        wholesalePrice.setPrice(Math.max(0, price - 500));
        SkuDto sku = new SkuDto();
        sku.setId(id * 1000 + 1);
        sku.setName(skuName);
        sku.setActive(true);
        sku.setSkuTierPriceDtos(List.of(retailPrice, wholesalePrice));
        ProductDto product = new ProductDto();
        product.setId(id);
        product.setName(name);
        product.setType(type);
        product.setCategoryDto(category);
        product.setSkuDtos(List.of(sku));
        return product;
    }

    private static TierDto tier(int id, String name) {
        TierDto tier = new TierDto();
        tier.setId(id);
        tier.setName(name);
        return tier;
    }

    private static String text(com.vaadin.flow.component.Component root) {
        StringBuilder text = new StringBuilder(root.getElement().getText());
        for (com.vaadin.flow.component.Component child : root.getChildren().toList()) {
            text.append(' ').append(text(child));
        }
        return text.toString();
    }

    private static List<Button> findButtons(com.vaadin.flow.component.Component root) {
        List<Button> buttons = new java.util.ArrayList<>();
        for (com.vaadin.flow.component.Component child : root.getChildren().toList()) {
            if (child instanceof Button button) {
                buttons.add(button);
            }
            buttons.addAll(findButtons(child));
        }
        return buttons;
    }
}
