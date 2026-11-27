package dev.rsclient.module;

import java.util.ArrayList;
import java.util.List;

public final class ModuleManager {
    private static final List<Module> MODULES = new ArrayList<>();

    private ModuleManager() {}

    public static void init() {
        MODULES.add(new Modules.Sprint());
        MODULES.add(new Modules.Flight());
        MODULES.add(new Modules.Step());
        MODULES.add(new Modules.AutoWalk());
        MODULES.add(new Modules.Fullbright());
        MODULES.add(new Hud());
        MODULES.add(new BaseFinder());
        MODULES.add(new BlockEsp());
        MODULES.add(new Modules.AntiAfk());
        MODULES.add(new Modules.AutoRespawn());
    }

    public static List<Module> all() { return MODULES; }

    public static List<Module> in(Category c) {
        List<Module> out = new ArrayList<>();
        for (Module m : MODULES) if (m.category == c) out.add(m);
        return out;
    }

    @SuppressWarnings("unchecked")
    public static <T extends Module> T get(Class<T> cls) {
        for (Module m : MODULES) if (cls.isInstance(m)) return (T) m;
        throw new IllegalStateException(cls.getName());
    }
}
