package ru.nilsson03.gamerules.inventory;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import lombok.AccessLevel;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(fluent = true, chain = true)
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public final class InventoryMenuBuilder {
    private final InventoryMenus menus;
    private final Map<Integer, InventoryButton> buttons = new LinkedHashMap<>();

    @Setter
    private int rows = 1;
    @Setter
    @NonNull
    private String title = "";
    @Setter
    @NonNull
    private Predicate<Player> canInteract = player -> true;

    public InventoryMenuBuilder button(int slot, InventoryButton button) {
        buttons.put(slot, Objects.requireNonNull(button, "button"));
        return this;
    }

    public InventoryMenuBuilder button(int slot, ItemStack item, Consumer<Player> action) {
        return button(slot, new InventoryButton(item, action));
    }

    public InventoryMenuBuilder navigation(MenuPage<?> page, int previousSlot, Supplier<ItemStack> previous,
                                           int nextSlot, Supplier<ItemStack> next,
                                           BiConsumer<Player, Integer> openPage) {
        int index = page.getIndex();
        if (index > 0) {
            button(previousSlot, previous.get(), player -> openPage.accept(player, index - 1));
        }
        if (index + 1 < page.getTotal()) {
            button(nextSlot, next.get(), player -> openPage.accept(player, index + 1));
        }
        return this;
    }

    public InventoryMenuBuilder nagivation(MenuPage<?> page, int previousSlot, Supplier<ItemStack> previous,
                                           int nextSlot, Supplier<ItemStack> next,
                                           BiConsumer<Player, Integer> openPage) {
        return navigation(page, previousSlot, previous, nextSlot, next, openPage);
    }

    public MenuView build() {
        if (rows < 1 || rows > 6) {
            throw new IllegalArgumentException("Menu must have 1 to 6 rows");
        }
        int size = rows * 9;
        for (int slot : buttons.keySet()) {
            if (slot < 0 || slot >= size) {
                throw new IllegalArgumentException("Slot " + slot + " is outside the inventory");
            }
        }
        MenuView menu = menus.create(size, title, canInteract);
        buttons.forEach(menu::put);
        return menu;
    }

    public void open(Player player) {
        menus.open(player, build());
    }
}
