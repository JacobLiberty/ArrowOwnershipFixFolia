# Testing Guide for ArrowOwnershipFix

This guide will help you test the plugin on both regular Spigot/Paper and Folia servers.

## Prerequisites

- Java 17 or higher
- Maven (for building)
- A test Minecraft server (Spigot/Paper or Folia)

## Building the Plugin

1. **Build the JAR file:**
   ```bash
   mvn clean package
   ```

2. **The compiled JAR will be in:**
   ```
   target/arrow-ownership-fix-1.0.jar
   ```

## Testing on Regular Spigot/Paper Server

1. **Download a test server:**
   - Download Spigot or Paper 1.21.6 from their respective sites
   - Create a test server directory

2. **Install the plugin:**
   - Copy `target/arrow-ownership-fix-1.0.jar` to the server's `plugins/` folder

3. **Start the server:**
   ```bash
   java -jar spigot-1.21.6.jar
   # or
   java -jar paper-1.21.6.jar
   ```

4. **Test the functionality:**
   - Join the server
   - Shoot some arrows
   - Log out and log back in
   - Check that arrows still have their ownership (arrows should track your look direction if used in technical builds)

## Testing on Folia Server

1. **Download Folia:**
   - Download Folia 1.21.6 from [PaperMC's Folia releases](https://papermc.io/downloads/folia)
   - Create a separate test server directory for Folia

2. **Install the plugin:**
   - Copy `target/arrow-ownership-fix-1.0.jar` to the Folia server's `plugins/` folder

3. **Start the Folia server:**
   ```bash
   java -jar folia-1.21.6.jar
   ```

4. **Verify Folia detection:**
   - Check the server logs for any errors
   - The plugin should automatically detect Folia and use the GlobalRegionScheduler
   - No errors should appear related to threading or scheduling

5. **Test the functionality:**
   - Join the server
   - Shoot arrows in different regions (move around the world)
   - Log out and log back in
   - Verify arrows maintain ownership across different regions
   - Test with multiple players shooting arrows simultaneously

## Testing Checklist

### Basic Functionality
- [ ] Plugin loads without errors on Spigot/Paper
- [ ] Plugin loads without errors on Folia
- [ ] Arrows store owner UUID when shot
- [ ] Arrow ownership persists after player logout
- [ ] Arrow ownership restores when player rejoins
- [ ] Arrow ownership restores when chunks/entities load

### Folia-Specific Testing
- [ ] No thread-related errors in console
- [ ] Arrows work correctly across different regions
- [ ] Multiple players can shoot arrows simultaneously without issues
- [ ] Server performance is not degraded
- [ ] No "async" or "thread" warnings in logs

## Debugging

If you encounter issues:

1. **Check server logs** for:
   - Thread-related errors
   - Scheduler errors
   - Any exceptions from the plugin

2. **Enable debug logging** (if needed):
   - The plugin uses reflection to detect Folia
   - Check that `SchedulerUtils.isFolia()` returns `true` on Folia servers

3. **Verify the JAR:**
   - Ensure all classes are compiled correctly
   - Check that `SchedulerUtils.class` is in the JAR

## Quick Test Script

You can create a simple test by:

1. Starting a server with the plugin
2. Using these commands in-game:
   ```
   /give @s bow
   /give @s arrow 64
   ```
3. Shoot arrows and verify they maintain ownership

## Notes

- The plugin automatically detects Folia at runtime
- No configuration changes are needed between Spigot/Paper and Folia
- The same JAR works on both server types

