package net.customhud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** Armor offsets are from the BOTTOM-RIGHT corner; effects offsets are from the TOP-RIGHT corner (GUI pixels). */
public class HudConfig {
    public boolean armorEnabled = true;
    public int armorX = 3;    // distance from right edge
    public int armorY = 3;    // distance from bottom edge
    /** Vanilla green durability bar under armor icons. Off = just the white number. */
    public boolean showDurabilityBar = false;

    public boolean effectsEnabled = true;
    public int effectsX = 1;   // distance from right edge (vanilla position)
    public int effectsY = 1;   // distance from TOP edge (vanilla position)

    public boolean customTabList = false;

    /** Force GUI scale 3 when the game starts. */
    public boolean forceGuiScale3 = true;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("customhud.json");
    public static HudConfig INSTANCE = load();

    public static HudConfig load() {
        try {
            if (Files.exists(FILE)) {
                HudConfig c = GSON.fromJson(Files.readString(FILE), HudConfig.class);
                if (c != null) return c;
            }
        } catch (Exception ignored) {}
        return new HudConfig();
    }

    public void save() {
        try { Files.writeString(FILE, GSON.toJson(this)); } catch (Exception ignored) {}
    }
}
