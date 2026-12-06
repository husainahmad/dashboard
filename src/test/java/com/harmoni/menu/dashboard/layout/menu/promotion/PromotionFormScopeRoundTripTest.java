package com.harmoni.menu.dashboard.layout.menu.promotion;

import com.harmoni.menu.dashboard.dto.BrandDto;
import com.harmoni.menu.dashboard.dto.ChainDto;
import com.harmoni.menu.dashboard.dto.PromotionDto;
import com.harmoni.menu.dashboard.dto.PromotionScopeDto;
import com.harmoni.menu.dashboard.dto.StoreDto;
import com.harmoni.menu.dashboard.layout.enums.PromotionScopeType;
import com.harmoni.menu.dashboard.layout.enums.PromotionType;
import com.harmoni.menu.dashboard.layout.organization.FormAction;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.select.Select;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Guards the promotion scope round trip with the menu service.
 *
 * <p>The menu stores one {@code promotion_scope} row per brand, chain or store. The
 * dashboard used to put the whole selection on the promotion and its targets, fields
 * the menu does not model, so every scope saved from the editor was dropped and the
 * promotion ran globally.</p>
 */
class PromotionFormScopeRoundTripTest {

    @Test
    void aBrandScopedPromotion_submitsOneBrandScopeRow() throws Exception {
        PromotionForm form = newForm(FormAction.CREATE, null);
        applyBrands(form, brand(7, "Kopi Harmoni"), brand(9, "Tea House"));
        brandSelect(form).setValue(offeredOption(brandSelect(form), "Tea House"));

        List<PromotionScopeDto> scopes = form.buildAggregate().getScopes();

        assertEquals(1, scopes.size(), "a brand scope is a single row");
        assertEquals(PromotionScopeType.BRAND, scopes.getFirst().getScopeType());
        assertEquals(9L, scopes.getFirst().getScopeId());
    }

    @Test
    void aStoreScopedPromotion_submitsOneRowPerStore() throws Exception {
        PromotionForm form = newForm(FormAction.CREATE, null);
        scopeSelect(form).setValue(PromotionScopeType.STORE);
        storeSelect(form).setItems(store(3, "Bintara"), store(4, "Sunter"));
        storeSelect(form).setValue(Set.of(store(3, "Bintara"), store(4, "Sunter")));

        List<PromotionScopeDto> scopes = form.buildAggregate().getScopes();

        assertEquals(2, scopes.size(), "each store has its own promotion_scope row");
        assertEquals(List.of(3L, 4L), scopes.stream()
                .map(PromotionScopeDto::getScopeId).sorted().toList());
        assertEquals(Set.of(PromotionScopeType.STORE), scopes.stream()
                .map(PromotionScopeDto::getScopeType)
                .collect(java.util.stream.Collectors.toSet()));
    }

    @Test
    void editingABrandScopedPromotion_restoresTheBrand() throws Exception {
        PromotionForm form = newForm(FormAction.EDIT,
                promotion(7, new PromotionScopeDto(PromotionScopeType.BRAND, 9L)));
        applyBrands(form, brand(7, "Kopi Harmoni"), brand(9, "Tea House"));

        assertEquals(PromotionScopeType.BRAND, scopeSelect(form).getValue());
        assertEquals("Tea House", brandSelect(form).getValue().getName(),
                "the brand named in the saved scope row has to be put back");
    }

    @Test
    void editingAChainScopedPromotion_restoresTheChain() throws Exception {
        PromotionForm form = newForm(FormAction.EDIT,
                promotion(7, new PromotionScopeDto(PromotionScopeType.CHAIN, 1L)));
        applyBrands(form, brand(7, "Kopi Harmoni"));
        applyChains(form, chain(1, "Harmoni Coffee"), chain(2, "Tea House"));

        assertEquals(PromotionScopeType.CHAIN, scopeSelect(form).getValue());
        assertEquals("Harmoni Coffee", chainSelect(form).getValue().getName());
    }

