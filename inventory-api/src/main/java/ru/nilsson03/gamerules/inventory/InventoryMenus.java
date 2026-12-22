package ru.nilsson03.gamerules.inventory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

public final class InventoryMenus implements Listener {
    private final Plugin plugin;
    private final Map<UUID, MenuView> openMenus = new HashMap<>();
    private final long refreshInterval;
    private BukkitTask refreshTask;

    public InventoryMenus(Plugin plugin) {
        this(plugin, 20L);
    }

    public InventoryMenus(Plugin plugin, long refreshInterval) {
        if (refreshInterval < 1) {
            throw new IllegalArgumentException("Refresh interval must be positive");
        }
        this.plugin = plugin;
        this.refreshInterval = refreshInterval;
    }

    public InventoryMenuBuilder builder() {
        return new InventoryMenuBuilder(this);
    }

    public MenuView create(int size, String title, Predicate<Player> canInteract) {
        return new MenuView(this, plugin.getServer(), size, title, canInteract);
    }

    public void open(Player player, MenuView menu) {
        if (!menu.belongsTo(this)) {
            throw new IllegalArgumentException("Menu belongs to another InventoryMenus instance");
        }
        if (player.openInventory(menu.getInventory()) != null) {
            openMenus.put(player.getUniqueId(), menu);
            syncRefreshTask();
        }
    }

    public void closeAll() {
        for (UUID playerId : new ArrayList<>(openMenus.keySet())) {
            Player player = plugin.getServer().getPlayer(playerId);
            if (player != null) {
                player.closeInventory();
            }
        }
        openMenus.clear();
        syncRefreshTask();
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        MenuView menu = getMenu(event.getInventory());
        if (menu == null) {
            return;
        }
        boolean cancelled = event.isCancelled();
        event.setCancelled(true);
        if (cancelled || !(event.getWhoClicked() instanceof Player)
                || (event.getClick() != ClickType.LEFT && event.getClick() != ClickType.RIGHT)) {
            return;
        }
        Player player = (Player) event.getWhoClicked();
        Consumer<Player> action = menu.getAction(event.getRawSlot());
        if (action != null) {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (openMenus.get(player.getUniqueId()) == menu && player.isOnline() && menu.canInteract(player)) {
                    action.accept(player);
                }
            });
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (getMenu(event.getInventory()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        MenuView menu = getMenu(event.getInventory());
        if (menu != null && openMenus.remove(event.getPlayer().getUniqueId(), menu)) {
            syncRefreshTask();
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (openMenus.remove(event.getPlayer().getUniqueId()) != null) {
            syncRefreshTask();
        }
    }

    private void syncRefreshTask() {
        boolean needsRefresh = openMenus.values().stream().anyMatch(MenuView::hasUpdatableButtons);
        if (needsRefresh && refreshTask == null) {
            refreshTask = plugin.getServer().getScheduler().runTaskTimer(plugin, this::refreshButtons,
                    refreshInterval, refreshInterval);
        } else if (!needsRefresh && refreshTask != null) {
            refreshTask.cancel();
            refreshTask = null;
        }
    }

    private void refreshButtons() {
        Set<UpdatableButton> refreshed = new HashSet<>();
        for (MenuView menu : new HashSet<>(openMenus.values())) {
            if (menu.hasUpdatableButtons()) {
                menu.refreshButtons(refreshed, plugin.getLogger());
            }
        }
        syncRefreshTask();
    }

    private MenuView getMenu(Inventory inventory) {
        InventoryHolder holder = inventory.getHolder();
        if (holder instanceof MenuView && ((MenuView) holder).belongsTo(this)) {
            return (MenuView) holder;
        }
        return null;
    }
}
