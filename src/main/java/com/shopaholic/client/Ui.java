package com.shopaholic.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Рисование: скруглённые прямоугольники, текст, таблетки с ценами. */
public final class Ui {
    private Ui() {}

    public static void rrect(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0) return;
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }
        g.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(Math.max(0, r * r - dy * dy)));
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            g.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
        }
    }

    public static void text(GuiGraphics g, Font f, String s, int x, int y, int color) {
        g.drawString(f, s, x, y, color, false);
    }

    public static void centered(GuiGraphics g, Font f, String s, int cx, int y, int color) {
        g.drawString(f, s, cx - f.width(s) / 2, y, color, false);
    }

    public static void right(GuiGraphics g, Font f, String s, int rx, int y, int color) {
        g.drawString(f, s, rx - f.width(s), y, color, false);
    }

    public static void scaled(GuiGraphics g, Font f, Component c, int x, int y, float s, int color) {
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(s, s, 1f);
        g.drawString(f, c, 0, 0, color, false);
        pose.popPose();
    }

    public static void scaledText(GuiGraphics g, Font f, String str, int x, int y, float s, int color) {
        scaled(g, f, Component.literal(str), x, y, s, color);
    }

    public static void centeredScaled(GuiGraphics g, Font f, String str, int cx, int y, float s, int color) {
        int w = (int) (f.width(str) * s);
        scaled(g, f, Component.literal(str), cx - w / 2, y, s, color);
    }

    /** Таблетка с текстом, прижатая к правому краю. Возвращает левую границу. */
    public static int pill(GuiGraphics g, Font f, int rightX, int y, String label, int bg, int fg) {
        int w = f.width(label) + 10;
        int x = rightX - w;
        rrect(g, x, y, w, 12, 6, bg);
        g.drawString(f, label, x + 5, y + 2, fg, false);
        return x;
    }

    public static String fmt(int v) {
        String s = Integer.toString(Math.abs(v));
        StringBuilder sb = new StringBuilder();
        int cnt = 0;
        for (int i = s.length() - 1; i >= 0; i--) {
            sb.append(s.charAt(i));
            if (++cnt % 3 == 0 && i > 0) sb.append(' ');
        }
        String res = sb.reverse().toString();
        return v < 0 ? "-" + res : res;
    }

    /** Компактная цена для таблетки. */
    public static String price(int v) {
        if (v >= 1_000_000 && v % 1_000_000 == 0) return (v / 1_000_000) + " млн ₽";
        return fmt(v) + " ₽";
    }
}