    @Test
    void editingAStoreScopedPromotion_restoresTheStores() throws Exception {
        PromotionForm form = newForm(FormAction.EDIT,
                promotion(7,
                        new PromotionScopeDto(PromotionScopeType.STORE, 3L),
                        new PromotionScopeDto(PromotionScopeType.STORE, 4L)));
        applyBrands(form, brand(7, "Kopi Harmoni"));
        applyChains(form, chain(1, "Harmoni Coffee"));
        applyStores(form, store(3, "Bintara"), store(4, "Sunter"));

        assertEquals(PromotionScopeType.STORE, scopeSelect(form).getValue());
        assertEquals(Set.of(3, 4), storeSelect(form).getValue().stream()
                .map(StoreDto::getId).collect(java.util.stream.Collectors.toSet()));
    }

    private static PromotionDto promotion(Integer brandId, PromotionScopeDto... scopes) {
        return PromotionDto.builder()
                .id(12L)
                .brandId(brandId)
                .name("Lunch special")
                .code("LUNCH")
                .promotionType(PromotionType.PERCENTAGE)
                .priority(1)
                .scopes(new java.util.ArrayList<>(List.of(scopes)))
                .build();
    }

    private static BrandDto brand(Integer id, String name) {
        BrandDto brand = new BrandDto();
        brand.setId(id);
        brand.setName(name);
        return brand;
    }

    private static ChainDto chain(Integer id, String name) {
        ChainDto chain = new ChainDto();
        chain.setId(id);
        chain.setName(name);
        return chain;
    }

    private static StoreDto store(Integer id, String name) {
        StoreDto store = new StoreDto();
        store.setId(id);
        store.setName(name);
        return store;
    }

    private static <T> T offeredOption(Select<T> field, String name) {
        return field.getListDataView().getItems()
                .filter(option -> name.equals(nameOf(option)))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no option called " + name + " is on offer"));
    }

    private static String nameOf(Object option) {
        if (option instanceof BrandDto brand) {
            return brand.getName();
        }
        if (option instanceof StoreDto store) {
            return store.getName();
        }
        return null;
    }

    private static void applyBrands(PromotionForm form, BrandDto... brands) throws Exception {
        invoke(form, "applyBrands", List.class, List.of(brands));
    }

    private static void applyChains(PromotionForm form, ChainDto... chains) throws Exception {
        invoke(form, "applyChains", List.class, List.of(chains));
    }

    private static void applyStores(PromotionForm form, StoreDto... stores) throws Exception {
        invoke(form, "applyStores", List.class, List.of(stores));
    }

    @SuppressWarnings("unchecked")
    private static Select<PromotionScopeType> scopeSelect(PromotionForm form) throws Exception {
        return (Select<PromotionScopeType>) field(form, "scopeSelect");
    }

    @SuppressWarnings("unchecked")
    private static Select<BrandDto> brandSelect(PromotionForm form) throws Exception {
        return (Select<BrandDto>) field(form, "brandSelect");
    }

    @SuppressWarnings("unchecked")
    private static Select<ChainDto> chainSelect(PromotionForm form) throws Exception {
        return (Select<ChainDto>) field(form, "chainSelect");
    }

    @SuppressWarnings("unchecked")
    private static MultiSelectComboBox<StoreDto> storeSelect(PromotionForm form) throws Exception {
        return (MultiSelectComboBox<StoreDto>) field(form, "storeSelect");
    }

    private static Object field(PromotionForm form, String name) throws Exception {
        Field declared = PromotionForm.class.getDeclaredField(name);
        declared.setAccessible(true);
        return declared.get(form);
    }

    private static PromotionForm newForm(FormAction formAction, PromotionDto promotion) throws Exception {
        PromotionForm form = new PromotionForm(null, null, null, null,
                PromotionEditorContext.builder().formAction(formAction).promotionDto(promotion).build());
        invoke(form, "configureFields");
        invoke(form, "configureSpecialPriceGrid");
        invoke(form, "addValidation");
        invoke(form, "addFields");
        invoke(form, "restoreBean");
        return form;
    }

    private static void invoke(PromotionForm form, String name) throws Exception {
        Method method = PromotionForm.class.getDeclaredMethod(name);
        method.setAccessible(true);
        method.invoke(form);
    }

    private static void invoke(PromotionForm form, String name, Class<?> parameter, Object argument)
            throws Exception {
        Method method = PromotionForm.class.getDeclaredMethod(name, parameter);
        method.setAccessible(true);
        method.invoke(form, argument);
    }
}
