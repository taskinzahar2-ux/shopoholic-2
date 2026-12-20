package com.shopaholic;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Цены продажи в телефоне: любой предмет можно продать. */
public final class Prices {
    private Prices() {}

    private static Map<Item, Double> table;

    private static Map<Item, Double> table() {
        if (table == null) {
            Map<Item, Double> m = new HashMap<>();
            m.put(Items.DIAMOND, 40.0);
            m.put(Items.EMERALD, 10.0);
            m.put(Items.GOLD_INGOT, 5.0);
            m.put(Items.IRON_INGOT, 2.0);
            m.put(Items.COPPER_INGOT, 1.0);
            m.put(Items.COAL, 1.0);
            m.put(Items.REDSTONE, 1.0);
            m.put(Items.LAPIS_LAZULI, 1.0);
            m.put(Items.NETHERITE_INGOT, 200.0);
            m.put(Items.NETHERITE_SCRAP, 60.0);
            m.put(Items.GOLD_BLOCK, 45.0);
            m.put(Items.IRON_BLOCK, 18.0);
            m.put(Items.EMERALD_BLOCK, 90.0);
            m.put(Items.DIAMOND_BLOCK, 360.0);
            m.put(Items.GOLDEN_APPLE, 30.0);
            m.put(Items.ENCHANTED_GOLDEN_APPLE, 300.0);
            m.put(Items.TOTEM_OF_UNDYING, 150.0);
            m.put(Items.ELYTRA, 250.0);
            m.put(Items.NETHER_STAR, 400.0);
            m.put(Items.ENDER_PEARL, 6.0);
            m.put(Items.BREAD, 1.0);
            m.put(ModItems.KEY_APARTMENT, 3000.0);
            m.put(ModItems.KEY_STUDIO, 15000.0);
            m.put(ModItems.KEY_MANSION, 80000.0);
            m.put(ModBlocks.BRONZE_CASE.asItem(), 25.0);
            m.put(ModBlocks.SILVER_CASE.asItem(), 100.0);
            m.put(ModBlocks.GOLD_CASE.asItem(), 400.0);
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
                case COMMON -> 0.25;
                case UNCOMMON -> 2.0;
                case RARE -> 8.0;
                case EPIC -> 25.0;
            };
            if (stack.isEnchanted()) {
                unit *= 3;
            }
        }
        return (int) Math.floor(unit * stack.getCount());
    }
}
