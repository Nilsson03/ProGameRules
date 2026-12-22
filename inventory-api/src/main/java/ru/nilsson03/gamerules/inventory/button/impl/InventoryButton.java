package ru.nilsson03.gamerules.inventory;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import lombok.Builder;
import lombok.NonNull;
import lombok.Singular;

public class InventoryButton extends Button {
    private ItemStack item;

    public InventoryButton(ItemStack item, Consumer<Player> action) {
        super(action);
        this.item = Objects.requireNonNull(item, "item").clone();
    }

    @Builder
    private static InventoryButton create(@NonNull Material material, Integer amount, String displayName,
                                          @Singular("loreLine") List<String> lore, Integer customModelData,
                                          Consumer<Player> action) {
        ItemStack item = new ItemStack(material, amount == null ? 1 : amount);
        if (displayName != null || !lore.isEmpty() || customModelData != null) {
            ItemMeta meta = Objects.requireNonNull(item.getItemMeta(), "Material does not support item metadata");
            if (displayName != null) {
                meta.setDisplayName(displayName);
            }
            if (!lore.isEmpty()) {
                meta.setLore(lore);
            }
            if (customModelData != null) {
                meta.setCustomModelData(customModelData);
            }
            item.setItemMeta(meta);
        }
        return new InventoryButton(item, action);
    }

    @Override
    public final ItemStack getItem() {
        return item.clone();
    }

    final ItemStack template() {
        return item;
    }

    final void replaceItem(ItemStack replacement) {
        if (!item.equals(Objects.requireNonNull(replacement, "item"))) {
            item = replacement.clone();
        }
    }
}
