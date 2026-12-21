package com.shopaholic;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.phys.Vec3;

/** Кейс падает с неба прямо перед тобой: светится, оставляет след и грохает об землю. */
public final class CaseDrop {
    private CaseDrop() {}

    public static void order(ServerPlayer player, int tier) {
        ServerLevel level = (ServerLevel) player.level();
        MinecraftServer server = level.getServer();

        Vec3 look = player.getLookAngle();
        double fx = look.x;
        double fz = look.z;
        double len = Math.sqrt(fx * fx + fz * fz);
        if (len < 0.01) {
            fx = 0;
            fz = 1;
            len = 1;
        }
        fx /= len;
        fz /= len;

        int x = (int) Math.floor(player.getX() + fx * 7);
        int z = (int) Math.floor(player.getZ() + fz * 7);
        int y = Math.min(player.getBlockY() + 40, 300);

        FallingBlockEntity fb = FallingBlockEntity.fall(level, new BlockPos(x, y, z),
                ModBlocks.caseBlock(tier).defaultBlockState());
        fb.setGlowingTag(true);

        Msg.bar(player, "Смотри вперёд и вверх: кейс уже летит!", ChatFormatting.GOLD);
        level.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.5f, 0.8f);
        trail(level, server, fb, 0);
    }

    private static void trail(ServerLevel level, MinecraftServer server, FallingBlockEntity fb, int guard) {
        Tasks.later(server, 1, () -> {
            if (fb.isRemoved() || guard > 400) {
                level.sendParticles(ParticleTypes.EXPLOSION, fb.getX(), fb.getY() + 0.5, fb.getZ(), 1, 0, 0, 0, 0);
                level.sendParticles(ParticleTypes.CLOUD, fb.getX(), fb.getY() + 0.5, fb.getZ(), 40, 1.0, 0.5, 1.0, 0.1);
                level.playSound(null, BlockPos.containing(fb.position()), SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1.0f, 0.9f);
                return;
            }
            level.sendParticles(ParticleTypes.CLOUD, fb.getX(), fb.getY() + 1.0, fb.getZ(), 6, 0.2, 0.5, 0.2, 0.01);
            level.sendParticles(ParticleTypes.FIREWORK, fb.getX(), fb.getY() + 1.0, fb.getZ(), 3, 0.1, 0.3, 0.1, 0.02);
            trail(level, server, fb, guard + 1);
        });
    }
}
