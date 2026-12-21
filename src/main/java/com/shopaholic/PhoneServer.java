package com.shopaholic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.shopaholic.net.ActionPayload;
import com.shopaholic.net.Net;
import com.shopaholic.net.ResultPayload;
import com.shopaholic.net.StatePayload;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Вся серверная логика телефона: покупки, продажа, казино, кейсы. */
public final class PhoneServer {
    private PhoneServer() {}

    public static final int[] SLOT_BETS = {100, 250, 500, 1000, 5000};
    public static final int[] FLIP_BETS = {100, 500, 2500, 10000};
    private static final int[] WEIGHTS = {5, 4, 3, 2, 1};
    private static final int[] PAYOUT = {10, 15, 30, 75, 300};

    private static final Map<UUID, Long> BUSY = new HashMap<>();

    public static void clear() {
        BUSY.clear();
    }

    // ---------- отправка данных ----------

    public static void sync(ServerPlayer p, int page) {
        ServerPlayNetworking.send(p, new StatePayload(Coins.balance(p), Coins.orders(p), Coins.collected(p), page));
    }

    public static void open(ServerPlayer p, int page) {
        sync(p, page);
    }

    public static void openCase(ServerPlayer p, BlockPos pos, int tier) {
        ServerPlayNetworking.send(p, new ResultPayload(Net.R_CASE_SCREEN,
                List.of(tier, pos.getX(), pos.getY(), pos.getZ()), ItemStack.EMPTY));
    }

    private static void reject(ServerPlayer p, String text) {
        Msg.say(p, text, ChatFormatting.RED);
        Msg.sound(p, SoundEvents.VILLAGER_NO, 1.0f);
        ServerPlayNetworking.send(p, new ResultPayload(Net.R_REJECT, List.of(), ItemStack.EMPTY));
        sync(p, -1);
    }

    private static boolean busy(ServerPlayer p) {
        MinecraftServer s = p.getServer();
        if (s == null) return true;
        Long until = BUSY.get(p.getUUID());
        return until != null && s.getTickCount() < until;
    }

    private static void setBusy(ServerPlayer p, int ticks) {
        MinecraftServer s = p.getServer();
        if (s != null) BUSY.put(p.getUUID(), s.getTickCount() + (long) ticks);
    }

    // ---------- обработка действий ----------

    public static void handle(ServerPlayer p, ActionPayload a) {
        switch (a.action()) {
            case Net.A_BUY_CASE -> buyCase(p, a.a());
            case Net.A_BUY_GADGET -> buyGadget(p, a.a());
            case Net.A_SELL -> sell(p, a.a(), a.b() == 1);
            case Net.A_SPIN -> spin(p, a.a());
            case Net.A_FLIP -> flip(p, a.a(), a.b());
            case Net.A_OPEN_CRATE -> openCrate(p, new BlockPos(a.a(), a.b(), a.c()));
            case Net.A_SYNC -> sync(p, -1);
            default -> {
            }
        }
    }

    private static void buyCase(ServerPlayer p, int tier) {
        if (tier < 0 || tier > 4) return;
        int price = CasePools.PRICES[tier];
        if (!Coins.spend(p, price)) {
            reject(p, "Не хватает денег! Нужно " + price + " ₽.");
            return;
        }
        Coins.addOrder(p);
        CaseDrop.order(p, tier);
        Msg.say(p, "Заказ оформлен: " + CasePools.NAMES[tier] + ". Доставка с неба, бесплатно!", ChatFormatting.GREEN);
        sync(p, -1);
    }

    private static void buyGadget(ServerPlayer p, int index) {
        Gadget[] all = Gadget.values();
        if (index < 0 || index >= all.length) return;
        Gadget g = all[index];
        long day = p.level().getDayTime() / 24000L;
        int price = Shop.price(g, Shop.discount(day, index));
        if (!Coins.spend(p, price)) {
            reject(p, "Не хватает денег! Нужно " + price + " ₽.");
            return;
        }
        Coins.giveItem(p, new ItemStack(ModItems.gadget(g)));
        Coins.addOrder(p);
        Msg.say(p, "Куплено: " + g.ruName + " за " + price + " ₽. Спасибо за покупку!", ChatFormatting.GREEN);
        Msg.sound(p, SoundEvents.VILLAGER_YES, 1.0f);
        sync(p, -1);
    }

