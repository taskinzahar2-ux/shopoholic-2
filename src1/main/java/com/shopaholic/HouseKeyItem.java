package com.shopaholic;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Ключи: ПКМ - перед тобой строится выигранное жильё. */
public class HouseKeyItem extends Item {
    private final HouseBuilder.Type type;

    public HouseKeyItem(Item.Properties props, HouseBuilder.Type type) {
        super(props);
        this.type = type;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        HouseBuilder.build(type, level, player);

        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }

        String what = switch (type) {
            case APARTMENT -> "однушка";
            case STUDIO -> "студия";
            case MANSION -> "особняк";
        };
        player.displayClientMessage(Component.literal("Поздравляем с покупкой! Ваш новый дом: " + what + ".")
                .withStyle(ChatFormatting.GREEN), false);
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                SoundSource.PLAYERS, 1.0f, 1.0f);
        return InteractionResult.SUCCESS;
    }
}
