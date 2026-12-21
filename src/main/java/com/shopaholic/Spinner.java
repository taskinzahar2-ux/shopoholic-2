package com.shopaholic;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;

/** Спиннер: пока держишь ПКМ, раскручиваешься, а потом взлетаешь. */
public final class Spinner {
    private Spinner() {}

    private static final class State {
        int level;
        long lastPress;
        int forced;
        boolean lifted;
        boolean slowGiven;
        boolean announcedSpin;
        boolean announcedLift;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private static boolean isSpinner(ItemStack s) {
        return s.getItem() instanceof GadgetItem g && g.gadget() == Gadget.SPINNER;
    }

    public static void press(ServerPlayer p) {
        MinecraftServer server = p.getServer();
        if (server == null) return;
        State s = STATES.computeIfAbsent(p.getUUID(), k -> new State());
        s.lastPress = server.getTickCount();
    }

    /** Принудительно покрутить игрока (для вентилятора). */
    public static void forceSpin(ServerPlayer p, int ticks) {
        State s = STATES.computeIfAbsent(p.getUUID(), k -> new State());
        s.forced = Math.max(s.forced, ticks);
    }

    public static void clear() {
        STATES.clear();
    }

    public static void tick(MinecraftServer server) {
        if (STATES.isEmpty()) return;
        long now = server.getTickCount();
        Iterator<Map.Entry<UUID, State>> it = STATES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, State> entry = it.next();
            State s = entry.getValue();
            ServerPlayer p = server.getPlayerList().getPlayer(entry.getKey());
            if (p == null || !p.isAlive()) {
                it.remove();
                continue;
            }

            boolean holding = now - s.lastPress <= 5 && (isSpinner(p.getMainHandItem()) || isSpinner(p.getOffhandItem()));
            if (holding) {
                s.level++;
            } else {
                s.level = Math.max(0, s.level - 4);
            }

            double rot = 0;
            double dy = 0;
            if (s.level >= 20) {
                rot = Math.min(20 + (s.level - 20) * 1.2, 80);
                if (!s.announcedSpin) {
                    s.announcedSpin = true;
                    Msg.bar(p, "Спиннер раскрутился! Держи дальше...", ChatFormatting.YELLOW);
                }
            }
            if (s.forced > 0) {
                s.forced--;
                rot = Math.max(rot, 45);
            }
            if (s.level >= 60) {
                dy = Math.min(0.06 + (s.level - 60) * 0.004, 0.35);
                s.lifted = true;
                if (!s.announcedLift) {
                    s.announcedLift = true;
                    Msg.bar(p, "ВЗЛЁТ!!!", ChatFormatting.RED);
                }
            }
            if (dy > 0 && !p.level().getBlockState(p.blockPosition().above(2)).isAir()) {
                dy = 0;
            }

            if (rot > 0 || dy > 0) {
                p.connection.teleport(p.getX(), p.getY() + dy, p.getZ(), p.getYRot() + (float) rot, p.getXRot());
                p.fallDistance = 0;
                if (p.level() instanceof ServerLevel sl && now % 2 == 0) {
                    sl.sendParticles(ParticleTypes.CRIT, p.getX(), p.getY() + 1.0, p.getZ(), 6, 0.5, 0.3, 0.5, 0.1);
                }
            }

            if (s.lifted && s.level < 60 && !s.slowGiven) {
                s.slowGiven = true;
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 600, 0));
            }
            if (s.level == 0 && s.forced == 0) {
                it.remove();
            }
        }
    }
}
