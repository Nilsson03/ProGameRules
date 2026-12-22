package ru.nilsson03.gamerules.inventory;

import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class UpdatableButton extends InventoryButton {
    private final Supplier<ItemStack> updater;
    private boolean refreshFailed;

    public UpdatableButton(ItemStack item, Consumer<Player> action) {
        this(item, action, null);
    }

    public UpdatableButton(ItemStack item, Consumer<Player> action, Supplier<ItemStack> updater) {
        super(item, action);
        this.updater = updater;
    }

    public void update(ItemStack item) {
        replaceItem(item);
    }

    void refresh(Logger logger) {
        if (updater == null) {
            return;
        }
        try {
            update(updater.get());
            refreshFailed = false;
        } catch (RuntimeException exception) {
            if (!refreshFailed) {
                logger.log(Level.WARNING, "Could not refresh inventory button", exception);
                refreshFailed = true;
            }
        }
    }
}
