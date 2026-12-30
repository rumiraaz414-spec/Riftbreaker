package com.riftbreaker;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;

public final class Structures {
    private Structures() {}

    private static void set(ServerLevel l, BlockPos p, Block b) {
        l.setBlock(p, b.defaultBlockState(), 2);
    }

    private static void fill(ServerLevel l, BlockPos a, BlockPos b, Block block) {
        for (BlockPos p : BlockPos.betweenClosed(a, b)) set(l, p, block);
    }

    private static void chest(ServerLevel l, BlockPos p, ItemStack... loot) {
        set(l, p, Blocks.CHEST);
        if (l.getBlockEntity(p) instanceof ChestBlockEntity c) {
            for (int i = 0; i < loot.length; i++) c.setItem((i * 5 + 2) % 27, loot[i]);
        }
    }

    private static ItemStack of(Item item, int count) {
        return new ItemStack(item, count);
    }

    public static void buildOnce(ServerLevel level, String name) {
        RiftData story = RiftData.get(level.getServer());
        if (!story.built.add(name)) return;
        story.setDirty();
        if (name.equals("mva")) headquarters(level);
        else worldTree(level);
    }

    /** A broken ship. In the Void its chest holds the parts for a Scrap Tempad. */
    public static void wreck(ServerLevel l, BlockPos base, boolean inVoid) {
        for (int x = -7; x <= 7; x++) {
            int half = Math.abs(x) >= 6 ? 1 : (Math.abs(x) >= 4 ? 2 : 3);
            for (int z = -half; z <= half; z++) {
                set(l, base.offset(x, 0, z), Blocks.DARK_OAK_PLANKS);
                boolean edge = Math.abs(z) == half || Math.abs(x) == 7;
                if (edge && (x * 7 + z * 3 + 40) % 5 != 0) {
                    set(l, base.offset(x, 1, z), Blocks.SPRUCE_PLANKS);
                    if ((x + 20) % 3 != 0) set(l, base.offset(x, 2, z), Blocks.SPRUCE_PLANKS);
                }
            }
        }
        fill(l, base.offset(0, 1, 0), base.offset(0, 9, 0), Blocks.STRIPPED_SPRUCE_LOG);
        for (int z = -3; z <= 3; z++) {
            for (int y = 5; y <= 8; y++) {
                if ((z * z + y * 3) % 7 != 0 && z != 0) set(l, base.offset(0, y, z), Blocks.WHITE_WOOL);
            }
        }
        set(l, base.offset(0, 10, 0), Blocks.SOUL_LANTERN);
        set(l, base.offset(3, 1, 1), Blocks.CRAFTING_TABLE);
        set(l, base.offset(4, 1, 1), Blocks.FURNACE);
        if (inVoid) {
            chest(l, base.offset(-4, 1, 0),
                    of(ModContent.SCRAP_METAL.get(), 4), of(ModContent.VOID_CORE.get(), 1),
                    of(ModContent.TEMPORAL_CIRCUIT.get(), 1), of(Items.BREAD, 8), of(Items.IRON_SWORD, 1));
        } else {
            chest(l, base.offset(-4, 1, 0),
                    of(ModContent.RAW_CHRONIUM.get(), 6), of(ModContent.SCRAP_METAL.get(), 2),
                    of(Items.ENDER_PEARL, 3), of(Items.BREAD, 8), of(Items.AMETHYST_SHARD, 4));
        }
    }

    public static void voidWrecks(ServerLevel level, BlockPos arrival) {
        int[][] spots = {{18, 0}, {-24, 20}, {8, -30}};
        for (int[] s : spots) {
            BlockPos p = Travel.surface(level, arrival.getX() + s[0], arrival.getZ() + s[1]);
            wreck(level, p.below(), true);
        }
    }

