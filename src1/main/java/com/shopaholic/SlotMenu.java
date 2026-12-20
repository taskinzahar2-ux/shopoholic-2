package com.shopaholic;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Игровой автомат с анимацией барабанов. */
public class SlotMenu extends GuiMenu {
    private static final String[] NAMES = {"Вишня", "Лимон", "Колокол", "Алмаз", "СЕМЁРКА"};
    private static final Item[] ICONS = {Items.SWEET_BERRIES, Items.YELLOW_DYE, Items.BELL, Items.DIAMOND, Items.NETHER_STAR};
    private static final int[] WEIGHTS = {5, 4, 3, 2, 1};
    private static final int[] PAYOUT = {10, 15, 30, 75, 300};
    private static final int[] BETS = {5, 10, 25, 50, 100};
    private static final int[] REEL = {11, 13, 15};

    private int betIndex = 0;
    private int bet = 5;
    private boolean spinning;
    private int t;
    private final int[] result = new int[3];

    public SlotMenu(int id, Inventory inv, ServerPlayer player) {
        super(id, inv, 3, player);
        showBalance(4);
        for (int slot : REEL) {
            decor(slot, Gui.icon(Items.PAPER, Gui.text("?", ChatFormatting.WHITE)));
        }
        button(21, betIcon(), this::cycleBet);
        button(22, Gui.icon(Items.LIME_CONCRETE, Gui.text("КРУТИТЬ!", ChatFormatting.GREEN)), this::spin);
        decor(23, Gui.icon(Items.BOOK, Gui.text("Выплаты", ChatFormatting.AQUA),
                Gui.text("Вишня x10, Лимон x15, Колокол x30", ChatFormatting.GRAY),
                Gui.text("Алмаз x75, СЕМЁРКА x300 + ключи!", ChatFormatting.GRAY),
                Gui.text("Две одинаковые: ставка назад", ChatFormatting.GRAY)));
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

    private ItemStack symbol(int i) {
        return Gui.icon(ICONS[i], Gui.text(NAMES[i], ChatFormatting.YELLOW));
    }

    private void cycleBet() {
        if (spinning) return;
        betIndex = (betIndex + 1) % BETS.length;
        container.setItem(21, betIcon());
    }

    private static int pick(RandomSource r) {
        int roll = r.nextInt(15);
        int acc = 0;
        for (int i = 0; i < WEIGHTS.length; i++) {
            acc += WEIGHTS[i];
            if (roll < acc) return i;
        }
        return 0;
    }

    private void spin() {
        if (spinning) return;
        bet = BETS[betIndex];
        if (!Coins.spend(owner, bet)) {
            Gui.say(owner, "Не хватает монет! Ставка " + bet + ".", ChatFormatting.RED);
            Gui.sound(owner, SoundEvents.VILLAGER_NO, 1.0f);
            return;
        }
        RandomSource r = owner.getRandom();
        for (int i = 0; i < 3; i++) result[i] = pick(r);
        spinning = true;
        t = 0;
    }

    @Override
    protected void onTick() {
        if (!spinning) return;
        t++;
        RandomSource r = owner.getRandom();
        for (int i = 0; i < 3; i++) {
            int stopAt = 20 + i * 10;
            if (t < stopAt) {
                if (t % 2 == 0) container.setItem(REEL[i], symbol(r.nextInt(5)));
            } else if (t == stopAt) {
                container.setItem(REEL[i], symbol(result[i]));
                Gui.sound(owner, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f + i * 0.2f);
            }
        }
        if (t >= 45) {
            finish();
        }
    }

    private void finish() {
        spinning = false;
        for (int i = 0; i < 3; i++) container.setItem(REEL[i], symbol(result[i]));

        int a = result[0], b = result[1], c = result[2];
        int mult = bet / 5;

        if (a == b && b == c) {
            int win = PAYOUT[a] * mult;
            Coins.add(owner, win);
            Gui.say(owner, "Три в ряд! Выигрыш: " + win + " монет!", ChatFormatting.GOLD);
            Gui.sound(owner, SoundEvents.PLAYER_LEVELUP, 1.0f);
            if (a == 4) {
                ItemStack key = new ItemStack(owner.getRandom().nextInt(10) < 3 ? ModItems.KEY_STUDIO : ModItems.KEY_APARTMENT);
                Component keyName = key.getHoverName();
                Coins.giveItem(owner, key);
                Coins.broadcast(owner, Component.literal("777! ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                        .append(owner.getDisplayName())
                        .append(Component.literal(" сорвал джекпот в автомате и получил: ").withStyle(ChatFormatting.YELLOW))
                        .append(keyName));
            }
        } else if (a == b || b == c || a == c) {
            Coins.add(owner, bet);
            Gui.say(owner, "Две одинаковые - ставка возвращена.", ChatFormatting.YELLOW);
            Gui.sound(owner, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f);
        } else {
            Gui.say(owner, "Не повезло. Попробуй ещё, в следующий раз точно выиграешь!", ChatFormatting.GRAY);
            Gui.sound(owner, SoundEvents.VILLAGER_NO, 1.0f);
        }

        if (owner.getRandom().nextInt(2000) == 0) {
            ItemStack key = new ItemStack(ModItems.KEY_MANSION);
            Component keyName = key.getHoverName();
            Coins.giveItem(owner, key);
            Coins.broadcast(owner, Component.literal("НЕВЕРОЯТНО! ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                    .append(owner.getDisplayName())
                    .append(Component.literal(" выиграл в автомате: ").withStyle(ChatFormatting.YELLOW))
                    .append(keyName));
            Gui.sound(owner, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f);
        }
    }

    @Override
    public void removed(net.minecraft.world.entity.player.Player player) {
        if (spinning) {
            finish();
        }
        super.removed(player);
    }

    public static void open(ServerPlayer player) {
        Gui.open(player, "Игровой автомат", SlotMenu::new);
    }
}
