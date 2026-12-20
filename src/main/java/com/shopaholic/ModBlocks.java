package com.shopaholic;

import java.util.function.Function;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class ModBlocks {
    private ModBlocks() {}

    public static final Block SHOP = register("shop", ShopBlock::new);
    public static final Block SLOT_MACHINE = register("slot_machine", SlotMachineBlock::new);
    public static final Block COIN_FLIP = register("coin_flip", CoinFlipBlock::new);
    public static final Block BRONZE_CASE = register("bronze_case", p -> new CaseBlock(p, 0));
    public static final Block SILVER_CASE = register("silver_case", p -> new CaseBlock(p, 1));
    public static final Block GOLD_CASE = register("gold_case", p -> new CaseBlock(p, 2));

    public static Block caseBlock(int tier) {
        return tier == 0 ? BRONZE_CASE : tier == 1 ? SILVER_CASE : GOLD_CASE;
    }

    private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory) {
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, ShopaholicMod.id(name));
        BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
                .setId(blockKey)
                .strength(3.0f)
                .sound(SoundType.METAL)
                .lightLevel(state -> 7);
        Block block = Registry.register(BuiltInRegistries.BLOCK, blockKey, factory.apply(props));

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, ShopaholicMod.id(name));
        Registry.register(BuiltInRegistries.ITEM, itemKey,
                new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
        return block;
    }

    public static void init() {
    }
}
