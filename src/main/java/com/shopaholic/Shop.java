package com.shopaholic;

/** Акции в магазине техники: у каждой вещи своя скидка на каждый игровой день. */
public final class Shop {
    private Shop() {}

    private static final int[] DISCOUNTS = {0, 0, 0, 0, 10, 20, 30, 50};

    public static int discount(long day, int index) {
        long x = day * 6364136223846793005L + (index + 1) * 1442695040888963407L;
        x ^= x >>> 29;
        x *= 0xBF58476D1CE4E5B9L;
        x ^= x >>> 32;
        return DISCOUNTS[(int) Math.floorMod(x, (long) DISCOUNTS.length)];
    }

    public static int price(Gadget gadget, int discount) {
        return Math.max(10, gadget.price * (100 - discount) / 100);
    }
}
