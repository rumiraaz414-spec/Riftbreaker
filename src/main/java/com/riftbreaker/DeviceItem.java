package com.riftbreaker;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class DeviceItem extends Item {
    public enum Kind { RIFT, TEMPAD, SCRAP_TEMPAD, TIME_STICK, TIME_COLLAR, RESET_CHARGE, DETONATOR,
        SCANNER, REWIND, BEACON, ANCHOR, MATTER, TIMELINE_SEED }

    private static final Universe[] RIFT_TARGETS = {Universe.EARTH, Universe.OVERRUN, Universe.WINTER, Universe.BATTLEWORLD};
    private final Kind kind;

    public DeviceItem(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp && !sp.getCooldowns().isOnCooldown(this)) {
            activate(sp, stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private void cooldown(ServerPlayer p, int ticks) {
        p.getCooldowns().addCooldown(this, ticks);
    }

    private static void consume(ServerPlayer p, ItemStack stack) {
        if (!p.getAbilities().instabuild) stack.shrink(1);
    }

    private void activate(ServerPlayer p, ItemStack stack) {
        ServerLevel level = p.serverLevel();
        RiftData story = RiftData.get(p.server);
        Universe here = Universe.of(level);
        switch (kind) {
            case RIFT -> {
                int i = stack.getOrCreateTag().getInt("Target") % RIFT_TARGETS.length;
                if (p.isShiftKeyDown()) {
                    i = (i + 1) % RIFT_TARGETS.length;
                    stack.getOrCreateTag().putInt("Target", i);
                    p.displayClientMessage(Component.literal("Destination: " + RIFT_TARGETS[i].title), true);
                } else if (here == Universe.VOID) {
                    Travel.say(p, "The Void jams your device.");
                } else if (RIFT_TARGETS[i] == Universe.BATTLEWORLD && !Travel.data(p).getBoolean("God")) {
                    Travel.say(p, "Battleworld does not exist yet.");
                } else if (here == RIFT_TARGETS[i]) {
                    Travel.say(p, "You are already there. Sneak and use to pick another.");
                } else {
                    cooldown(p, 100);
                    jump(p, RIFT_TARGETS[i], Fx.PURPLE);
                }
            }
            case TEMPAD -> {
                if (here == Universe.VOID) {
                    Travel.say(p, "The Void jams your TemPad.");
                } else {
                    cooldown(p, 100);
                    Universe to = here == Universe.MVA ? Travel.refuge(story) : Universe.MVA;
                    jump(p, to, Fx.ORANGE);
                }
            }
            case SCRAP_TEMPAD -> {
                if (here != Universe.VOID) {
                    Travel.say(p, "It only has enough charge to escape the Void.");
                } else {
                    cooldown(p, 100);
                    jump(p, Travel.refuge(story), Fx.GREEN);
                    consume(p, stack);
                    Travel.award(p, "escaped");
                }
            }
            case RESET_CHARGE -> {
                cooldown(p, 200);
                consume(p, stack);
                resetCharge(p, level, here);
            }
            case DETONATOR -> detonate(p, stack);
            case SCANNER -> {
                cooldown(p, 20);
                CompoundTag d = Travel.data(p);
                Travel.say(p, "--- Nexus Scanner ---");
                Travel.say(p, "Universe: " + (here == null ? "Unknown" : here.title));
                Travel.say(p, "Nexus level: " + d.getInt("Kills") + "/10");
                Travel.say(p, "Destroyed: " + (story.destroyed.isEmpty() ? "none" : String.join(", ", story.destroyed)));
                Travel.say(p, story.incursion ? "INCURSION in " + story.timer / 20 + " seconds" : "No incursion.");
                Fx.shockwave(level, p.position(), Fx.GREEN, 8);
                Fx.sound(level, p.position(), SoundEvents.BEACON_POWER_SELECT, 1.0F, 1.8F);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(40), e -> e != p)) {
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200));
                }
            }
            case REWIND -> {
                CompoundTag d = Travel.data(p);
                if (!d.contains("PastX") || !level.dimension().location().toString().equals(d.getString("PastDim"))) {
                    Travel.say(p, "Nothing to rewind to yet.");
                    return;
                }
                cooldown(p, 400);
                Fx.shockwave(level, p.position(), Fx.GREEN, 3);
                p.teleportTo(d.getDouble("PastX"), d.getDouble("PastY"), d.getDouble("PastZ"));
                p.fallDistance = 0;
                p.clearFire();
                p.heal(8.0F);
                Fx.burst(level, ParticleTypes.REVERSE_PORTAL, p.position().add(0, 1, 0), 80, 0.5);
                Fx.sound(level, p.position(), SoundEvents.BEACON_DEACTIVATE, 1.0F, 1.6F);
            }
            case BEACON -> {
                cooldown(p, 2400);
                VariantEntity ally = VariantEntity.spawn(level, p.blockPosition().relative(p.getDirection(), 2), p, true);
                if (ally != null) {
                    Fx.portal(level, ally.position(), p.getYRot(), Fx.GREEN);
                    Travel.say(p, "Variant: Another me in trouble? Figures. I've got your back.");
                }
            }
            case ANCHOR -> {
                if (!story.incursion) {
                    Travel.say(p, "There is no incursion to hold back.");
                    return;
                }
                cooldown(p, 200);
                consume(p, stack);
                story.timer += 20 * 180;
                story.setDirty();
                Fx.shockwave(level, p.position(), Fx.ORANGE, 12);
                Fx.sound(level, p.position(), SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.0F, 0.7F);
                Travel.say(p, "Reality anchored. Three more minutes.");
            }
            case MATTER -> battleworld(p, story);
            case TIMELINE_SEED -> {
                if (story.incursion || story.destroyed.isEmpty()) {
                    Travel.say(p, "The seed has nothing it can regrow right now.");
                    return;
                }
                String lost = story.destroyed.iterator().next();
                story.destroyed.remove(lost);
                story.setDirty();
                consume(p, stack);
                Fx.shockwave(level, p.position(), Fx.GREEN, 10);
                Travel.say(p, "A timeline regrows: " + lost);
            }
            default -> Travel.say(p, "Use this on a creature.");
        }
    }

    /** Opens the doorway first, then steps through. */
    private static void jump(ServerPlayer p, Universe target, net.minecraft.core.particles.ParticleOptions color) {
        Fx.portal(p.serverLevel(), p.position(), p.getYRot(), color);
        Fx.sound(p.serverLevel(), p.position(), SoundEvents.PORTAL_TRIGGER, 0.4F, 1.8F);
        Fx.later(30, () -> {
            if (p.isAlive() && !p.hasDisconnected()) Travel.go(p, target);
        });
    }

    private static void resetCharge(ServerPlayer p, ServerLevel level, Universe here) {
        Vec3 center = p.position().add(p.getLookAngle().multiply(8, 0, 8));
        BlockPos origin = BlockPos.containing(center);
        Fx.sound(level, center, SoundEvents.BEACON_ACTIVATE, 2.0F, 0.5F);
        Travel.say(p, "Reset charge armed. Move back!");
        for (int r = 1; r <= 9; r++) {
            final int radius = r;
            Fx.later(60 + r * 4, () -> {
                for (BlockPos b : BlockPos.betweenClosed(origin.offset(-radius, -radius, -radius), origin.offset(radius, radius, radius))) {
                    double d = Math.sqrt(b.distSqr(origin));
                    if (d > radius || d <= radius - 1) continue;
                    BlockState s = level.getBlockState(b);
                    if (!s.isAir() && s.getDestroySpeed(level, b) >= 0 && !s.hasBlockEntity()) {
                        level.setBlock(b, Blocks.AIR.defaultBlockState(), 2);
                        if (b.hashCode() % 6 == 0) Fx.burst(level, Fx.ORANGE, Vec3.atCenterOf(b), 2, 0.3);
                    }
                }
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(origin).inflate(radius),
                        e -> !(e instanceof Player) && !(e instanceof GodVariantEntity))) {
                    Fx.burst(level, Fx.ORANGE, e.position().add(0, 1, 0), 40, 0.4);
                    e.discard();
                }
            });
        }
        // In another universe the charge spreads until the whole timeline is pruned
        if (here == Universe.OVERRUN || here == Universe.WINTER) {
            Travel.say(p, "This charge will prune the whole timeline in 20 seconds. Leave now!");
            Fx.later(400, () -> {
                if (Travel.destroy(level.getServer(), here)) Travel.award(p, "destroyer");
            });
        }
    }

    private static void detonate(ServerPlayer p, ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains("Bomb")) {
            Travel.say(p, "Sneak and use this on a Planet Bomb to link it.");
            return;
        }
        ServerLevel level = p.serverLevel();
        if (!level.dimension().location().toString().equals(tag.getString("BombDim"))) {
            Travel.say(p, "The linked bomb is in another universe. Go there to detonate it.");
            return;
        }
        BlockPos pos = BlockPos.of(tag.getLong("Bomb"));
        level.getChunk(pos);
        tag.remove("Bomb");
        if (!level.getBlockState(pos).is(ModContent.PLANET_BOMB.get())) {
            Travel.say(p, "The bomb is gone.");
            return;
        }
        PlanetBombBlock.arm(level, pos, p);
    }

    private static void battleworld(ServerPlayer p, RiftData story) {
        if (!story.incursion || !p.getOffhandItem().is(ModContent.WORLD_HEART.get())) {
            Travel.say(p, "Hold the World Heart in your other hand during an incursion.");
            return;
        }
        p.getOffhandItem().shrink(1);
        story.incursion = false;
        story.setDirty();
        ServerLevel bw = p.server.getLevel(Universe.BATTLEWORLD.key);
        Fx.shockwave(p.serverLevel(), p.position(), Fx.RED, 20);
        for (ServerPlayer other : new java.util.ArrayList<>(p.server.getPlayerList().getPlayers())) {
            Travel.data(other).putBoolean("God", true);
            Travel.go(other, Universe.BATTLEWORLD);
            Travel.award(other, "battleworld");
            Fx.title(other, "BATTLEWORLD", "The last two universes are now one");
        }
        if (bw != null) Structures.battlekeep(bw, Travel.surface(bw, p.getBlockX() + 30, p.getBlockZ()));
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (kind == Kind.DETONATOR && ctx.getPlayer() != null && ctx.getPlayer().isShiftKeyDown()
                && ctx.getLevel().getBlockState(ctx.getClickedPos()).is(ModContent.PLANET_BOMB.get())) {
            if (!ctx.getLevel().isClientSide()) {
                CompoundTag tag = ctx.getItemInHand().getOrCreateTag();
                tag.putLong("Bomb", ctx.getClickedPos().asLong());
                tag.putString("BombDim", ctx.getLevel().dimension().location().toString());
                Travel.say(ctx.getPlayer(), "Bomb linked. Get far away, then use the detonator.");
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (kind != Kind.TIME_STICK || !(target.level() instanceof ServerLevel level)) return false;
        Fx.burst(level, Fx.ORANGE, target.position().add(0, 1, 0), 60, 0.4);
        Fx.sound(level, target.position(), SoundEvents.FIRE_EXTINGUISH, 1.0F, 0.6F);
        if (target instanceof GodVariantEntity) return true;
        if (target instanceof ServerPlayer victim) {
            Fx.later(1, () -> Travel.go(victim, Universe.VOID));
        } else {
            boolean boss = target.getMaxHealth() > 100;
            if (!boss) {
                if (target instanceof HunterEntity) target.spawnAtLocation(ModContent.MVA_BADGE.get());
                if (target instanceof VariantEntity) target.spawnAtLocation(ModContent.VARIANT_ESSENCE.get());
                target.discard();
                if (attacker instanceof ServerPlayer p) Travel.award(p, "prune");
            }
        }
        return true;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (kind != Kind.TIME_COLLAR || !(target instanceof Mob mob) || target.getMaxHealth() > 100) return InteractionResult.PASS;
        if (player.level() instanceof ServerLevel level && !player.getCooldowns().isOnCooldown(this)) {
            player.getCooldowns().addCooldown(this, 100);
            mob.setNoAi(true);
            Fx.burst(level, Fx.ORANGE, target.position().add(0, 1.5, 0), 40, 0.3);
            Fx.sound(level, target.position(), SoundEvents.ANVIL_LAND, 0.5F, 1.8F);
            Fx.later(200, () -> mob.setNoAi(false));
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return kind == Kind.MATTER || kind == Kind.TIMELINE_SEED;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".tip").withStyle(ChatFormatting.GRAY));
        if (kind == Kind.RIFT) {
            int i = stack.hasTag() ? stack.getTag().getInt("Target") % RIFT_TARGETS.length : 0;
            lines.add(Component.literal("Destination: " + RIFT_TARGETS[i].title).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }
}
