package com.shopaholic;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public final class ModItems {
    private ModItems() {}

    public static final Item PHONE = register("phone", Rarity.RARE, 1, PhoneItem::new);

    public static final Item KEY_APARTMENT = register("key_apartment", Rarity.RARE, 16,
            p -> new HouseKeyItem(p, HouseBuilder.Type.APARTMENT));
    public static final Item KEY_STUDIO = register("key_studio", Rarity.EPIC, 16,
            p -> new HouseKeyItem(p, HouseBuilder.Type.STUDIO));
    public static final Item KEY_MANSION = register("key_mansion", Rarity.EPIC, 16,
            p -> new HouseKeyItem(p, HouseBuilder.Type.MANSION));

    public static final Map<Gadget, Item> GADGETS = new EnumMap<>(Gadget.class);

    static {
        for (Gadget g : Gadget.values()) {
            ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ShopaholicMod.id(g.id));
            Item.Properties props = new Item.Properties().setId(key).rarity(Rarity.UNCOMMON);
            props = g.durability > 0 ? props.durability(g.durability) : props.stacksTo(1);
            Item item = new GadgetItem(props, g);
            GADGETS.put(g, Registry.register(BuiltInRegistries.ITEM, key, item));
        }
    }

    public static Item gadget(Gadget g) {
        return GADGETS.get(g);
    }

    private static Item register(String name, Rarity rarity, int stackSize, Function<Item.Properties, Item> factory) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ShopaholicMod.id(name));
        Item item = factory.apply(new Item.Properties().setId(key).rarity(rarity).stacksTo(stackSize));
        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }

    public static void init() {
    }
}
