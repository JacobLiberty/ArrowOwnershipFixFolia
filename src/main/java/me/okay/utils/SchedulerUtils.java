package me.okay.utils;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.function.Consumer;

/**
 * Utility class for cross-platform task scheduling that works with both
 * regular Spigot/Paper and Folia servers.
 */
public class SchedulerUtils {
    private static Boolean isFolia = null;
    private static Method globalRegionSchedulerRunMethod = null;
    private static Object globalRegionScheduler = null;

    /**
     * Checks if the server is running Folia.
     * @return true if Folia is detected, false otherwise
     */
    public static boolean isFolia() {
        if (isFolia == null) {
            try {
                // Check if Folia class exists
                Class<?> foliaClass = Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
                isFolia = foliaClass != null;
                System.out.println("[ArrowOwnershipFix] Folia class found: " + isFolia);
                
                if (isFolia) {
                    // Try to get GlobalRegionScheduler via Bukkit first (newer API)
                    try {
                        Method getGlobalMethod = Bukkit.class.getMethod("getGlobalRegionScheduler");
                        globalRegionScheduler = getGlobalMethod.invoke(null);
                        if (globalRegionScheduler != null) {
                            Class<?> schedulerClass = globalRegionScheduler.getClass();
                            try {
                                globalRegionSchedulerRunMethod = schedulerClass.getMethod("run", Plugin.class, Runnable.class);
                                System.out.println("[ArrowOwnershipFix] Using Bukkit.getGlobalRegionScheduler()");
                            } catch (NoSuchMethodException e) {
                                globalRegionSchedulerRunMethod = schedulerClass.getMethod("run", Plugin.class, Consumer.class);
                                System.out.println("[ArrowOwnershipFix] Using Bukkit.getGlobalRegionScheduler() with Consumer");
                            }
                        }
                    } catch (NoSuchMethodException e) {
                        // Fallback: use GlobalRegionScheduler class directly
                        try {
                            Class<?> globalRegionSchedulerClass = Class.forName("io.papermc.paper.threadedregions.scheduler.GlobalRegionScheduler");
                            Method getGlobalMethod = globalRegionSchedulerClass.getMethod("getGlobalRegionScheduler");
                            globalRegionScheduler = getGlobalMethod.invoke(null);
                            
                            if (globalRegionScheduler == null) {
                                System.err.println("[ArrowOwnershipFix] WARNING: GlobalRegionScheduler.getGlobalRegionScheduler() returned null!");
                                isFolia = false;
                                return false;
                            }
                            
                            Class<?> schedulerClass = globalRegionScheduler.getClass();
                            try {
                                globalRegionSchedulerRunMethod = schedulerClass.getMethod("run", Plugin.class, Runnable.class);
                                System.out.println("[ArrowOwnershipFix] Using GlobalRegionScheduler.getGlobalRegionScheduler()");
                            } catch (NoSuchMethodException e2) {
                                globalRegionSchedulerRunMethod = schedulerClass.getMethod("run", Plugin.class, Consumer.class);
                                System.out.println("[ArrowOwnershipFix] Using GlobalRegionScheduler.getGlobalRegionScheduler() with Consumer");
                            }
                        } catch (Exception e2) {
                            System.err.println("[ArrowOwnershipFix] ERROR: Failed to initialize Folia scheduler: " + e2.getMessage());
                            e2.printStackTrace();
                            isFolia = false;
                            globalRegionScheduler = null;
                            globalRegionSchedulerRunMethod = null;
                            return false;
                        }
                    }
                    
                    if (globalRegionScheduler == null || globalRegionSchedulerRunMethod == null) {
                        System.err.println("[ArrowOwnershipFix] ERROR: Folia detected but scheduler initialization failed!");
                        isFolia = false;
                        return false;
                    }
                    
                    System.out.println("[ArrowOwnershipFix] Successfully initialized Folia GlobalRegionScheduler");
                }
            } catch (ClassNotFoundException e) {
                // Not Folia
                isFolia = false;
                globalRegionScheduler = null;
                globalRegionSchedulerRunMethod = null;
            } catch (Exception e) {
                System.err.println("[ArrowOwnershipFix] ERROR: Exception checking for Folia: " + e.getMessage());
                e.printStackTrace();
                isFolia = false;
                globalRegionScheduler = null;
                globalRegionSchedulerRunMethod = null;
            }
        }
        return isFolia;
    }

