package com.harmoni.menu.dashboard.layout.menu.product;

import com.harmoni.menu.dashboard.dto.BrandDto;
import com.harmoni.menu.dashboard.dto.CategoryDto;
import com.harmoni.menu.dashboard.dto.ProductDto;
import com.harmoni.menu.dashboard.dto.TierDto;
import com.harmoni.menu.dashboard.event.product.ProductEventListener;
import com.harmoni.menu.dashboard.model.ProductType;
import com.harmoni.menu.dashboard.service.data.rest.RestAPIResponse;
import com.harmoni.menu.dashboard.service.data.rest.RestClientMenuService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Mono;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProductFormComboLoadTest {

    private static final String RESPONSE_JSON = """
            {
              "id": 123,
              "name": "Packet Hemat 1",
              "categoryId": 18,
              "description": "",
              "type": "COMBO",
              "category": {"id": 18, "name": "Additional"},
              "comboGroups": [
                {
                  "id": 6, "productId": 123, "name": "Drink", "required": true,
                  "minSelect": 1, "maxSelect": 1, "sortOrder": 0,
                  "items": [
                    {"id": 6, "groupId": 6, "componentProductId": 58, "componentSkuId": 152,
                     "defaultQty": 1, "minQty": 1, "maxQty": 1, "sortOrder": 0,
                     "componentProductName": "Butter Scotch", "componentSkuName": "Hot Regular",
                     "extraCharge": 0}
                  ]
                },
                {
                  "id": 7, "productId": 123, "name": "Food", "required": true,
                  "minSelect": 1, "maxSelect": 1, "sortOrder": 1,
                  "items": [
                    {"id": 7, "groupId": 7, "componentProductId": 72, "componentSkuId": 171,
                     "defaultQty": 1, "minQty": 1, "maxQty": 1, "sortOrder": 0,
                     "componentProductName": "Roti Bakar", "componentSkuName": "Regular",
                     "extraCharge": 2500}
                  ]
                }
              ],
              "skus": [
                {
                  "id": 240, "name": "Reg", "productId": 123, "active": true,
                  "tierPrices": [
                    {"id": 1019, "skuId": 240, "tierId": 1, "price": 10000.0}
                  ]
                }
              ]
            }
            """;

    @Test
    void loadsExistingComboProductFromDetailResponseAndCanUpdateIt() throws Exception {
        RestClientMenuService rest = mock(RestClientMenuService.class);
        when(rest.getProductCustomizations(any())).thenReturn(Mono.empty());
        CategoryDto category = new CategoryDto();
        category.setId(18);
        category.setName("Additional");
        TierDto tier = new TierDto();
        tier.setId(1);
        tier.setName("Retail");
        BrandDto brand = new BrandDto();
        brand.setId(1);
        brand.setName("Demo Brand");
        ProductEditorContext context = ProductEditorContext.builder()
                .brandDto(brand)
                .categoryDtos(List.of(category))
                .tierDtos(List.of(tier))
                .build();
        ProductFormWithPreview editor = new ProductFormWithPreview(rest, null, context);
        ProductForm form = editor.getProductForm();
        Method renderLayout = ProductForm.class.getDeclaredMethod("renderLayout");
        renderLayout.setAccessible(true);
        renderLayout.invoke(form);

        Object responseData = json(RESPONSE_JSON);
        RestAPIResponse response = RestAPIResponse.builder()
                .httpStatus(200).data(responseData).build();
        Method applyProduct = ProductForm.class.getDeclaredMethod("applyProduct", RestAPIResponse.class);
        applyProduct.setAccessible(true);
        applyProduct.invoke(form, response);

        assertEquals(ProductType.COMBO, form.getSelectedType());
        assertEquals(2, form.getComboCompositionSection().groups().size());
        ComboGroupDraft drink = form.getComboCompositionSection().groups().get(0);
        assertEquals("Drink", drink.getName());
        assertEquals(1, drink.getComponents().size());
        assertEquals(58, drink.getComponents().get(0).getProductId());
        assertEquals(152, drink.getComponents().get(0).getSkuId());
        assertEquals("Butter Scotch", drink.getComponents().get(0).getName());
        assertEquals("Hot Regular", drink.getComponents().get(0).getSku());
        assertEquals(2500, form.getComboCompositionSection().groups().get(1).getComponents().get(0).getExtraCharge());
        assertEquals(1, form.getSkuSection().skuItems().size());
        assertEquals(240, form.getSkuSection().skuItems().get(0).getSkuId());
        assertEquals(10_000.0, form.getSkuSection().skuItems().get(0).getTierPrices().get(1));
        assertTrue(form.validateComboForSave(), "loaded combo should be saveable");

        ProductEventListener listener = new ProductEventListener();
        listener.setProductForm(form);
        ProductDto payload = listener.populatePayload();
        assertEquals(ProductType.COMBO, payload.getType());
        assertNotNull(payload.getCombo());
        assertEquals(2, payload.getCombo().getGroups().size());
        assertEquals(1, payload.getCombo().getPriceRules().size());
        assertEquals(240, payload.getSkuDtos().get(0).getId());
        assertEquals(240, payload.getSkuDtos().get(0).getSkuTierPriceDtos().get(0).getSkuId());
        assertEquals(1, payload.getSkuDtos().get(0).getSkuTierPriceDtos().get(0).getTierId());

        when(rest.updateProduct(any())).thenReturn(Mono.just(RestAPIResponse.builder()
                .httpStatus(200).build()));
        new com.harmoni.menu.dashboard.event.product.ProductPersistEventListener(form, rest, true)
                .onComponentEvent(null);
        ArgumentCaptor<ProductDto> updateCaptor = ArgumentCaptor.forClass(ProductDto.class);
        verify(rest).updateProduct(updateCaptor.capture());
        ProductDto updatePayload = updateCaptor.getValue();
        assertEquals(123, updatePayload.getId());
        assertEquals(ProductType.COMBO, updatePayload.getType());
        assertEquals(2, updatePayload.getCombo().getGroups().size());
        assertEquals(1, updatePayload.getCombo().getPriceRules().size());
        assertEquals(240, updatePayload.getSkuDtos().get(0).getId());
    }

    private static Object json(String json) throws Exception {
        return new com.fasterxml.jackson.databind.ObjectMapper()
                .readValue(json, Object.class);
    }
}
