package ru.nilsson03.gamerules.plugin.command;

import java.util.Arrays;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.bukkit.ChatColor;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import ru.nilsson03.gamerules.plugin.config.ConfigManager;
import ru.nilsson03.gamerules.plugin.menu.RuleMenus;
import ru.nilsson03.gamerules.plugin.service.WorldRulesService;

public final class ProGameRulesCommand implements CommandExecutor {
    private final ConfigManager configManager;
    private final Logger logger;
    private final WorldRulesService worldRulesService;
    private final RuleMenus menus;

    public ProGameRulesCommand(ConfigManager configManager, Logger logger, WorldRulesService worldRulesService,
            RuleMenus menus) {
        this.configManager = configManager;
        this.logger = logger;
        this.worldRulesService = worldRulesService;
        this.menus = menus;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (sender instanceof Player) {
                menus.openWorlds((Player) sender);
            } else {
                sender.sendMessage(configManager.getMessage("world.player-only"));
            }
            return true;
        }
        if ("help".equalsIgnoreCase(args[0])) {
            if (sender.hasPermission("progamerules.manage") || sender.hasPermission("progamerules.reload")) {
                sendUsage(sender, label);
            } else {
                sender.sendMessage(configManager.getMessage("command.no-permission"));
            }
            return true;
        }
        boolean reload = "reload".equalsIgnoreCase(args[0]);
        if (!sender.hasPermission(reload ? "progamerules.reload" : "progamerules.manage")) {
            sender.sendMessage(configManager.getMessage("command.no-permission"));
            return true;
        }
        if (reload && args.length == 1) {
            reload(sender);
        } else if (reload || !execute(sender, args)) {
            sendUsage(sender, label);
        }
        return true;
    }

    private void reload(CommandSender sender) {
        try {
            configManager.reload();
            sender.sendMessage(configManager.getMessage("reload.success"));
        } catch (IllegalStateException exception) {
            logger.log(Level.WARNING, "Could not reload configuration", exception);
            sender.sendMessage(configManager.getMessage("reload.failed"));
        }
    }

    private void sendUsage(CommandSender sender, String label) {
        configManager.getMessages().getStringList("command.usage")
                .forEach(line -> sender.sendMessage(ChatColor.translateAlternateColorCodes('&',
                        line.replace("<command>", label))));
    }

    private boolean execute(CommandSender sender, String[] args) {
        String action = args[0].toLowerCase(Locale.ROOT);
        switch (action) {
            case "worlds":
                if (args.length != 1) {
                    return false;
                }
                worldRulesService.listWorlds(sender);
                return true;
            case "setall":
                if (args.length != 3) {
                    return false;
                }
                worldRulesService.setRuleInAllWorlds(sender, args[1], args[2]);
                return true;
            case "list":
                return args.length > 1
                        ? executeInWorld(sender, worldName(args), world -> worldRulesService.listRules(sender, world))
                        : executeForPlayer(sender, action, args);
            case "get":
                return args.length >= 3 && executeInWorld(sender, worldName(args, args.length - 1),
                        world -> worldRulesService.showRule(sender, world, args[args.length - 1]));
            case "set":
                if (args.length < 4) {
                    return executeForPlayer(sender, action, args);
                }
                String key = args[args.length - 2];
                String value = args[args.length - 1];
                String target = worldName(args, args.length - 2);
                if ("*".equals(target)) {
                    worldRulesService.setRuleInAllWorlds(sender, key, value);
                    return true;
                }
                return executeInWorld(sender, target, world -> worldRulesService.setRule(sender, world, key, value));
            case "reset":
                return args.length >= 3 ? executeInWorld(sender, worldName(args, args.length - 1),
                        world -> worldRulesService.resetRule(sender, world, args[args.length - 1]))
                        : executeForPlayer(sender, action, args);
            case "copy":
                return args.length >= 3 ? executeInWorld(sender, args[1],
                        world -> worldRulesService.copyRules(sender, world, worldName(args, 2, args.length)))
                        : executeForPlayer(sender, action, args);
            case "world":
                return executeForPlayer(sender, action, args);
            default:
                return false;
        }
    }

    private boolean executeInWorld(CommandSender sender, String name, Consumer<World> operation) {
        World world = worldRulesService.findWorld(sender, name);
        if (world != null) {
            operation.accept(world);
        }
        return true;
    }

    private boolean executeForPlayer(CommandSender sender, String action, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(configManager.getMessage("world.player-only"));
            return true;
        }
        Player player = (Player) sender;
        if ("world".equals(action)) {
            if (args.length < 2) {
                return false;
            }
            worldRulesService.selectWorld(player, worldName(args));
            return true;
        }

        World world = worldRulesService.getSelectedWorld(player);
        if (world == null) {
            return true;
        }

        switch (action) {
            case "list":
                if (args.length != 1) {
                    return false;
                }
                worldRulesService.listRules(player, world);
                return true;
            case "set":
                if (args.length != 3) {
                    return false;
                }
                worldRulesService.setRule(player, world, args[1], args[2]);
                return true;
            case "reset":
                if (args.length != 2) {
                    return false;
                }
                worldRulesService.resetRule(player, world, args[1]);
                return true;
            case "copy":
                if (args.length < 2) {
                    return false;
                }
                worldRulesService.copyRules(player, world, worldName(args));
                return true;
            default:
                return false;
        }
    }

    private static String worldName(String[] args) {
        return worldName(args, args.length);
    }

    private static String worldName(String[] args, int end) {
        return worldName(args, 1, end);
    }

    private static String worldName(String[] args, int start, int end) {
        return String.join(" ", Arrays.copyOfRange(args, start, end));
    }
}
