package com.riftbreaker;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** What is left of the God of the Multiverse. Giving back the heart restores everything. */
public class WoodenVariantBlock extends Block {
    public WoodenVariantBlock(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(player instanceof ServerPlayer sp) || hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        RiftData story = RiftData.get(sp.server);
        ServerLevel sl = sp.serverLevel();
        ItemStack held = player.getItemInHand(hand);
        if (held.is(ModContent.WORLD_HEART.get())) {
            held.shrink(1);
            story.destroyed.clear();
            story.incursion = false;
            story.godDefeated = false;
            story.setDirty();
            sl.removeBlock(pos, false);
            for (int i = 0; i < 4; i++) {
                Fx.later(1 + i * 10, () -> Fx.shockwave(sl, Vec3.atCenterOf(pos), Fx.GREEN, 24));
            }
            Fx.sound(sl, Vec3.atCenterOf(pos), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 0.8F);
            sp.server.getPlayerList().getPlayers().forEach(p -> Fx.title(p, "MULTIVERSE RESTORED", "Every timeline lives again"));
            Travel.award(sp, "restore");
        } else if (story.incursion && !sp.getInventory().contains(new ItemStack(ModContent.WORLD_HEART.get()))) {
            // Recovers a lost heart so the story cannot get stuck
            sp.getInventory().add(new ItemStack(ModContent.WORLD_HEART.get()));
            Travel.say(sp, "The wood gives the heart back.");
        } else {
            Travel.say(sp, "A wooden figure with your face. Its chest is hollow.");
        }
        return InteractionResult.SUCCESS;
    }
}
