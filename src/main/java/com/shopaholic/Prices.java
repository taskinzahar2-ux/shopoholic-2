package com.shopaholic;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Цены продажи в телефоне (в рублях): любой предмет можно продать. */
public final class Prices {
    private Prices() {}

    private static Map<Item, Double> table;

    private static Map<Item, Double> table() {
        if (table == null) {
            Map<Item, Double> m = new HashMap<>();
            m.put(Items.DIAMOND, 1500.0);
            m.put(Items.EMERALD, 400.0);
            m.put(Items.GOLD_INGOT, 250.0);
            m.put(Items.IRON_INGOT, 100.0);
            m.put(Items.COPPER_INGOT, 40.0);
            m.put(Items.COAL, 30.0);
            m.put(Items.REDSTONE, 30.0);
            m.put(Items.LAPIS_LAZULI, 40.0);
            m.put(Items.NETHERITE_INGOT, 12000.0);
            m.put(Items.NETHERITE_SCRAP, 3000.0);
            m.put(Items.GOLD_BLOCK, 2200.0);
            m.put(Items.IRON_BLOCK, 900.0);
            m.put(Items.EMERALD_BLOCK, 3600.0);
            m.put(Items.DIAMOND_BLOCK, 13000.0);
            m.put(Items.GOLDEN_APPLE, 1200.0);
            m.put(Items.ENCHANTED_GOLDEN_APPLE, 15000.0);
            m.put(Items.TOTEM_OF_UNDYING, 8000.0);
            m.put(Items.ELYTRA, 20000.0);
            m.put(Items.NETHER_STAR, 25000.0);
            m.put(Items.ENDER_PEARL, 300.0);
            m.put(Items.BREAD, 20.0);
            m.put(ModItems.KEY_APARTMENT, 600000.0);
            m.put(ModItems.KEY_STUDIO, 1500000.0);
            m.put(ModItems.KEY_MANSION, 4000000.0);
            for (int t = 0; t < 5; t++) {
                m.put(ModBlocks.caseBlock(t).asItem(), CasePools.PRICES[t] * 0.4);
            }
            for (Gadget g : Gadget.values()) {
                m.put(ModItems.gadget(g), g.price / 2.0);
            }
            table = m;
        }
        return table;
    }

    public static int total(ItemStack stack) {
        if (stack.isEmpty() || stack.is(ModItems.PHONE)) {
            return 0;
        }
        Double known = table().get(stack.getItem());
        double unit;
        if (known != null) {
            unit = known;
        } else {
            unit = switch (stack.getRarity()) {
                case COMMON -> 2.0;
                case UNCOMMON -> 100.0;
                case RARE -> 400.0;
                case EPIC -> 1500.0;
            };
            if (stack.isEnchanted()) {
                unit *= 3;
            }
        }
        return (int) Math.floor(unit * stack.getCount());
    }
}
