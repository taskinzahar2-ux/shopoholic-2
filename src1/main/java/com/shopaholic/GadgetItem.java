package com.shopaholic;

import java.util.List;
import java.util.Map;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Прибор: ПКМ - применить функцию, тратит прочность. */
public class GadgetItem extends Item {
    private static final Map<Item, Item> COOKING = Map.of(
            Items.BEEF, Items.COOKED_BEEF,
            Items.PORKCHOP, Items.COOKED_PORKCHOP,
            Items.CHICKEN, Items.COOKED_CHICKEN,
            Items.MUTTON, Items.COOKED_MUTTON,
            Items.RABBIT, Items.COOKED_RABBIT,
            Items.COD, Items.COOKED_COD,
            Items.SALMON, Items.COOKED_SALMON,
            Items.POTATO, Items.BAKED_POTATO,
            Items.KELP, Items.DRIED_KELP);

    private final Gadget gadget;

    public GadgetItem(Item.Properties props, Gadget gadget) {
        super(props);
        this.gadget = gadget;
    }

    public Gadget gadget() {
        return gadget;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = player.getItemInHand(hand);
        boolean ok = apply(level, player, hand);
        if (!ok) {
            return InteractionResult.FAIL;
        }
        level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.2f);
        player.displayClientMessage(Component.literal(gadget.ruName + ": готово!").withStyle(ChatFormatting.GREEN), true);
        EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
        stack.hurtAndBreak(1, player, slot);
        return InteractionResult.SUCCESS;
    }

    private static boolean fail(Player player, String message) {
        player.displayClientMessage(Component.literal(message).withStyle(ChatFormatting.RED), true);
        return false;
    }

    private boolean apply(Level level, Player player, InteractionHand hand) {
        InteractionHand other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;

        switch (gadget) {
            case AIR_CONDITIONER -> {
                player.clearFire();
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1200, 0));
                return true;
            }
            case SPEAKER -> {
                List<LivingEntity> list = level.getEntitiesOfClass(LivingEntity.class,
                        player.getBoundingBox().inflate(7.0), e -> e != player);
                for (LivingEntity e : list) {
                    Vec3 d = e.position().subtract(player.position()).normalize();
                    e.push(d.x * 1.6, 0.5, d.z * 1.6);
                    e.hurtMarked = true;
                }
                level.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 2.0f, 0.5f);
                return true;
            }
            case VACUUM -> {
                List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(12.0));
                if (items.isEmpty()) {
                    return fail(player, "Поблизости нечего собирать.");
                }
                for (ItemEntity it : items) {
                    it.setPos(player.getX(), player.getY(), player.getZ());
                }
                return true;
            }
            case MICROWAVE -> {
                ItemStack food = player.getItemInHand(other);
                Item cooked = COOKING.get(food.getItem());
                if (cooked == null) {
                    return fail(player, "Возьми сырую еду в другую руку.");
                }
                player.setItemInHand(other, new ItemStack(cooked, food.getCount()));
                return true;
            }
            case HAIRDRYER -> {
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 600, 0));
                return true;
            }
            case FAN -> {
                player.setDeltaMovement(player.getDeltaMovement().add(0, 1.1, 0));
                player.hurtMarked = true;
                player.fallDistance = 0;
                return true;
            }
            case IRON -> {
                ItemStack target = player.getItemInHand(other);
                if (!target.isDamaged()) {
                    return fail(player, "Возьми повреждённый предмет в другую руку.");
                }
                target.setDamageValue(Math.max(0, target.getDamageValue() - 150));
                return true;
            }
            case FRIDGE -> {
                if (!player.getFoodData().needsFood()) {
                    return fail(player, "Ты не голоден.");
                }
                player.getFoodData().eat(6, 0.8f);
                return true;
            }
            case COFFEE -> {
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
                if (player.getFoodData().needsFood()) {
                    player.getFoodData().eat(2, 0.3f);
                }
                return true;
            }
            case LAMP -> {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 6000, 0));
                return true;
            }
            case HUMIDIFIER -> {
                player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 3600, 0));
                return true;
            }
            case TV -> {
                List<LivingEntity> list = level.getEntitiesOfClass(LivingEntity.class,
                        player.getBoundingBox().inflate(30.0), e -> e != player);
                for (LivingEntity e : list) {
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 600, 0));
                }
                return true;
            }
            case CONSOLE -> {
                player.addEffect(new MobEffectInstance(MobEffects.LUCK, 6000, 0));
                return true;
            }
            case DRONE -> {
                Vec3 look = player.getLookAngle();
                player.setDeltaMovement(look.x * 2.2, look.y * 2.2 + 0.3, look.z * 2.2);
                player.hurtMarked = true;
                player.fallDistance = 0;
                return true;
            }
            case WASHER -> {
                player.removeAllEffects();
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 1));
                return true;
            }
        }
        return false;
    }
}
