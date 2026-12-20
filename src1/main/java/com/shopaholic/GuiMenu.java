package com.shopaholic;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Базовый серверный интерфейс на основе обычного окна сундука.
 * Слоты бывают "кнопками" (заблокированы, при клике выполняют действие) и "свободными" (можно класть предметы).
 */
public abstract class GuiMenu extends AbstractContainerMenu {
    protected final int rows;
    protected final SimpleContainer container;
    protected final ServerPlayer owner;

    private final boolean[] free;
    private final Map<Integer, Runnable> actions = new HashMap<>();
    private Runnable pending;
    private int balanceSlot = -1;
    private int shownBalance = Integer.MIN_VALUE;

    private static MenuType<?> menuType(int rows) {
        return switch (rows) {
            case 1 -> MenuType.GENERIC_9x1;
            case 2 -> MenuType.GENERIC_9x2;
            case 3 -> MenuType.GENERIC_9x3;
            case 4 -> MenuType.GENERIC_9x4;
            case 5 -> MenuType.GENERIC_9x5;
            default -> MenuType.GENERIC_9x6;
        };
    }

    private static class GuiSlot extends Slot {
        private final GuiMenu menu;

        GuiSlot(GuiMenu menu, Container container, int index, int x, int y) {
            super(container, index, x, y);
            this.menu = menu;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return menu.free[getContainerSlot()];
        }

        @Override
        public boolean mayPickup(Player player) {
            return menu.free[getContainerSlot()];
        }
    }

    protected GuiMenu(int id, Inventory inv, int rows, ServerPlayer owner) {
        super(menuType(rows), id);
        this.rows = rows;
        this.owner = owner;
        this.container = new SimpleContainer(rows * 9);
        this.free = new boolean[rows * 9];

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < 9; c++) {
                addSlot(new GuiSlot(this, container, r * 9 + c, 8 + c * 18, 18 + r * 18));
            }
        }
        int off = (rows - 4) * 18;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 103 + r * 18 + off));
            }
        }
        for (int c = 0; c < 9; c++) {
            addSlot(new Slot(inv, c, 8 + c * 18, 161 + off));
        }
    }

    // ---------- построение интерфейса ----------

    protected void decor(int slot, ItemStack stack) {
        free[slot] = false;
        actions.remove(slot);
        container.setItem(slot, stack);
    }

    protected void button(int slot, ItemStack stack, Runnable action) {
        free[slot] = false;
        actions.put(slot, action);
        container.setItem(slot, stack);
    }

    protected void setFree(int from, int to) {
        for (int i = from; i <= to; i++) {
            free[i] = true;
            actions.remove(i);
        }
    }

    protected boolean isFree(int slot) {
        return free[slot];
    }

    protected void fillAll() {
        for (int i = 0; i < rows * 9; i++) {
            if (!free[i] && container.getItem(i).isEmpty()) {
                container.setItem(i, Gui.filler());
            }
        }
    }

    protected void showBalance(int slot) {
        this.balanceSlot = slot;
        this.shownBalance = Integer.MIN_VALUE;
        refreshBalance();
    }

    private void refreshBalance() {
        if (balanceSlot < 0) return;
        int b = Coins.balance(owner);
        if (b != shownBalance) {
            shownBalance = b;
            free[balanceSlot] = false;
            container.setItem(balanceSlot, Gui.icon(Items.GOLD_INGOT,
                    Gui.text("Баланс: " + b + " монет", ChatFormatting.GOLD)));
        }
    }

    /** Выполнить действие на следующем тике (например, открыть другое окно). */
    protected void later(Runnable r) {
        this.pending = r;
    }

    /** Вызывается каждый тик сервера, пока окно открыто. */
    public void tick() {
        if (pending != null) {
            Runnable r = pending;
            pending = null;
            r.run();
            return;
        }
        refreshBalance();
        onTick();
    }

    protected void onTick() {
    }

    // ---------- обработка кликов ----------

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId >= 0 && slotId < rows * 9 && !free[slotId]) {
            if (clickType == ClickType.PICKUP || clickType == ClickType.QUICK_MOVE) {
                Runnable action = actions.get(slotId);
                if (action != null) {
                    action.run();
                }
            }
            sendAllDataToRemote();
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;

        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int n = rows * 9;
        boolean moved;

        if (index < n) {
            moved = moveItemStackTo(stack, n, slots.size(), true);
        } else {
            moved = moveToFree(stack);
        }
        if (!moved) return ItemStack.EMPTY;

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    private boolean moveToFree(ItemStack stack) {
        boolean moved = false;
        for (int i = 0; i < rows * 9 && !stack.isEmpty(); i++) {
            if (!free[i]) continue;
            Slot s = slots.get(i);
            ItemStack target = s.getItem();
            if (target.isEmpty()) {
                s.setByPlayer(stack.split(stack.getCount()));
                s.setChanged();
                moved = true;
            } else if (ItemStack.isSameItemSameComponents(target, stack)) {
                int space = target.getMaxStackSize() - target.getCount();
                if (space > 0) {
                    int m = Math.min(space, stack.getCount());
                    target.grow(m);
                    stack.shrink(m);
                    s.setChanged();
                    moved = true;
                }
            }
        }
        return moved;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        for (int i = 0; i < rows * 9; i++) {
            if (free[i]) {
                ItemStack s = container.removeItemNoUpdate(i);
                if (!s.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(s);
                }
            }
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}
