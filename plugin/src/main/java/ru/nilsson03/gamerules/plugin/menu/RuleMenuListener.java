package ru.nilsson03.gamerules.plugin.menu;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

public final class RuleMenuListener implements Listener {
    private final RuleMenus menus;

    public RuleMenuListener(RuleMenus menus) {
        this.menus = menus;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        if (menus.acceptChat(event.getPlayer(), event.getMessage())) {
            event.setCancelled(true);
        }
    }
}
