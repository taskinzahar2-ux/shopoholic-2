package com.shopaholic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Строит дома прямо в мире.
 * Локальные координаты: x - влево/вправо (0 = центр), y - вверх (0 = пол), z - вперёд от игрока (0 = передняя стена с дверным проёмом).
 */
public class HouseBuilder {
    public enum Type { APARTMENT, STUDIO, MANSION }

    private static final int FLAGS = Block.UPDATE_CLIENTS;

    private final Level level;
    private final BlockPos base;
    private final Direction facing;
    private final int fx, fz, rx, rz;

    private HouseBuilder(Level level, BlockPos base, Direction facing) {
        this.level = level;
        this.base = base;
        this.facing = facing;
        this.fx = facing.getStepX();
        this.fz = facing.getStepZ();
        this.rx = -fz;
        this.rz = fx;
    }

    public static void build(Type type, Level level, Player player) {
        Direction facing = player.getDirection();
        BlockPos base = player.blockPosition().relative(facing, 3).below();
        HouseBuilder b = new HouseBuilder(level, base, facing);
        switch (type) {
            case APARTMENT -> b.apartment();
            case STUDIO -> b.studio();
            case MANSION -> b.mansion();
        }
    }

    // ---------- базовые операции ----------

    private BlockPos at(int x, int y, int z) {
        return new BlockPos(base.getX() + rx * x + fx * z, base.getY() + y, base.getZ() + rz * x + fz * z);
    }

    private void set(int x, int y, int z, BlockState state) {
        level.setBlock(at(x, y, z), state, FLAGS);
    }

    private void set(int x, int y, int z, Block block) {
        set(x, y, z, block.defaultBlockState());
    }

