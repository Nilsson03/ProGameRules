package ru.nilsson03.gamerules.plugin.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import ru.nilsson03.gamerules.api.rule.RuleValue;
import ru.nilsson03.gamerules.plugin.manager.WorldRulesManager;
import ru.nilsson03.gamerules.plugin.service.WorldRulesService;

public final class ProGameRulesTabCompleter implements TabCompleter {
    private static final List<String> MANAGEMENT_COMMANDS = Collections.unmodifiableList(
            Arrays.asList("worlds", "list", "get", "set", "setall", "reset", "copy"));

    private final WorldRulesManager manager;
    private final WorldRulesService service;

    public ProGameRulesTabCompleter(WorldRulesManager manager, WorldRulesService service) {
        this.manager = manager;
        this.service = service;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        Set<String> matches = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        int last = args.length - 1;
        String prefix = last < 0 ? "" : args[last];
        boolean canManage = sender.hasPermission("progamerules.manage");
        boolean canReload = sender.hasPermission("progamerules.reload");
        if (last < 1) {
            if (canManage) {
                MANAGEMENT_COMMANDS.forEach(action -> addMatch(matches, action, prefix));
                if (sender instanceof Player) {
                    addMatch(matches, "world", prefix);
                }
            }
            if (canReload) {
                addMatch(matches, "reload", prefix);
            }
            if (canManage || canReload) {
                addMatch(matches, "help", prefix);
            }
        } else if (canManage) {
            completeArguments(sender, args, last, prefix, matches);
        }
        return new ArrayList<>(matches);
    }

    private void completeArguments(CommandSender sender, String[] args, int last, String prefix, Set<String> matches) {
        String action = args[0].toLowerCase(Locale.ROOT);
        switch (action) {
            case "world":
                if (sender instanceof Player) {
                    addWorlds(matches, args, 1, last, null);
                }
                break;
            case "list":
                addWorlds(matches, args, 1, last, null);
                break;
            case "get":
            case "reset":
            case "set":
                addWorldRuleArguments(sender, args, last, prefix, matches, action);
                break;
            case "setall":
                addBulkRulesOrValues(matches, args, 1, last, prefix);
                break;
            case "copy":
                if (last == 1) {
                    for (World world : manager.getLoadedWorlds()) {
                        if (!world.getName().contains(" ")) {
                            addMatch(matches, world.getName(), prefix);
                        }
                    }
                } else {
                    World source = manager.getLoadedWorld(args[1]);
                    if (source != null) {
                        addWorlds(matches, args, 2, last, source);
                    }
                }
                break;
            default:
                break;
        }
    }

    private void addWorldRuleArguments(CommandSender sender, String[] args, int last, String prefix,
                                       Set<String> matches, String action) {
        boolean setting = "set".equals(action);
        if (setting && "*".equals(args[1]) && last > 1) {
            addBulkRulesOrValues(matches, args, 2, last, prefix);
            return;
        }

        addWorlds(matches, args, 1, last, null);
        if (last == 1) {
            if (setting) {
                addMatch(matches, "*", prefix);
            } else if ("reset".equals(action) && sender instanceof Player) {
                addRules(matches, service.findSelectedWorld((Player) sender), prefix);
            }
            return;
        }

        World target = manager.getLoadedWorld(join(args, 1, last));
        addRules(matches, target, prefix);
        if (setting && last > 2) {
            addValues(matches, manager.getLoadedWorld(join(args, 1, last - 1)), args[last - 1], prefix);
        } else if (setting && target == null && matches.isEmpty() && sender instanceof Player) {
            addValues(matches, service.findSelectedWorld((Player) sender), args[last - 1], prefix);
        }
    }

    private void addBulkRulesOrValues(Set<String> matches, String[] args, int ruleIndex, int last, String prefix) {
        if (last == ruleIndex) {
            for (World world : manager.getLoadedWorlds()) {
                addRules(matches, world, prefix);
            }
        } else if (last == ruleIndex + 1) {
            for (World world : manager.getLoadedWorlds()) {
                addValues(matches, world, args[ruleIndex], prefix);
            }
        }
    }

    private void addWorlds(Set<String> matches, String[] args, int start, int last, World excluded) {
        String previous = start == last ? "" : join(args, start, last) + " ";
        String prefix = previous + args[last];
        for (World world : manager.getLoadedWorlds()) {
            String name = world.getName();
            if ((excluded == null || !world.getUID().equals(excluded.getUID())) && startsWith(name, prefix)) {
                matches.add(name.substring(previous.length()));
            }
        }
    }

    private void addRules(Set<String> matches, World world, String prefix) {
        if (world == null) {
            return;
        }
        for (String key : manager.getRuleKeys(world)) {
            if (startsWith(key, prefix)) {
                matches.add(key);
            } else if (key.startsWith("minecraft:")) {
                addMatch(matches, key.substring("minecraft:".length()), prefix);
            }
        }
    }

    private void addValues(Set<String> matches, World world, String key, String prefix) {
        if (world == null) {
            return;
        }
        RuleValue<?> value = manager.getRule(world, key);
        if (value != null && value.isBoolean()) {
            addMatch(matches, "true", prefix);
            addMatch(matches, "false", prefix);
        } else if (value != null && value.isInteger()) {
            addMatch(matches, Integer.toString(value.asInteger()), prefix);
        }
    }

    private static void addMatch(Set<String> matches, String candidate, String prefix) {
        if (startsWith(candidate, prefix)) {
            matches.add(candidate);
        }
    }

    private static boolean startsWith(String candidate, String prefix) {
        return candidate.regionMatches(true, 0, prefix, 0, prefix.length());
    }

    private static String join(String[] args, int start, int end) {
        return String.join(" ", Arrays.copyOfRange(args, start, end));
    }
}
