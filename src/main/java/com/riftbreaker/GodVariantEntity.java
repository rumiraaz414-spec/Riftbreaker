package com.riftbreaker;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class GodVariantEntity extends Monster {
    private final ServerBossEvent bar = new ServerBossEvent(Component.literal("God of the Multiverse"),
            BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.NOTCHED_10);
    private boolean halfway;

    public GodVariantEntity(EntityType<? extends GodVariantEntity> type, Level level) {
        super(type, level);
        xpReward = 500;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 400).add(Attributes.ATTACK_DAMAGE, 10)
                .add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.ARMOR, 10)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 64);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 32.0F));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bar.setProgress(getHealth() / getMaxHealth());
        if (!(level() instanceof ServerLevel level)) return;
        if (getY() < 90) teleportTo(0.5, 101, 0.5);
        if (tickCount % 4 == 0) {
            double a = tickCount * 0.12;
            level.sendParticles(Fx.GREEN, getX() + Math.cos(a) * 1.6, getY() + 1.6, getZ() + Math.sin(a) * 1.6, 2, 0, 0.3, 0, 0);
        }
        LivingEntity target = getTarget();
        if (target != null && tickCount % 100 == 0) {
            // Time pulse: a ring warns, then everyone close is thrown back
            Fx.shockwave(level, position(), Fx.GREEN, 9);
            Fx.later(20, () -> {
                if (!isAlive()) return;
                Fx.sound(level, position(), SoundEvents.WARDEN_SONIC_BOOM, 1.0F, 1.2F);
                for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(9))) {
                    if (p.hurt(damageSources().magic(), 8.0F)) {
                        p.knockback(2.0, getX() - p.getX(), getZ() - p.getZ());
                        p.hurtMarked = true;
                    }
                }
            });
        }
        if (target != null && distanceTo(target) > 10 && tickCount % 70 == 0) {
            Fx.burst(level, ParticleTypes.REVERSE_PORTAL, position().add(0, 1, 0), 60, 0.5);
            teleportTo(target.getX() + 2, target.getY(), target.getZ());
        }
        if (!halfway && getHealth() < getMaxHealth() / 2) {
            halfway = true;
            level.players().forEach(p -> Travel.say(p, "God of the Multiverse: If I fall, nothing holds them apart!"));
            for (int i = -1; i <= 1; i += 2) VariantEntity.spawn(level, blockPosition().offset(i * 4, 0, 0), null, false);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel level)) return;
        bar.removeAllPlayers();
        RiftData story = RiftData.get(level.getServer());
        story.godDefeated = true;
        story.statue = blockPosition();
        story.incursion = true;
        story.timer = Riftbreaker.INCURSION_MINUTES.get() * 1200;
        story.setDirty();
        level.setBlockAndUpdate(blockPosition(), ModContent.WOODEN_VARIANT.get().defaultBlockState());
        spawnAtLocation(ModContent.WORLD_HEART.get());
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            Fx.title(p, "INCURSION", "Universes are colliding");
            Fx.sound(p.serverLevel(), p.position(), SoundEvents.ENDER_DRAGON_GROWL, 1.0F, 0.5F);
            Travel.award(p, "god_slayer");
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }
}
