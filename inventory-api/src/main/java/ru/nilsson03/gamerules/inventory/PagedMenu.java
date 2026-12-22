package ru.nilsson03.gamerules.inventory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

/** Places configured items in YAML order across pages. Page indices start at zero. */
public final class PagedMenu {
    private final MenuConfig layout;
    private final List<InventoryButton> buttons;
    private final List<Integer> contentSlots;
    private final NavigationButton previous;
    private final NavigationButton next;

    private PagedMenu(MenuConfig layout, List<InventoryButton> buttons, List<Integer> contentSlots,
                      NavigationButton previous, NavigationButton next) {
        this.layout = layout;
        this.buttons = buttons;
        this.contentSlots = contentSlots;
        this.previous = previous;
        this.next = next;
    }

    public static PagedMenu fromConfig(YamlConfiguration config) {
        return fromConfig(config, Collections.emptyMap());
    }

    /** Binds click actions by the keys declared directly under {@code items}. */
    public static PagedMenu fromConfig(YamlConfiguration config, Map<String, Consumer<Player>> actions) {
        MenuConfig layout = new MenuConfig(config);
        int size = layout.size();
        ConfigurationSection navigation = MenuConfig.section(config, "navigation");
        NavigationButton previous = NavigationButton.read(navigation, "previous", size - 9, size, "Previous page");
        NavigationButton next = NavigationButton.read(navigation, "next", size - 1, size, "Next page");
        if (previous.slot == next.slot) {
            throw MenuConfig.invalid(config, "navigation", "must use distinct previous and next slots");
        }

        List<Integer> slots = readContentSlots(config, size, previous.slot, next.slot);
        List<InventoryButton> buttons = new ArrayList<>();
        for (ConfigurationSection item : MenuConfig.items(config)) {
            buttons.add(MenuConfig.button(item, actions.get(item.getName())));
        }
        return new PagedMenu(layout, buttons, slots, previous, next);
    }

    public MenuView build(InventoryMenus menus, int requestedPage) {
        MenuPage<InventoryButton> page = new MenuPage<>(buttons, contentSlots.size(), requestedPage);
        InventoryMenuBuilder builder = layout.builder(menus, page);
        for (int index = 0; index < page.getItems().size(); index++) {
            builder.button(contentSlots.get(index), page.getItems().get(index));
        }
        builder.navigation(page, previous.slot, previous.button::getItem, next.slot, next.button::getItem,
                (player, pageIndex) -> open(menus, player, pageIndex));
        return builder.build();
    }

    public void open(InventoryMenus menus, Player player) {
        open(menus, player, 0);
    }

    public void open(InventoryMenus menus, Player player, int requestedPage) {
        menus.open(player, build(menus, requestedPage));
    }

    private static List<Integer> readContentSlots(ConfigurationSection config, int size, int previous, int next) {
        if (!config.contains("content-slots")) {
            List<Integer> slots = new ArrayList<>();
            for (int slot = 0; slot < size; slot++) {
                if (slot != previous && slot != next) {
                    slots.add(slot);
                }
            }
            return slots;
        }

        List<?> configured = config.getList("content-slots");
        if (configured == null || configured.isEmpty()) {
            throw MenuConfig.invalid(config, "content-slots", "must be a non-empty list of slots");
        }
        Set<Integer> slots = new LinkedHashSet<>();
        for (Object value : configured) {
            if (!(value instanceof Integer)) {
                throw MenuConfig.invalid(config, "content-slots", "must contain only integers");
            }
            int slot = (int) value;
            if (slot < 0 || slot >= size || slot == previous || slot == next || !slots.add(slot)) {
                throw MenuConfig.invalid(config, "content-slots", "contains an invalid or occupied slot " + slot);
            }
        }
        return new ArrayList<>(slots);
    }

    private static final class NavigationButton {
        private final int slot;
        private final InventoryButton button;

        private NavigationButton(int slot, InventoryButton button) {
            this.slot = slot;
            this.button = button;
        }

        private static NavigationButton read(ConfigurationSection navigation, String key, int fallback, int size,
                                             String defaultName) {
            ConfigurationSection section = navigation == null ? null : MenuConfig.section(navigation, key);
            if (section == null) {
                return new NavigationButton(fallback,
                        InventoryButton.builder().material(Material.ARROW).displayName(defaultName).build());
            }
            return new NavigationButton(MenuConfig.slot(section, "slot", fallback, size),
                    MenuConfig.button(section, null));
        }
    }
}