    private static void sell(ServerPlayer p, int slot, boolean all) {
        Inventory inv = p.getInventory();
        if (slot < 0 || slot >= 36) return;
        ItemStack s = inv.getItem(slot);
        if (s.isEmpty()) return;
        int n = all ? s.getCount() : 1;
        int price = Prices.total(s.copyWithCount(n));
        if (price <= 0) {
            Msg.bar(p, "Это нельзя продать.", ChatFormatting.RED);
            return;
        }
        s.shrink(n);
        Coins.add(p, price);
        Msg.sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.2f);
        sync(p, -1);
    }

    // ---------- казино ----------

    private static int pick(RandomSource r) {
        int roll = r.nextInt(15);
        int acc = 0;
        for (int i = 0; i < WEIGHTS.length; i++) {
            acc += WEIGHTS[i];
            if (roll < acc) return i;
        }
        return 0;
    }

    private static void spin(ServerPlayer p, int betIndex) {
        if (betIndex < 0 || betIndex >= SLOT_BETS.length) return;
        if (busy(p)) return;
        int bet = SLOT_BETS[betIndex];
        if (!Coins.spend(p, bet)) {
            reject(p, "Не хватает денег! Ставка " + bet + " ₽.");
            return;
        }
        setBusy(p, 50);
        RandomSource r = p.getRandom();
        int a = pick(r), b = pick(r), c = pick(r);
        int mult = bet / 100;
        int payout;
        int jackpot = 0;
        if (a == b && b == c) {
            payout = PAYOUT[a] * mult * 100;
            if (a == 4) {
                jackpot = 1;
                ItemStack key = new ItemStack(r.nextInt(10) < 3 ? ModItems.KEY_STUDIO : ModItems.KEY_APARTMENT);
                Component keyName = key.getHoverName();
                Coins.giveItem(p, key);
                announce(p, "777! ", " сорвал джекпот в автомате и получил: ", keyName);
            }
        } else if (a == b || b == c || a == c) {
            payout = bet;
        } else {
            payout = 0;
        }
        if (r.nextInt(2000) == 0) {
            jackpot = 1;
            ItemStack key = new ItemStack(ModItems.KEY_MANSION);
            Component keyName = key.getHoverName();
            Coins.giveItem(p, key);
            announce(p, "НЕВЕРОЯТНО! ", " выиграл в автомате: ", keyName);
        }
        if (payout > 0) Coins.add(p, payout);

        ServerPlayNetworking.send(p, new ResultPayload(Net.R_SLOT, List.of(a, b, c, payout, bet, jackpot), ItemStack.EMPTY));
        sync(p, -1);
    }

    private static void flip(ServerPlayer p, int betIndex, int side) {
        if (betIndex < 0 || betIndex >= FLIP_BETS.length) return;
        if (side != 0 && side != 1) return;
        if (busy(p)) return;
        int bet = FLIP_BETS[betIndex];
        if (!Coins.spend(p, bet)) {
            reject(p, "Не хватает денег! Ставка " + bet + " ₽.");
            return;
        }
        setBusy(p, 40);
        boolean win = p.getRandom().nextInt(100) < 47;
        int landed = win ? side : 1 - side;
        int payout = win ? bet * 2 : 0;
        if (payout > 0) Coins.add(p, payout);
        ServerPlayNetworking.send(p, new ResultPayload(Net.R_FLIP, List.of(landed, win ? 1 : 0, bet, payout), ItemStack.EMPTY));
        sync(p, -1);
    }

    private static void announce(ServerPlayer p, String head, String mid, Component what) {
        MinecraftServer s = p.getServer();
        if (s == null) return;
        Tasks.later(s, 50, () -> Coins.broadcast(p, Component.literal(head).withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                .append(p.getDisplayName())
                .append(Component.literal(mid).withStyle(ChatFormatting.YELLOW))
                .append(what)));
    }

    // ---------- кейсы ----------

    private static void openCrate(ServerPlayer p, BlockPos pos) {
        ServerLevel level = (ServerLevel) p.level();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof CaseBlock cb)) {
            reject(p, "Кейса уже нет.");
            return;
        }
        if (p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 100.0) {
            reject(p, "Ты слишком далеко от кейса.");
            return;
        }
        int tier = cb.tier();
        List<ItemStack> pool = CasePools.pool(tier);
        List<Integer> col = Coins.collected(p);
        int mask = col.get(tier);
        int full = (1 << pool.size()) - 1;
        if ((mask & full) == full) mask = 0;

        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < pool.size(); i++) {
            if ((mask & (1 << i)) == 0) free.add(i);
        }
        int idx = free.get(p.getRandom().nextInt(free.size()));
        mask |= 1 << idx;
        col.set(tier, mask);
        Coins.setCollected(p, col);

        ItemStack prize = pool.get(idx).copy();
        Component name = prize.getHoverName();
        int count = prize.getCount();
        boolean estate = tier == 4;

        level.removeBlock(pos, false);
        Coins.giveItem(p, prize);
        ServerPlayNetworking.send(p, new ResultPayload(Net.R_CASE_RESULT, List.of(tier, idx), pool.get(idx).copy()));
        sync(p, -1);

        MinecraftServer s = p.getServer();
        if (s != null) {
            Tasks.later(s, 110, () -> {
                Msg.say(p, CasePools.NAMES[tier] + ": " + count + "x " + name.getString(), ChatFormatting.GOLD);
                if (estate || tier == 3) {
                    Coins.broadcast(p, Component.literal("ЖИРНЫЙ ЗАКАЗ! ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                            .append(p.getDisplayName())
                            .append(Component.literal(" открыл кейс «" + CasePools.NAMES[tier] + "» и получил: ").withStyle(ChatFormatting.YELLOW))
                            .append(name));
                }
            });
        }
    }
}
