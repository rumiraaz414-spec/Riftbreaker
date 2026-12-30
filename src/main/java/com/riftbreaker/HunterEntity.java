package com.riftbreaker;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** MVA agent. Three hits from its stick prunes you to the Void. */
public class HunterEntity extends Monster {
    public HunterEntity(EntityType<? extends HunterEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.ATTACK_DAMAGE, 2)
                .add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.ARMOR, 8).add(Attributes.FOLLOW_RANGE, 48);
    }

    public static void spawn(ServerLevel level, BlockPos pos, boolean guard) {
        HunterEntity h = ModContent.HUNTER.get().create(level);
        if (h == null) return;
        h.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        h.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModContent.TIME_STICK.get()));
        h.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        if (guard) h.setPersistenceRequired();
        level.addFreshEntity(h);
        Fx.portal(level, h.position(), 0, Fx.ORANGE);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof ServerPlayer p && !p.isCreative() && p.isAlive()) {
            int marks = Travel.data(p).getInt("Marks") + 1;
            Fx.burst(p.serverLevel(), Fx.ORANGE, p.position().add(0, 1, 0), 30, 0.4);
            if (marks >= 3) {
                Travel.data(p).putInt("Marks", 0);
                Travel.say(p, "MVA Hunter: Variant, you are sentenced to pruning.");
                Fx.later(1, () -> Travel.go(p, Universe.VOID));
                discard();
            } else {
                Travel.data(p).putInt("Marks", marks);
                p.displayClientMessage(net.minecraft.network.chat.Component.literal("Pruning " + marks + "/3"), true);
            }
        }
        return hit;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recent) {
        super.dropCustomDeathLoot(source, looting, recent);
        spawnAtLocation(ModContent.MVA_BADGE.get());
    }
}
