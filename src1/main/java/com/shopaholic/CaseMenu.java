package com.shopaholic;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** Окно кейса: рулетка с призами, как в играх. */
public class CaseMenu extends GuiMenu {
    private static final String[] TITLES = {"Бронзовый кейс", "Серебряный кейс", "Золотой кейс"};
    private static final int STEPS = 32;

    private final BlockPos pos;
    private final int tier;
    private final Block block;

    private boolean opening;
    private boolean finished;
    private Prizes.Prize prize;
    private List<ItemStack> strip;
    private int t;
    private int step;
    private int nextAt;
    private int holdUntil;

    public CaseMenu(int id, Inventory inv, ServerPlayer player, BlockPos pos, int tier, Block block) {
        super(id, inv, 3, player);
        this.pos = pos;
        this.tier = tier;
        this.block = block;

        for (int i = 9; i < 18; i++) {
            decor(i, Prizes.rollTable(tier, player.getRandom()).icon());
        }
        decor(4, Gui.icon(Items.REDSTONE_TORCH, Gui.text("Твой приз тут", ChatFormatting.RED)));
        button(22, Gui.icon(Items.LIME_CONCRETE, Gui.text("ОТКРЫТЬ КЕЙС", ChatFormatting.GREEN),
                Gui.text("Приз определится рулеткой", ChatFormatting.GRAY)), this::start);
        fillAll();
    }

    private void start() {
        if (opening) return;
        opening = true;
        RandomSource r = owner.getRandom();
        prize = Prizes.roll(tier, r);
        strip = new ArrayList<>();
        for (int i = 0; i < STEPS + 9; i++) {
            strip.add(Prizes.rollTable(tier, r).icon());
        }
        strip.set(STEPS + 4, prize.icon());
        t = 0;
        step = 0;
        nextAt = 0;
        container.setItem(22, Gui.filler());
    }

    @Override
    protected void onTick() {
        if (!opening || finished) return;
        t++;
        if (step < STEPS) {
            if (t >= nextAt) {
                step++;
                for (int i = 0; i < 9; i++) {
                    container.setItem(9 + i, strip.get(step + i).copy());
                }
                Gui.sound(owner, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f + step * 0.02f);
                int interval = step < 16 ? 1 : step < 24 ? 2 : step < 28 ? 4 : 7;
                nextAt = t + interval;
                if (step == STEPS) {
                    holdUntil = t + 30;
                }
            }
        } else if (t >= holdUntil) {
            award();
            owner.closeContainer();
        }
    }

    private void award() {
        if (finished) return;
        finished = true;
        Level level = owner.level();
        if (level.getBlockState(pos).is(block)) {
            Component name = prize.icon().getHoverName();
            prize.award(owner);
            level.removeBlock(pos, false);
            Gui.say(owner, TITLES[tier] + " открыт! Приз: " + prize.icon().getCount() + "x " + name.getString(),
                    ChatFormatting.GOLD);
            if (prize.isKey()) {
                Coins.broadcast(owner, Component.literal("ДЖЕКПОТ! ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                        .append(owner.getDisplayName())
                        .append(Component.literal(" выбил из кейса: ").withStyle(ChatFormatting.YELLOW))
                        .append(name));
                Gui.sound(owner, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f);
            } else {
                Gui.sound(owner, SoundEvents.PLAYER_LEVELUP, 1.0f);
            }
        } else {
            Gui.say(owner, "Этот кейс уже кто-то открыл.", ChatFormatting.RED);
        }
    }

    @Override
    public void removed(Player player) {
        if (opening && !finished) {
            award();
        }
        super.removed(player);
    }

    @Override
    public boolean stillValid(Player player) {
        if (finished) return true;
        return player.level().getBlockState(pos).is(block)
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }

    public static void open(ServerPlayer player, BlockPos pos, int tier, Block block) {
        Gui.open(player, TITLES[tier], (id, inv, p) -> new CaseMenu(id, inv, p, pos, tier, block));
    }
}
