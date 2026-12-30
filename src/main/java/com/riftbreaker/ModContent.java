package com.riftbreaker;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModContent {
    private ModContent() {}

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Riftbreaker.MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Riftbreaker.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Riftbreaker.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Riftbreaker.MODID);

    // Blocks
    public static final RegistryObject<Block> CHRONIUM_ORE = block("chronium_ore",
            () -> new Block(BlockBehaviour.Properties.of().strength(3.0F, 3.0F).requiresCorrectToolForDrops().lightLevel(s -> 5)));
    public static final RegistryObject<Block> CHRONIUM_BLOCK = block("chronium_block",
            () -> new Block(BlockBehaviour.Properties.of().strength(5.0F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.METAL).lightLevel(s -> 10)));
    public static final RegistryObject<Block> PLANET_BOMB = block("planet_bomb",
            () -> new PlanetBombBlock(BlockBehaviour.Properties.of().strength(4.0F, 1200.0F).sound(SoundType.METAL).lightLevel(s -> 7)));
    public static final RegistryObject<Block> TREE_GATE = block("tree_gate",
            () -> new TreeGateBlock(BlockBehaviour.Properties.of().strength(-1.0F, 3600000.0F).lightLevel(s -> 15)));
    public static final RegistryObject<Block> WOODEN_VARIANT = block("wooden_variant",
            () -> new WoodenVariantBlock(BlockBehaviour.Properties.of().strength(-1.0F, 3600000.0F).sound(SoundType.WOOD).lightLevel(s -> 9)));

    // Resources
    public static final RegistryObject<Item> RAW_CHRONIUM = simple("raw_chronium");
    public static final RegistryObject<Item> CHRONIUM_INGOT = simple("chronium_ingot");
    public static final RegistryObject<Item> TEMPORAL_CIRCUIT = simple("temporal_circuit");
    public static final RegistryObject<Item> SCRAP_METAL = simple("scrap_metal");
    public static final RegistryObject<Item> VOID_CORE = simple("void_core");
    public static final RegistryObject<Item> VARIANT_ESSENCE = simple("variant_essence");
    public static final RegistryObject<Item> MVA_BADGE = simple("mva_badge");
    public static final RegistryObject<Item> TIMELINE_SEED = device("timeline_seed", DeviceItem.Kind.TIMELINE_SEED, 16);
    public static final RegistryObject<Item> WORLD_HEART = ITEMS.register("world_heart",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    // Devices (13 counting the planet bomb block)
    public static final RegistryObject<Item> RIFT_DEVICE = device("rift_device", DeviceItem.Kind.RIFT, 1);
    public static final RegistryObject<Item> TEMPAD = device("tempad", DeviceItem.Kind.TEMPAD, 1);
    public static final RegistryObject<Item> SCRAP_TEMPAD = device("scrap_tempad", DeviceItem.Kind.SCRAP_TEMPAD, 1);
    public static final RegistryObject<Item> TIME_STICK = device("time_stick", DeviceItem.Kind.TIME_STICK, 1);
    public static final RegistryObject<Item> TIME_COLLAR = device("time_collar", DeviceItem.Kind.TIME_COLLAR, 1);
    public static final RegistryObject<Item> RESET_CHARGE = device("reset_charge", DeviceItem.Kind.RESET_CHARGE, 8);
    public static final RegistryObject<Item> DETONATOR = device("detonator", DeviceItem.Kind.DETONATOR, 1);
    public static final RegistryObject<Item> NEXUS_SCANNER = device("nexus_scanner", DeviceItem.Kind.SCANNER, 1);
    public static final RegistryObject<Item> REWIND_WATCH = device("rewind_watch", DeviceItem.Kind.REWIND, 1);
    public static final RegistryObject<Item> VARIANT_BEACON = device("variant_beacon", DeviceItem.Kind.BEACON, 1);
    public static final RegistryObject<Item> REALITY_ANCHOR = device("reality_anchor", DeviceItem.Kind.ANCHOR, 4);
    public static final RegistryObject<Item> MATTER_DEVICE = device("matter_device", DeviceItem.Kind.MATTER, 1);

    // Entities
    public static final RegistryObject<EntityType<VariantEntity>> VARIANT = ENTITIES.register("variant",
            () -> EntityType.Builder.of(VariantEntity::new, MobCategory.CREATURE).sized(0.6F, 1.95F).clientTrackingRange(8).build("variant"));
    public static final RegistryObject<EntityType<HunterEntity>> HUNTER = ENTITIES.register("mva_hunter",
            () -> EntityType.Builder.of(HunterEntity::new, MobCategory.MONSTER).sized(0.6F, 1.95F).clientTrackingRange(8).build("mva_hunter"));
    public static final RegistryObject<EntityType<GodVariantEntity>> GOD = ENTITIES.register("god_variant",
            () -> EntityType.Builder.of(GodVariantEntity::new, MobCategory.MONSTER).sized(0.9F, 2.9F).clientTrackingRange(10).fireImmune().build("god_variant"));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.riftbreaker"))
            .icon(() -> new ItemStack(RIFT_DEVICE.get()))
            .displayItems((params, out) -> ITEMS.getEntries().forEach(i -> {
                String path = i.getId().getPath();
                if (!path.equals("tree_gate") && !path.equals("wooden_variant")) out.accept(i.get());
            }))
            .build());

    private static RegistryObject<Item> simple(String name) {
        return ITEMS.register(name, () -> new Item(new Item.Properties()));
    }

    private static RegistryObject<Item> device(String name, DeviceItem.Kind kind, int stack) {
        return ITEMS.register(name, () -> new DeviceItem(kind, new Item.Properties().stacksTo(stack).rarity(Rarity.RARE)));
    }

    private static RegistryObject<Block> block(String name, java.util.function.Supplier<Block> supplier) {
        RegistryObject<Block> b = BLOCKS.register(name, supplier);
        ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        return b;
    }
}