    /** A ruined lookout tower with variants living in it. */
    public static void outpost(ServerLevel l, BlockPos base) {
        for (int y = 0; y <= 9; y++) {
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    BlockPos p = base.offset(x, y, z);
                    boolean wall = Math.abs(x) == 3 || Math.abs(z) == 3;
                    if (y == 0 || y == 5) set(l, p, Blocks.STONE_BRICKS);
                    else if (wall && (x * 5 + y * 7 + z * 11 + 90) % 6 != 0) {
                        set(l, p, (x + y + z) % 3 == 0 ? Blocks.CRACKED_STONE_BRICKS : Blocks.MOSSY_STONE_BRICKS);
                    } else set(l, p, Blocks.AIR);
                }
            }
        }
        fill(l, base.offset(0, 1, 3), base.offset(0, 2, 3), Blocks.AIR);
        for (int y = 1; y <= 5; y++) {
            l.setBlock(base.offset(2, y, 0), Blocks.LADDER.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.LadderBlock.FACING, net.minecraft.core.Direction.WEST), 2);
            set(l, base.offset(3, y, 0), Blocks.STONE_BRICKS);
        }
        chest(l, base.offset(-2, 6, -2), of(ModContent.CHRONIUM_INGOT.get(), 3),
                of(ModContent.TEMPORAL_CIRCUIT.get(), 1), of(Items.GOLDEN_APPLE, 1));
        VariantEntity.spawn(l, base.offset(0, 1, 0), null, false);
        VariantEntity.spawn(l, base.offset(0, 6, 0), null, false);
    }

    private static void headquarters(ServerLevel l) {
        BlockPos o = new BlockPos(0, 64, 0);
        for (int x = -20; x <= 20; x++) {
            for (int z = -26; z <= 16; z++) {
                boolean wall = Math.abs(x) == 20 || z == -26 || z == 16;
                set(l, o.offset(x, 0, z), (x + z + 100) % 2 == 0 ? Blocks.SMOOTH_SANDSTONE : Blocks.CUT_COPPER);
                for (int y = 1; y <= 12; y++) {
                    set(l, o.offset(x, y, z), wall ? (y % 4 == 0 ? Blocks.CUT_COPPER : Blocks.STRIPPED_DARK_OAK_WOOD) : Blocks.AIR);
                }
                set(l, o.offset(x, 13, z), (x % 5 == 0 && z % 5 == 0) ? Blocks.SHROOMLIGHT : Blocks.DARK_OAK_PLANKS);
            }
        }
        for (int x = -15; x <= 15; x += 10) {
            for (int z = -14; z <= 6; z += 10) {
                fill(l, o.offset(x, 1, z), o.offset(x, 12, z), Blocks.STRIPPED_DARK_OAK_LOG);
            }
        }
        // Timeline monitor on the far wall
        for (int x = -12; x <= 12; x++) {
            for (int y = 3; y <= 9; y++) {
                boolean line = y == 6 + (int) Math.round(Math.sin(x * 0.7) * (Math.abs(x) % 5 == 0 ? 2 : 0));
                set(l, o.offset(x, y, -25), line ? Blocks.OCHRE_FROGLIGHT : Blocks.BLACK_CONCRETE);
            }
        }
        for (int x = -10; x <= 10; x += 5) {
            if (x == 0) continue;
            fill(l, o.offset(x - 1, 1, -4), o.offset(x + 1, 1, -4), Blocks.SPRUCE_SLAB);
            set(l, o.offset(x, 2, -4), Blocks.LANTERN);
        }
        set(l, o.offset(0, 1, -20), ModContent.TREE_GATE.get());
        set(l, o.offset(5, 1, 12), Blocks.CRAFTING_TABLE);
        chest(l, o.offset(-18, 1, -22), of(ModContent.TEMPORAL_CIRCUIT.get(), 4), of(ModContent.CHRONIUM_INGOT.get(), 8),
                of(ModContent.TIME_COLLAR.get(), 1));
        chest(l, o.offset(18, 1, -22), of(ModContent.RESET_CHARGE.get(), 2), of(ModContent.VOID_CORE.get(), 2),
                of(ModContent.TIME_STICK.get(), 1));
        for (int x : new int[] {-8, 8}) HunterEntity.spawn(l, o.offset(x, 1, -14), true);
    }

    private static void worldTree(ServerLevel l) {
        BlockPos o = new BlockPos(0, 100, 0);
        // Platform
        for (int x = -28; x <= 28; x++) {
            for (int z = -28; z <= 28; z++) {
                int d = x * x + z * z;
                if (d <= 27 * 27) set(l, o.offset(x, 0, z), d > 24 * 24 ? Blocks.CRYING_OBSIDIAN : Blocks.POLISHED_BLACKSTONE);
            }
        }
        // Trunk and roots
        for (int y = -30; y <= 34; y++) {
            int r = y < 0 ? 3 + (-y) / 8 : Math.max(2, 5 - y / 8);
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    if (x * x + z * z <= r * r) set(l, o.offset(x, y, z - 12), (x + y + z + 100) % 9 == 0 ? Blocks.SHROOMLIGHT : Blocks.DARK_OAK_WOOD);
                }
            }
        }
        // Branches: each one is a timeline
        Block[] glow = {Blocks.VERDANT_FROGLIGHT, Blocks.PEARLESCENT_FROGLIGHT, Blocks.OCHRE_FROGLIGHT};
        for (int b = 0; b < 12; b++) {
            double a = b * Math.PI / 6;
            double start = 12 + (b % 4) * 6;
            for (int i = 0; i < 26; i++) {
                int x = (int) Math.round(Math.cos(a) * i);
                int z = (int) Math.round(Math.sin(a) * i) - 12;
                int y = (int) Math.round(start + i * 0.45 + Math.sin(i * 0.4) * 2);
                set(l, o.offset(x, y, z), i % 4 == 0 ? glow[b % 3] : Blocks.DARK_OAK_WOOD);
                if (i > 20) {
                    l.setBlock(o.offset(x, y + 1, z), Blocks.AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true), 2);
                }
            }
        }
    }

    public static void spawnGod(ServerLevel level) {
        if (RiftData.get(level.getServer()).godDefeated) return;
        AABB arena = new AABB(-60, 60, -60, 60, 200, 60);
        if (!level.getEntitiesOfClass(GodVariantEntity.class, arena).isEmpty()) return;
        Fx.later(40, () -> {
            if (RiftData.get(level.getServer()).godDefeated
                    || !level.getEntitiesOfClass(GodVariantEntity.class, arena).isEmpty()) return;
            GodVariantEntity god = ModContent.GOD.get().create(level);
            if (god == null) return;
            god.moveTo(0.5, 101, 0.5, 0, 0);
            god.setPersistenceRequired();
            level.addFreshEntity(god);
            level.players().forEach(p -> Travel.say(p, "God of the Multiverse: You broke every branch to reach me. I am what you become."));
        });
    }

    public static void battlekeep(ServerLevel l, BlockPos o) {
        for (int x = -10; x <= 10; x++) {
            for (int z = -10; z <= 10; z++) {
                set(l, o.offset(x, 0, z), Blocks.POLISHED_DEEPSLATE);
                boolean wall = Math.abs(x) == 10 || Math.abs(z) == 10;
                boolean tower = Math.abs(x) >= 8 && Math.abs(z) >= 8;
                int h = tower ? 14 : (wall ? 6 : 0);
                for (int y = 1; y <= h; y++) set(l, o.offset(x, y, z), y == h ? Blocks.GILDED_BLACKSTONE : Blocks.DEEPSLATE_BRICKS);
                if (tower && Math.abs(x) == 9 && Math.abs(z) == 9) set(l, o.offset(x, 15, z), Blocks.BEACON);
            }
        }
        fill(l, o.offset(-1, 1, 10), o.offset(1, 4, 10), Blocks.AIR);
        chest(l, o.offset(0, 1, -7), of(Items.NETHERITE_INGOT, 4), of(Items.ENCHANTED_GOLDEN_APPLE, 3), of(Items.ELYTRA, 1));
    }
}
