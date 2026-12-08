package me.novavisuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("novavisuals.json");

    public static final int[] PALETTE = {0x9B6CFF, 0x4FD8FF, 0xFF5FA8, 0x5CFF8F, 0xFFA040, 0xFFFFFF, 0xFF5050};
    public static final List<String> friends = new ArrayList<>();

    private static final class Saved {
        boolean enabled;
        int key;
        Map<String, Float> settings = new LinkedHashMap<>();
    }

    private static final class Data {
        int version;
        List<String> friends = new ArrayList<>();
        Map<String, Saved> modules = new LinkedHashMap<>();
    }

    /** Цвет темы; последний вариант — радуга. */
    public static int rgb() {
        int i = Modules.THEME.pick("accent");
        if (i < PALETTE.length) return PALETTE[i];
        return Draw.hsv((System.currentTimeMillis() % 6000) / 6000f, 0.65f, 1f);
    }

    public static boolean isFriend(String name) {
        return friends.stream().anyMatch(f -> f.equalsIgnoreCase(name));
    }

    public static void load() {
        if (!Files.exists(FILE)) return;
        try {
            Data data = GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8), Data.class);
            if (data == null) return;
            friends.clear();
            if (data.friends != null) friends.addAll(data.friends);
            if (data.modules == null) return;
            for (Module m : Modules.ALL) {
                Saved s = data.modules.get(m.id);
                if (s == null) continue;
                m.enabled = s.enabled;
                m.key = s.key;
                m.toggleAnim = m.enabled ? 1 : 0;
                if (s.settings == null) continue;
                for (Setting setting : m.settings) {
                    Float v = s.settings.get(setting.id);
                    if (v != null) {
                        setting.set(v);
                        setting.anim = setting.value;
                    }
                }
            }
            Lang.current = Modules.THEME.pick("language");
        } catch (IOException | RuntimeException e) {
            System.err.println("[NovaVisuals] config read error: " + e);
        }
    }

    public static void save() {
        Data data = new Data();
        data.version = 2;
        data.friends = new ArrayList<>(friends);
        for (Module m : Modules.ALL) {
            Saved s = new Saved();
            s.enabled = m.enabled;
            s.key = m.key;
            for (Setting setting : m.settings) s.settings.put(setting.id, setting.value);
            data.modules.put(m.id, s);
        }
        try {
            Files.writeString(FILE, GSON.toJson(data), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("[NovaVisuals] config write error: " + e);
        }
    }
}
