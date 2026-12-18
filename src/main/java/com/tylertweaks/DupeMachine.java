package com.tylertweaks;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Dupe machine (only while /duping on):
 *  - a NORMAL piston (not sticky)
 *  - an item frame on the BACK of that piston
 *  - next to the piston, an observer whose back (output) touches the piston and whose face
 *    looks at a second observer that looks straight back at it (the two-observer clock)
 * Hitting the item frame so the item pops out then drops one extra exact copy
 * (shulkers keep their contents, bundles keep theirs, any item).
 */
public final class DupeMachine {
    private DupeMachine() {}

    public static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!TweakSettings.duping) return InteractionResult.PASS;
            if (!(world instanceof ServerLevel level)) return InteractionResult.PASS;
            if (!(entity instanceof ItemFrame frame)) return InteractionResult.PASS;

            ItemStack held = frame.getItem();
            if (held.isEmpty()) return InteractionResult.PASS;
            if (!isMachine(level, frame)) return InteractionResult.PASS;

            Vec3 p = frame.position();
            ItemEntity copy = new ItemEntity(level, p.x, p.y, p.z, held.copy());
            copy.setDefaultPickUpDelay();
            level.addFreshEntity(copy);
            return InteractionResult.PASS; // vanilla still drops the original
        });
    }

    private static boolean isMachine(ServerLevel level, ItemFrame frame) {
        BlockPos framePos = frame.blockPosition();
        Direction out = frame.getDirection(); // direction the frame faces, away from its wall
        BlockPos pistonPos = framePos.relative(out.getOpposite());

        BlockState piston = level.getBlockState(pistonPos);
        if (!piston.is(Blocks.PISTON)) return false; // normal piston only
        Direction pistonFacing = piston.getValue(BlockStateProperties.FACING);
        if (out != pistonFacing.getOpposite()) return false; // frame must be on the back

        for (Direction d : Direction.values()) {
            BlockPos firstPos = pistonPos.relative(d);
            BlockState first = level.getBlockState(firstPos);
            if (!first.is(Blocks.OBSERVER)) continue;
            if (first.getValue(BlockStateProperties.FACING) != d) continue; // back touches the piston

            BlockState second = level.getBlockState(firstPos.relative(d));
            if (second.is(Blocks.OBSERVER) && second.getValue(BlockStateProperties.FACING) == d.getOpposite()) {
                return true;
            }
        }
        return false;
    }
}
