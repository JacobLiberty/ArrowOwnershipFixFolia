package me.okay;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.projectiles.ProjectileSource;

import me.okay.utils.ArrowUtils;
import me.okay.utils.PersistentDataType_UUID;

public class ArrowOwnerWatcher implements Listener {
    private NamespacedKey arrowOwnerKey;
    private Plugin plugin;

    public ArrowOwnerWatcher(Plugin plugin, NamespacedKey arrowOwnerKey) {
        this.plugin = plugin;
        this.arrowOwnerKey = arrowOwnerKey;
    }

    @EventHandler(ignoreCancelled = true)
    public void onArrowLaunch(ProjectileLaunchEvent event) {
        Entity entity = event.getEntity();
        // Only detect arrows
        if (!(entity instanceof AbstractArrow)) {
            return;
        }

        // Get owner of the arrow
        AbstractArrow arrow = (AbstractArrow) entity;
        ProjectileSource owner = arrow.getShooter();
        
        // Only process arrows shot by players
        if (!(owner instanceof Player)) {
            return;
        }

        Player player = (Player) owner;
        
        // Attach owner to the PersistentDataContainer
        arrow.getPersistentDataContainer().set(arrowOwnerKey, new PersistentDataType_UUID(), player.getUniqueId());
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntitiesLoadEvent(EntitiesLoadEvent event) {
        for (Entity entity : event.getEntities()) {
            if (entity instanceof AbstractArrow) {
                AbstractArrow arrow = (AbstractArrow) entity;
                ArrowUtils.setArrowOwner(arrowOwnerKey, arrow);
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerJoin(PlayerJoinEvent event) {
        // Note: We don't call setAllArrowOwners here because it requires Folia scheduler
        // which has compatibility issues. Instead, we rely on:
        // 1. EntitiesLoadEvent - handles arrows as chunks load
        // 2. onArrowLaunch - stores owner when arrows are shot
        // This is sufficient for the plugin's functionality
    }

}
