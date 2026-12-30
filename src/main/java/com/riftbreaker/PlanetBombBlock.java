package com.riftbreaker;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class PlanetBombBlock extends Block {
    public PlanetBombBlock(Properties properties) {
        super(properties);
    }

    /** Ten second countdown, then a huge blast that kills the universe. */
    public static void arm(ServerLevel level, BlockPos pos, ServerPlayer owner) {
        Vec3 c = Vec3.atCenterOf(pos);
        for (int s = 0; s < 10; s++) {
            final int left = 10 - s;
            Fx.later(1 + s * 20, () -> {
                if (!level.getBlockState(pos).is(ModContent.PLANET_BOMB.get())) return;
                owner.displayClientMessage(net.minecraft.network.chat.Component.literal("PLANET BOMB: " + left), true);
                Fx.sound(level, c, SoundEvents.NOTE_BLOCK_PLING.value(), 3.0F, 2.0F);
                Fx.shockwave(level, c, Fx.RED, 3 + (10 - left));
            });
        }
        Fx.later(201, () -> {
            // Breaking the bomb during the countdown defuses it
            if (!level.getBlockState(pos).is(ModContent.PLANET_BOMB.get())) return;
            level.removeBlock(pos, false);
            Fx.shockwave(level, c, ParticleTypes.EXPLOSION, 40);
            Fx.shockwave(level, c.add(0, 4, 0), ParticleTypes.FLAME, 40);
            for (int i = 0; i < 9; i++) {
                final int n = i;
                Fx.later(1 + i * 3, () -> {
                    double a = n * Math.PI / 4;
                    double r = n == 0 ? 0 : 9;
                    level.explode(null, c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r, 8.0F, Level.ExplosionInteraction.TNT);
                });
            }
            Universe u = Universe.of(level);
            if (u != null && u.destructible()) {
                Fx.later(100, () -> {
                    if (Travel.destroy(level.getServer(), u)) Travel.award(owner, "destroyer");
                });
            }
        });
    }

    @Override
    public void onPlace(net.minecraft.world.level.block.state.BlockState state, Level level, BlockPos pos,
                        net.minecraft.world.level.block.state.BlockState old, boolean moving) {
        if (!level.isClientSide()) level.playSound(null, pos, SoundEvents.BEACON_AMBIENT, net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 0.5F);
    }
}
