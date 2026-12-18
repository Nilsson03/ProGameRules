package ru.nilsson03.gamerules.api.rule;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

public final class RuleKeys {
    private static final Pattern WORD_BOUNDARY = Pattern.compile("([a-z0-9])([A-Z])");
    private static final Pattern VALID_PATH = Pattern.compile("[a-z][a-zA-Z0-9]*(?:_[a-z0-9]+)*");
    private static final Map<String, String> MODERN_BY_LEGACY = new HashMap<>();
    private static final Map<String, String> LEGACY_BY_MODERN = new HashMap<>();

    static {
        alias("announceAdvancements", "show_advancement_messages");
        alias("commandBlocksEnabled", "command_blocks_work");
        alias("commandModificationBlockLimit", "max_block_modifications");
        alias("doDaylightCycle", "advance_time");
        alias("doEntityDrops", "entity_drops");
        alias("doImmediateRespawn", "immediate_respawn");
        alias("doInsomnia", "spawn_phantoms");
        alias("doLimitedCrafting", "limited_crafting");
        alias("doMobLoot", "mob_drops");
        alias("doMobSpawning", "spawn_mobs");
        alias("doPatrolSpawning", "spawn_patrols");
        alias("doTileDrops", "block_drops");
        alias("doTraderSpawning", "spawn_wandering_traders");
        alias("doVinesSpread", "spread_vines");
        alias("doWardenSpawning", "spawn_wardens");
        alias("doWeatherCycle", "advance_weather");
        alias("maxCommandChainLength", "max_command_sequence_length");
        alias("maxCommandForkCount", "max_command_forks");
        alias("minecartMaxSpeed", "max_minecart_speed");
        alias("naturalRegeneration", "natural_health_regeneration");
        alias("snowAccumulationHeight", "max_snow_accumulation_height");
        alias("spawnRadius", "respawn_radius");
        alias("spawnerBlocksEnabled", "spawner_blocks_work");
    }

    private RuleKeys() {
    }

    public static String toModern(String key) {
        String path = normalizeMinecraftPath(key);
        return path == null ? null : MODERN_BY_LEGACY.getOrDefault(path, path);
    }

    public static String toLegacy(String key) {
        String path = normalizeMinecraftPath(key);
        if (path == null) {
            return null;
        }
        String alias = LEGACY_BY_MODERN.get(path);
        if (alias != null) {
            return alias;
        }
        String[] parts = path.split("_");
        StringBuilder legacy = new StringBuilder(parts[0]);
        for (int index = 1; index < parts.length; index++) {
            String part = parts[index];
            legacy.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return legacy.toString();
    }

    private static void alias(String legacy, String modern) {
        MODERN_BY_LEGACY.put(normalizeMinecraftPath(legacy), modern);
        LEGACY_BY_MODERN.put(modern, legacy);
    }

    private static String normalizeMinecraftPath(String key) {
        String path = key.startsWith("minecraft:") ? key.substring("minecraft:".length()) : key;
        return VALID_PATH.matcher(path).matches()
                ? WORD_BOUNDARY.matcher(path).replaceAll("$1_$2").toLowerCase(Locale.ROOT)
                : null;
    }
}
