package com.shopaholic;

import java.util.List;
import java.util.Map;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Прибор: ПКМ - применить мемную функцию. */
public class GadgetItem extends Item {
    private static final int FAIL = 0;
    private static final int OK = 1;
    private static final int OK_FREE = 2; // успех без траты прочности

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
        if (!(player instanceof ServerPlayer sp)) {
            return InteractionResult.PASS;
        }
        ItemStack stack = player.getItemInHand(hand);
        int res = apply((ServerLevel) level, sp, hand);
        if (res == FAIL) {
            return InteractionResult.FAIL;
        }
        if (gadget != Gadget.SPINNER) {
            level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.2f);
            Msg.bar(player, gadget.ruName + ": готово!", ChatFormatting.GREEN);
        }
        if (res == OK && stack.isDamageableItem()) {
            EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
            stack.hurtAndBreak(1, player, slot);
        }
        return InteractionResult.SUCCESS;
    }

    private static int fail(Player player, String message) {
        Msg.bar(player, message, ChatFormatting.RED);
        return FAIL;
    }

    private int apply(ServerLevel level, ServerPlayer player, InteractionHand hand) {
        InteractionHand other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        MinecraftServer server = level.getServer();
        RandomSource rnd = level.getRandom();

        switch (gadget) {
            case AIR_CONDITIONER -> {
                BlockPos c = player.blockPosition();
                int radius = 9;
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (dx * dx + dz * dz > radius * radius) continue;
                        int x = c.getX() + dx;
                        int z = c.getZ() + dz;
                        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                        BlockPos top = new BlockPos(x, y, z);
                        BlockPos below = top.below();
                        BlockState bs = level.getBlockState(below);
                        if (bs.is(Blocks.WATER)) {
                            level.setBlock(below, Blocks.ICE.defaultBlockState(), 3);
                        } else if (level.getBlockState(top).isAir() && bs.isFaceSturdy(level, below, Direction.UP)) {
                            level.setBlock(top, Blocks.SNOW.defaultBlockState(), 3);
                        }
                    }
                }
                List<LivingEntity> list = level.getEntitiesOfClass(LivingEntity.class,
                        player.getBoundingBox().inflate(radius), e -> e != player);
                for (LivingEntity e : list) {
                    e.setTicksFrozen(300);
                }
                level.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 1.5, player.getZ(),
                        300, 5.0, 2.0, 5.0, 0.05);
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 2.0f, 0.6f);
                ItemStack ice = new ItemStack(Items.BLUE_ICE);
                ice.set(DataComponents.CUSTOM_NAME,
                        Component.literal("Ледышка (бывший кондиционер)").withStyle(ChatFormatting.AQUA));
                player.setItemInHand(hand, ice);
                Msg.bar(player, "Кондиционер переморозил всё и сам превратился в лёд!", ChatFormatting.AQUA);
                return OK_FREE;
            }
            case SPINNER -> {
                Spinner.press(player);
                return OK_FREE;
            }
            case VACUUM -> {
                List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(15.0));
                List<LivingEntity> mobs = level.getEntitiesOfClass(LivingEntity.class,
                        player.getBoundingBox().inflate(15.0), e -> e != player && !(e instanceof Player));
                if (items.isEmpty() && mobs.isEmpty()) {
                    return fail(player, "Поблизости нечего засасывать.");
                }
                for (ItemEntity it : items) {
                    it.setPos(player.getX(), player.getY(), player.getZ());
                }
                int n = 0;
                for (LivingEntity e : mobs) {
                    if (n++ >= 40) break;
                    e.setPos(player.getX() + (rnd.nextDouble() - 0.5) * 3, player.getY(), player.getZ() + (rnd.nextDouble() - 0.5) * 3);
                    e.hurtMarked = true;
                }
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY() + 1, player.getZ(),
                        80, 2.0, 1.0, 2.0, 0.2);
                level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.5f, 0.5f);
                return OK;
            }
            case MICROWAVE -> {
                ItemStack food = player.getItemInHand(other);
                Item cooked = COOKING.get(food.getItem());
                if (cooked == null) {
                    return fail(player, "Возьми сырую еду в другую руку.");
                }
                int count = Math.min(food.getCount() * 2, cooked.getDefaultMaxStackSize());
                player.setItemInHand(other, new ItemStack(cooked, count));
                return OK;
            }
            case HAIRDRYER -> {
                BlockPos c = player.blockPosition();
                int removed = 0;
                int r = 6;
                for (int dx = -r; dx <= r; dx++) {
                    for (int dy = -r; dy <= r; dy++) {
                        for (int dz = -r; dz <= r; dz++) {
                            if (dx * dx + dy * dy + dz * dz > r * r) continue;
                            BlockPos p = c.offset(dx, dy, dz);
                            if (level.getBlockState(p).is(Blocks.WATER)) {
                                level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                                removed++;
                            }
                        }
                    }
                }
                if (removed == 0) {
                    return fail(player, "Тут и так сухо.");
                }
                level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1, player.getZ(), 40, 2.0, 1.0, 2.0, 0.1);
                return OK;
            }
            case FAN -> {
                player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 80, 3));
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 700, 0));
                Spinner.forceSpin(player, 80);
                return OK;
            }
            case IRON -> {
                int did = 0;
                ItemStack target = player.getItemInHand(other);
                if (target.isDamaged()) {
                    target.setDamageValue(0);
                    did++;
                }
                BlockPos c = player.blockPosition();
                for (int dx = -5; dx <= 5; dx++) {
                    for (int dz = -5; dz <= 5; dz++) {
                        for (int dy = 0; dy <= 8; dy++) {
                            BlockPos p = c.offset(dx, dy, dz);
                            BlockState bs = level.getBlockState(p);
                            if (bs.is(BlockTags.LEAVES) || bs.is(BlockTags.FLOWERS) || bs.is(Blocks.SHORT_GRASS)
                                    || bs.is(Blocks.TALL_GRASS) || bs.is(Blocks.FERN) || bs.is(Blocks.SNOW)) {
                                level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                                did++;
                            }
                        }
                    }
                }
                if (did == 0) {
                    return fail(player, "Нечего гладить.");
                }
                return OK;
            }
            case FRIDGE -> {
                player.getFoodData().eat(20, 1.0f);
                int roll = rnd.nextInt(8);
                if (roll == 0) {
                    Msg.say(player, "Открыл холодильник. Внутри только лампочка и грусть.", ChatFormatting.GRAY);
                } else {
                    ItemStack snack = switch (roll) {
                        case 1 -> new ItemStack(Items.CAKE);
                        case 2 -> new ItemStack(Items.PUMPKIN_PIE, 2);
                        case 3 -> new ItemStack(Items.COOKED_CHICKEN, 2);
                        case 4 -> new ItemStack(Items.COOKIE, 8);
                        case 5 -> new ItemStack(Items.BREAD, 4);
                        case 6 -> new ItemStack(Items.GOLDEN_CARROT, 2);
                        default -> new ItemStack(Items.APPLE, 3);
                    };
                    Coins.giveItem(player, snack);
                }
                return OK;
            }
            case COFFEE -> {
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
                for (int i = 0; i < 12; i++) {
                    Tasks.later(server, i * 3, () -> {
                        if (player.isRemoved() || !player.isAlive()) return;
                        Vec3 look = player.getLookAngle();
                        player.setDeltaMovement(look.x * 0.9, player.getDeltaMovement().y, look.z * 0.9);
                        player.hurtMarked = true;
                        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.2, player.getZ(), 4, 0.2, 0.1, 0.2, 0.02);
                    });
                }
                return OK;
            }
            case LAMP -> {
                List<LivingEntity> mobs = level.getEntitiesOfClass(LivingEntity.class,
                        player.getBoundingBox().inflate(16.0), e -> e != player && !(e instanceof Player));
                for (LivingEntity e : mobs) {
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200, 0));
                }
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 6000, 0));
                level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.5, player.getZ(), 60, 1.5, 1.0, 1.5, 0.05);
                return OK;
            }
            case HUMIDIFIER -> {
                level.setWeatherParameters(0, 6000, true, false);
                player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 3600, 0));
                level.sendParticles(ParticleTypes.SPLASH, player.getX(), player.getY() + 2, player.getZ(), 80, 2.0, 1.0, 2.0, 0.1);
                return OK;
            }
            case SPEAKER -> {
                for (int beat = 0; beat < 8; beat++) {
                    Tasks.later(server, beat * 5, () -> {
                        List<LivingEntity> list = level.getEntitiesOfClass(LivingEntity.class,
                                player.getBoundingBox().inflate(9.0), e -> e != player);
                        for (LivingEntity e : list) {
                            e.push(0, 0.9, 0);
                            e.hurtMarked = true;
                        }
                        level.sendParticles(ParticleTypes.NOTE, player.getX(), player.getY() + 2, player.getZ(), 12, 3.0, 1.0, 3.0, 1.0);
                        level.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 2.0f, 0.5f);
                    });
                }
                return OK;
            }
            case TV -> {
                List<Mob> mobs = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(24.0));
                if (mobs.isEmpty()) {
                    return fail(player, "Зрителей рядом нет.");
                }
                for (Mob m : mobs) {
                    m.setNoAi(true);
                    m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
                }
                Tasks.later(server, 200, () -> {
                    for (Mob m : mobs) {
                        if (m.isAlive()) m.setNoAi(false);
                    }
                });
                return OK;
            }
            case CONSOLE -> {
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 2400, 4));
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 2));
                level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1, player.getZ(), 60, 0.5, 1.0, 0.5, 0.4);
                level.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 1.0f);
                return OK;
            }
            case DRONE -> {
                List<ItemStack> pool = CasePools.pool(0);
                ItemStack loot = pool.get(rnd.nextInt(pool.size())).copy();
                Msg.say(player, "Дрон улетел за добычей...", ChatFormatting.GRAY);
                Tasks.later(server, 80, () -> {
                    if (player.isRemoved()) return;
                    Component name = loot.getHoverName();
                    int n = loot.getCount();
                    Coins.giveItem(player, loot);
                    Msg.say(player, "Дрон вернулся с доставкой: " + n + "x " + name.getString(), ChatFormatting.GREEN);
                    Msg.sound(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f);
                });
                return OK;
            }
            case WASHER -> {
                player.removeAllEffects();
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 1));
                List<Sheep> sheep = level.getEntitiesOfClass(Sheep.class, player.getBoundingBox().inflate(12.0));
                for (Sheep s : sheep) {
                    s.setColor(DyeColor.WHITE);
                }
                level.sendParticles(ParticleTypes.BUBBLE_POP, player.getX(), player.getY() + 1, player.getZ(), 60, 1.0, 1.0, 1.0, 0.1);
                return OK;
            }
        }
        return FAIL;
    }
}
