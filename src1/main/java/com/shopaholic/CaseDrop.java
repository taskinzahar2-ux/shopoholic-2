package com.shopaholic;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;

/** Кейс падает с неба рядом с игроком. */
public final class CaseDrop {
    private CaseDrop() {}

    public static void order(ServerPlayer player, int tier) {
        Level level = player.level();
        RandomSource r = level.getRandom();
        int x = player.getBlockX() + r.nextInt(7) - 3;
        int z = player.getBlockZ() + r.nextInt(7) - 3;
        int y = Math.min(player.getBlockY() + 25, 300);
        FallingBlockEntity.fall(level, new BlockPos(x, y, z), ModBlocks.caseBlock(tier).defaultBlockState());
        level.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.0f, 1.0f);
    }
}
