package com.tylertweaks;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Registry of /withered cannons abilities.
 * To add a new ability: make a class like OrbitalCrystalCannon and register it in the static block below.
 */
public final class CannonAbilities {
    /** Custom-data key that stores which ability an item has. */
    public static final String TAG = "withered_ability";

    @FunctionalInterface
    public interface AbilityAction {
        void use(ServerLevel level, ServerPlayer player, ItemStack stack);
    }

    public record Ability(String id, Supplier<ItemStack> item, AbilityAction action) {}

    private static final Map<String, Ability> ABILITIES = new LinkedHashMap<>();

    static {
        register(OrbitalCrystalCannon.ID, OrbitalCrystalCannon::createItem, OrbitalCrystalCannon::fire);
        // register("your_next_ability", YourClass::createItem, YourClass::fire);
    }

    private CannonAbilities() {}

    private static void register(String id, Supplier<ItemStack> item, AbilityAction action) {
        ABILITIES.put(id, new Ability(id, item, action));
    }

    public static Ability get(String id) {
        return ABILITIES.get(id);
    }

    public static Collection<String> ids() {
        return ABILITIES.keySet();
    }

    /** @return the ability id stored on the item, or "" if it isn't a withered cannon. */
    public static String idOf(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return "";
        return data.copyTag().getStringOr(TAG, "");
    }
}
