package com.shopaholic.client;

import java.util.List;

import com.shopaholic.net.Net;
import com.shopaholic.net.ResultPayload;
import com.shopaholic.net.StatePayload;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/** Состояние телефона на клиенте. */
public final class PhoneClient {
    private PhoneClient() {}

    public static int balance;
    public static int orders;
    public static int[] collected = new int[5];

    private static int shown;
    private static long holdUntil;

    /** Баланс, который показываем на экране (на время анимации держим старое значение). */
    public static int shownBalance() {
        if (System.currentTimeMillis() >= holdUntil) {
            shown = balance;
        }
        return shown;
    }

    public static void hold(long ms) {
        shown = shownBalance();
        holdUntil = System.currentTimeMillis() + ms;
    }

    public static void onState(StatePayload p) {
        balance = p.balance();
        orders = p.orders();
        List<Integer> c = p.collected();
        for (int i = 0; i < 5; i++) {
            collected[i] = i < c.size() ? c.get(i) : 0;
        }
        Minecraft mc = Minecraft.getInstance();
        if (p.page() >= 0) {
            if (mc.screen instanceof PhoneScreen ps) {
                ps.setPage(p.page());
            } else {
                mc.setScreen(new PhoneScreen(p.page()));
            }
        }
    }

    public static void onResult(ResultPayload p) {
        Minecraft mc = Minecraft.getInstance();
        List<Integer> d = p.data();
        switch (p.kind()) {
            case Net.R_CASE_SCREEN -> {
                if (d.size() >= 4) {
                    mc.setScreen(new CaseScreen(d.get(0), new BlockPos(d.get(1), d.get(2), d.get(3))));
                }
            }
            case Net.R_CASE_RESULT -> {
                if (mc.screen instanceof CaseScreen cs) {
                    cs.onResult(p);
                }
            }
            case Net.R_SLOT, Net.R_FLIP, Net.R_REJECT -> {
                if (mc.screen instanceof PhoneScreen ps) {
                    ps.onResult(p);
                }
                if (p.kind() == Net.R_REJECT && mc.screen instanceof CaseScreen cs) {
                    cs.reset();
                }
            }
            default -> {
            }
        }
    }
}
