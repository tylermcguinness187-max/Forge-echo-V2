package com.tylertweaks;

import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Unit;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimPattern;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** All of The Forge's weapons, armor and the totem. Use /Forge weapons give <name> <players>. */
public final class ForgeItems {
    /** Marks an item as belonging to The Forge (armor with this is immune to the Crystal Cannon's armor break). */
    public static final String FORGE_TAG = "forge_item";

    /** How many firework rockets are loaded in The Forge's Crossbow. Lower this if firing it lags. */
    public static final int CROSSBOW_ROCKETS = 511;

    /** Firework colors (orange fading to purple). */
    private static final int FIREWORK_COLOR = 0xFF8A1F;
    private static final int FIREWORK_FADE = 0x8A2BFF;

    private static final Style NAME_STYLE = Style.EMPTY
        .withColor(0xFFAA00).withBold(true).withUnderlined(true).withItalic(false);

    private static final Map<String, Function<RegistryAccess, ItemStack>> BUILDERS = new LinkedHashMap<>();

    static {
        BUILDERS.put("windy_spear", ForgeItems::windySpear);
        BUILDERS.put("spear", ForgeItems::spear);
        BUILDERS.put("axe", ForgeItems::axe);
        BUILDERS.put("mace", ForgeItems::mace);
        BUILDERS.put("blade", ForgeItems::blade);
        BUILDERS.put("bursty_blade", ForgeItems::burstyBlade);
        BUILDERS.put("crossbow", ForgeItems::crossbow);
        BUILDERS.put("helmet", ForgeItems::helmet);
        BUILDERS.put("chestplate", ForgeItems::chestplate);
        BUILDERS.put("leggings", ForgeItems::leggings);
        BUILDERS.put("boots", ForgeItems::boots);
        BUILDERS.put("totem", ForgeItems::totem);
    }

    private ForgeItems() {}

    public static List<String> suggestions() {
        List<String> list = new ArrayList<>(BUILDERS.keySet());
        list.add("all");
        return list;
    }

    /** @return the requested item(s); empty if the name is unknown. "all" gives everything. */
    public static List<ItemStack> create(String id, RegistryAccess registries) {
        List<ItemStack> out = new ArrayList<>();
        if (id.equals("all")) {
            for (Function<RegistryAccess, ItemStack> f : BUILDERS.values()) out.add(f.apply(registries));
        } else {
            Function<RegistryAccess, ItemStack> f = BUILDERS.get(id);
            if (f != null) out.add(f.apply(registries));
        }
        return out;
    }

    public static boolean isForgeItem(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().contains(FORGE_TAG);
    }

    // ------------------------------------------------------------ weapons

    private static ItemStack windySpear(RegistryAccess r) {
        ItemStack s = make(Items.NETHERITE_SPEAR, "The Forge's Windy Spear", "This one has always been unusual.");
        enchant(s, r, "wind_burst", 5, "lunge", 10, "sharpness", 250, "impaling", 25, "breach", 15,
            "fire_aspect", 50, "knockback", 3, "fortune", 10, "unbreaking", 20, "mending", 1);
        return s;
    }

    private static ItemStack spear(RegistryAccess r) {
        ItemStack s = make(Items.NETHERITE_SPEAR, "The Spear of The Forge", "You come here often, you must need more than this.");
        enchant(s, r, "lunge", 10, "sharpness", 250, "impaling", 25, "breach", 15,
            "fire_aspect", 50, "knockback", 3, "fortune", 10, "unbreaking", 20, "mending", 1);
        return s;
    }

    private static ItemStack axe(RegistryAccess r) {
        ItemStack s = make(Items.NETHERITE_AXE, "The Axe of The Forge", "No more hiding behind shields like dishonourable men.");
        enchant(s, r, "sharpness", 200, "breach", 20, "fire_aspect", 50, "knockback", 5,
            "efficiency", 15, "unbreaking", 100, "mending", 1);
        return s;
    }

    private static ItemStack mace(RegistryAccess r) {
        ItemStack s = make(Items.MACE, "The Forge's Mace", "Hammer time, huh?");
        enchant(s, r, "vanishing_curse", 1, "wind_burst", 3, "sharpness", 100, "smite", 25, "density", 200,
            "breach", 150, "fire_aspect", 35, "unbreaking", 15, "mending", 1);
        return s;
    }

    private static ItemStack blade(RegistryAccess r) {
        ItemStack s = make(Items.NETHERITE_SWORD, "The Forge's Blade", "One of many close range weapons belonging to The Forge");
        enchant(s, r, "vanishing_curse", 1, "sharpness", 255, "density", 200, "breach", 50, "sweeping_edge", 5,
            "fire_aspect", 255, "knockback", 1, "looting", 50, "efficiency", 15, "unbreaking", 255, "mending", 1);
        return s;
    }

    private static ItemStack burstyBlade(RegistryAccess r) {
        ItemStack s = make(Items.NETHERITE_SWORD, "The Forge's Bursty Blade", "One of many close range weapons belonging to The Forge");
        enchant(s, r, "vanishing_curse", 1, "wind_burst", 3, "sharpness", 255, "density", 200, "breach", 50,
            "sweeping_edge", 5, "fire_aspect", 255, "knockback", 1, "looting", 50, "efficiency", 15,
            "unbreaking", 255, "mending", 1);
        return s;
    }

