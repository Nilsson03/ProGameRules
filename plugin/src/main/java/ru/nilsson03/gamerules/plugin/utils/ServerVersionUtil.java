package ru.nilsson03.gamerules.plugin.utils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.bukkit.Bukkit;

public class ServerVersionUtil {

    private static final Pattern VERSION_PATTERN = Pattern.compile("(\\d+)\\.(\\d+)(?:\\.(\\d+))?(?:\\.build\\.\\d+)?");

    public static final String NMS_VERSION;

    public static final String BUKKIT_VERSION;

    public static final ServerVersion CURRENT_VERSION;

    public static final String CORE;

    private static final int[] VERSION_PARTS;

    static {
        BUKKIT_VERSION = Bukkit.getBukkitVersion().split("-", 2)[0];
        VERSION_PARTS = parseVersion(BUKKIT_VERSION);
        NMS_VERSION = getNMSVersion();
        CURRENT_VERSION = detectServerVersion();
        CORE = Bukkit.getName();
    }

    /**
     * Определяет текущую версию сервера.
     * @return ServerVersion текущей версии
     */
    public static ServerVersion getServerVersion() {
        return CURRENT_VERSION;
    }

    private static String getNMSVersion() {
        String packageName = Bukkit.getServer().getClass().getPackage().getName();
        String suffix = packageName.substring(packageName.lastIndexOf('.') + 1);
        if (suffix.matches("v\\d+_\\d+_R\\d+")) {
            return suffix;
        }
        return VERSION_PARTS == null ? "" : "v" + VERSION_PARTS[0] + "_" + VERSION_PARTS[1] + "_R1";
    }

    /**
     * Определяет версию сервера при инициализации.
     */
    private static ServerVersion detectServerVersion() {
        if (VERSION_PARTS == null) {
            return ServerVersion.UNKNOWN;
        }
        String version = VERSION_PARTS[0] + "." + VERSION_PARTS[1];
        for (ServerVersion value : ServerVersion.values()) {
            if (version.equals(value.getVersionString())) {
                return value;
            }
        }
        return ServerVersion.UNKNOWN;
    }

    /** Сравнивает числовую версию Bukkit, включая номер патча. */
    public static boolean isVersionAtLeast(int major, int minor, int patch) {
        if (VERSION_PARTS == null) {
            throw new IllegalStateException("Unrecognized Bukkit version: " + BUKKIT_VERSION);
        }
        int[] minimum = {major, minor, patch};
        for (int index = 0; index < minimum.length; index++) {
            if (VERSION_PARTS[index] != minimum[index]) {
                return VERSION_PARTS[index] > minimum[index];
            }
        }
        return true;
    }

    private static int[] parseVersion(String version) {
        Matcher matcher = VERSION_PATTERN.matcher(version);
        if (!matcher.matches()) {
            return null;
        }
        String patch = matcher.group(3);
        return new int[]{Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2)),
                patch == null ? 0 : Integer.parseInt(patch)};
    }

    /**
     * Проверяет, находится ли текущая версия сервера в указанном диапазоне (включительно).
     *
     * @param min минимальная версия диапазона
     * @param max максимальная версия диапазона
     * @return true если текущая версия >= min и <= max
     * @throws IllegalArgumentException если min или max равны null, либо min > max
     */
    public static boolean isVersionBetween(ServerVersion min, ServerVersion max) {
        return CURRENT_VERSION.getWeight() >= min.getWeight() && CURRENT_VERSION.getWeight() <= max.getWeight();
    }

    /**
     * Проверяет, является ли текущая версия сервера новее указанной.
     *
     * @param serverVersion версия для сравнения
     * @return true если текущая версия новее указанной
     */
    public static boolean isVersionNewerThan(ServerVersion serverVersion) {
        return CURRENT_VERSION.isNewerThan(serverVersion);
    }

    /**
     * Проверяет, является ли текущая версия сервера старее указанной.
     *
     * @param serverVersion версия для сравнения
     * @return true если текущая версия старее указанной
     */
    public static boolean isVersionOlderThan(ServerVersion serverVersion) {
        return CURRENT_VERSION.isOlderThan(serverVersion);
    }
}
