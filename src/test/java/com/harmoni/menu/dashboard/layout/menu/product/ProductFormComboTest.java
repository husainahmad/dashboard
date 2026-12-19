package com.harmoni.menu.dashboard.layout.menu.product;

import com.harmoni.menu.dashboard.dto.BrandDto;
import com.harmoni.menu.dashboard.dto.ProductDto;
import com.harmoni.menu.dashboard.dto.CategoryDto;
import com.harmoni.menu.dashboard.dto.SkuDto;
import com.harmoni.menu.dashboard.dto.SkuTierPriceDto;
import com.harmoni.menu.dashboard.dto.TierDto;
import com.harmoni.menu.dashboard.event.product.ProductEventListener;
import com.harmoni.menu.dashboard.event.product.ProductPersistEventListener;
import com.harmoni.menu.dashboard.model.ProductType;
import com.harmoni.menu.dashboard.service.data.rest.RestAPIResponse;
import com.harmoni.menu.dashboard.service.data.rest.RestClientMenuService;
import com.harmoni.menu.dashboard.util.ObjectUtil;
import com.harmoni.menu.dashboard.util.Messages;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.tabs.TabSheet;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Mono;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProductFormComboTest {

    @Test
    void defaultsToSimpleWithExistingCustomizationTab() {
        ProductFormWithPreview editor = renderedEditor();
        ProductForm form = editor.getProductForm();

        assertEquals(ProductType.SIMPLE, form.getSelectedType());
        TabSheet tabs = findTabSheet(form);
        assertEquals(2, tabs.getTabCount());
        assertEquals(Messages.get("section.skuPricing"), tabs.getTabAt(0).getLabel());
        assertEquals(Messages.get("section.customization"), tabs.getTabAt(1).getLabel());
    }

    @Test
    void switchingToComboChangesOnlyTheSecondTabAndStartsFromAnEmptyDraft() {
        ProductFormWithPreview editor = renderedEditor();
        ProductForm form = editor.getProductForm();

        form.getProductTypeSelector().buttonFor(ProductType.COMBO).click();

        assertEquals(ProductType.COMBO, form.getSelectedType());
        TabSheet tabs = findTabSheet(form);
        assertEquals(Messages.get("section.skuPricing"), tabs.getTabAt(0).getLabel());
        assertEquals(Messages.get("section.composition"), tabs.getTabAt(1).getLabel());
        assertNotNull(form.getComboCompositionSection());
        assertTrue(form.getComboCompositionSection().groups().isEmpty(),
                "composition groups come from operator actions, not hardcoded demo data");
        assertEquals("", form.getSkuSection().skuItems().get(0).getSkuName());

        String previewText = text(editor.getProductPreview());
        assertTrue(previewText.contains(Messages.get("preview.combo.badge")));
        assertTrue(previewText.contains(Messages.get("preview.combo.incomplete")));
    }

    @Test
    void switchingBackToSimpleRestoresItsSkuAndCustomizationTab() {
        ProductFormWithPreview editor = renderedEditor();
        ProductForm form = editor.getProductForm();

        form.getProductNameField().setValue("Paket Ayam");
        form.getProductTypeSelector().buttonFor(ProductType.COMBO).click();
        form.getComboCompositionSection().addGroup();
        form.getProductTypeSelector().buttonFor(ProductType.SIMPLE).click();

        assertEquals(ProductType.SIMPLE, form.getSelectedType());
        assertEquals(Messages.get("section.customization"), findTabSheet(form).getTabAt(1).getLabel());
        assertEquals("", form.getSkuSection().skuItems().get(0).getSkuName());
        assertEquals(1, form.getComboCompositionSection().groups().size(),
                "the combo draft is kept in memory while the SIMPLE tab is shown");
        assertFalse(text(editor.getProductPreview()).contains(Messages.get("preview.combo.incomplete")));
    }

    @Test
    void comboValidationPassesWithSkuAndComposition() throws Exception {
        ProductFormWithPreview editor = renderedEditor();
        ProductForm form = editor.getProductForm();
        form.getProductNameField().setValue("Paket Ayam");
        form.getProductTypeSelector().buttonFor(ProductType.COMBO).click();
        form.getSkuSection().load(List.of(comboSku(35_000)));
        ComboCompositionSection section = form.getComboCompositionSection();
        section.addGroup();
        ComboGroupDraft group = section.groups().get(0);
        group.setName("Drinks");
        section.addComponent(group, new ComboProductOption(1, 1001, "Es Teh", "DR-EST-01",
                "Drinks", Map.of(1, 6_000.0), null, ProductType.SIMPLE));

        assertTrue(form.currentComboRange().isComplete());
        assertTrue(form.validateComboForSave());

        var combo = form.buildComboPayload();
        assertEquals(1, combo.getGroups().size());
        assertEquals("Drinks", combo.getGroups().get(0).getName());
        assertEquals(1, combo.getGroups().get(0).getItems().size());
        assertEquals(1, combo.getGroups().get(0).getItems().get(0).getComponentProductId());
        assertEquals(1001, combo.getGroups().get(0).getItems().get(0).getComponentSkuId());

        ProductEventListener listener = new ProductEventListener();
        listener.setProductForm(form);
        ProductDto payload = listener.populatePayload();
        assertEquals(ProductType.COMBO, payload.getType());
        assertNotNull(payload.getCombo());
        assertEquals(1, payload.getCombo().getGroups().size());
        assertEquals(1, payload.getSkuDtos().size());

        String json = ObjectUtil.objectToJsonString(payload);
        assertTrue(json.contains("\"type\":\"COMBO\""), "payload must carry type COMBO: " + json);
        assertTrue(json.contains("\"combo\":{"), "payload must carry combo groups: " + json);
        assertTrue(json.contains("\"componentProductId\":1"), json);
        assertTrue(json.contains("\"componentSkuId\":1001"), json);
    }

    @Test
    void comboValidationRejectsMoreThanOneBaseSku() {
        ProductFormWithPreview editor = renderedEditor();
        ProductForm form = editor.getProductForm();
        form.getProductNameField().setValue("Paket Ayam");
        form.getProductTypeSelector().buttonFor(ProductType.COMBO).click();
        form.getSkuSection().load(List.of(comboSku(35_000), comboSku(40_000)));

        assertFalse(form.validateComboForSave());
    }

    @Test
    void comboSubmitPostsTheComboPayloadToTheCreateEndpoint() throws Exception {
        RestClientMenuService rest = mock(RestClientMenuService.class);
        ArgumentCaptor<ProductDto> payloadCaptor = ArgumentCaptor.forClass(ProductDto.class);
        when(rest.saveProduct(payloadCaptor.capture()))
                .thenReturn(Mono.just(RestAPIResponse.builder().httpStatus(201).build()));
        CategoryDto category = new CategoryDto();
        category.setId(1);
        category.setName("Combos");
        TierDto tier = new TierDto();
        tier.setId(1);
        tier.setName("Retail");
        BrandDto brand = new BrandDto();
        brand.setId(42);
        brand.setName("Demo Brand");
        ProductEditorContext context = ProductEditorContext.builder()
                .brandDto(brand)
                .categoryDtos(List.of(category))
                .tierDtos(List.of(tier))
                .build();
        ProductFormWithPreview editor = new ProductFormWithPreview(rest, null, context);
        ProductForm form = editor.getProductForm();
        renderLayout(form);
        form.getProductNameField().setValue("Paket Ayam");
        form.getProductTypeSelector().buttonFor(ProductType.COMBO).click();
        form.getSkuSection().load(List.of(comboSku(35_000)));
        ComboCompositionSection section = form.getComboCompositionSection();
        section.addGroup();
        ComboGroupDraft group = section.groups().get(0);
        group.setName("Drinks");
        group.setMaxSelect(1);
        section.addComponent(group, new ComboProductOption(1, 1001, "Es Teh", "DR-EST-01",
                "Drinks", Map.of(1, 6_000.0), null, ProductType.SIMPLE));

        new ProductPersistEventListener(form, rest, false).onComponentEvent(null);

        verify(rest).saveProduct(any());
        ProductDto payload = payloadCaptor.getValue();
        assertEquals(ProductType.COMBO, payload.getType());
        assertNotNull(payload.getCombo());
        assertEquals("Drinks", payload.getCombo().getGroups().get(0).getName());
        assertEquals(1001, payload.getCombo().getGroups().get(0).getItems().get(0).getComponentSkuId());
    }

    private static SkuDto comboSku(double price) {
        SkuDto sku = new SkuDto();
        sku.setName("COMBO-001");
        sku.setActive(true);
        SkuTierPriceDto tierPrice = new SkuTierPriceDto();
        tierPrice.setTierId(1);
        tierPrice.setPrice(price);
        sku.setSkuTierPriceDtos(List.of(tierPrice));
        return sku;
    }

    // ------------------------------------------------------------- helpers

    private static ProductFormWithPreview renderedEditor() {
        CategoryDto category = new CategoryDto();
        category.setId(1);
        category.setName("Combos");
        TierDto tier = new TierDto();
        tier.setId(1);
        tier.setName("Retail");
        BrandDto brand = new BrandDto();
        brand.setId(42);
        brand.setName("Demo Brand");
        ProductEditorContext context = ProductEditorContext.builder()
                .brandDto(brand)
                .categoryDtos(List.of(category))
                .tierDtos(List.of(tier))
                .build();
        ProductFormWithPreview editor = new ProductFormWithPreview(null, null, context);
        renderLayout(editor.getProductForm());
        return editor;
    }

    private static void renderLayout(ProductForm form) {
        try {
            Method method = ProductForm.class.getDeclaredMethod("renderLayout");
            method.setAccessible(true);
            method.invoke(form);
        } catch (InvocationTargetException e) {
            throw new AssertionError("renderLayout failed", e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("renderLayout unavailable", e);
        }
    }

    private static TabSheet findTabSheet(Component root) {
        if (root instanceof TabSheet tabSheet) {
            return tabSheet;
        }
        for (Component child : root.getChildren().toList()) {
            TabSheet found = findTabSheet(child);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static String text(Component root) {
        StringBuilder text = new StringBuilder(root.getElement().getText());
        for (Component child : root.getChildren().toList()) {
            text.append(' ').append(text(child));
        }
        return text.toString();
    }
}
