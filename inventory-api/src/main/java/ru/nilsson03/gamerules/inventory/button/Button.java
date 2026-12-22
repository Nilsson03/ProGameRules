package ru.nilsson03.gamerules.inventory;

import java.util.function.Consumer;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class Button {
    @Getter(AccessLevel.PACKAGE)
    private final Consumer<Player> action;

    public abstract ItemStack getItem();
}
