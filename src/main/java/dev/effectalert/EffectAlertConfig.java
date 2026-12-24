package dev.effectalert;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Settings, saved to .minecraft/config/effectalert.json */
public final class EffectAlertConfig {

    public static final List<String> VANILLA_EFFECTS = List.of(
            "strength", "invisibility", "speed", "slowness", "haste", "mining_fatigue",
            "instant_health", "instant_damage", "jump_boost", "nausea", "regeneration",
            "resistance", "fire_resistance", "water_breathing", "blindness", "night_vision",
            "hunger", "weakness", "poison", "wither", "health_boost", "absorption",
            "saturation", "glowing", "levitation", "luck", "unluck", "slow_falling",
            "conduit_power", "dolphins_grace", "bad_omen", "hero_of_the_village", "darkness",
            "wind_charged", "weaving", "oozing", "infested", "raid_omen", "trial_omen");

    public static final class Entry {
        public String id;          // vanilla effect name, e.g. "strength"
        public int seconds = 10;   // start warning when this many seconds are left
        public boolean enabled = true;

        public Entry() {}

        public Entry(String id, int seconds) {
            this.id = id;
            this.seconds = seconds;
        }

        /** translation key the game uses for this effect, e.g. effect.minecraft.strength */
        public String descriptionId() {
            return "effect.minecraft." + id;
        }
    }

    public boolean sound = true;
    public boolean chat = true;
    public boolean actionBar = true;
    public List<Entry> effects = new ArrayList<>();
    public int configVersion;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static EffectAlertConfig instance;

    public static EffectAlertConfig get() {
        if (instance == null) load();
        return instance;
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("effectalert.json");
    }

    public static void load() {
        EffectAlertConfig loaded = null;
        boolean existed = Files.exists(path());
        boolean changed = false;
        try {
            if (existed) loaded = GSON.fromJson(Files.readString(path()), EffectAlertConfig.class);
        } catch (Exception ignored) {
            // broken file -> fall back to defaults
        }
        if (loaded == null) {
            loaded = new EffectAlertConfig();
            for (String id : VANILLA_EFFECTS) {
                loaded.effects.add(new Entry(id, defaultSeconds(id)));
            }
            loaded.configVersion = 1;
            existed = false;
        }
        if (loaded.effects == null) loaded.effects = new ArrayList<>();
        if (loaded.configVersion < 1) {
            for (String id : VANILLA_EFFECTS) {
                Entry entry = loaded.find(id);
                if (entry == null) {
                    loaded.effects.add(new Entry(id, defaultSeconds(id)));
                } else if ("invisibility".equals(id) && entry.seconds == 30) {
                    entry.seconds = 25;
                }
            }
            loaded.configVersion = 1;
            changed = true;
        }
        instance = loaded;
        if (!existed || changed) save();
    }

    private static int defaultSeconds(String id) {
        return "invisibility".equals(id) ? 25 : 10;
    }

    public static void save() {
        try {
            Files.writeString(path(), GSON.toJson(get()));
        } catch (Exception ignored) {
        }
    }

    public Entry find(String id) {
        for (Entry e : effects) {
            if (e.id.equals(id)) return e;
        }
        return null;
    }
}
