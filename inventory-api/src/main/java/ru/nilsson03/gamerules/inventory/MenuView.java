package ru.nilsson03.gamerules.inventory;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.logging.Logger;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

public final class MenuView implements InventoryHolder {
    private final InventoryMenus owner;
    private final Inventory inventory;
    private final Map<Integer, Consumer<Player>> actions = new HashMap<>();
    private final Map<Integer, UpdatableButton> updatableButtons = new HashMap<>();
    private final Predicate<Player> canInteract;

    MenuView(InventoryMenus owner, Server server, int size, String title, Predicate<Player> canInteract) {
        this.owner = owner;
        this.canInteract = canInteract;
        inventory = server.createInventory(this, size, title);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void put(int slot, ItemStack item, Consumer<Player> action) {
        inventory.setItem(slot, item);
        actions.put(slot, action);
        updatableButtons.remove(slot);
    }

    void put(int slot, InventoryButton button) {
        put(slot, button.getItem(), button.getAction());
        if (button instanceof UpdatableButton) {
            updatableButtons.put(slot, (UpdatableButton) button);
        }
    }

    boolean hasUpdatableButtons() {
        return !updatableButtons.isEmpty();
    }

    void refreshButtons(Set<UpdatableButton> refreshed, Logger logger) {
        updatableButtons.forEach((slot, button) -> {
            if (refreshed.add(button)) {
                button.refresh(logger);
            }
            if (!button.template().equals(inventory.getItem(slot))) {
                inventory.setItem(slot, button.getItem());
            }
        });
    }

    Consumer<Player> getAction(int slot) {
        return actions.get(slot);
    }

    boolean belongsTo(InventoryMenus menus) {
        return owner == menus;
    }

    boolean canInteract(Player player) {
        return canInteract.test(player);
    }
}