    private static ItemStack crossbow(RegistryAccess r) {
        ItemStack s = make(Items.CROSSBOW, "The Forge's Crossbow", "One of many weapons belonging to what you know as The Forge");
        enchant(s, r, "vanishing_curse", 1, "channeling", 1, "power", 255, "breach", 10, "piercing", 255,
            "multishot", 255, "flame", 1, "punch", 5, "looting", 255, "quick_charge", 255,
            "unbreaking", 255, "infinity", 1, "mending", 1);

        ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
        FireworkExplosion explosion = new FireworkExplosion(
            FireworkExplosion.Shape.LARGE_BALL,
            IntList.of(FIREWORK_COLOR),
            IntList.of(FIREWORK_FADE),
            false,  // trail
            true);  // twinkle
        rocket.set(DataComponents.FIREWORKS, new Fireworks(0, List.of(explosion)));
        rocket.set(DataComponents.INTANGIBLE_PROJECTILE, Unit.INSTANCE);

        List<ItemStack> loaded = new ArrayList<>();
        for (int i = 0; i < CROSSBOW_ROCKETS; i++) loaded.add(rocket.copy());
        s.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(loaded));
        return s;
    }

    // ------------------------------------------------------------ armor + totem

    private static ItemStack helmet(RegistryAccess r) {
        ItemStack s = armor(Items.NETHERITE_HELMET, "The Helmet of The Forge", r);
        enchant(s, r, "vanishing_curse", 1, "protection", 250, "blast_protection", 250, "fire_protection", 250,
            "projectile_protection", 250, "respiration", 100, "aqua_affinity", 1, "mending", 1);
        return s;
    }

    private static ItemStack chestplate(RegistryAccess r) {
        ItemStack s = armor(Items.NETHERITE_CHESTPLATE, "The Chestplate of The Forge", r);
        enchant(s, r, "vanishing_curse", 1, "protection", 250, "blast_protection", 250, "fire_protection", 250,
            "projectile_protection", 250, "mending", 1);
        return s;
    }

    private static ItemStack leggings(RegistryAccess r) {
        ItemStack s = armor(Items.NETHERITE_LEGGINGS, "The Leggings of The Forge", r);
        enchant(s, r, "vanishing_curse", 1, "protection", 250, "blast_protection", 250, "fire_protection", 250,
            "projectile_protection", 250, "swift_sneak", 20, "mending", 1);
        return s;
    }

    private static ItemStack boots(RegistryAccess r) {
        ItemStack s = armor(Items.NETHERITE_BOOTS, "The Boots of The Forge", r);
        enchant(s, r, "vanishing_curse", 1, "frost_walker", 5, "protection", 250, "blast_protection", 250,
            "fire_protection", 250, "projectile_protection", 250, "feather_falling", 250, "soul_speed", 20,
            "depth_strider", 40, "mending", 1);
        return s;
    }

    private static ItemStack totem(RegistryAccess r) {
        ItemStack s = make(Items.TOTEM_OF_UNDYING, "The Totem of The Forge", null);
        enchant(s, r, "thorns", 5);
        s.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        s.set(DataComponents.MAX_STACK_SIZE, 99);
        return s;
    }

    // ------------------------------------------------------------ helpers

    private static ItemStack make(Item item, String name, String lore) {
        ItemStack s = new ItemStack(item);
        s.set(DataComponents.CUSTOM_NAME, Component.literal(name).withStyle(NAME_STYLE));
        if (lore != null) {
            s.set(DataComponents.LORE, new ItemLore(List.of(Component.literal(lore).withStyle(NAME_STYLE))));
        }
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(FORGE_TAG, true);
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return s;
    }

    /** Netherite armor piece: unbreakable, with the Flow trim in Resin. */
    private static ItemStack armor(Item item, String name, RegistryAccess r) {
        ItemStack s = make(item, name, null);
        s.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        Holder<TrimMaterial> material = r.lookupOrThrow(Registries.TRIM_MATERIAL)
            .getOrThrow(ResourceKey.create(Registries.TRIM_MATERIAL, Ids.mc("resin")));
        Holder<TrimPattern> pattern = r.lookupOrThrow(Registries.TRIM_PATTERN)
            .getOrThrow(ResourceKey.create(Registries.TRIM_PATTERN, Ids.mc("flow")));
        s.set(DataComponents.TRIM, new ArmorTrim(material, pattern));
        return s;
    }

    /** pairs: "enchant_name", level, "enchant_name", level ... */
    private static void enchant(ItemStack stack, RegistryAccess registries, Object... pairs) {
        HolderLookup.RegistryLookup<Enchantment> lookup = registries.lookupOrThrow(Registries.ENCHANTMENT);
        ItemEnchantments.Mutable enchants = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        for (int i = 0; i < pairs.length; i += 2) {
            String name = (String) pairs[i];
            int level = (Integer) pairs[i + 1];
            Holder<Enchantment> holder = lookup.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, Ids.mc(name)));
            enchants.set(holder, level);
        }
        stack.set(DataComponents.ENCHANTMENTS, enchants.toImmutable());
    }
}
