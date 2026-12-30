package com.riftbreaker;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public enum Universe {
    EARTH("earth", "Earth-616", Level.OVERWORLD),
    OVERRUN("overrun", "The Overrun", make("overrun")),
    WINTER("long_winter", "The Long Winter", make("long_winter")),
    VOID("void", "The Void", make("void")),
    MVA("mva", "Minecraft Variance Authority", make("mva")),
    TREE("world_tree", "The End of Time", make("world_tree")),
    BATTLEWORLD("battleworld", "Battleworld", make("battleworld"));

    public final String id;
    public final String title;
    public final ResourceKey<Level> key;

    Universe(String id, String title, ResourceKey<Level> key) {
        this.id = id;
        this.title = title;
        this.key = key;
    }

    private static ResourceKey<Level> make(String name) {
        return ResourceKey.create(Registries.DIMENSION, new ResourceLocation(Riftbreaker.MODID, name));
    }

    /** Universes that bombs and incursions are able to destroy. */
    public boolean destructible() {
        return this == EARTH || this == OVERRUN || this == WINTER;
    }

    public static Universe of(Level level) {
        for (Universe u : values()) {
            if (u.key == level.dimension()) return u;
        }
        return null;
    }
}
