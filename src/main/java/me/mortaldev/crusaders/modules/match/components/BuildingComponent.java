package me.mortaldev.crusaders.modules.match.components;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.components.BuildingComponentConfig;
import me.mortaldev.crusaders.modules.match.core.AbstractMatchComponent;
import me.mortaldev.crusaders.modules.match.core.MatchContext;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/**
 * Generic building component. Manages block placement rules, whitelists, protected zones, and
 * placed block tracking.
 *
 * @param <T> The team enum type
 * @param <C> The match context type
 */
public class BuildingComponent<T extends Enum<T>, C extends MatchContext>
    extends AbstractMatchComponent<C> {

  private final BuildingComponentConfig config;
  private final Set<Material> allowedBlocks = ConcurrentHashMap.newKeySet();

  private final Set<Location> placedBlocks = ConcurrentHashMap.newKeySet();
  private final Map<Location, UUID> blockOwners = new ConcurrentHashMap<>();
  private final Map<Location, T> blockTeams = new ConcurrentHashMap<>();
  private final Map<UUID, T> playerTeams = new ConcurrentHashMap<>();
  private final Set<Location> protectedBlocks = ConcurrentHashMap.newKeySet();

  private BlockPlaceCallback<T> placeCallback;
  private BlockBreakCallback<T> breakCallback;

  public BuildingComponent(Class<T> teamClass, BuildingComponentConfig config) {
    this.config = config;
  }

  @Override
  public String getComponentId() {
    return "building";
  }

  @Override
  public void initialize(C context) {
    // Nothing to initialize
  }

  @Override
  public void start(C context) {
    // Nothing to do on start
  }

  @Override
  public void end(C context) {
    // Remove all placed blocks
    removeAllPlacedBlocks();
  }

  @Override
  public void cleanup(C context) {
    placedBlocks.clear();
    blockOwners.clear();
    blockTeams.clear();
    playerTeams.clear();
    protectedBlocks.clear();
  }

  // ========== Block Placement API ==========

  /**
   * Checks if a player can place a block at a location.
   *
   * @param player The player attempting to place
   * @param block The block being placed
   * @return true if placement is allowed
   */
  public boolean canPlaceBlock(Player player, Block block) {
    // Check material whitelist
    if (!allowedBlocks.isEmpty() && !allowedBlocks.contains(block.getType())) {
      return false;
    }

    // Check height limits
    int y = block.getY();
    if (y > config.getMaxHeight() || y < config.getMinHeight()) {
      return false;
    }

    // Check protected zones (compare block coordinates, not exact location)
    return !isProtected(block.getLocation());
  }

  /**
   * Registers a placed block by a player.
   *
   * @param player The player who placed the block
   * @param block The block that was placed
   */
  public void registerPlacedBlock(Player player, Block block) {
    Location loc = block.getLocation();
    UUID uuid = player.getUniqueId();
    T team = playerTeams.get(uuid);

    placedBlocks.add(loc);
    blockOwners.put(loc, uuid);

    if (team != null) {
      blockTeams.put(loc, team);
    }

    // Notify place callback
    if (placeCallback != null) {
      placeCallback.onBlockPlace(player, block, team);
    }

    Main.debugLog(
        "BuildingComponent: Registered block at "
            + formatLocation(loc)
            + " by "
            + player.getName()
            + " (Team: "
            + (team != null ? team.toString() : "none")
            + ") - Total placed: "
            + placedBlocks.size());
  }

  /**
   * Checks if a player can break a block.
   *
   * @param player The player attempting to break
   * @param block The block being broken
   * @return true if breaking is allowed
   */
  public boolean canBreakBlock(Player player, Block block) {
    Location loc = block.getLocation();

    // Check if block is protected
    if (protectedBlocks.contains(loc)) {
      return false;
    }

    // Check if block was placed by a player
    if (!placedBlocks.contains(loc)) {
      return false; // Can't break naturally generated blocks
    }

    // Check team protection
    if (config.isProtectTeamBlocks()) {
      T playerTeam = playerTeams.get(player.getUniqueId());
      T blockTeam = blockTeams.get(loc);

      // Can only break own team's blocks or unassigned blocks
      if (blockTeam != null && playerTeam != blockTeam) {
        return false;
      }
    }

    return true;
  }

  /**
   * Unregisters a broken block.
   *
   * @param player The player who broke the block
   * @param block The block that was broken
   */
  public void unregisterBrokenBlock(Player player, Block block) {
    Location loc = block.getLocation();
    T team = playerTeams.get(player.getUniqueId());

    placedBlocks.remove(loc);
    blockOwners.remove(loc);
    blockTeams.remove(loc);

    // Notify break callback
    if (breakCallback != null) {
      breakCallback.onBlockBreak(player, block, team);
    }

    Main.debugLog(
        "Player " + player.getName() + " broke " + block.getType() + " at " + formatLocation(loc));
  }

  /** Removes all blocks placed during the match. */
  public void removeAllPlacedBlocks() {
    int count = 0;
    for (Location loc : placedBlocks) {
      Block block = loc.getBlock();
      if (block.getType() != Material.AIR) {
        block.setType(Material.AIR);
        count++;
      }
    }

    placedBlocks.clear();
    blockOwners.clear();
    blockTeams.clear();

    Main.debugLog("Removed " + count + " placed blocks");
  }

  // ========== Protection API ==========

  /**
   * Marks a location as protected (cannot be built on).
   *
   * @param location The location to protect
   */
  public void addProtectedBlock(Location location) {
    protectedBlocks.add(location);
  }

  /**
   * Removes protection from a location.
   *
   * @param location The location to unprotect
   */
  public void removeProtectedBlock(Location location) {
    protectedBlocks.remove(location);
  }

  /**
   * Marks multiple locations as protected.
   *
   * @param locations The locations to protect
   */
  public void addProtectedBlocks(Collection<Location> locations) {
    protectedBlocks.addAll(locations);
  }

  /**
   * Protects a cylindrical area at a location.
   *
   * @param center The center location (base level)
   * @param radius The horizontal radius in blocks (e.g., 1.5 blocks)
   * @param height The vertical height in blocks (e.g., 2.0 blocks)
   */
  public void protectArea(Location center, double radius, double height) {
    if (center == null || center.getWorld() == null) {
      return;
    }

    int centerX = center.getBlockX();
    int centerY = center.getBlockY();
    int centerZ = center.getBlockZ();

    // Calculate block range based on radius (round up to cover full area)
    int radiusBlocks = (int) Math.ceil(radius);

    // Iterate through all blocks within the radius
    for (int x = -radiusBlocks; x <= radiusBlocks; x++) {
      for (int z = -radiusBlocks; z <= radiusBlocks; z++) {
        // Check if this block is within the circular radius
        double distance = Math.sqrt(x * x + z * z);
        if (distance <= radius) {
          // Protect all blocks vertically within height
          for (int y = 0; y < Math.ceil(height); y++) {
            Location loc = new Location(center.getWorld(), centerX + x, centerY + y, centerZ + z);
            protectedBlocks.add(loc);
          }
        }
      }
    }
  }

  /**
   * Protects a 3x3 horizontal area at a location with adjustable height.
   *
   * @param center The center location (base level)
   * @param height Number of blocks tall to protect (1 = single layer, 2 = two layers, etc.)
   * @deprecated Use {@link #protectArea(Location, double, double)} instead
   */
  @Deprecated
  public void protect3x3Area(Location center, int height) {
    protectArea(center, 1.5, height);
  }

  /**
   * Protects a 3x3 horizontal area at a location (single layer).
   *
   * @param center The center location
   * @deprecated Use {@link #protectArea(Location, double, double)} instead
   */
  @Deprecated
  public void protect3x3Area(Location center) {
    protectArea(center, 1.5, 1);
  }

  /**
   * Protects a vertical cylinder (2 blocks tall) at a location.
   *
   * @param center The center location (base)
   * @deprecated Use {@link #protectArea(Location, double, double)} instead
   */
  @Deprecated
  public void protect2BlockHeight(Location center) {
    protectArea(center, 0.5, 2);
  }

  /**
   * Checks if a location is protected. Compares block coordinates (X, Y, Z) and world, not exact
   * floating point coordinates.
   *
   * @param location The location to check
   * @return true if protected
   */
  public boolean isProtected(Location location) {
    if (location == null || location.getWorld() == null) {
      return false;
    }

    // Check if any protected location matches this block position
    int blockX = location.getBlockX();
    int blockY = location.getBlockY();
    int blockZ = location.getBlockZ();

    for (Location protectedLoc : protectedBlocks) {
      if (protectedLoc.getWorld().equals(location.getWorld())
          && protectedLoc.getBlockX() == blockX
          && protectedLoc.getBlockY() == blockY
          && protectedLoc.getBlockZ() == blockZ) {
        return true;
      }
    }

    return false;
  }

  // ========== Team API ==========

  /**
   * Sets the team for a player (required for team block protection).
   *
   * @param player The player
   * @param team The team
   */
  public void setPlayerTeam(Player player, T team) {
    playerTeams.put(player.getUniqueId(), team);
  }

  /**
   * Gets the team that placed a block.
   *
   * @param block The block
   * @return The team, or null if not placed by a team
   */
  public T getBlockTeam(Block block) {
    return blockTeams.get(block.getLocation());
  }

  /**
   * Gets the player who placed a block.
   *
   * @param block The block
   * @return The player UUID, or null if not placed
   */
  public UUID getBlockOwner(Block block) {
    return blockOwners.get(block.getLocation());
  }

  // ========== Whitelist API ==========

  /**
   * Adds a material to the allowed blocks list.
   *
   * @param material The material to allow
   */
  public void addAllowedBlock(Material material) {
    allowedBlocks.add(material);
  }

  /**
   * Removes a material from the allowed blocks list.
   *
   * @param material The material to disallow
   */
  public void removeAllowedBlock(Material material) {
    allowedBlocks.remove(material);
  }

  /**
   * Checks if a material is allowed to be placed.
   *
   * @param material The material
   * @return true if allowed
   */
  public boolean isAllowedBlock(Material material) {
    return allowedBlocks.contains(material);
  }

  /**
   * Gets all allowed block materials.
   *
   * @return Set of allowed materials
   */
  public Set<Material> getAllowedBlocks() {
    return new HashSet<>(allowedBlocks);
  }

  // ========== Query API ==========

  /**
   * Checks if a block was placed by a player during the match.
   *
   * @param block The block
   * @return true if placed by a player
   */
  public boolean isPlacedBlock(Block block) {
    boolean isPlaced = placedBlocks.contains(block.getLocation());
    Main.debugLog(
        "BuildingComponent: Checking if block at "
            + formatLocation(block.getLocation())
            + " is placed: "
            + isPlaced
            + " (Total placed blocks: "
            + placedBlocks.size()
            + ")");
    return isPlaced;
  }

  /**
   * Gets all placed block locations.
   *
   * @return Set of placed block locations
   */
  public Set<Location> getPlacedBlocks() {
    return new HashSet<>(placedBlocks);
  }

  /**
   * Gets the count of placed blocks.
   *
   * @return Number of blocks placed
   */
  public int getPlacedBlockCount() {
    return placedBlocks.size();
  }

  // ========== Callbacks ==========

  /**
   * Sets the callback for when a block is placed.
   *
   * @param callback The callback
   */
  public void setPlaceCallback(BlockPlaceCallback<T> callback) {
    this.placeCallback = callback;
  }

  /**
   * Sets the callback for when a block is broken.
   *
   * @param callback The callback
   */
  public void setBreakCallback(BlockBreakCallback<T> callback) {
    this.breakCallback = callback;
  }

  // ========== Callback Interfaces ==========

  /** Callback for when a block is placed. */
  @FunctionalInterface
  public interface BlockPlaceCallback<T> {
    void onBlockPlace(Player player, Block block, T team);
  }

  /** Callback for when a block is broken. */
  @FunctionalInterface
  public interface BlockBreakCallback<T> {
    void onBlockBreak(Player player, Block block, T team);
  }

  // ========== Helper Methods ==========

  private String formatLocation(Location loc) {
    return String.format("(%d, %d, %d)", (int) loc.getX(), (int) loc.getY(), (int) loc.getZ());
  }
}
