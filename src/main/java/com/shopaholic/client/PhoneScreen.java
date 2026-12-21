package com.shopaholic.client;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.shopaholic.CasePools;
import com.shopaholic.Gadget;
import com.shopaholic.ModBlocks;
import com.shopaholic.ModItems;
import com.shopaholic.PhoneServer;
import com.shopaholic.Prices;
import com.shopaholic.Shop;
import com.shopaholic.net.ActionPayload;
import com.shopaholic.net.Net;
import com.shopaholic.net.ResultPayload;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Экран телефона "ШопоМаркет". */
public class PhoneScreen extends Screen {
    private static final int W = 160;
    private static final int H = 280;
    private static final int VIEW_TOP = 100;
    private static final int VIEW_BOTTOM = 248;

    private static final int ORANGE = 0xFFF08A1C;
    private static final int BG = 0xFFEEF1F6;
    private static final int DARK = 0xFF1F2430;
    private static final int GRAY = 0xFF7A8294;
    private static final int GREEN = 0xFF2FB344;
    private static final int RED = 0xFFE03131;
    private static final int PILL_GRAY = 0xFFB8BFCC;

    private static final long[] SLOT_STOP = {900, 1400, 1900};
    private static final long SLOT_MS = 2400;
    private static final long FLIP_MS = 1800;

    private record Hit(int x, int y, int w, int h, Runnable left, Runnable right) {}

    private int page;
    private int scroll;
    private float scale = 1f;
    private int ox;
    private int oy;
    private final List<Hit> hits = new ArrayList<>();

    private String armed = "";
    private long armedAt;
    private String toast = "";
    private long toastUntil;

    private int slotBet = 0;
    private int flipBet = 0;

    private boolean slotWaiting;
    private long slotWaitStart;
    private long slotStart;
    private final int[] slotRes = new int[3];
    private int slotPayout;
    private int slotBetAmt;
    private boolean slotJackpot;

    private boolean flipWaiting;
    private long flipWaitStart;
    private long flipStart;
    private int flipLanded;
    private boolean flipWin;
    private int flipPayout;
    private int flipBetAmt;

    private ItemStack[] symbols;

    public PhoneScreen(int page) {
        super(Component.literal("ШопоМаркет"));
        this.page = page;
    }

