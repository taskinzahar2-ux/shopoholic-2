package com.shopaholic;

import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Орёл или решка: выбери сторону и ставку, шанс угадать 47%. */
public class CoinFlipMenu extends GuiMenu {
    private static final int[] BETS = {10, 25, 100, 500};

    private int betIndex = 0;
    private int bet;
    private int pickedSide;
    private int landedSide;
    private boolean flipping;
    private int t;

    public CoinFlipMenu(int id, Inventory inv, ServerPlayer player) {
        super(id, inv, 3, player);
        showBalance(4);
        decor(13, side(0));
        button(11, Gui.icon(Items.GOLD_INGOT, Gui.text("ОРЁЛ", ChatFormatting.YELLOW),
                Gui.text("Поставить на орла", ChatFormatting.GRAY)), () -> flip(0));
        button(15, Gui.icon(Items.IRON_INGOT, Gui.text("РЕШКА", ChatFormatting.WHITE),
                Gui.text("Поставить на решку", ChatFormatting.GRAY)), () -> flip(1));
        button(22, betIcon(), this::cycleBet);
        button(18, Gui.icon(Items.ARROW, Gui.text("Назад в телефон", ChatFormatting.YELLOW)),
                () -> later(() -> PhoneMenu.open(owner)));
        button(26, Gui.icon(Items.BARRIER, Gui.text("Закрыть", ChatFormatting.RED)),
                () -> later(owner::closeContainer));
        fillAll();
    }

    private ItemStack betIcon() {
        return Gui.icon(Items.PAPER, Gui.text("Ставка: " + BETS[betIndex] + " монет", ChatFormatting.GOLD),
                Gui.text("Нажми, чтобы изменить", ChatFormatting.GRAY));
    }

    private static ItemStack side(int s) {
        return s == 0
                ? Gui.icon(Items.GOLD_INGOT, Gui.text("ОРЁЛ", ChatFormatting.YELLOW))
                : Gui.icon(Items.IRON_INGOT, Gui.text("РЕШКА", ChatFormatting.WHITE));
    }

    private void cycleBet() {
        if (flipping) return;
        betIndex = (betIndex + 1) % BETS.length;
        container.setItem(22, betIcon());
    }

    private void flip(int side) {
        if (flipping) return;
        bet = BETS[betIndex];
        if (!Coins.spend(owner, bet)) {
            Gui.say(owner, "Не хватает монет! Ставка " + bet + ".", ChatFormatting.RED);
            Gui.sound(owner, SoundEvents.VILLAGER_NO, 1.0f);
            return;
        }
        pickedSide = side;
        boolean win = owner.getRandom().nextInt(100) < 47;
        landedSide = win ? side : 1 - side;
        flipping = true;
        t = 0;
    }

    @Override
    protected void onTick() {
        if (!flipping) return;
        t++;
        if (t < 24) {
            if (t % 2 == 0) {
                container.setItem(13, side((t / 2) % 2));
                Gui.sound(owner, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.5f);
            }
        } else {
            finish();
        }
    }

    private void finish() {
        flipping = false;
        container.setItem(13, side(landedSide));
        if (landedSide == pickedSide) {
            Coins.add(owner, bet * 2);
            Gui.say(owner, "Угадал! Выигрыш: " + bet + " монет!", ChatFormatting.GREEN);
            Gui.sound(owner, SoundEvents.PLAYER_LEVELUP, 1.0f);
        } else {
            Gui.say(owner, "Не угадал... Потеряно " + bet + " монет. Может, отыграешься?", ChatFormatting.RED);
            Gui.sound(owner, SoundEvents.VILLAGER_NO, 1.0f);
        }
    }

    @Override
    public void removed(Player player) {
        if (flipping) {
            finish();
        }
        super.removed(player);
    }

    public static void open(ServerPlayer player) {
        Gui.open(player, "Орёл или решка", CoinFlipMenu::new);
    }
}
