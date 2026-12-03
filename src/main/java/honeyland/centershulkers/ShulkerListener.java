package gg.honeyland.centershulkers;

import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.entity.Shulker;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class ShulkerListener implements Listener {

    private final CenterShulkersPlugin plugin;
    private final ShulkerManager manager;

    public ShulkerListener(CenterShulkersPlugin plugin, ShulkerManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    private BlockData getShulkerParticleData(Shulker shulker) {
        DyeColor color = shulker.getColor();
        if (color == null) {
            return Material.SHULKER_BOX.createBlockData();
        }
        Material boxMaterial = Material.matchMaterial(color.name() + "_SHULKER_BOX");
        return (boxMaterial != null ? boxMaterial : Material.SHULKER_BOX).createBlockData();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onShulkerHit(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Shulker shulker)) {
            return;
        }
        if (!manager.isCenterShulker(shulker)) {
            return;
        }

        event.setDamage(0.0);
        Player attacker = event.getDamager() instanceof Player p ? p : null;

        PersistentDataContainer pdc = shulker.getPersistentDataContainer();
        int currentDur = pdc.getOrDefault(plugin.getDurabilityKey(), PersistentDataType.INTEGER, 20);
        int maxDur = pdc.getOrDefault(plugin.getMaxDurabilityKey(), PersistentDataType.INTEGER, currentDur);

        currentDur -= 1;

        shulker.getWorld().spawnParticle(
                Particle.BLOCK,
                shulker.getLocation().add(0, 0.5, 0),
                8,
                0.25,
                0.25,
                0.25,
                getShulkerParticleData(shulker)
        );
        shulker.getWorld().playSound(shulker.getLocation(), Sound.BLOCK_SHULKER_BOX_CLOSE, 0.8f, 1.2f);

        if (currentDur <= 0) {
            event.setCancelled(true);
            shulker.getWorld().playSound(shulker.getLocation(), Sound.ENTITY_SHULKER_DEATH, 1.0f, 1.0f);
            shulker.getWorld().spawnParticle(Particle.EXPLOSION, shulker.getLocation().add(0, 0.5, 0), 1);

            manager.giveConfiguredDrops(shulker, attacker);
            shulker.remove();

            if (attacker != null) {
                String prefix = plugin.getConfig().getString("messages.prefix", "");
                String msg = plugin.getConfig().getString("messages.break-message", "&aШалкер разрушен!");
                attacker.sendMessage(ColorUtil.toComponent(prefix + msg));
            }
        } else {
            pdc.set(plugin.getDurabilityKey(), PersistentDataType.INTEGER, currentDur);
            manager.updateName(shulker, currentDur, maxDur);

            if (attacker != null) {
                String actionRaw = plugin.getConfig().getString(
                        "messages.hit-actionbar",
                        "&#FF7000Шалкер &7| &fПрочность: &#FFD000%durability%&7/&#FF7000%max%"
                );
                String formatted = actionRaw
                        .replace("%durability%", String.valueOf(currentDur))
                        .replace("%max%", String.valueOf(maxDur));
                attacker.sendActionBar(ColorUtil.toComponent(formatted));
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onOtherDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Shulker shulker)) {
            return;
        }
        if (!manager.isCenterShulker(shulker)) {
            return;
        }
        if (event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK
                && event.getCause() != EntityDamageEvent.DamageCause.ENTITY_SWEEP_ATTACK) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onShulkerDeath(EntityDeathEvent event) {
        if (manager.isCenterShulker(event.getEntity())) {
            event.getDrops().clear();
            event.setDroppedExp(0);
        }
    }
}