    public void setPage(int page) {
        this.page = page;
        this.scroll = 0;
        this.toast = "";
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private ItemStack[] symbols() {
        if (symbols == null) {
            symbols = new ItemStack[] {
                    new ItemStack(Items.SWEET_BERRIES), new ItemStack(Items.YELLOW_DYE), new ItemStack(Items.BELL),
                    new ItemStack(Items.DIAMOND), new ItemStack(Items.NETHER_STAR)};
        }
        return symbols;
    }

    // ---------- результаты от сервера ----------

    public void onResult(ResultPayload p) {
        List<Integer> d = p.data();
        long now = System.currentTimeMillis();
        switch (p.kind()) {
            case Net.R_SLOT -> {
                if (d.size() >= 6) {
                    slotRes[0] = d.get(0);
                    slotRes[1] = d.get(1);
                    slotRes[2] = d.get(2);
                    slotPayout = d.get(3);
                    slotBetAmt = d.get(4);
                    slotJackpot = d.get(5) == 1;
                    slotWaiting = false;
                    slotStart = now;
                    PhoneClient.hold(SLOT_MS);
                }
            }
            case Net.R_FLIP -> {
                if (d.size() >= 4) {
                    flipLanded = d.get(0);
                    flipWin = d.get(1) == 1;
                    flipBetAmt = d.get(2);
                    flipPayout = d.get(3);
                    flipWaiting = false;
                    flipStart = now;
                    PhoneClient.hold(FLIP_MS);
                }
            }
            case Net.R_REJECT -> {
                slotWaiting = false;
                flipWaiting = false;
                toast("Не хватает денег!");
            }
            default -> {
            }
        }
    }

    private void toast(String s) {
        toast = s;
        toastUntil = System.currentTimeMillis() + 2200;
    }

    private void send(int action, int a, int b, int c) {
        ClientPlayNetworking.send(new ActionPayload(action, a, b, c));
    }

    private boolean isArmed(String key) {
        return armed.equals(key) && System.currentTimeMillis() - armedAt < 2500;
    }

    private void arm(String key, boolean affordable, Runnable action) {
        if (!affordable) {
            toast("Не хватает денег!");
            return;
        }
        if (isArmed(key)) {
            armed = "";
            action.run();
        } else {
            armed = key;
            armedAt = System.currentTimeMillis();
        }
    }

    // ---------- рендер ----------

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0x99000000);
        scale = Math.min(1.6f, (height - 8) / (float) H);
        ox = Math.round((width - W * scale) / 2f);
        oy = Math.round((height - H * scale) / 2f);
        hits.clear();
        double lx = (mouseX - ox) / scale;
        double ly = (mouseY - oy) / scale;

        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(ox, oy, 0);
        pose.scale(scale, scale, 1f);
        drawPhone(g, lx, ly);
        pose.popPose();
    }

    private void hit(int x, int y, int w, int h, Runnable left, Runnable right) {
        hits.add(new Hit(x, y, w, h, left, right));
    }

    private void drawPhone(GuiGraphics g, double mx, double my) {
        Ui.rrect(g, 0, 0, W, H, 16, 0xFF181B26);
        Ui.rrect(g, 4, 4, W - 8, H - 8, 12, BG);

        // шапка
        Ui.rrect(g, 4, 4, W - 8, 74, 12, ORANGE);
        g.fill(4, 40, W - 4, 78, ORANGE);
        Ui.rrect(g, 52, 8, 56, 11, 5, 0xFF0B0D13);
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        Ui.text(g, font, time, 14, 10, 0xFFFFFFFF);
        Ui.rrect(g, 130, 10, 18, 8, 2, 0xFFFFFFFF);
        g.fill(132, 12, 144, 16, GREEN);

        Ui.scaled(g, font, Component.literal("ШопоМаркет").withStyle(ChatFormatting.BOLD), 12, 24, 1.5f, 0xFFFFFFFF);
        Ui.text(g, font, "Баланс:", 12, 44, 0xFFFFE9B0);
        Ui.scaled(g, font, Component.literal(Ui.fmt(PhoneClient.shownBalance()) + " ₽").withStyle(ChatFormatting.BOLD),
                12, 55, 1.3f, 0xFFFFFFFF);
        Ui.right(g, font, "заказов: " + PhoneClient.orders, W - 12, 62, 0xFFFFE9B0);

        // страницы
        switch (page) {
            case 0 -> drawCatalog(g, mx, my);
            case 1 -> drawTech(g, mx, my);
            case 2 -> drawCasino(g, mx, my);
            case 3 -> drawSell(g, mx, my);
            case 4 -> drawSlot(g, mx, my);
            case 5 -> drawFlip(g, mx, my);
            default -> drawCatalog(g, mx, my);
        }

        if (!toast.isEmpty() && System.currentTimeMillis() < toastUntil) {
            Ui.rrect(g, 20, 226, W - 40, 16, 8, RED);
            Ui.centered(g, font, toast, W / 2, 230, 0xFFFFFFFF);
        }

        drawTabs(g, mx, my);
    }

    private void subtitle(GuiGraphics g, String l1, String l2) {
        Ui.text(g, font, l1, 12, 82, GRAY);
        if (!l2.isEmpty()) Ui.text(g, font, l2, 12, 91, GRAY);
    }

    private void drawTabs(GuiGraphics g, double mx, double my) {
        g.fill(4, 250, W - 4, 251, 0xFFD5DAE3);
        String[] names = {"Каталог", "Техника", "Казино", "Продать"};
        int active = page == 0 ? 0 : page == 1 ? 1 : page == 3 ? 3 : 2;
        for (int i = 0; i < 4; i++) {
            int x = 4 + i * 38;
            boolean act = i == active;
            Ui.centeredScaled(g, font, names[i], x + 19, 258, 0.85f, act ? ORANGE : 0xFF8A93A6);
            if (act) g.fill(x + 8, 270, x + 30, 272, ORANGE);
            final int target = i;
            hit(x, 252, 38, 22, () -> {
                page = target;
                scroll = 0;
                toast = "";
            }, null);
        }
    }

    /** Одна карточка в списке. */
    private void row(GuiGraphics g, double mx, double my, int y, int h, int accent, ItemStack icon,
                     String title, String sub, String badge, String pill, int pillBg, Runnable click, Runnable rclick) {
        if (y + h < VIEW_TOP || y > VIEW_BOTTOM) return;

        int top = Math.max(y, VIEW_TOP);
        int bottom = Math.min(y + h, VIEW_BOTTOM);
        boolean hover = mx >= 8 && mx < W - 8 && my >= top && my < bottom;

        g.enableScissor(0, VIEW_TOP, W, VIEW_BOTTOM);
        Ui.rrect(g, 8, y, W - 16, h, 5, hover ? 0xFFF8FAFD : 0xFFFFFFFF);
        g.fill(8, y + 3, 11, y + h - 3, accent);

        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(16, y + (h - 16) / 2f, 0);
        g.renderItem(icon, 0, 0);
        pose.popPose();

        Ui.scaled(g, font, Component.literal(font.plainSubstrByWidth(title, 110)).withStyle(ChatFormatting.BOLD),
                36, y + 4, 1.0f, DARK);
        Ui.scaledText(g, font, sub, 36, y + 16, 0.85f, GRAY);

        int pillLeft = Ui.pill(g, font, W - 12, y + h - 14, pill, pillBg, 0xFFFFFFFF);
        if (badge != null) {
            Ui.pill(g, font, pillLeft - 3, y + h - 14, badge, RED, 0xFFFFFFFF);
        }
        g.disableScissor();

        if (bottom > top) {
            hit(8, top, W - 16, bottom - top, click, rclick);
        }
    }

    private void clampScroll(int contentHeight) {
        int max = Math.max(0, contentHeight - (VIEW_BOTTOM - VIEW_TOP));
        scroll = Math.max(0, Math.min(max, scroll));
    }

    // ---------- Каталог (кейсы) ----------

    private void drawCatalog(GuiGraphics g, double mx, double my) {
        subtitle(g, "Случайный товар без повторов.", "Доставка с неба. Бесплатно.");
        int bal = PhoneClient.balance;
        for (int t = 0; t < 5; t++) {
            final int tier = t;
            int y = VIEW_TOP + t * 30;
            int got = Integer.bitCount(PhoneClient.collected[t]);
            boolean ok = bal >= CasePools.PRICES[t];
            String key = "case" + t;
            boolean armedNow = isArmed(key);
            String pill = armedNow ? "Купить?" : Ui.price(CasePools.PRICES[t]);
            int bg = armedNow ? ORANGE : ok ? 0xFF15AABF : PILL_GRAY;
            ItemStack icon = new ItemStack(ModBlocks.caseBlock(t).asItem());
            row(g, mx, my, y, 28, CasePools.COLORS[t], icon, (t + 1) + ". " + CasePools.NAMES[t],
                    "собрано " + got + "/" + CasePools.size(t), null, pill, bg,
                    () -> arm(key, ok, () -> send(Net.A_BUY_CASE, tier, 0, 0)), null);
        }
    }

    // ---------- Техника ----------

    private void drawTech(GuiGraphics g, double mx, double my) {
        subtitle(g, "Каждая вещь с мемной функцией.", "Акции обновляются каждый день!");
        Gadget[] all = Gadget.values();
        int rowH = 36;
        clampScroll(all.length * rowH);
        int bal = PhoneClient.balance;
        long day = Minecraft.getInstance().level != null ? Minecraft.getInstance().level.getDayTime() / 24000L : 0L;
        for (int i = 0; i < all.length; i++) {
            final int idx = i;
            Gadget gd = all[i];
            int y = VIEW_TOP + i * rowH - scroll;
            int disc = Shop.discount(day, i);
            int price = Shop.price(gd, disc);
            boolean ok = bal >= price;
            String key = "gad" + i;
            boolean armedNow = isArmed(key);
            String pill = armedNow ? "Купить?" : Ui.price(price);
            int bg = armedNow ? ORANGE : ok ? GREEN : PILL_GRAY;
            String desc = font.plainSubstrByWidth(gd.description, 150);
            row(g, mx, my, y, 34, 0xFF40C057, new ItemStack(ModItems.gadget(gd)), gd.ruName,
                    desc, disc > 0 ? "-" + disc + "%" : null, pill, bg,
                    () -> arm(key, ok, () -> send(Net.A_BUY_GADGET, idx, 0, 0)), null);
        }
    }

    // ---------- Казино ----------

    private void drawCasino(GuiGraphics g, double mx, double my) {
        subtitle(g, "Играй осторожно!", "Мы не отвечаем за ваши потери.");
        card(g, mx, my, 100, 0xFF9C36B5, new ItemStack(Items.BELL), "Игровой автомат",
                "777 = джекпот и ключи от жилья", () -> page = 4);
        card(g, mx, my, 168, 0xFFFAB005, new ItemStack(Items.GOLD_INGOT), "Орёл или решка",
                "Удвой ставку или потеряй всё", () -> page = 5);
    }

    private void card(GuiGraphics g, double mx, double my, int y, int accent, ItemStack icon, String title,
                      String sub, Runnable click) {
        boolean hover = mx >= 8 && mx < W - 8 && my >= y && my < y + 60;
        Ui.rrect(g, 8, y, W - 16, 60, 8, hover ? 0xFFF8FAFD : 0xFFFFFFFF);
        g.fill(8, y + 6, 12, y + 54, accent);
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(24, y + 10, 0);
        pose.scale(2f, 2f, 1f);
        g.renderItem(icon, 0, 0);
        pose.popPose();
        Ui.scaled(g, font, Component.literal(title).withStyle(ChatFormatting.BOLD), 64, y + 14, 1.0f, DARK);
        Ui.scaledText(g, font, font.plainSubstrByWidth(sub, 118), 64, y + 28, 0.8f, GRAY);
        Ui.pill(g, font, W - 14, y + 42, "Играть", ORANGE, 0xFFFFFFFF);
        hit(8, y, W - 16, 60, click, null);
    }

    private void betSelector(GuiGraphics g, int y, String label, Runnable prev, Runnable next) {
        Ui.rrect(g, 14, y, 18, 14, 7, 0xFFFFFFFF);
        Ui.centered(g, font, "<", 23, y + 3, DARK);
        Ui.rrect(g, W - 32, y, 18, 14, 7, 0xFFFFFFFF);
        Ui.centered(g, font, ">", W - 23, y + 3, DARK);
        Ui.centered(g, font, label, W / 2, y + 3, DARK);
        hit(14, y, 18, 14, prev, null);
        hit(W - 32, y, 18, 14, next, null);
    }

    // ---------- Автомат ----------

    private boolean slotBusy() {
        long now = System.currentTimeMillis();
        if (slotWaiting && now - slotWaitStart > 3500) slotWaiting = false;
        return slotWaiting || (slotStart > 0 && now - slotStart < SLOT_MS);
    }

    private void drawSlot(GuiGraphics g, double mx, double my) {
        subtitle(g, "Игровой автомат", "Три одинаковых символа - выигрыш!");
        long now = System.currentTimeMillis();
        ItemStack[] sym = symbols();
        boolean waiting = slotWaiting;
        long el = now - slotStart;
        boolean animating = slotStart > 0 && el < SLOT_MS;

        for (int i = 0; i < 3; i++) {
            int x = 16 + i * 44;
            Ui.rrect(g, x, 104, 40, 44, 6, 0xFFFFFFFF);
            Ui.rrect(g, x + 2, 106, 36, 40, 5, 0xFFF3F5F9);
            ItemStack show;
            if (waiting || (animating && el < SLOT_STOP[i])) {
                show = sym[(int) ((now / 80 + i * 3) % 5)];
            } else if (slotStart > 0) {
                show = sym[slotRes[i]];
            } else {
                show = ItemStack.EMPTY;
            }
            if (!show.isEmpty()) {
                PoseStack pose = g.pose();
                pose.pushPose();
                pose.translate(x + 4, 112, 0);
                pose.scale(2f, 2f, 1f);
                g.renderItem(show, 0, 0);
                pose.popPose();
            } else {
                Ui.centered(g, font, "?", x + 20, 122, GRAY);
            }
        }

        // результат
        if (slotStart > 0 && !animating && !waiting) {
            if (slotJackpot) {
                int c = (now / 200) % 2 == 0 ? 0xFFFAB005 : RED;
                Ui.centered(g, font, "ДЖЕКПОТ! +" + Ui.fmt(slotPayout) + " ₽", W / 2, 156, c);
            } else if (slotPayout > slotBetAmt) {
                Ui.centered(g, font, "ВЫИГРЫШ +" + Ui.fmt(slotPayout) + " ₽", W / 2, 156, GREEN);
            } else if (slotPayout == slotBetAmt && slotPayout > 0) {
                Ui.centered(g, font, "Ставка возвращена", W / 2, 156, 0xFFB08900);
            } else {
                Ui.centered(g, font, "Мимо. Попробуй ещё!", W / 2, 156, GRAY);
            }
        }

        betSelector(g, 170, "Ставка: " + Ui.fmt(PhoneServer.SLOT_BETS[slotBet]) + " ₽",
                () -> slotBet = (slotBet + PhoneServer.SLOT_BETS.length - 1) % PhoneServer.SLOT_BETS.length,
                () -> slotBet = (slotBet + 1) % PhoneServer.SLOT_BETS.length);

        boolean busy = slotBusy();
        Ui.rrect(g, 20, 192, W - 40, 24, 12, busy ? PILL_GRAY : ORANGE);
        Ui.scaled(g, font, Component.literal("КРУТИТЬ").withStyle(ChatFormatting.BOLD),
                W / 2 - font.width("КРУТИТЬ") / 2, 200, 1.0f, 0xFFFFFFFF);
        hit(20, 192, W - 40, 24, () -> {
            if (slotBusy()) return;
            if (PhoneClient.balance < PhoneServer.SLOT_BETS[slotBet]) {
                toast("Не хватает денег!");
                return;
            }
            slotWaiting = true;
            slotWaitStart = System.currentTimeMillis();
            send(Net.A_SPIN, slotBet, 0, 0);
        }, null);

        Ui.centeredScaled(g, font, "Вишня x10  Лимон x15  Колокол x30", W / 2, 232, 0.75f, GRAY);
        Ui.centeredScaled(g, font, "Алмаз x75  777 x300 + ключи от жилья", W / 2, 241, 0.75f, GRAY);
    }

    // ---------- Орёл или решка ----------

    private boolean flipBusy() {
        long now = System.currentTimeMillis();
        if (flipWaiting && now - flipWaitStart > 3500) flipWaiting = false;
        return flipWaiting || (flipStart > 0 && now - flipStart < FLIP_MS);
    }

    private void drawFlip(GuiGraphics g, double mx, double my) {
        subtitle(g, "Орёл или решка", "Шанс угадать: 47%. Выигрыш x2.");
        long now = System.currentTimeMillis();
        long el = now - flipStart;
        boolean animating = flipStart > 0 && el < FLIP_MS;

        double angle;
        if (flipWaiting) {
            angle = (now % 600) / 600.0 * Math.PI * 2;
        } else if (animating) {
            double p = el / (double) FLIP_MS;
            double e = 1 - (1 - p) * (1 - p);
            angle = e * (flipLanded == 0 ? 8 : 9) * Math.PI;
        } else {
            angle = (flipStart > 0 && flipLanded == 1) ? Math.PI : 0;
        }
        double c = Math.cos(angle);
        boolean heads = c >= 0;
        int w = Math.max(4, (int) (46 * Math.abs(c)));
        int cx = W / 2;
        Ui.rrect(g, cx - w / 2, 106, w, 46, Math.min(23, w / 2), heads ? 0xFFFAB005 : 0xFFB8BFCC);
        if (w > 22) {
            Ui.centered(g, font, heads ? "ОРЁЛ" : "РЕШКА", cx, 125, DARK);
        }

        if (flipStart > 0 && !animating && !flipWaiting) {
            if (flipWin) {
                Ui.centered(g, font, "Угадал! +" + Ui.fmt(flipPayout - flipBetAmt) + " ₽", W / 2, 156, GREEN);
            } else {
                Ui.centered(g, font, "Не угадал: -" + Ui.fmt(flipBetAmt) + " ₽", W / 2, 156, RED);
            }
        }

        betSelector(g, 170, "Ставка: " + Ui.fmt(PhoneServer.FLIP_BETS[flipBet]) + " ₽",
                () -> flipBet = (flipBet + PhoneServer.FLIP_BETS.length - 1) % PhoneServer.FLIP_BETS.length,
                () -> flipBet = (flipBet + 1) % PhoneServer.FLIP_BETS.length);

        boolean busy = flipBusy();
        for (int s = 0; s < 2; s++) {
            final int side = s;
            int x = 14 + s * 68;
            Ui.rrect(g, x, 194, 64, 24, 12, busy ? PILL_GRAY : (s == 0 ? 0xFFFAB005 : 0xFF6C7A92));
            String label = s == 0 ? "ОРЁЛ" : "РЕШКА";
            Ui.centered(g, font, label, x + 32, 202, 0xFFFFFFFF);
            hit(x, 194, 64, 24, () -> {
                if (flipBusy()) return;
                if (PhoneClient.balance < PhoneServer.FLIP_BETS[flipBet]) {
                    toast("Не хватает денег!");
                    return;
                }
                flipWaiting = true;
                flipWaitStart = System.currentTimeMillis();
                send(Net.A_FLIP, flipBet, side, 0);
            }, null);
        }
    }

    // ---------- Продажа ----------

    private void drawSell(GuiGraphics g, double mx, double my) {
        subtitle(g, "Продай что угодно за деньги.", "ЛКМ - весь стак, ПКМ - одну штуку.");
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Inventory inv = mc.player.getInventory();

        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < 36; i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && Prices.total(s) > 0) slots.add(i);
        }
        if (slots.isEmpty()) {
            Ui.centered(g, font, "Нечего продавать.", W / 2, 150, GRAY);
            Ui.centeredScaled(g, font, "Добывай руду и приходи!", W / 2, 164, 0.85f, GRAY);
            return;
        }
        int rowH = 26;
        clampScroll(slots.size() * rowH);
        for (int k = 0; k < slots.size(); k++) {
            int slot = slots.get(k);
            ItemStack s = inv.getItem(slot);
            int y = VIEW_TOP + k * rowH - scroll;
            int total = Prices.total(s);
            String name = s.getHoverName().getString();
            row(g, mx, my, y, 24, GREEN, s, name, "x" + s.getCount(), null, "+" + Ui.price(total), GREEN,
                    () -> {
                        send(Net.A_SELL, slot, 1, 0);
                    },
                    () -> send(Net.A_SELL, slot, 0, 0));
        }
    }

    // ---------- ввод ----------

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double lx = (mouseX - ox) / scale;
        double ly = (mouseY - oy) / scale;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (lx >= h.x() && lx < h.x() + h.w() && ly >= h.y() && ly < h.y() + h.h()) {
                Runnable r = (button == 1 && h.right() != null) ? h.right() : h.left();
                if (r != null) {
                    Minecraft.getInstance().getSoundManager().play(
                            SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                    r.run();
                }
                return true;
            }
        }
        if (lx < 0 || ly < 0 || lx > W || ly > H) {
            onClose();
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (page == 1 || page == 3) {
            scroll -= (int) (scrollY * 18);
            if (scroll < 0) scroll = 0;
            return true;
        }
        return false;
    }
}
