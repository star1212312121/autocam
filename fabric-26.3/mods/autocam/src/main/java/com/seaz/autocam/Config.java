package com.seaz.autocam;

import net.minecraft.world.entity.player.Player;
import com.seaz.wdmlib.config.ForgeConfigSpec;

import java.util.List;

public final class Config {
    private Config() {}

    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.BooleanValue ENABLED, CINEMATIC;
    public static final ForgeConfigSpec.ConfigValue<String> STYLE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> ACCOUNTS;
    public static final ForgeConfigSpec.IntValue DWELL, MAJOR_DWELL, FREE_CHUNKS, MAX_SWITCH,
            BIG_PLAYERS, OVERVIEW_EVERY, OVERVIEW_SECONDS, HIGHLIGHT_GAP;
    public static final ForgeConfigSpec.DoubleValue HYSTERESIS, HALF_LIFE, MIN_HEAT, HOP_PENALTY,
            W_DAMAGE, W_TAKEN, W_DOWN, W_OBJ, W_STEAL, W_STREAK, W_HILL, MOB_FIGHTS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.comment("Autocam settings").push("cam");
        ENABLED = b.comment("Enable autocam (also need accounts set)")
                .define("enabled", false);
        ACCOUNTS = b.comment("Player names or UUIDs of camera accounts (empty = disabled)")
                .defineListAllowEmpty(List.of("accounts"), List::of, o -> o instanceof String s && !s.isBlank());
        CINEMATIC = b.comment("Broadcast-style camera (wide / duel / follow / close-up) when the camera machine has the autocam mod; false = first person")
                .define("cinematic", true);
        STYLE = b.comment("Camera style when cinematic: action = close street-level cameraman that cuts between low angles, broadcast = moving shots (follow / duel / wide / close-up), tower = fixed high camera that pans and zooms")
                .defineInList("style", "action", List.of("action", "broadcast", "tower"));
        BIG_PLAYERS = b.comment("Big-event mode starts at this many fighters: the camera follows the hottest crowd, keeps close-ups for real highlights and adds whole-field overview shots (0 = never)")
                .defineInRange("bigEventPlayers", 30, 0, 1000);
        OVERVIEW_EVERY = b.comment("Big-event mode: seconds between whole-field overview shots (0 = no overview shots)")
                .defineInRange("overviewEverySeconds", 45, 0, 3600);
        OVERVIEW_SECONDS = b.comment("Big-event mode: how long one overview shot lasts")
                .defineInRange("overviewSeconds", 7, 3, 60);
        HIGHLIGHT_GAP = b.comment("Big-event mode: minimum seconds between two highlight close-ups")
                .defineInRange("highlightGapSeconds", 12, 0, 600);
        DWELL = b.comment("Stay on current target at least this many seconds")
                .defineInRange("dwellSeconds", 10, 1, 120);
        MAJOR_DWELL = b.comment("Major events (down/cap/hill): minimum dwell seconds")
                .defineInRange("majorDwellSeconds", 3, 1, 60);
        HYSTERESIS = b.comment("New target must be this fraction hotter than current (0.3 = 30%)")
                .defineInRange("hysteresis", 0.3, 0.0, 2.0);
        HALF_LIFE = b.comment("Heat half-life in seconds")
                .defineInRange("halfLifeSeconds", 6.0, 1.0, 60.0);
        MIN_HEAT = b.comment("Minimum heat to switch targets")
                .defineInRange("minHeat", 5.0, 0.0, 10000.0);
        FREE_CHUNKS = b.comment("Chunk distance with no hop penalty")
                .defineInRange("freeChunks", 4, 0, 64);
        HOP_PENALTY = b.comment("Heat penalty per chunk beyond freeChunks")
                .defineInRange("hopPenalty", 3.0, 0.0, 100.0);
        MAX_SWITCH = b.comment("Max target switches per minute")
                .defineInRange("maxSwitchesPerMinute", 12, 1, 120);
        W_DAMAGE = b.comment("Weight: damage dealt per second")
                .defineInRange("wDamage", 1.0, 0.0, 1000.0);
        W_TAKEN = b.comment("Weight: damage taken per second")
                .defineInRange("wTaken", 0.5, 0.0, 1000.0);
        W_DOWN = b.comment("Weight: per down (major)")
                .defineInRange("wDown", 40.0, 0.0, 10000.0);
        W_OBJ = b.comment("Weight: per cap/objective (major)")
                .defineInRange("wObj", 60.0, 0.0, 10000.0);
        W_STEAL = b.comment("Weight: per steal/recover (major)")
                .defineInRange("wSteal", 30.0, 0.0, 10000.0);
        W_STREAK = b.comment("Weight: per streak stop")
                .defineInRange("wStreak", 15.0, 0.0, 10000.0);
        W_HILL = b.comment("Weight: hill seconds per second")
                .defineInRange("wHill", 2.0, 0.0, 1000.0);
        MOB_FIGHTS = b.comment("Without Fair Roll: how much damage in a fight against mobs counts next to player against player (0 = mobs do not count)")
                .defineInRange("mobFights", 0.5, 0.0, 1.0);
        b.pop();

        SPEC = b.build();
    }
}
