package me.okay;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import me.okay.utils.ArrowUtils;

public class ArrowOwnershipFix extends JavaPlugin {
    private static NamespacedKey arrowOwnerKey;
    
    @Override
    public void onEnable() {
        // Initialize the arrow owner key
        arrowOwnerKey = new NamespacedKey(this, "owner");

        // Set up listener
        PluginManager pm = getServer().getPluginManager();
        pm.registerEvents(new ArrowOwnerWatcher(this, arrowOwnerKey), this);

        // Note: We don't call setAllArrowOwners on startup because:
        // 1. There are likely no arrows yet when the server starts
        // 2. The EntitiesLoadEvent will handle arrows as chunks load
        // 3. The PlayerJoinEvent will handle existing arrows when players join
        // This avoids Folia scheduler issues during plugin initialization
    }

    @Override
    public void onDisable() {
    }
}