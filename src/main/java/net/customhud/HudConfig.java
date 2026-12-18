package net.customhud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** Offsets are measured from the BOTTOM-RIGHT corner, in GUI pixels (so they stay put at any GUI scale). */
public class HudConfig {
    public boolean armorEnabled = true;
    public int armorX = 3;    // distance from right edge
    public int armorY = 3;    // distance from bottom edge

    public boolean effectsEnabled = true;
    public int effectsX = 2;   // distance from right edge
    public int effectsY = 2;   // distance from TOP edge

    public boolean customTabList = false;

    /** Force GUI scale 3 when the game starts. */
    public boolean forceGuiScale3 = true;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("customhud.json");
    public static HudConfig INSTANCE = load();

    public static HudConfig load() {
        try {
            if (Files.exists(FILE)) return GSON.fromJson(Files.readString(FILE), HudConfig.class);
        } catch (Exception ignored) {}
        return new HudConfig();
    }

    public void save() {
        try { Files.writeString(FILE, GSON.toJson(this)); } catch (Exception ignored) {}
    }
}
