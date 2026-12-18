package ru.nilsson03.gamerules.plugin.listener;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import ru.nilsson03.gamerules.plugin.service.WorldRulesService;

public final class PlayerQuitListener implements Listener {
    private final WorldRulesService worldRulesService;

    public PlayerQuitListener(WorldRulesService worldRulesService) {
        this.worldRulesService = worldRulesService;
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        worldRulesService.clearSelection(event.getPlayer().getUniqueId());
    }
}
