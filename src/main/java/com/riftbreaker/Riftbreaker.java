package com.riftbreaker;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Riftbreaker.MODID)
public class Riftbreaker {
    public static final String MODID = "riftbreaker";
    public static final ForgeConfigSpec CONFIG;
    public static final ForgeConfigSpec.BooleanValue DESTRUCTION;
    public static final ForgeConfigSpec.IntValue INCURSION_MINUTES;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        DESTRUCTION = b.comment("If true, incursions and bombs can destroy universes, including Earth-616.")
                .define("worldsCanBeDestroyed", true);
        INCURSION_MINUTES = b.comment("Minutes before an incursion destroys a universe.")
                .defineInRange("incursionMinutes", 10, 1, 120);
        CONFIG = b.build();
    }

    public Riftbreaker() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModContent.BLOCKS.register(bus);
        ModContent.ITEMS.register(bus);
        ModContent.ENTITIES.register(bus);
        ModContent.TABS.register(bus);
        bus.addListener(this::attributes);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, CONFIG);
        MinecraftForge.EVENT_BUS.register(new StoryEvents());
    }

    private void attributes(EntityAttributeCreationEvent event) {
        event.put(ModContent.VARIANT.get(), VariantEntity.attributes().build());
        event.put(ModContent.HUNTER.get(), HunterEntity.attributes().build());
        event.put(ModContent.GOD.get(), GodVariantEntity.attributes().build());
    }
}
