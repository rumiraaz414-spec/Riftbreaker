package com.riftbreaker;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Another version of a player: wears their skin, friend or foe. */
public class VariantEntity extends PathfinderMob {
    private static final EntityDataAccessor<Optional<UUID>> SKIN =
            SynchedEntityData.defineId(VariantEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private boolean ally;

    public VariantEntity(EntityType<? extends VariantEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 40)
                .add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 32);
    }

    public static VariantEntity spawn(ServerLevel level, BlockPos pos, Player copy, boolean ally) {
        VariantEntity v = ModContent.VARIANT.get().create(level);
        if (v == null) return null;
        if (copy == null) copy = level.getRandomPlayer();
        v.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        v.ally = ally;
        if (copy != null) v.entityData.set(SKIN, Optional.of(copy.getUUID()));
        v.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ally ? Items.DIAMOND_SWORD : Items.IRON_SWORD));
        v.setCustomName(Component.literal(ally ? "Allied Variant" : "Hostile Variant"));
        v.setPersistenceRequired();
        level.addFreshEntity(v);
        return v;
    }

    public UUID skin() {
        return entityData.get(SKIN).orElse(getUUID());
    }

    public boolean isAlly() {
        return ally;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SKIN, Optional.empty());
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, e -> !ally));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Monster.class, 10, true, false, e -> ally));
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        if (ally && (target instanceof Player || target instanceof VariantEntity)) return false;
        return super.canAttack(target);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (ally && !level().isClientSide() && getTarget() == null && tickCount % 20 == 0) {
            Player near = level().getNearestPlayer(this, 40);
            if (near != null && distanceToSqr(near) > 36) getNavigation().moveTo(near, 1.2);
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide() && hand == InteractionHand.MAIN_HAND) {
            String[] lines = ally
                    ? new String[] {"In my timeline, the creepers won.", "The MVA pruned my whole world. Don't let them do yours.", "Stay close. We watch each other's backs."}
                    : new String[] {"Only one of us belongs here."};
            Travel.say(player, "Variant: " + lines[random.nextInt(lines.length)]);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recent) {
        super.dropCustomDeathLoot(source, looting, recent);
        spawnAtLocation(ModContent.VARIANT_ESSENCE.get());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Ally", ally);
        entityData.get(SKIN).ifPresent(id -> tag.putUUID("Skin", id));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ally = tag.getBoolean("Ally");
        if (tag.hasUUID("Skin")) entityData.set(SKIN, Optional.of(tag.getUUID("Skin")));
    }
}
