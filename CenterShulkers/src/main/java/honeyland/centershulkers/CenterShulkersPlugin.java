package gg.honeyland.centershulkers;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public final class CenterShulkersPlugin extends JavaPlugin {

    private NamespacedKey shulkerKey;
    private NamespacedKey durabilityKey;
    private NamespacedKey maxDurabilityKey;

    private ShulkerManager shulkerManager;
    private ShulkersGuiManager guiManager;
    private BukkitTask spawnTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        clampShulkerLimitsInConfig();

        this.shulkerKey = new NamespacedKey(this, "center_shulker");
        this.durabilityKey = new NamespacedKey(this, "durability");
        this.maxDurabilityKey = new NamespacedKey(this, "max_durability");

        this.shulkerManager = new ShulkerManager(this);
        this.guiManager = new ShulkersGuiManager(this, shulkerManager);

        getServer().getPluginManager().registerEvents(new ShulkerListener(this, shulkerManager), this);
        getServer().getPluginManager().registerEvents(guiManager, this);

        CenterShulkersCommand commandExecutor = new CenterShulkersCommand(this, shulkerManager, guiManager);
        if (getCommand("centershulkers") != null) {
            getCommand("centershulkers").setExecutor(commandExecutor);
            getCommand("centershulkers").setTabCompleter(commandExecutor);
        }

        restartSpawnTask();
        getLogger().info("CenterShulkers v1.1.0 включен!");
    }

    @Override
    public void onDisable() {
        if (spawnTask != null) {
            spawnTask.cancel();
            spawnTask = null;
        }
    }

    public void clampShulkerLimitsInConfig() {
        int minS = Math.max(5, Math.min(20, getConfig().getInt("settings.min-shulkers", 5)));
        int maxS = Math.max(minS, Math.min(20, getConfig().getInt("settings.max-shulkers", 20)));
        getConfig().set("settings.min-shulkers", minS);
        getConfig().set("settings.max-shulkers", maxS);
        saveConfig();
    }

    public void restartSpawnTask() {
        if (spawnTask != null) {
            spawnTask.cancel();
            spawnTask = null;
        }
        long intervalTicks = Math.max(1L, getConfig().getLong("settings.spawn-interval-seconds", 15L)) * 20L;
        spawnTask = Bukkit.getScheduler().runTaskTimer(this, () -> shulkerManager.spawnBatchIfNeeded(), intervalTicks, intervalTicks);
    }

    public NamespacedKey getShulkerKey() {
        return shulkerKey;
    }

    public NamespacedKey getDurabilityKey() {
        return durabilityKey;
    }

    public NamespacedKey getMaxDurabilityKey() {
        return maxDurabilityKey;
    }
}