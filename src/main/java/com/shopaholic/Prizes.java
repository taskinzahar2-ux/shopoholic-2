package com.shopaholic;

import java.util.List;
import java.util.function.Function;

import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Призы из кейсов. tier: 0 = бронзовый, 1 = серебряный, 2 = золотой. */
public final class Prizes {
    private Prizes() {}

    public record Prize(ItemStack icon, int coins, ItemStack give) {
        public void award(ServerPlayer player) {
            if (coins > 0) {
                Coins.add(player, coins);
            }
            if (give != null) {
                Coins.giveItem(player, give.copy());
            }
        }

        public boolean isKey() {
            return give != null && give.getItem() instanceof HouseKeyItem;
        }
    }

    private record W(int weight, Function<RandomSource, Prize> make) {}

    private static Prize stack(ItemStack s) {
        return new Prize(s.copy(), 0, s);
    }

    private static Prize coinPrize(int n) {
        return new Prize(Gui.icon(Items.GOLD_NUGGET, Gui.text("+" + n + " монет", ChatFormatting.GOLD)), n, null);
    }

    private static W item(int weight, Item item, int min, int max) {
        return new W(weight, r -> stack(new ItemStack(item, min + r.nextInt(max - min + 1))));
    }

    private static W coins(int weight, int min, int max) {
        return new W(weight, r -> coinPrize(min + r.nextInt(max - min + 1)));
    }

    private static W gadget(int weight) {
        return new W(weight, r -> {
            Gadget[] all = Gadget.values();
            return stack(new ItemStack(ModItems.gadget(all[r.nextInt(all.length)])));
        });
    }

    private static List<W> table(int tier) {
        return switch (tier) {
            case 0 -> List.of(
                    coins(18, 20, 80),
                    item(14, Items.BREAD, 1, 3),
                    item(12, Items.COAL, 2, 6),
                    item(12, Items.STICK, 1, 8),
                    item(10, Items.DIRT, 1, 1),
                    item(8, Items.IRON_INGOT, 1, 3),
                    item(6, Items.GOLD_INGOT, 1, 2),
                    item(5, Items.EMERALD, 1, 1),
                    item(3, Items.DIAMOND, 1, 1),
                    gadget(4),
                    item(1, Items.GOLDEN_APPLE, 1, 1));
            case 1 -> List.of(
                    coins(18, 100, 300),
                    item(12, Items.IRON_INGOT, 3, 8),
                    item(10, Items.GOLD_INGOT, 2, 6),
                    item(8, Items.REDSTONE, 4, 12),
                    item(8, Items.LAPIS_LAZULI, 4, 10),
                    item(8, Items.EMERALD, 1, 4),
                    item(7, Items.DIAMOND, 1, 2),
                    item(6, Items.GOLDEN_APPLE, 1, 1),
                    gadget(10),
                    item(2, Items.ENDER_PEARL, 1, 2));
            default -> List.of(
                    coins(20, 400, 1200),
                    item(15, Items.DIAMOND, 2, 5),
                    item(12, Items.EMERALD, 5, 12),
                    item(10, Items.GOLD_BLOCK, 1, 2),
                    item(8, Items.ENCHANTED_GOLDEN_APPLE, 1, 1),
                    item(8, Items.NETHERITE_SCRAP, 1, 3),
                    item(6, Items.TOTEM_OF_UNDYING, 1, 1),
                    item(6, Items.NETHERITE_INGOT, 1, 1),
                    item(5, Items.ELYTRA, 1, 1),
                    item(2, Items.NETHER_STAR, 1, 1),
                    gadget(10));
        };
    }

    /** Обычный приз из таблицы (без ключей) - используется и для анимации. */
    public static Prize rollTable(int tier, RandomSource r) {
        List<W> table = table(tier);
        int total = 0;
        for (W w : table) total += w.weight();
        int pick = r.nextInt(total);
        for (W w : table) {
            pick -= w.weight();
            if (pick < 0) {
                return w.make().apply(r);
            }
        }
        return coinPrize(10);
    }

    /** Настоящий приз: сначала редкие ключи от жилья, потом обычная таблица. */
    public static Prize roll(int tier, RandomSource r) {
        if (tier == 2) {
            if (r.nextInt(500) == 0) return stack(new ItemStack(ModItems.KEY_MANSION));   // 0.2%
            if (r.nextInt(100) == 0) return stack(new ItemStack(ModItems.KEY_STUDIO));    // ~1%
            if (r.nextInt(25) == 0) return stack(new ItemStack(ModItems.KEY_APARTMENT));  // ~4%
        } else if (tier == 1) {
            if (r.nextInt(150) == 0) return stack(new ItemStack(ModItems.KEY_APARTMENT)); // ~0.7%
        }
        return rollTable(tier, r);
    }
}
