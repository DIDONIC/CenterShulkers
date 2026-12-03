package gg.honeyland.centershulkers;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ShulkersGuiManager implements Listener {

    private static final String MAIN_TITLE = "§6§lCenterShulkers §8| §0Настройки";
    private static final String DROPS_TITLE = "§6§lCenterShulkers §8| §0Дроп";

    private final CenterShulkersPlugin plugin;
    private final ShulkerManager manager;
    private final Map<UUID, Map<Integer, String>> slotToDropKey = new HashMap<>();

    public ShulkersGuiManager(CenterShulkersPlugin plugin, ShulkerManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    public void openMainMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, Component.text(MAIN_TITLE));

        int minS = Math.max(5, Math.min(20, plugin.getConfig().getInt("settings.min-shulkers", 5)));
        int maxS = Math.max(minS, Math.min(20, plugin.getConfig().getInt("settings.max-shulkers", 20)));
        int interval = plugin.getConfig().getInt("settings.spawn-interval-seconds", 15);
        int centerY = plugin.getConfig().getInt("settings.center-y", 65);
        int radius = plugin.getConfig().getInt("settings.spawn-radius", 5);
        int minDur = plugin.getConfig().getInt("settings.min-durability", 20);
        int maxDur = plugin.getConfig().getInt("settings.max-durability", 200);
        boolean toInv = plugin.getConfig().getBoolean("settings.drop-to-inventory", false);

        inv.setItem(10, createButton(Material.SHULKER_BOX,
                "&#FF7000Количество шалкеров: &#FFD000" + minS + "-" + maxS,
                List.of(
                        "&7Диапазон разрешён: &f5..20",
                        "&eЛКМ: &fмин -1 | &eПКМ: &fмин +1",
                        "&eShift+ЛКМ: &fмакс -1 | &eShift+ПКМ: &fмакс +1"
                )));

        inv.setItem(11, createButton(Material.CLOCK,
                "&#FF7000Интервал спавна: &#FFD000" + interval + " сек.",
                List.of(
                        "&7Как часто проверяется доспавн в (0, Y, 0)",
                        "&eЛКМ: &f-5 сек | &eПКМ: &f+5 сек"
                )));

        inv.setItem(12, createButton(Material.LADDER,
                "&#FF7000Высота центра Y: &#FFD000" + centerY,
                List.of(
                        "&7Координата X=0, Z=0, Y=" + centerY,
                        "&eЛКМ: &f-1 | &eПКМ: &f+1",
                        "&eShift+ЛКМ: &f-5 | &eShift+ПКМ: &f+5"
                )));

        inv.setItem(13, createButton(Material.COMPASS,
                "&#FF7000Радиус спавна: &#FFD000" + radius,
                List.of(
                        "&7Область вокруг (0, Y, 0)",
                        "&eЛКМ: &f-1 | &eПКМ: &f+1"
                )));

        inv.setItem(14, createButton(Material.ANVIL,
                "&#FF7000Прочность: &#FFD000" + minDur + "-" + maxDur + " ударов",
                List.of(
                        "&eЛКМ: &fмин -10 | &eПКМ: &fмин +10",
                        "&eShift+ЛКМ: &fмакс -10 | &eShift+ПКМ: &fмакс +10"
                )));

        inv.setItem(15, createButton(Material.CHEST,
                "&#FF7000Настройка дропа и предметов",
                List.of(
                        "&7Открыть меню редактирования ресурсов,",
                        "&7шансов, количества и добавления предметов"
                )));

        inv.setItem(16, createButton(toInv ? Material.ENDER_CHEST : Material.HOPPER,
                "&#FF7000Выдача дропа: " + (toInv ? "&aВ инвентарь" : "&eНа землю"),
                List.of("&eКликните для переключения")));

        inv.setItem(22, createButton(Material.EMERALD_BLOCK,
                "&aЗаспавнить сейчас",
                List.of("&7Доспавнить до случайного лимита (5-20)")));

        inv.setItem(24, createButton(Material.REDSTONE_BLOCK,
                "&cУдалить всех шалкеров",
                List.of("&7Очистить активных шалкеров центра")));

        player.openInventory(inv);
    }

    public void openDropsMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, Component.text(DROPS_TITLE));
        Map<Integer, String> map = new HashMap<>();

        ConfigurationSection dropsSec = plugin.getConfig().getConfigurationSection("drops");
        int slot = 0;
        if (dropsSec != null) {
            for (String key : dropsSec.getKeys(false)) {
                if ("extra-commands".equalsIgnoreCase(key) || slot >= 45) {
                    continue;
                }
                ConfigurationSection itemSec = dropsSec.getConfigurationSection(key);
                if (itemSec == null) {
                    continue;
                }
                Material mat = Material.matchMaterial(itemSec.getString("material", "GOLD_INGOT").toUpperCase());
                if (mat == null || mat == Material.AIR) {
                    mat = Material.GOLD_INGOT;
                }
                boolean enabled = itemSec.getBoolean("enabled", true);
                double chance = itemSec.getDouble("chance", 100.0);
                int minAmt = itemSec.getInt("min-amount", 1);
                int maxAmt = itemSec.getInt("max-amount", 1);

                ItemStack stack = new ItemStack(mat, Math.max(1, Math.min(64, minAmt)));
                ItemMeta meta = stack.getItemMeta();
                if (meta != null) {
                    String baseName = itemSec.getString("name", "");
                    String title = (baseName.isEmpty() ? "&f" + mat.name() : baseName)
                            + (enabled ? " &a[ВКЛ]" : " &c[ВЫКЛ]");
                    meta.displayName(ColorUtil.toComponent(title));
                    List<Component> lore = new ArrayList<>();
                    lore.add(ColorUtil.toComponent("&7Шанс: &#FFD000" + chance + "%"));
                    lore.add(ColorUtil.toComponent("&7Кол-во: &#FFD000" + minAmt + "-" + maxAmt));
                    lore.add(ColorUtil.toComponent("&eЛКМ: &fвкл/выкл | &eПКМ: &fшанс +5%/-5%"));
                    lore.add(ColorUtil.toComponent("&eShift+ЛКМ: &fкол-во +1 | &cQ: &fудалить"));
                    meta.lore(lore);
                    stack.setItemMeta(meta);
                }

                inv.setItem(slot, stack);
                map.put(slot, key);
                slot++;
            }
        }

        slotToDropKey.put(player.getUniqueId(), map);

        inv.setItem(48, createButton(Material.LIME_DYE,
                "&aДобавить предмет из курсора/руки",
                List.of("&7Положите предмет на слот или держите в руке", "&7и нажмите сюда, чтобы добавить в дроп")));

        inv.setItem(49, createButton(Material.ARROW,
                "&eНазад в главное меню",
                List.of()));

        player.openInventory(inv);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        String plainTitle = event.getView().getTitle();
        if (!MAIN_TITLE.equals(plainTitle) && !DROPS_TITLE.equals(plainTitle)) {
            return;
        }

        event.setCancelled(true);
        ClickType click = event.getClick();
        int slot = event.getRawSlot();

        if (MAIN_TITLE.equals(plainTitle)) {
            handleMainClick(player, slot, click);
        } else {
            handleDropsClick(player, slot, click);
        }
    }

    private void handleMainClick(Player player, int slot, ClickType click) {
        int minS = Math.max(5, Math.min(20, plugin.getConfig().getInt("settings.min-shulkers", 5)));
        int maxS = Math.max(minS, Math.min(20, plugin.getConfig().getInt("settings.max-shulkers", 20)));

        switch (slot) {
            case 10 -> {
                if (click == ClickType.SHIFT_LEFT) {
                    maxS = Math.max(minS, Math.max(5, maxS - 1));
                } else if (click == ClickType.SHIFT_RIGHT) {
                    maxS = Math.min(20, maxS + 1);
                } else if (click.isRightClick()) {
                    minS = Math.min(maxS, Math.min(20, minS + 1));
                } else {
                    minS = Math.max(5, minS - 1);
                }
                plugin.getConfig().set("settings.min-shulkers", minS);
                plugin.getConfig().set("settings.max-shulkers", maxS);
                saveAndReopenMain(player);
            }
            case 11 -> {
                int interval = plugin.getConfig().getInt("settings.spawn-interval-seconds", 15);
                interval = click.isRightClick() ? Math.min(3600, interval + 5) : Math.max(1, interval - 5);
                plugin.getConfig().set("settings.spawn-interval-seconds", interval);
                plugin.saveConfig();
                plugin.restartSpawnTask();
                openMainMenu(player);
            }
            case 12 -> {
                int y = plugin.getConfig().getInt("settings.center-y", 65);
                int delta = click.isShiftClick() ? 5 : 1;
                y = click.isRightClick() ? y + delta : y - delta;
                plugin.getConfig().set("settings.center-y", y);
                saveAndReopenMain(player);
            }
            case 13 -> {
                int radius = plugin.getConfig().getInt("settings.spawn-radius", 5);
                radius = click.isRightClick() ? Math.min(100, radius + 1) : Math.max(0, radius - 1);
                plugin.getConfig().set("settings.spawn-radius", radius);
                saveAndReopenMain(player);
            }
            case 14 -> {
                int minDur = plugin.getConfig().getInt("settings.min-durability", 20);
                int maxDur = plugin.getConfig().getInt("settings.max-durability", 200);
                if (click == ClickType.SHIFT_LEFT) {
                    maxDur = Math.max(minDur, maxDur - 10);
                } else if (click == ClickType.SHIFT_RIGHT) {
                    maxDur = maxDur + 10;
                } else if (click.isRightClick()) {
                    minDur = Math.min(maxDur, minDur + 10);
                } else {
                    minDur = Math.max(1, minDur - 10);
                }
                plugin.getConfig().set("settings.min-durability", minDur);
                plugin.getConfig().set("settings.max-durability", maxDur);
                saveAndReopenMain(player);
            }
            case 15 -> openDropsMenu(player);
            case 16 -> {
                boolean cur = plugin.getConfig().getBoolean("settings.drop-to-inventory", false);
                plugin.getConfig().set("settings.drop-to-inventory", !cur);
                saveAndReopenMain(player);
            }
            case 22 -> {
                int spawned = manager.spawnBatchIfNeeded();
                player.sendMessage(ColorUtil.toComponent("&aЗаспавнено шалкеров: &e" + spawned));
                openMainMenu(player);
            }
            case 24 -> {
                int cleared = manager.clearAllShulkers();
                player.sendMessage(ColorUtil.toComponent("&cУдалено шалкеров: &e" + cleared));
                openMainMenu(player);
            }
            default -> {
            }
        }
    }

    private void handleDropsClick(Player player, int slot, ClickType click) {
        if (slot == 49) {
            openMainMenu(player);
            return;
        }
        if (slot == 48) {
            ItemStack hand = player.getInventory().getItemInMainHand();
            if (hand.getType() == Material.AIR) {
                player.sendMessage(ColorUtil.toComponent("&cВозьмите предмет в основную руку перед нажатием."));
                return;
            }
            String key = hand.getType().name().toLowerCase() + "_" + System.currentTimeMillis() % 10000;
            ConfigurationSection sec = plugin.getConfig().createSection("drops." + key);
            sec.set("enabled", true);
            sec.set("material", hand.getType().name());
            sec.set("chance", 50.0);
            sec.set("min-amount", Math.max(1, hand.getAmount()));
            sec.set("max-amount", Math.max(1, hand.getAmount()));
            sec.set("name", "");
            sec.set("lore", List.of());
            plugin.saveConfig();
            player.sendMessage(ColorUtil.toComponent("&aПредмет &e" + hand.getType().name() + " &aдобавлен в дроп!"));
            openDropsMenu(player);
            return;
        }

        Map<Integer, String> map = slotToDropKey.get(player.getUniqueId());
        if (map == null || !map.containsKey(slot)) {
            return;
        }
        String key = map.get(slot);
        String path = "drops." + key;
        if (!plugin.getConfig().isConfigurationSection(path)) {
            return;
        }

        if (click == ClickType.DROP || click == ClickType.CONTROL_DROP) {
            plugin.getConfig().set(path, null);
            plugin.saveConfig();
            openDropsMenu(player);
            return;
        }

        if (click == ClickType.SHIFT_LEFT) {
            int maxAmt = plugin.getConfig().getInt(path + ".max-amount", 1) + 1;
            int minAmt = plugin.getConfig().getInt(path + ".min-amount", 1);
            plugin.getConfig().set(path + ".max-amount", maxAmt);
            plugin.getConfig().set(path + ".min-amount", Math.min(minAmt, maxAmt));
        } else if (click.isRightClick()) {
            double chance = plugin.getConfig().getDouble(path + ".chance", 50.0) + 5.0;
            if (chance > 100.0) {
                chance = 5.0;
            }
            plugin.getConfig().set(path + ".chance", chance);
        } else {
            boolean enabled = plugin.getConfig().getBoolean(path + ".enabled", true);
            plugin.getConfig().set(path + ".enabled", !enabled);
        }

        plugin.saveConfig();
        openDropsMenu(player);
    }

    private void saveAndReopenMain(Player player) {
        plugin.saveConfig();
        openMainMenu(player);
    }

    private ItemStack createButton(Material material, String name, List<String> loreLines) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(ColorUtil.toComponent(name));
            if (!loreLines.isEmpty()) {
                List<Component> lore = new ArrayList<>();
                for (String line : loreLines) {
                    lore.add(ColorUtil.toComponent(line));
                }
                meta.lore(lore);
            }
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
