package gg.honeyland.centershulkers;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

public class CenterShulkersCommand implements CommandExecutor, TabCompleter {

    private final CenterShulkersPlugin plugin;
    private final ShulkerManager manager;
    private final ShulkersGuiManager guiManager;

    public CenterShulkersCommand(CenterShulkersPlugin plugin, ShulkerManager manager, ShulkersGuiManager guiManager) {
        this.plugin = plugin;
        this.manager = manager;
        this.guiManager = guiManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        String prefix = plugin.getConfig().getString("messages.prefix", "");

        if (!sender.hasPermission("centershulkers.admin")) {
            String noPerm = plugin.getConfig().getString("messages.no-permission", "&cНет прав.");
            sender.sendMessage(ColorUtil.toComponent(prefix + noPerm));
            return true;
        }

        if (args.length == 0 || "gui".equalsIgnoreCase(args[0])) {
            if (sender instanceof Player player) {
                guiManager.openMainMenu(player);
            } else {
                sender.sendMessage(ColorUtil.toComponent(prefix + "&cGUI доступно только игроку."));
            }
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "reload" -> {
                plugin.reloadConfig();
                plugin.clampShulkerLimitsInConfig();
                plugin.restartSpawnTask();
                String msg = plugin.getConfig().getString("messages.reloaded", "&aПерезагружено.");
                sender.sendMessage(ColorUtil.toComponent(prefix + msg));
            }
            case "spawn" -> {
                int count = manager.spawnBatchIfNeeded();
                String msg = plugin.getConfig().getString("messages.spawned", "&aЗаспавнено: %count%")
                        .replace("%count%", String.valueOf(count));
                sender.sendMessage(ColorUtil.toComponent(prefix + msg));
            }
            case "clear" -> {
                int count = manager.clearAllShulkers();
                String msg = plugin.getConfig().getString("messages.cleared", "&cУдалено: %count%")
                        .replace("%count%", String.valueOf(count));
                sender.sendMessage(ColorUtil.toComponent(prefix + msg));
            }
            case "sety" -> {
                if (args.length < 2) {
                    sender.sendMessage(ColorUtil.toComponent(prefix + "&cУкажите координату Y: &f/" + label + " sety <число>"));
                    return true;
                }
                try {
                    int y = Integer.parseInt(args[1]);
                    plugin.getConfig().set("settings.center-y", y);
                    plugin.saveConfig();
                    sender.sendMessage(ColorUtil.toComponent(prefix + "&aНовая высота центра (0, " + y + ", 0) сохранена."));
                } catch (NumberFormatException ex) {
                    sender.sendMessage(ColorUtil.toComponent(prefix + "&cНекорректное число Y."));
                }
            }
            default -> sender.sendMessage(ColorUtil.toComponent(prefix + "&eИспользование: &f/" + label + " <gui|reload|spawn|clear|sety>"));
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 1) {
            return List.of("gui", "reload", "spawn", "clear", "sety");
        }
        return List.of();
    }
}
