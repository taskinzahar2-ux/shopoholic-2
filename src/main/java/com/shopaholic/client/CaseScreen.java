package com.shopaholic.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.shopaholic.CasePools;
import com.shopaholic.net.ActionPayload;
import com.shopaholic.net.Net;
import com.shopaholic.net.ResultPayload;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

/** Открытие кейса: рулетка с предметами. */
public class CaseScreen extends Screen {
    private static final int CARD = 40;
    private static final int PRIZE_IDX = 36;
    private static final long SPIN_MS = 5200;

    private final int tier;
    private final BlockPos pos;
    private final List<ItemStack> strip = new ArrayList<>();
    private ItemStack prize = ItemStack.EMPTY;
    private boolean waiting;
    private boolean started;
    private long start;
    private double jitter;

    private int btnX = -1000;
    private int btnY = -1000;

    public CaseScreen(int tier, BlockPos pos) {
        super(Component.literal(CasePools.NAMES[tier]));
        this.tier = tier;
        this.pos = pos;
        Random rnd = new Random();
        List<ItemStack> pool = CasePools.pool(tier);
        for (int i = 0; i < 48; i++) {
            strip.add(pool.get(rnd.nextInt(pool.size())).copy());
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    public void reset() {
        waiting = false;
    }

    public void onResult(ResultPayload p) {
        prize = p.stack().copy();
        Random rnd = new Random();
        List<ItemStack> pool = CasePools.pool(tier);
        strip.clear();
        for (int i = 0; i < 48; i++) {
            strip.add(pool.get(rnd.nextInt(pool.size())).copy());
        }
        strip.set(PRIZE_IDX, prize.copy());
        jitter = (rnd.nextDouble() - 0.5) * (CARD - 14);
        start = System.currentTimeMillis();
        started = true;
        waiting = false;
    }

    private double progress() {
        if (!started) return 0;
        return Math.min(1.0, (System.currentTimeMillis() - start) / (double) SPIN_MS);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0xB0000000);
        int cx = width / 2;
        int cy = height / 2;
        int px = cx - 150;
        int py = cy - 80;
        int accent = CasePools.COLORS[tier];

        Ui.rrect(g, px, py, 300, 160, 10, 0xFF1B1E2B);
        Ui.rrect(g, px, py, 300, 22, 10, accent);
        g.fill(px, py + 12, px + 300, py + 22, accent);
        Ui.scaled(g, font, Component.literal("Кейс: " + CasePools.NAMES[tier]).withStyle(ChatFormatting.BOLD),
                px + 10, py + 7, 1.0f, 0xFFFFFFFF);

        int vx = px + 10;
        int vy = py + 34;
        int vw = 280;
        int vh = 52;
        Ui.rrect(g, vx, vy, vw, vh, 6, 0xFF12141D);

        double p = progress();
        double e = 1 - Math.pow(1 - p, 4);
        double finalOffset = PRIZE_IDX * CARD + CARD / 2.0 - vw / 2.0 + jitter;
        double offset = started ? finalOffset * e : 0;

        g.enableScissor(vx, vy, vx + vw, vy + vh);
        for (int i = 0; i < strip.size(); i++) {
            int x = (int) Math.round(vx + i * CARD - offset);
            if (x + CARD < vx || x > vx + vw) continue;
            boolean center = started && p >= 1.0 && i == PRIZE_IDX;
            Ui.rrect(g, x + 2, vy + 3, CARD - 4, vh - 6, 5, center ? accent : 0xFF2A2E40);
            g.renderItem(strip.get(i), x + (CARD - 16) / 2, vy + (vh - 16) / 2);
        }
        g.disableScissor();
        g.fill(cx - 1, vy - 5, cx + 1, vy + vh + 5, 0xFFFFD43B);

        // низ окна: кнопка или результат
        boolean done = started && p >= 1.0;
        if (done) {
            String name = prize.getHoverName().getString();
            String line = "Выпало: " + (prize.getCount() > 1 ? prize.getCount() + "x " : "") + name;
            Ui.centered(g, font, line, cx, py + 98, 0xFFFFD43B);
            Ui.centeredScaled(g, font, "Предмет уже у тебя в инвентаре", cx, py + 110, 0.85f, 0xFF9AA3B5);
            drawButton(g, cx, py + 124, "ЗАБРАТЬ", 0xFF2FB344);
        } else if (started) {
            Ui.centered(g, font, "Крутим...", cx, py + 100, 0xFF9AA3B5);
            btnX = -1000;
        } else {
            Ui.centeredScaled(g, font, "Без повторов: пока не соберёшь все товары категории", cx, py + 98, 0.85f, 0xFF9AA3B5);
            drawButton(g, cx, py + 124, waiting ? "..." : "ОТКРЫТЬ", waiting ? 0xFF6C7A92 : 0xFFF08A1C);
        }
    }

    private void drawButton(GuiGraphics g, int cx, int y, String label, int color) {
        btnX = cx - 50;
        btnY = y;
        Ui.rrect(g, btnX, btnY, 100, 24, 12, color);
        Ui.centered(g, font, label, cx, y + 8, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean onButton = mouseX >= btnX && mouseX < btnX + 100 && mouseY >= btnY && mouseY < btnY + 24;
        if (onButton) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
            boolean done = started && progress() >= 1.0;
            if (done) {
                onClose();
            } else if (!started && !waiting) {
                waiting = true;
                ClientPlayNetworking.send(new ActionPayload(Net.A_OPEN_CRATE, pos.getX(), pos.getY(), pos.getZ()));
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
