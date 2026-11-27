package dev.rsclient;

import dev.rsclient.module.Module;
import dev.rsclient.module.ModuleManager;
import dev.rsclient.setting.Setting;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class Config {
    private Config() {}

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("rsclient.properties"); }

    public static void load() {
        Path f = file();
        if (!Files.exists(f)) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(f)) { p.load(r); } catch (IOException e) { return; }
        for (Module m : ModuleManager.all()) {
            String en = p.getProperty(m.name + ".enabled");
            if (en != null) m.setEnabledSilently(Boolean.parseBoolean(en));
            for (Setting<?> s : m.settings) {
                String v = p.getProperty(m.name + "." + s.name);
                if (v != null) s.load(v);
            }
        }
    }

    public static void save() {
        Properties p = new Properties();
        for (Module m : ModuleManager.all()) {
            p.setProperty(m.name + ".enabled", Boolean.toString(m.isEnabled()));
            for (Setting<?> s : m.settings) p.setProperty(m.name + "." + s.name, s.serialize());
        }
        try (Writer w = Files.newBufferedWriter(file())) { p.store(w, "RS Client"); } catch (IOException ignored) {}
    }
}
