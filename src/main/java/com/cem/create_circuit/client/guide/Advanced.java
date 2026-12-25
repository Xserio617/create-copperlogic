package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.client.guide.GuideChapters.Chapter;
import com.cem.create_circuit.client.guide.GuidePage.Element;
import com.cem.create_circuit.client.guide.GuidePage.Paragraph;
import com.cem.create_circuit.client.guide.GuidePage.Title;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The last topic of the handbook: everything of the editor, one by one. */
final class Advanced {

    private Advanced() {
    }

    /** What each chapter explains, in the order of the book. */
    static Map<String, List<Topic>> topics() {
        Map<String, List<Topic>> all = new LinkedHashMap<>();
        all.put("board", AdvancedBoard.topics());
        all.put("wiring", AdvancedWiring.topics());
        all.put("logic", AdvancedLogic.topics());
        all.put("memory", AdvancedMemory.topics());
        all.put("math", AdvancedMath.topics());
        all.put("panel", AdvancedPanel.topics());
        all.put("analog", AdvancedAnalog.topics());
        all.put("world", AdvancedWorld.topics());
        all.put("computer", AdvancedComputer.topics());
        return all;
    }

    static List<Chapter> chapters() {
        Map<String, Supplier<? extends Item>> icons = Map.of("board", Reg.COPPER_CLAD_PLATE, "wiring", Reg.CABLE_ITEM, "logic", Reg.PARTS_LOGIC,
                "memory", () -> Items.CLOCK, "math", () -> Items.COMPARATOR, "panel", () -> Items.LEVER, "analog", Reg.RESISTOR_ITEM,
                "world", () -> Items.REDSTONE, "computer", Reg.SCREEN_ITEM);
        List<Chapter> out = new ArrayList<>();
        topics().forEach((id, topics) -> {
            Supplier<ItemStack> icon = () -> new ItemStack(icons.get(id).get());
            String key = "guide.create_circuit.ch.adv_" + id;
            List<Element> index = new ArrayList<>(), pages = new ArrayList<>();
            index.add(new Title(key, icon));
            index.add(new Paragraph("guide.create_circuit.adv.h.index"));
            for (Topic t : topics) {
                index.add(t.link());
                pages.addAll(t.elements);
            }
            out.add(new Chapter("adv_" + id, key, icon, index, pages));
        });
        return out;
    }
}
