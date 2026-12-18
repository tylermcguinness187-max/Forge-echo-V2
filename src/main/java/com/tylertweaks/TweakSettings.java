package com.tylertweaks;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** The two on/off switches, saved in config/tylers-main-world-tweaks.properties. */
public final class TweakSettings {
    /** /duping on|off */
    public static volatile boolean duping = false;
    /** /void damage on|off  (true = void is harmless and buildable) */
    public static volatile boolean voidMode = false;

    private TweakSettings() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("tylers-main-world-tweaks.properties");
    }

    public static void load() {
        Path f = file();
        if (!Files.exists(f)) return;
        try (InputStream in = Files.newInputStream(f)) {
            Properties p = new Properties();
            p.load(in);
            duping = Boolean.parseBoolean(p.getProperty("duping", "false"));
            voidMode = Boolean.parseBoolean(p.getProperty("void_mode", "false"));
        } catch (IOException e) {
            System.err.println("[TylersTweaks] Could not read settings: " + e);
        }
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("duping", Boolean.toString(duping));
        p.setProperty("void_mode", Boolean.toString(voidMode));
        try (OutputStream out = Files.newOutputStream(file())) {
            p.store(out, "Tylers Main World Tweaks");
        } catch (IOException e) {
            System.err.println("[TylersTweaks] Could not save settings: " + e);
        }
    }
}
