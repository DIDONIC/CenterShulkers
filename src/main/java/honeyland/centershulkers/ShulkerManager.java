package gg.honeyland.centershulkers;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Shulker;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class ShulkerManager {

    private final CenterShulkersPlugin plugin;

    public ShulkerManager(CenterShulkersPlugin plugin) {
        this.plugin = plugin;
    }

    public List<Shulker> getActiveShulkers() {
        List<Shulker> result = new ArrayList<>();
        String worldName = plugin.getConfig().getString("settings.world", "world");
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            return result;
        }
        for (Entity entity : world.getEntitiesByClass(Shulker.class)) {
            if (entity.isValid() && !entity.isDead() && isCenterShulker(entity)) {
                result.add((Shulker) entity);
            }
        }
        return result;
    }

    public boolean isCenterShulker(Entity entity) {
        if (!(entity instanceof Shulker)) {
            return false;
        }
        Byte flag = entity.getPersistentDataContainer().get(plugin.getShulkerKey(), PersistentDataType.BYTE);
        return flag != null && flag == (byte) 1;
    }

    public int spawnBatchIfNeeded() {
        int minLimit = Math.max(5, Math.min(20, plugin.getConfig().getInt("settings.min-shulkers", 5)));
        int maxLimit = Math.max(minLimit, Math.min(20, plugin.getConfig().getInt("settings.max-shulkers", 20)));
        int targetCount = ThreadLocalRandom.current().nextInt(minLimit, maxLimit + 1);

        List<Shulker> current = getActiveShulkers();
        if (current.size() >= targetCount) {
            return 0;
        }

        int toSpawn = targetCount - current.size();
        int spawned = 0;
        for (int i = 0; i < toSpawn; i++) {
            if (spawnSingleShulker() != null) {
                spawned++;
            }
        }
        return spawned;
    }

    public Shulker spawnSingleShulker() {
        String worldName = plugin.getConfig().getString("settings.world", "world");
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            plugin.getLogger().warning("Мир '" + worldName + "' не найден!");
            return null;
        }

        int radius = Math.max(0, plugin.getConfig().getInt("settings.spawn-radius", 5));
        int centerY = plugin.getConfig().getInt("settings.center-y", 65);
        boolean findSafeY = plugin.getConfig().getBoolean("settings.find-safe-y", true);

        int x = radius == 0 ? 0 : ThreadLocalRandom.current().nextInt(-radius, radius + 1);
        int z = radius == 0 ? 0 : ThreadLocalRandom.current().nextInt(-radius, radius + 1);
        int y = findSafeY ? findSafeY(world, x, centerY, z) : centerY;

        Location loc = new Location(world, x + 0.5, y, z + 0.5);
        if (!loc.getChunk().isLoaded()) {
            loc.getChunk().load();
        }

        int minDur = Math.max(1, plugin.getConfig().getInt("settings.min-durability", 20));
        int maxDur = Math.max(minDur, plugin.getConfig().getInt("settings.max-durability", 200));
        int durability = ThreadLocalRandom.current().nextInt(minDur, maxDur + 1);

        return world.spawn(loc, Shulker.class, spawnedEntity -> {
            spawnedEntity.setAI(false);
            spawnedEntity.setSilent(true);
            spawnedEntity.setInvulnerable(false);
            spawnedEntity.setRemoveWhenFarAway(false);

            DyeColor color = resolveDyeColor(plugin.getConfig().getString("settings.shulker-color", "YELLOW"));
            if (color != null) {
                spawnedEntity.setColor(color);
            }

            PersistentDataContainer pdc = spawnedEntity.getPersistentDataContainer();
            pdc.set(plugin.getShulkerKey(), PersistentDataType.BYTE, (byte) 1);
            pdc.set(plugin.getDurabilityKey(), PersistentDataType.INTEGER, durability);
            pdc.set(plugin.getMaxDurabilityKey(), PersistentDataType.INTEGER, durability);

            updateName(spawnedEntity, durability, durability);
        });
    }

    private int findSafeY(World world, int x, int startY, int z) {
        int maxScan = Math.min(world.getMaxHeight() - 2, startY + 15);
        for (int y = Math.max(world.getMinHeight() + 1, startY); y <= maxScan; y++) {
            Material blockAt = world.getBlockAt(x, y, z).getType();
            Material blockAbove = world.getBlockAt(x, y + 1, z).getType();
            if (blockAt.isAir() && blockAbove.isAir()) {
                return y;
            }
        }
        return startY;
    }

    private DyeColor resolveDyeColor(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        if (raw.equalsIgnoreCase("RANDOM")) {
            DyeColor[] values = DyeColor.values();
            return values[ThreadLocalRandom.current().nextInt(values.length)];
        }
        try {
            return DyeColor.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    public void updateName(Shulker shulker, int currentDurability, int maxDurability) {
        if (!plugin.getConfig().getBoolean("settings.show-entity-name", true)) {
            shulker.setCustomNameVisible(false);
            return;
        }
        String text = "&#FF7000Шалкер &8| &fПрочность: &#FFD000" + currentDurability + "&7/&#FF7000" + maxDurability;
        shulker.customName(ColorUtil.toComponent(text));
        shulker.setCustomNameVisible(true);
    }

    public void giveConfiguredDrops(Shulker shulker, Player breaker) {
        ConfigurationSection dropsSection = plugin.getConfig().getConfigurationSection("drops");
        if (dropsSection == null) {
            return;
        }

        boolean toInventory = plugin.getConfig().getBoolean("settings.drop-to-inventory", false);
        Location dropLoc = shulker.getLocation().add(0, 0.5, 0);
        World world = shulker.getWorld();

        for (String key : dropsSection.getKeys(false)) {
            if ("extra-commands".equalsIgnoreCase(key)) {
                handleExtraCommands(dropsSection.getConfigurationSection(key), breaker);
                continue;
            }

            ConfigurationSection itemSec = dropsSection.getConfigurationSection(key);
            if (itemSec == null || !itemSec.getBoolean("enabled", false)) {
                continue;
            }

            double chance = itemSec.getDouble("chance", 0.0);
            if (ThreadLocalRandom.current().nextDouble(0.0, 100.0) > chance) {
                continue;
            }

            String matName = itemSec.getString("material", "GOLD_INGOT");
            Material material = Material.matchMaterial(matName.toUpperCase());
            if (material == null || material == Material.AIR) {
                continue;
            }

            int minAmt = Math.max(1, itemSec.getInt("min-amount", 1));
            int maxAmt = Math.max(minAmt, itemSec.getInt("max-amount", 1));
            int amount = ThreadLocalRandom.current().nextInt(minAmt, maxAmt + 1);

            ItemStack stack = new ItemStack(material, amount);
            ItemMeta meta = stack.getItemMeta();
            if (meta != null) {
                if (itemSec.isSet("name") && !itemSec.getString("name", "").isEmpty()) {
                    meta.displayName(ColorUtil.toComponent(itemSec.getString("name")));
                }
                List<String> rawLore = itemSec.getStringList("lore");
                if (!rawLore.isEmpty()) {
                    List<Component> loreComponents = new ArrayList<>();
                    for (String line : rawLore) {
                        loreComponents.add(ColorUtil.toComponent(line));
                    }
                    meta.lore(loreComponents);
                }
                stack.setItemMeta(meta);
            }

            deliverItem(breaker, world, dropLoc, stack, toInventory);
        }
    }

    private void deliverItem(Player breaker, World world, Location loc, ItemStack stack, boolean toInventory) {
        if (toInventory && breaker != null && breaker.isOnline()) {
            HashMap<Integer, ItemStack> leftover = breaker.getInventory().addItem(stack);
            for (ItemStack rem : leftover.values()) {
                world.dropItemNaturally(loc, rem);
            }
        } else {
            world.dropItemNaturally(loc, stack);
        }
    }

    private void handleExtraCommands(ConfigurationSection cmdSec, Player breaker) {
        if (cmdSec == null || !cmdSec.getBoolean("enabled", false) || breaker == null) {
            return;
        }
        double chance = cmdSec.getDouble("chance", 0.0);
        if (ThreadLocalRandom.current().nextDouble(0.0, 100.0) > chance) {
            return;
        }
        for (String rawCmd : cmdSec.getStringList("commands")) {
            String cmd = rawCmd.replace("%player%", breaker.getName());
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
        }
    }

    public int clearAllShulkers() {
        List<Shulker> list = getActiveShulkers();
        int count = list.size();
        for (Shulker shulker : list) {
            shulker.remove();
        }
        return count;
    }
}
