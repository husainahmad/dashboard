package com.harmoni.menu.dashboard.layout.menu.product;

import com.harmoni.menu.dashboard.model.ProductType;
import com.harmoni.menu.dashboard.util.Messages;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.textfield.NumberField;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComboCompositionSectionTest {

    @Test
    void startsEmptyRatherThanWithHardcodedGroups() {
        ComboCompositionSection section = new ComboCompositionSection(null);

        assertTrue(section.groups().isEmpty());
        assertTrue(text(section.getLayout()).contains(Messages.get("combo.empty")));
    }

    @Test
    void addingAGroupCreatesAnExpandedOptionalGroupAndNotifies() {
        AtomicInteger changes = new AtomicInteger();
        ComboCompositionSection section = new ComboCompositionSection(changes::incrementAndGet);

        section.addGroup();

        assertEquals(1, changes.get());
        assertEquals(1, section.groups().size());
        ComboGroupDraft added = section.groups().get(0);
        assertFalse(added.isRequired());
        assertEquals(0, added.getMinSelect());
        assertEquals(1, added.getMaxSelect());
        assertTrue(added.isExpanded());
    }

    @Test
    void addingAComponentAcceptsOnlySimpleProductsOnce() {
        AtomicInteger changes = new AtomicInteger();
        ComboCompositionSection section = new ComboCompositionSection(changes::incrementAndGet);
        section.addGroup();
        ComboGroupDraft group = section.groups().get(0);

        section.addComponent(group, option("Es Teh", ProductType.SIMPLE));
        section.addComponent(group, option("Es Teh", ProductType.SIMPLE));
        section.addComponent(group, option("Paket Hemat", ProductType.COMBO));

        assertEquals(1, group.getComponents().size());
        assertEquals("Es Teh", group.getComponents().get(0).getName());
        assertEquals(2, changes.get(), "one for the group, one for the accepted component");
    }

    @Test
    void removingAndReorderingGroupsUpdatesTheOrderedList() {
        AtomicInteger changes = new AtomicInteger();
        ComboCompositionSection section = new ComboCompositionSection(changes::incrementAndGet);
        section.addGroup();
        section.addGroup();
        section.addGroup();
        section.groups().get(0).setName("A");
        section.groups().get(1).setName("B");
        section.groups().get(2).setName("C");

        section.moveGroup(0, 1);
        assertEquals("B", section.groups().get(0).getName());
        assertEquals("A", section.groups().get(1).getName());

        section.removeGroup(2);
        assertEquals(2, section.groups().size());
        assertEquals(5, changes.get());
    }

    @Test
    void removingAComponentUpdatesTheGroup() {
        AtomicInteger changes = new AtomicInteger();
        ComboCompositionSection section = new ComboCompositionSection(changes::incrementAndGet);
        section.addGroup();
        ComboGroupDraft group = section.groups().get(0);
        section.addComponent(group, option("Es Teh", ProductType.SIMPLE));
        section.addComponent(group, option("Milo", ProductType.SIMPLE));

        section.removeComponent(group, group.getComponents().get(1));

        assertEquals(1, group.getComponents().size());
        assertEquals(4, changes.get());
    }

    @Test
    void editingAnExtraChargeFieldUpdatesTheDraftAndNotifies() {
        AtomicInteger changes = new AtomicInteger();
        ComboCompositionSection section = new ComboCompositionSection(changes::incrementAndGet);
        section.addGroup();
        ComboGroupDraft group = section.groups().get(0);
        section.addComponent(group, option("Es Teh", ProductType.SIMPLE));
        section.addComponent(group, option("Lemon Tea", ProductType.SIMPLE));

        List<NumberField> extraFields = new ArrayList<>();
        collect(section.getLayout(), NumberField.class, extraFields);
        extraFields.get(1).setValue(4_000.0);

        ComboComponentDraft lemonTea = group.getComponents().get(1);
        assertEquals("Lemon Tea", lemonTea.getName());
        assertEquals(4_000, lemonTea.getExtraCharge());
        assertEquals(4, changes.get());
    }

    @Test
    void groupExpandToggleDoesNotMarkTheFormDirty() {
        ComboCompositionSection section = new ComboCompositionSection(null);
        section.addGroup();

        ComboGroupDraft first = section.groups().get(0);
        first.setExpanded(false);

        assertFalse(first.isExpanded());
    }

    @Test
    void buildsUpsertPayloadWithGroupsItemsAndExtraChargeRules() {
        ComboCompositionSection section = new ComboCompositionSection(null);
        section.addGroup();
        ComboGroupDraft group = section.groups().get(0);
        group.setName("Drinks");
        group.setRequired(true);
        group.setMinSelect(1);
        group.setMaxSelect(2);
        ComboProductOption tea = new ComboProductOption(1, 1001, "Es Teh", "DR-EST-01",
                "Drinks", java.util.Map.of(1, 6_000.0), null, ProductType.SIMPLE);
        ComboProductOption lemon = new ComboProductOption(2, 1002, "Lemon Tea", "DR-LMT-02",
                "Drinks", java.util.Map.of(1, 9_000.0), null, ProductType.SIMPLE);
        section.addComponent(group, tea);
        section.addComponent(group, lemon);
        group.getComponents().get(1).setExtraCharge(3_000.0);

        var payload = section.toUpsertDto();

        assertEquals(1, payload.getGroups().size());
        var groupDto = payload.getGroups().get(0);
        assertEquals("Drinks", groupDto.getName());
        assertEquals(true, groupDto.getRequired());
        assertEquals(1, groupDto.getMinSelect());
        assertEquals(2, groupDto.getMaxSelect());
        assertEquals(2, groupDto.getItems().size());
        assertEquals(1001, groupDto.getItems().get(0).getComponentSkuId());
        assertEquals(1002, groupDto.getItems().get(1).getComponentSkuId());
        assertEquals(1, payload.getPriceRules().size());
        assertEquals(3_000.0, payload.getPriceRules().get(0).getAmount().doubleValue());
        assertEquals(groupDto.getId(), payload.getPriceRules().get(0).getGroupId());
        assertEquals(groupDto.getItems().get(1).getId(), payload.getPriceRules().get(0).getItemId());
    }

    @Test
    void loadsSavedGroupsBackIntoDrafts() {
        ComboCompositionSection section = new ComboCompositionSection(null);
        var groupDto = new com.harmoni.menu.dashboard.dto.ProductComboGroupDto();
        groupDto.setName("Main");
        groupDto.setRequired(true);
        groupDto.setMinSelect(1);
        groupDto.setMaxSelect(1);
        var itemDto = new com.harmoni.menu.dashboard.dto.ProductComboGroupItemDto();
        itemDto.setComponentProductId(5);
        itemDto.setComponentSkuId(55);
        itemDto.setComponentProductName("Ayam Goreng");
        itemDto.setComponentSkuName("MC-AYG-01");
        itemDto.setDefaultQty(1);
        itemDto.setExtraCharge(new java.math.BigDecimal("2500"));
        groupDto.setItems(java.util.List.of(itemDto));

        section.loadFromGroups(java.util.List.of(groupDto));

        assertEquals(1, section.groups().size());
        ComboGroupDraft group = section.groups().get(0);
        assertEquals("Main", group.getName());
        assertEquals(1, group.getComponents().size());
        ComboComponentDraft component = group.getComponents().get(0);
        assertEquals(5, component.getProductId());
        assertEquals(55, component.getSkuId());
        assertEquals("Ayam Goreng", component.getName());
        assertEquals("MC-AYG-01", component.getSku());
        assertEquals(2_500.0, component.getExtraCharge());
    }

    private static ComboProductOption option(String name, ProductType type) {
        return new ComboProductOption(name.hashCode(), name.hashCode(), name, "SKU-" + name,
                "Category", java.util.Map.of(1, 10_000.0), null, type);
    }

    private static String text(Component root) {
        StringBuilder text = new StringBuilder(root.getElement().getText());
        for (Component child : root.getChildren().toList()) {
            text.append(' ').append(text(child));
        }
        return text.toString();
    }

    private static <T extends Component> void collect(Component root, Class<T> type, List<T> sink) {
        for (Component child : root.getChildren().toList()) {
            if (type.isInstance(child)) {
                sink.add(type.cast(child));
            }
            collect(child, type, sink);
        }
    }
}