    private void setFacing(int x, int y, int z, Block block, Direction dir) {
        set(x, y, z, block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir));
    }

    private void fill(int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
        BlockState state = block.defaultBlockState();
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    set(x, y, z, state);
                }
            }
        }
    }

    /** Кровать: ноги в (x,y,z), голова в (x,y,z+1). */
    private void bed(int x, int y, int z) {
        BlockState bedState = Blocks.RED_BED.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        set(x, y, z, bedState.setValue(BlockStateProperties.BED_PART, BedPart.FOOT));
        set(x, y, z + 1, bedState.setValue(BlockStateProperties.BED_PART, BedPart.HEAD));
    }

    private void chest(int x, int y, int z, ItemStack... items) {
        setFacing(x, y, z, Blocks.CHEST, facing.getOpposite());
        if (level.getBlockEntity(at(x, y, z)) instanceof Container container) {
            int slot = 0;
            for (ItemStack s : items) {
                if (slot >= container.getContainerSize()) break;
                container.setItem(slot++, s);
            }
        }
    }

    /** Коробка: фундамент, пол, стены, крыша, окна, дверной проём. */
    private void shell(int hw, int d, int h, Block wall, Block floor, Block roof, Block glass,
                       int doorHalfWidth, int doorHeight, int winY1, int winY2, int winStep) {
        // расчистить место
        fill(-hw - 1, 1, -1, hw + 1, h + 2, d, Blocks.AIR);
        // фундамент и пол
        fill(-hw, -4, 0, hw, -1, d - 1, Blocks.COBBLESTONE);
        fill(-hw, 0, 0, hw, 0, d - 1, floor);
        // стены (сплошной блок, потом вынимаем внутренность)
        fill(-hw, 1, 0, hw, h - 2, d - 1, wall);
        fill(-hw + 1, 1, 1, hw - 1, h - 2, d - 2, Blocks.AIR);
        // крыша
        fill(-hw, h - 1, 0, hw, h - 1, d - 1, roof);
        // окна по бокам
        for (int z = 2; z <= d - 3; z += winStep) {
            for (int y = winY1; y <= winY2; y++) {
                set(-hw, y, z, glass);
                set(hw, y, z, glass);
            }
        }
        // окна в задней стене
        for (int x = -hw + 2; x <= hw - 2; x += winStep) {
            for (int y = winY1; y <= winY2; y++) {
                set(x, y, d - 1, glass);
            }
        }
        // дверной проём
        fill(-doorHalfWidth, 1, 0, doorHalfWidth, doorHeight, 0, Blocks.AIR);
    }

    // ---------- сами дома ----------

    /** Однушка: 7x8, уютная, с кроватью и кухней. */
    private void apartment() {
        int hw = 3, d = 8, h = 5;
        shell(hw, d, h, Blocks.WHITE_CONCRETE, Blocks.SPRUCE_PLANKS, Blocks.SMOOTH_STONE, Blocks.GLASS,
                0, 2, 2, 3, 3);

        fill(-1, 1, 2, 1, 1, 4, Blocks.RED_CARPET);
        bed(-2, 1, 5);
        set(2, 1, 6, Blocks.CRAFTING_TABLE);
        setFacing(2, 1, 5, Blocks.FURNACE, facing.getOpposite());
        chest(2, 1, 4, new ItemStack(Items.GOLD_INGOT, 6), new ItemStack(Items.BREAD, 8));
        set(2, 1, 3, Blocks.BOOKSHELF);
        set(0, 3, 4, Blocks.SEA_LANTERN);
    }

    /** Студия: 9x10, светлая, с кухней и книжной стенкой. */
    private void studio() {
        int hw = 4, d = 10, h = 6;
        shell(hw, d, h, Blocks.SMOOTH_QUARTZ, Blocks.POLISHED_ANDESITE, Blocks.SMOOTH_STONE, Blocks.GLASS,
                1, 3, 2, 4, 3);

        fill(-1, 1, 2, 1, 1, 6, Blocks.LIGHT_BLUE_CARPET);
        bed(-3, 1, 7);
        // кухня справа
        setFacing(3, 1, 2, Blocks.FURNACE, facing.getOpposite());
        setFacing(3, 1, 3, Blocks.SMOKER, facing.getOpposite());
        set(3, 1, 4, Blocks.CRAFTING_TABLE);
        chest(3, 1, 5, new ItemStack(Items.GOLD_INGOT, 12), new ItemStack(Items.GOLDEN_APPLE, 4));
        // книжная стенка слева
        fill(-3, 1, 2, -3, 2, 4, Blocks.BOOKSHELF);
        set(0, 4, 3, Blocks.SEA_LANTERN);
        set(0, 4, 7, Blocks.SEA_LANTERN);
    }

    /** Особняк: 21x15, колонны, 4 кровати, библиотека, кухня и сокровищница. */
    private void mansion() {
        int hw = 10, d = 15, h = 8;
        shell(hw, d, h, Blocks.STONE_BRICKS, Blocks.QUARTZ_BLOCK, Blocks.DARK_OAK_PLANKS, Blocks.GLASS,
                1, 4, 2, 5, 3);

        // колонны у входа
        fill(-2, 1, 0, -2, 5, 0, Blocks.QUARTZ_PILLAR);
        fill(2, 1, 0, 2, 5, 0, Blocks.QUARTZ_PILLAR);

        // колонны внутри и люстры
        int[] zs = {3, 7, 11};
        for (int z : zs) {
            fill(-5, 1, z, -5, h - 2, z, Blocks.QUARTZ_PILLAR);
            fill(5, 1, z, 5, h - 2, z, Blocks.QUARTZ_PILLAR);
            set(-6, h - 2, z, Blocks.SEA_LANTERN);
            set(0, h - 2, z, Blocks.SEA_LANTERN);
            set(6, h - 2, z, Blocks.SEA_LANTERN);
        }

        // красная дорожка
        fill(-1, 1, 1, 1, 1, 10, Blocks.RED_CARPET);

        // спальни: 4 кровати
        bed(-9, 1, 12);
        bed(-7, 1, 12);
        bed(7, 1, 12);
        bed(9, 1, 12);

        // библиотека у задней стены
        fill(-3, 1, 13, 3, 3, 13, Blocks.BOOKSHELF);
        fill(-9, 1, 2, -9, 3, 6, Blocks.BOOKSHELF);

        // кухня справа
        setFacing(9, 1, 2, Blocks.FURNACE, facing.getOpposite());
        setFacing(9, 1, 3, Blocks.SMOKER, facing.getOpposite());
        setFacing(9, 1, 4, Blocks.BLAST_FURNACE, facing.getOpposite());
        set(9, 1, 5, Blocks.CRAFTING_TABLE);

        // сокровищница
        chest(-2, 1, 12,
                new ItemStack(Items.DIAMOND, 16), new ItemStack(Items.EMERALD, 32),
                new ItemStack(Items.NETHERITE_INGOT, 2));
        chest(2, 1, 12,
                new ItemStack(Items.GOLD_INGOT, 64), new ItemStack(Items.GOLD_INGOT, 64),
                new ItemStack(Items.GOLD_INGOT, 64), new ItemStack(Items.GOLD_INGOT, 64),
                new ItemStack(Items.GOLDEN_APPLE, 8), new ItemStack(Items.TOTEM_OF_UNDYING, 1));
        set(0, 1, 12, Blocks.GOLD_BLOCK);
        set(0, 2, 12, Blocks.DIAMOND_BLOCK);
    }
}
