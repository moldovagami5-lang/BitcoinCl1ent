package com.example.spcheat;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

final class Config {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("spcheat.properties");

    static void load() {
        if (!Files.exists(FILE)) {
            save();
            return;
        }
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(FILE)) {
            p.load(r);
            for (Module m : Module.values()) {
                m.enabled = Boolean.parseBoolean(p.getProperty(m.name() + ".enabled", "false"));
                m.key = Integer.parseInt(p.getProperty(m.name() + ".key", String.valueOf(m.key)));
            }
        } catch (IOException | NumberFormatException e) {
            System.err.println("[spcheat] config load failed: " + e);
        }
    }

    static void save() {
        Properties p = new Properties();
        for (Module m : Module.values()) {
            p.setProperty(m.name() + ".enabled", String.valueOf(m.enabled));
            p.setProperty(m.name() + ".key", String.valueOf(m.key));
        }
        try (Writer w = Files.newBufferedWriter(FILE)) {
            p.store(w, "Keys are GLFW key codes");
        } catch (IOException e) {
            System.err.println("[spcheat] config save failed: " + e);
        }
    }
}
