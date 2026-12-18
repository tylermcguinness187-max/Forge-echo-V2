package com.tylertweaks;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * /void damage on:  void damage is cancelled and you can build below the bedrock (y -65 to -128),
 *                   always from an existing block (vanilla never lets you place on thin air).
 * /void damage off: damage is back, and placing/breaking below y -64 is blocked.
 *                   Anything already built down there is left alone.
 * The extra depth itself comes from the overworld dimension_type bundled in this mod.
 */
public final class VoidTweaks {
    /** The overworld's normal bottom. Anything under this counts as "the void". */
    public static final int VANILLA_MIN_Y = -64;

    private VoidTweaks() {}

    public static void register() {
        // No void damage while on
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
            !(TweakSettings.voidMode && source.is(DamageTypes.FELL_OUT_OF_WORLD)));

        // No placing below the old bottom while off
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (TweakSettings.voidMode) return InteractionResult.PASS;
            ItemStack held = player.getItemInHand(hand);
            if (!(held.getItem() instanceof BlockItem) && !(held.getItem() instanceof BucketItem)) {
                return InteractionResult.PASS;
            }
            BlockPos target = hit.getBlockPos().relative(hit.getDirection());
            if (target.getY() < VANILLA_MIN_Y) return InteractionResult.FAIL;
            return InteractionResult.PASS;
        });

        // No breaking below the old bottom while off (builds stay as they are)
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) ->
            TweakSettings.voidMode || pos.getY() >= VANILLA_MIN_Y);

        // Safety net: players who fall forever get put back just under the bedrock
        ServerTickEvents.END_SERVER_TICK.register(VoidTweaks::rescueFallers);
    }

    private static void rescueFallers(MinecraftServer server) {
        if (!TweakSettings.voidMode) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Level level = p.level();
            if (level.getMinY() >= VANILLA_MIN_Y) continue; // extended depth not active here
            if (p.getY() < level.getMinY() - 58) {
                p.connection.teleport(p.getX(), VANILLA_MIN_Y - 2, p.getZ(), p.getYRot(), p.getXRot());
                p.setDeltaMovement(Vec3.ZERO);
                p.resetFallDistance();
            }
        }
    }
}
