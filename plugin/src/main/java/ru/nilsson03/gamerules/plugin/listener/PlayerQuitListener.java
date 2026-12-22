package ru.nilsson03.gamerules.plugin.listener;

import java.util.UUID;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import ru.nilsson03.gamerules.plugin.menu.RuleMenus;
import ru.nilsson03.gamerules.plugin.service.WorldRulesService;

public final class PlayerQuitListener implements Listener {
    private final WorldRulesService worldRulesService;
    private final RuleMenus ruleMenus;

    public PlayerQuitListener(WorldRulesService worldRulesService, RuleMenus ruleMenus) {
        this.worldRulesService = worldRulesService;
        this.ruleMenus = ruleMenus;
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        worldRulesService.clearSelection(playerId);
        ruleMenus.clearPendingEdit(playerId);
    }
}
