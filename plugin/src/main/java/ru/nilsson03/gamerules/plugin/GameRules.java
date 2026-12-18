package ru.nilsson03.gamerules.plugin;

import java.util.Objects;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import lombok.Getter;

import ru.nilsson03.gamerules.api.GameRulesAdapter;
import ru.nilsson03.gamerules.api.storage.RuleStorage;
import ru.nilsson03.gamerules.compat.legacy.LegacyGameRulesAdapter;
import ru.nilsson03.gamerules.compat.modern.ModernGameRulesAdapter;
import ru.nilsson03.gamerules.plugin.command.ProGameRulesCommand;
import ru.nilsson03.gamerules.plugin.command.ProGameRulesTabCompleter;
import ru.nilsson03.gamerules.plugin.config.ConfigManager;
import ru.nilsson03.gamerules.plugin.listener.PlayerQuitListener;
import ru.nilsson03.gamerules.plugin.manager.WorldRulesManager;
import ru.nilsson03.gamerules.plugin.service.WorldRulesService;
import ru.nilsson03.gamerules.plugin.utils.ServerVersionUtil;

@Getter
public class GameRules extends JavaPlugin {

    @Getter
    private static GameRules instance;
    private final ConfigManager configManager = new ConfigManager(this);
    private GameRulesAdapter gameRulesAdapter;
    private RuleStorage storage;
    private WorldRulesManager worldRulesManager;

    @Override
    public void onEnable() {
        reloadSettings();
        gameRulesAdapter = ServerVersionUtil.isVersionAtLeast(1, 21, 11)
                ? new ModernGameRulesAdapter()
                : new LegacyGameRulesAdapter();
        storage = new RuleStorage();
        worldRulesManager = new WorldRulesManager(getServer(), gameRulesAdapter);
        WorldRulesService worldRulesService = new WorldRulesService(worldRulesManager, configManager);
        getServer().getPluginManager().registerEvents(new PlayerQuitListener(worldRulesService), this);
        PluginCommand command = Objects.requireNonNull(getCommand("progamerules"),
                "Missing progamerules command in plugin.yml");
        command.setExecutor(new ProGameRulesCommand(configManager, getLogger(), worldRulesService));
        command.setTabCompleter(new ProGameRulesTabCompleter(worldRulesManager, worldRulesService));
        instance = this;
    }

    @Override
    public void onDisable() {
        instance = null;
    }

    public void reloadSettings() {
        configManager.reload();
    }

    @Override
    public void reloadConfig() {
        configManager.reload();
    }

    @Override
    public FileConfiguration getConfig() {
        return configManager.getConfig();
    }

    public YamlConfiguration getMessages() {
        return configManager.getMessages();
    }

    public String getMessage(String key) {
        return configManager.getMessage(key);
    }
}
