package com.tylertweaks;

import net.minecraft.resources.Identifier;

/** Single place that builds identifiers, so a mappings rename only needs fixing here. */
public final class Ids {
    private Ids() {}

    public static Identifier mc(String path) {
        return Identifier.fromNamespaceAndPath("minecraft", path);
    }
}
