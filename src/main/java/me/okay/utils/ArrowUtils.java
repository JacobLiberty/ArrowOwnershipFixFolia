package me.okay.utils;

import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public class ArrowUtils {
    /**
     * Sets all arrow owners. This method is thread-safe for Folia servers.
     * @param plugin The plugin instance (required for scheduling)
     * @param arrowOwnerKey The namespaced key for arrow ownership
     */
    public static void setAllArrowOwners(Plugin plugin, NamespacedKey arrowOwnerKey) {
        // Use scheduler utility to ensure thread-safe execution on Folia
        SchedulerUtils.runTaskForEachWorld(plugin, world -> {
            // Process arrows in this world on the appropriate thread
            for (Entity entity : world.getEntitiesByClass(AbstractArrow.class)) {
                AbstractArrow arrow = (AbstractArrow) entity;
                setArrowOwner(arrowOwnerKey, arrow);
            }
        });
    }

    public static void setArrowOwner(NamespacedKey arrowOwnerKey, AbstractArrow arrow) {
        // If the arrow has an owner, skip it
        if (arrow.getShooter() != null) {
            return;
        }

        // Get the owner of the arrow from the PersistentDataContainer
        UUID ownerId = arrow.getPersistentDataContainer().get(arrowOwnerKey, new PersistentDataType_UUID());

        // If the arrow has no owner stored, skip it
        if (ownerId == null) {
            return;
        }

        // Check if the owner is online
        Player owner = Bukkit.getServer().getPlayer(ownerId);
        if (owner != null) {
            // Set the owner of the arrow
            arrow.setShooter(owner);
        }
    }
}
