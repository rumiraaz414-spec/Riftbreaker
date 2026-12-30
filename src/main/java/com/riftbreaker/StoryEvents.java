package com.riftbreaker;

import java.util.ArrayList;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Nexus events, the Void, incursions and godlike powers. */
public class StoryEvents {
    private final ServerBossEvent incursionBar = new ServerBossEvent(Component.literal("Incursion"),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);

    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(event.getSource().getEntity() instanceof ServerPlayer p) || dead == p) return;
        boolean boss = dead instanceof WitherBoss || dead instanceof EnderDragon
                || dead instanceof ElderGuardian || dead instanceof Warden;
        if (dead instanceof VariantEntity) {
            nexus(p, "You killed a variant.");
            return;
        }
        if (dead instanceof GodVariantEntity) return;
        if (boss) {
            nexus(p, "You killed a boss that was meant to live.");
            return;
        }
        CompoundTag d = Travel.data(p);
        long now = p.server.overworld().getGameTime();
        if (now - d.getLong("KillStart") > 24000) {
            d.putLong("KillStart", now);
            d.putInt("Kills", 0);
        }
        int kills = d.getInt("Kills") + 1;
        d.putInt("Kills", kills);
        if (kills >= 10) {
            d.putInt("Kills", 0);
            nexus(p, "Too many lives ended by your hand.");
        } else if (kills >= 7) {
            p.displayClientMessage(Component.literal("Nexus level " + kills + "/10"), true);
        }
    }

    @SubscribeEvent
    public void onOpen(PlayerContainerEvent.Open event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        Universe u = Universe.of(p.level());
        CompoundTag d = Travel.data(p);
        if ((u == Universe.OVERRUN || u == Universe.WINTER)
                && event.getContainer() instanceof net.minecraft.world.inventory.ChestMenu
                && !d.getBoolean("Took_" + u.id)) {
            d.putBoolean("Took_" + u.id, true);
            nexus(p, "You took from a universe that is not yours.");
        }
    }

    private static void nexus(ServerPlayer p, String reason) {
        if (p.isCreative() || p.isSpectator()) return;
        CompoundTag d = Travel.data(p);
        long now = p.server.overworld().getGameTime();
        Universe here = Universe.of(p.level());
        if (now < d.getLong("NexusUntil") || here == Universe.VOID || here == Universe.TREE || d.getBoolean("God")) return;
        d.putLong("NexusUntil", now + 2400);
        Fx.title(p, "NEXUS EVENT", reason);
        Fx.sound(p.serverLevel(), p.position(), SoundEvents.BELL_RESONATE, 2.0F, 0.6F);
        Travel.award(p, "nexus");
        ServerLevel level = p.serverLevel();
        Fx.later(200, () -> {
            if (!p.isAlive() || p.serverLevel() != level) return;
            Travel.say(p, "MVA Hunter: By order of the Variance Authority, you're under arrest.");
            for (int i = 0; i < 3; i++) {
                BlockPos at = p.blockPosition().offset((i - 1) * 5, 0, 6);
                if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty()) at = Travel.surface(level, at.getX(), at.getZ());
                HunterEntity.spawn(level, at, false);
            }
        });
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || p.tickCount % 20 != 0) return;
        CompoundTag d = Travel.data(p);
        ServerLevel level = p.serverLevel();
        Universe here = Universe.of(level);
        RiftData story = RiftData.get(p.server);

        // Position memory for the Rewind Watch (5 seconds back)
        if (p.tickCount % 100 == 0) {
            String dim = level.dimension().location().toString();
            d.putDouble("PastX", p.getX());
            d.putDouble("PastY", p.getY());
            d.putDouble("PastZ", p.getZ());
            d.putString("PastDim", dim);
        }
        if (d.getBoolean("God")) {
            if (!p.getAbilities().mayfly) {
                p.getAbilities().mayfly = true;
                p.onUpdateAbilities();
            }
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 2, true, false));
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 2, true, false));
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 1, true, false));
        }
        if (here != null && here.destructible() && story.isDestroyed(here)) {
            Travel.go(p, Travel.refuge(story));
            return;
        }
        if (here == Universe.OVERRUN || here == Universe.WINTER) {
            int stay = d.getInt("Stay") + 20;
            d.putInt("Stay", stay);
            if (stay >= 12000) {
                d.putInt("Stay", 0);
                nexus(p, "You stayed too long outside your timeline.");
            }
            if (p.tickCount % 600 == 0 && level.getEntitiesOfClass(VariantEntity.class, p.getBoundingBox().inflate(48)).isEmpty()) {
                BlockPos at = Travel.surface(level, p.getBlockX() + 14, p.getBlockZ() + 10);
                VariantEntity.spawn(level, at, p, p.getRandom().nextInt(4) == 0);
            }
        }
        if (here == Universe.VOID) voidMaw(p, level, d);
        if (here == Universe.TREE && p.getY() < 60) p.teleportTo(0.5, 101, 24.5);
    }

    /** A living storm that hunts anyone who was pruned. */
    private static void voidMaw(ServerPlayer p, ServerLevel level, CompoundTag d) {
        double x = d.getDouble("MawX");
        double z = d.getDouble("MawZ");
        Vec3 way = new Vec3(p.getX() - x, 0, p.getZ() - z);
        if (way.length() > 2) {
            way = way.normalize().scale(1.3);
            d.putDouble("MawX", x + way.x);
            d.putDouble("MawZ", z + way.z);
        }
        for (int i = 0; i < 60; i++) {
            double a = i * 0.5 + p.tickCount * 0.05;
            double r = 1 + i * 0.12;
            level.sendParticles(p, i % 2 == 0 ? Fx.PURPLE : Fx.RED, true,
                    x + Math.cos(a) * r, p.getY() + i * 0.2, z + Math.sin(a) * r, 4, 0.4, 0.4, 0.4, 0);
        }
        level.sendParticles(p, ParticleTypes.LARGE_SMOKE, true, x, p.getY() + 3, z, 60, 2, 3, 2, 0.02);
        double dx = p.getX() - x;
        double dz = p.getZ() - z;
        if (dx * dx + dz * dz < 49) {
            p.hurt(p.damageSources().magic(), 4.0F);
            p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60));
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Fx.tick();
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 0) return;
        RiftData story = RiftData.get(server);
        if (!story.incursion) {
            incursionBar.removeAllPlayers();
            return;
        }
        if (server.getPlayerList().getPlayers().isEmpty()) return;
        story.timer -= 20;
        story.setDirty();
        float max = Riftbreaker.INCURSION_MINUTES.get() * 1200.0F;
        incursionBar.setName(Component.literal("Incursion: " + Math.max(0, story.timer / 20) + "s"));
        incursionBar.setProgress(Math.max(0.0F, Math.min(1.0F, story.timer / max)));
        for (ServerPlayer p : new ArrayList<>(server.getPlayerList().getPlayers())) {
            incursionBar.addPlayer(p);
            p.serverLevel().sendParticles(p, Fx.RED, true, p.getX(), p.getY() + 18, p.getZ(), 80, 20, 3, 20, 0);
            if (p.getRandom().nextInt(8) == 0) {
                Fx.sound(p.serverLevel(), p.position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 0.6F, 0.5F);
            }
        }
        if (story.timer > 0) return;
        for (Universe u : new Universe[] {Universe.OVERRUN, Universe.WINTER, Universe.EARTH}) {
            if (Travel.destroy(server, u)) break;
        }
        boolean left = !story.isDestroyed(Universe.EARTH) || !story.isDestroyed(Universe.OVERRUN)
                || !story.isDestroyed(Universe.WINTER);
        // With destruction switched off or nothing left, the timer simply restarts
        story.timer = (int) max;
        if (!left) {
            server.getPlayerList().getPlayers().forEach(p ->
                    Travel.say(p, "Only the End of Time remains. Use the World Heart."));
        }
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        Travel.data(p).putInt("Marks", 0);
        RiftData story = RiftData.get(p.server);
        Universe here = Universe.of(p.level());
        if (here != null && here.destructible() && story.isDestroyed(here)) {
            Fx.later(1, () -> Travel.go(p, Travel.refuge(story)));
        }
    }

    @SubscribeEvent
    public void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("riftbreaker").requires(s -> s.hasPermission(2))
                .then(Commands.literal("reset").executes(ctx -> {
                    MinecraftServer server = ctx.getSource().getServer();
                    RiftData story = RiftData.get(server);
                    story.destroyed.clear();
                    story.incursion = false;
                    story.godDefeated = false;
                    story.setDirty();
                    server.getPlayerList().getPlayers().forEach(p -> {
                        Travel.data(p).putBoolean("God", false);
                        if (!p.isCreative() && !p.isSpectator()) {
                            p.getAbilities().mayfly = false;
                            p.getAbilities().flying = false;
                            p.onUpdateAbilities();
                        }
                        Travel.say(p, "Story reset.");
                    });
                    return 1;
                })));
    }

    @SubscribeEvent
    public void onStop(ServerStoppedEvent event) {
        Fx.clear();
        incursionBar.removeAllPlayers();
    }
}