    /**
     * Runs a task on the global region scheduler (Folia) or main thread (Spigot/Paper).
     * @param plugin The plugin instance
     * @param task The task to run
     */
    @SuppressWarnings("unchecked")
    public static void runTask(Plugin plugin, Runnable task) {
        if (isFolia()) {
            if (globalRegionScheduler == null || globalRegionSchedulerRunMethod == null) {
                plugin.getLogger().severe("Failed to initialize Folia scheduler! Plugin cannot run on Folia.");
                throw new IllegalStateException("Folia scheduler not initialized. This plugin requires Folia-compatible scheduling.");
            }
            
            try {
                // Check if the method takes Runnable or Consumer
                Class<?>[] paramTypes = globalRegionSchedulerRunMethod.getParameterTypes();
                if (paramTypes.length == 2 && Runnable.class.isAssignableFrom(paramTypes[1])) {
                    // Method takes Runnable
                    globalRegionSchedulerRunMethod.invoke(globalRegionScheduler, plugin, task);
                } else {
                    // Method takes Consumer
                    globalRegionSchedulerRunMethod.invoke(globalRegionScheduler, plugin, (Consumer<Object>) (o) -> task.run());
                }
            } catch (Exception e) {
                plugin.getLogger().severe("Failed to schedule task on Folia GlobalRegionScheduler: " + e.getMessage());
                e.printStackTrace();
                throw new RuntimeException("Cannot schedule task on Folia - scheduler initialization failed", e);
            }
        } else {
            Bukkit.getScheduler().runTask(plugin, task);
        }
    }

    /**
     * Runs a task for each world on the appropriate scheduler.
     * On Folia, uses the global region scheduler which can safely access entities across regions.
     * On Spigot/Paper, runs on main thread.
     * @param plugin The plugin instance
     * @param task The task to run for each world
     */
    @SuppressWarnings("unchecked")
    public static void runTaskForEachWorld(Plugin plugin, Consumer<World> task) {
        // Always try Folia scheduler first (since we know we're on Folia if folia-supported: true)
        // This avoids detection issues
        Runnable runnable = () -> {
            for (World world : Bukkit.getWorlds()) {
                task.accept(world);
            }
        };
        
        // Try method 1: Bukkit.getGlobalRegionScheduler() (newer API)
        try {
            Method getGlobalMethod = Bukkit.class.getMethod("getGlobalRegionScheduler");
            Object scheduler = getGlobalMethod.invoke(null);
            if (scheduler != null) {
                Class<?> schedulerClass = scheduler.getClass();
                Method runMethod = schedulerClass.getMethod("run", Plugin.class, Runnable.class);
                runMethod.invoke(scheduler, plugin, runnable);
                plugin.getLogger().info("Successfully scheduled task using Bukkit.getGlobalRegionScheduler()");
                return;
            }
        } catch (NoSuchMethodException e) {
            // Method doesn't exist, try next approach
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to use Bukkit.getGlobalRegionScheduler(), trying class method: " + e.getMessage());
        }
        
        // Try method 2: GlobalRegionScheduler.getGlobalRegionScheduler() (class method)
        try {
            Class<?> globalRegionSchedulerClass = Class.forName("io.papermc.paper.threadedregions.scheduler.GlobalRegionScheduler");
            Method getGlobalMethod = globalRegionSchedulerClass.getMethod("getGlobalRegionScheduler");
            Object scheduler = getGlobalMethod.invoke(null);
            if (scheduler != null) {
                Class<?> schedulerClass = scheduler.getClass();
                // Try Runnable first
                try {
                    Method runMethod = schedulerClass.getMethod("run", Plugin.class, Runnable.class);
                    runMethod.invoke(scheduler, plugin, runnable);
                    plugin.getLogger().info("Successfully scheduled task using GlobalRegionScheduler.getGlobalRegionScheduler()");
                    return;
                } catch (NoSuchMethodException e) {
                    // Try Consumer
                    Method runMethod = schedulerClass.getMethod("run", Plugin.class, Consumer.class);
                    runMethod.invoke(scheduler, plugin, (Consumer<Object>) (o) -> runnable.run());
                    plugin.getLogger().info("Successfully scheduled task using GlobalRegionScheduler with Consumer");
                    return;
                }
            }
        } catch (ClassNotFoundException e) {
            // Not Folia, fall through to Bukkit scheduler
            plugin.getLogger().info("Folia scheduler not available, using Bukkit scheduler");
        } catch (NoSuchMethodException e) {
            plugin.getLogger().warning("Folia scheduler method not found: " + e.getMessage());
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to use Folia scheduler: " + e.getMessage());
            e.printStackTrace();
        }
        
        // Fallback to Bukkit scheduler (for non-Folia servers)
        plugin.getLogger().info("Using Bukkit scheduler (fallback)");
        try {
            Bukkit.getScheduler().runTask(plugin, () -> {
                for (World world : Bukkit.getWorlds()) {
                    task.accept(world);
                }
            });
        } catch (UnsupportedOperationException e) {
            // This means we're on Folia but Folia scheduler failed
            plugin.getLogger().severe("CRITICAL: Cannot use Bukkit scheduler on Folia and Folia scheduler failed!");
            plugin.getLogger().severe("Error: " + e.getMessage());
            throw new RuntimeException("Cannot schedule task - both Folia and Bukkit schedulers failed", e);
        }
    }
}

