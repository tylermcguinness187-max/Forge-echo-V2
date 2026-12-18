package com.tylertweaks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Withered Crystal Cannon: rings the user with end crystals, then detonates them all. */
public final class OrbitalCrystalCannon {
    public static final String ID = "orbital_crystal";

    /** How many crystals in the ring. */
    public static final int CRYSTALS = 50;
    /** Radius of the ring, in blocks. */
    public static final double RING_RADIUS = 8.0;
    /** Players within this many blocks of the user are hit. */
    public static final double DAMAGE_RANGE = 14.0;
    /** One huge hit: kills a normal player, pops a totem once. */
    public static final float DAMAGE = 1000.0f;
    /** Ticks between crystals appearing and exploding (0-1 = basically instant, 3 lets you see the ring). */
    public static final int DELAY_TICKS = 3;

    private static final List<Pending> PENDING = new ArrayList<>();

    private OrbitalCrystalCannon() {}

    public static ItemStack createItem() {
        ItemStack stack = new ItemStack(Items.FISHING_ROD);
        stack.set(DataComponents.CUSTOM_NAME, buildName());
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        stack.set(DataComponents.DAMAGE, 60); // fishing rod has 64 durability -> 4/64 left
        CompoundTag tag = new CompoundTag();
        tag.putString(CannonAbilities.TAG, ID);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    private static MutableComponent buildName() {
        Style base = Style.EMPTY.withBold(true).withItalic(true).withUnderlined(true);
        MutableComponent a = Component.literal("Withered ").withStyle(base.withColor(0x7A0000)); // really dark red
        MutableComponent b = Component.literal("Crystal ").withStyle(base.withColor(0xB400FF));  // purple
        MutableComponent c = Component.literal("Cannon").withStyle(base.withColor(0x5500AA));    // dark purple
        return a.append(b).append(c);
    }

    public static void fire(ServerLevel level, ServerPlayer user, ItemStack stack) {
        Vec3 center = user.position();
        List<EndCrystal> crystals = new ArrayList<>();
        for (int i = 0; i < CRYSTALS; i++) {
            double angle = 2 * Math.PI * i / CRYSTALS;
            double x = center.x + Math.cos(angle) * RING_RADIUS;
            double z = center.z + Math.sin(angle) * RING_RADIUS;
            EndCrystal crystal = new EndCrystal(level, x, center.y, z);
            crystal.setShowBottom(false);
            crystal.setInvulnerable(true);
            level.addFreshEntity(crystal);
            crystals.add(crystal);
        }
        PENDING.add(new Pending(level, user.getUUID(), center, crystals, DELAY_TICKS));

        // The rod breaks instantly.
        stack.shrink(1);
    }

    public static void tickAll() {
        if (PENDING.isEmpty()) return;
        PENDING.removeIf(Pending::tick);
    }

    public static void clear() {
        for (Pending p : PENDING) {
            for (EndCrystal c : p.crystals) c.discard();
        }
        PENDING.clear();
    }

    private static final class Pending {
        final ServerLevel level;
        final UUID userId;
        final Vec3 center;
        final List<EndCrystal> crystals;
        int ticks;

        Pending(ServerLevel level, UUID userId, Vec3 center, List<EndCrystal> crystals, int ticks) {
            this.level = level;
            this.userId = userId;
            this.center = center;
            this.crystals = crystals;
            this.ticks = ticks;
        }

        /** @return true when finished */
        boolean tick() {
            if (--ticks > 0) return false;
            detonate();
            return true;
        }

        void detonate() {
            int i = 0;
            for (EndCrystal crystal : crystals) {
                Vec3 p = crystal.position();
                crystal.discard();
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, p.x, p.y + 1.0, p.z, 1, 0, 0, 0, 0);
                if (i++ % 5 == 0) {
                    level.playSound(null, BlockPos.containing(p), SoundEvents.GENERIC_EXPLODE.value(),
                        SoundSource.BLOCKS, 3.0f, 1.0f);
                }
            }

            ServerPlayer user = level.getServer().getPlayerList().getPlayer(userId);
            AABB box = new AABB(center, center).inflate(DAMAGE_RANGE);
            double range2 = DAMAGE_RANGE * DAMAGE_RANGE;

            for (Player target : level.getEntitiesOfClass(Player.class, box)) {
                if (user != null && target == user) continue; // never hurt the user
                if (target.getUUID().equals(userId)) continue;
                if (target.isSpectator()) continue;
                if (target.position().distanceToSqr(center) > range2) continue;

                // break all armor
                // (The Forge's armor is unbreakable and is left alone)
                for (EquipmentSlot slot : new EquipmentSlot[]{
                        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    if (!ForgeItems.isForgeItem(target.getItemBySlot(slot))) {
                        target.setItemSlot(slot, ItemStack.EMPTY);
                    }
                }

                // one lethal hit (totems still pop once)
                target.hurtServer(level, level.damageSources().explosion(user, user), DAMAGE);
            }
        }
    }
}
