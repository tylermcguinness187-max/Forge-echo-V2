package com.tylertweaks;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

import java.util.Collection;
import java.util.List;

public class TylerTweaksMod implements ModInitializer {
    private static final String ECHO_TAG = "forge_echo";
    /** Echo cooldown in ticks (20 ticks = 1 second). */
    private static final int ECHO_COOLDOWN_TICKS = 100;

    @Override
    public void onInitialize() {
        TweakSettings.load();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            registerForge(dispatcher);
            registerWithered(dispatcher);
            registerToggles(dispatcher);
        });

        // Right click: Forge's Echo and Withered Cannons
        UseItemCallback.EVENT.register((player, world, hand) -> {
            ItemStack stack = player.getItemInHand(hand);

            if (isForgeEcho(stack)) {
                if (world instanceof ServerLevel level && player instanceof ServerPlayer sp) {
                    if (!sp.getCooldowns().isOnCooldown(stack)) {
                        BeamAbility.fire(level, sp);
                        sp.getCooldowns().addCooldown(stack, ECHO_COOLDOWN_TICKS);
                    }
                }
                return InteractionResult.SUCCESS;
            }

            String abilityId = CannonAbilities.idOf(stack);
            if (!abilityId.isEmpty()) {
                CannonAbilities.Ability ability = CannonAbilities.get(abilityId);
                if (ability != null) {
                    if (world instanceof ServerLevel level && player instanceof ServerPlayer sp) {
                        ability.action().use(level, sp, stack);
                    }
                    return InteractionResult.SUCCESS;
                }
            }
            return InteractionResult.PASS;
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            BlastTask.tickAll();
            OrbitalCrystalCannon.tickAll();
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            BlastTask.clear();
            OrbitalCrystalCannon.clear();
        });

        DupeMachine.register();
        VoidTweaks.register();
    }

    // ------------------------------------------------------------ commands

    private static void registerForge(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("Forge")
            .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            // /Forge abilities give Echo <players>
            .then(Commands.literal("abilities")
                .then(Commands.literal("give")
                    .then(Commands.literal("Echo")
                        .then(Commands.argument("targets", EntityArgument.players())
                            .executes(ctx -> {
                                Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "targets");
                                for (ServerPlayer p : players) giveItem(p, createEcho());
                                int n = players.size();
                                ctx.getSource().sendSuccess(
                                    () -> Component.literal("Gave The Forge's Echo to " + n + " player(s)"), true);
                                return n;
                            })))))
            // /Forge weapons give <weapon> <players>
            .then(Commands.literal("weapons")
                .then(Commands.literal("give")
                    .then(Commands.argument("weapon", StringArgumentType.word())
                        .suggests((ctx, builder) ->
                            SharedSuggestionProvider.suggest(ForgeItems.suggestions(), builder))
                        .then(Commands.argument("targets", EntityArgument.players())
                            .executes(ctx -> {
                                String id = StringArgumentType.getString(ctx, "weapon");
                                Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "targets");
                                List<ItemStack> probe = ForgeItems.create(id, ctx.getSource().registryAccess());
                                if (probe.isEmpty()) {
                                    ctx.getSource().sendFailure(Component.literal(
                                        "Unknown item '" + id + "'. Options: "
                                            + String.join(", ", ForgeItems.suggestions())));
                                    return 0;
                                }
                                for (ServerPlayer p : players) {
                                    for (ItemStack stack : ForgeItems.create(id, ctx.getSource().registryAccess())) {
                                        giveItem(p, stack);
                                    }
                                }
                                int n = players.size();
                                ctx.getSource().sendSuccess(
                                    () -> Component.literal("Gave " + id + " to " + n + " player(s)"), true);
                                return n;
                            }))))));
    }

    private static void registerWithered(CommandDispatcher<CommandSourceStack> dispatcher) {
        // /withered cannons give <players> <ability>
        dispatcher.register(Commands.literal("withered")
            .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("cannons")
                .then(Commands.literal("give")
                    .then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.argument("ability", StringArgumentType.word())
                            .suggests((ctx, builder) ->
                                SharedSuggestionProvider.suggest(CannonAbilities.ids(), builder))
                            .executes(ctx -> {
                                String id = StringArgumentType.getString(ctx, "ability");
                                CannonAbilities.Ability ability = CannonAbilities.get(id);
                                if (ability == null) {
                                    ctx.getSource().sendFailure(Component.literal(
                                        "Unknown ability '" + id + "'. Options: "
                                            + String.join(", ", CannonAbilities.ids())));
                                    return 0;
                                }
                                Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "targets");
                                for (ServerPlayer p : players) giveItem(p, ability.item().get());
                                int n = players.size();
                                ctx.getSource().sendSuccess(
                                    () -> Component.literal("Gave " + id + " cannon to " + n + " player(s)"), true);
                                return n;
                            }))))));
    }

    private static void registerToggles(CommandDispatcher<CommandSourceStack> dispatcher) {
        // /duping on|off
        dispatcher.register(Commands.literal("duping")
            .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("on").executes(ctx -> setDuping(ctx.getSource(), true)))
            .then(Commands.literal("off").executes(ctx -> setDuping(ctx.getSource(), false))));

        // /void damage on|off
        dispatcher.register(Commands.literal("void")
            .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("damage")
                .then(Commands.literal("on").executes(ctx -> setVoid(ctx.getSource(), true)))
                .then(Commands.literal("off").executes(ctx -> setVoid(ctx.getSource(), false)))));
    }

    private static int setDuping(CommandSourceStack source, boolean on) {
        TweakSettings.duping = on;
        TweakSettings.save();
        source.sendSuccess(() -> Component.literal("Duping is now " + (on ? "ON" : "OFF")), true);
        return 1;
    }

    private static int setVoid(CommandSourceStack source, boolean on) {
        TweakSettings.voidMode = on;
        TweakSettings.save();
        source.sendSuccess(() -> Component.literal(on
            ? "Void damage is now OFF and building in the void is ON"
            : "Void damage is back ON and building in the void is OFF (existing builds are untouched)"), true);
        return 1;
    }

    private static void giveItem(ServerPlayer p, ItemStack stack) {
        if (!p.getInventory().add(stack)) {
            p.drop(stack, false);
        }
    }

    // ------------------------------------------------------------ The Forge's Echo

    public static ItemStack createEcho() {
        ItemStack stack = new ItemStack(Items.ECHO_SHARD);
        stack.set(DataComponents.CUSTOM_NAME, buildEchoName());
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(ECHO_TAG, true);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    public static boolean isForgeEcho(ItemStack stack) {
        if (!stack.is(Items.ECHO_SHARD)) return false;
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().contains(ECHO_TAG);
    }

    private static MutableComponent buildEchoName() {
        Style base = Style.EMPTY.withBold(true).withItalic(true).withUnderlined(true);
        MutableComponent the = Component.literal("The ").withStyle(base.withColor(0x2233CC));      // dark blue
        MutableComponent forge = Component.literal("Forge's").withStyle(base.withColor(0xFF8800)); // orange
        MutableComponent echo = Component.literal(" Echo's").withStyle(base.withColor(0x00E5FF));  // cyan
        return the.append(forge).append(echo);
    }
}
