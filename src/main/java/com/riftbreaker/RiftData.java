package com.riftbreaker;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Story state shared by everyone on the server. */
public class RiftData extends SavedData {
    public final Set<String> destroyed = new HashSet<>();
    public final Set<String> built = new HashSet<>();
    public boolean incursion;
    public int timer;
    public boolean godDefeated;
    public BlockPos statue = BlockPos.ZERO;

    public static RiftData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(RiftData::load, RiftData::new, "riftbreaker");
    }

    private static RiftData load(CompoundTag tag) {
        RiftData d = new RiftData();
        for (String s : tag.getString("destroyed").split(",")) if (!s.isEmpty()) d.destroyed.add(s);
        for (String s : tag.getString("built").split(",")) if (!s.isEmpty()) d.built.add(s);
        d.incursion = tag.getBoolean("incursion");
        d.timer = tag.getInt("timer");
        d.godDefeated = tag.getBoolean("god");
        d.statue = BlockPos.of(tag.getLong("statue"));
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putString("destroyed", String.join(",", destroyed));
        tag.putString("built", String.join(",", built));
        tag.putBoolean("incursion", incursion);
        tag.putInt("timer", timer);
        tag.putBoolean("god", godDefeated);
        tag.putLong("statue", statue.asLong());
        return tag;
    }

    public boolean isDestroyed(Universe u) {
        return destroyed.contains(u.id);
    }
}
