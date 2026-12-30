package com.riftbreaker;

import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

public final class Travel {
    private Travel() {}

    /** Per-player data that survives death. */
    public static CompoundTag data(Player player) {
        CompoundTag root = player.getPersistentData();
        CompoundTag tag = root.getCompound(Player.PERSISTED_NBT_TAG);
        root.put(Player.PERSISTED_NBT_TAG, tag);
        return tag;
    }

    public static void say(Player player, String text) {
        player.displayClientMessage(Component.literal(text), false);
    }

    public static void award(ServerPlayer player, String name) {
        Advancement a = player.server.getAdvancements().getAdvancement(new ResourceLocation(Riftbreaker.MODID, name));
        if (a != null) player.getAdvancements().award(a, "code");
    }

    public static boolean go(ServerPlayer player, Universe target) {
        MinecraftServer server = player.server;
        RiftData story = RiftData.get(server);
        ServerLevel level = server.getLevel(target.key);
        if (level == null) {
            say(player, "That universe did not load.");
            return false;
        }
        if (story.isDestroyed(target)) {
            say(player, target.title + " has been destroyed.");
            return false;
        }
        CompoundTag data = data(player);
        ServerLevel from = player.serverLevel();
        if (from.dimension() == Universe.EARTH.key) data.putLong("Home", player.blockPosition().asLong());

        BlockPos arrival;
        if (target == Universe.MVA) {
            Structures.buildOnce(level, "mva");
            arrival = new BlockPos(0, 65, 10);
        } else if (target == Universe.TREE) {
            Structures.buildOnce(level, "tree");
            arrival = new BlockPos(0, 101, 24);
        } else if (target == Universe.EARTH && data.contains("Home")) {
            arrival = BlockPos.of(data.getLong("Home"));
            level.getChunk(arrival);
        } else {
            arrival = surface(level, player.getBlockX(), player.getBlockZ());
        }
        makeSafe(level, arrival);

        Fx.sound(from, player.position(), SoundEvents.ENDERMAN_TELEPORT, 1.0F, 0.6F);
        Fx.shockwave(from, player.position(), Fx.PURPLE, 4);
        player.stopRiding();
        player.teleportTo(level, arrival.getX() + 0.5, arrival.getY(), arrival.getZ() + 0.5,
                target == Universe.MVA || target == Universe.TREE ? 180.0F : player.getYRot(), 0.0F);
        player.fallDistance = 0;
        data.putInt("Stay", 0);
        Fx.shockwave(level, player.position(), Fx.ORANGE, 5);
        Fx.sound(level, player.position(), SoundEvents.PORTAL_TRAVEL, 0.3F, 1.6F);
        Fx.title(player, target.title, "");

        arrived(player, level, target, arrival);
        return true;
    }

    private static void arrived(ServerPlayer player, ServerLevel level, Universe target, BlockPos arrival) {
        CompoundTag data = data(player);
        if (target == Universe.OVERRUN || target == Universe.WINTER) {
            award(player, "first_rift");
            if (!data.getBoolean("Wreck_" + target.id)) {
                data.putBoolean("Wreck_" + target.id, true);
                Structures.wreck(level, surface(level, arrival.getX() + 14, arrival.getZ() + 6), false);
                Structures.outpost(level, surface(level, arrival.getX() - 28, arrival.getZ() + 18));
            }
        } else if (target == Universe.VOID) {
            award(player, "pruned");
            data.putDouble("MawX", arrival.getX() - 40);
            data.putDouble("MawZ", arrival.getZ() - 40);
            Structures.voidWrecks(level, arrival);
            say(player, "Your devices are jammed. Search the broken ships and build a Scrap Tempad.");
        } else if (target == Universe.MVA) {
            award(player, "mva");
        } else if (target == Universe.TREE) {
            award(player, "end_of_time");
            Structures.spawnGod(level);
        }
    }

    public static BlockPos surface(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y <= level.getMinBuildHeight()) y = 80;
        return new BlockPos(x, y, z);
    }

    private static void makeSafe(ServerLevel level, BlockPos pos) {
        BlockPos floor = pos.below();
        if (level.getBlockState(floor).getCollisionShape(level, floor).isEmpty()
                || !level.getFluidState(floor).isEmpty()) {
            for (BlockPos p : BlockPos.betweenClosed(floor.offset(-1, 0, -1), floor.offset(1, 0, 1))) {
                level.setBlockAndUpdate(p, Blocks.OBSIDIAN.defaultBlockState());
            }
        }
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
    }

    /** Where someone goes when the universe under them dies. */
    public static Universe refuge(RiftData story) {
        for (Universe u : new Universe[] {Universe.EARTH, Universe.OVERRUN, Universe.WINTER}) {
            if (!story.isDestroyed(u)) return u;
        }
        return Universe.TREE;
    }

    public static boolean destroy(MinecraftServer server, Universe u) {
        RiftData story = RiftData.get(server);
        if (!Riftbreaker.DESTRUCTION.get() || !u.destructible() || !story.destroyed.add(u.id)) return false;
        story.setDirty();
        for (ServerPlayer p : new java.util.ArrayList<>(server.getPlayerList().getPlayers())) {
            Fx.title(p, "UNIVERSE LOST", u.title);
            Fx.sound(p.serverLevel(), p.position(), SoundEvents.WITHER_DEATH, 1.0F, 0.5F);
            if (Universe.of(p.level()) == u) go(p, refuge(story));
        }
        return true;
    }
}
