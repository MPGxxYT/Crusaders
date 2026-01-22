package me.mortaldev.crusaders.modules.classes.abilities;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.wrappers.AbilitiesWrapper;
import me.mortaldev.crusaders.modules.classes.LoadoutItem;
import me.mortaldev.crusaders.modules.classes.trait.Ability;
import me.mortaldev.crusaders.modules.classes.trait.Listen;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.MatchListener;
import me.mortaldev.crusaders.modules.match.core.Match;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageAbortEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class Garrison extends Ability implements Listen {

  private final List<WallInstance> activeWalls = new ArrayList<>();

  private static class Singleton {
    private static final Garrison INSTANCE = new Garrison();
  }

  public static Garrison getInstance() {
    return Singleton.INSTANCE;
  }

  private Garrison() {}

  @Override
  public void execute(PlayerInteractEvent event) {}

  @Override
  public void apply(Lobby lobby, Player player) {}

  @Override
  public void remove(Lobby lobby, Player player) {
    // Remove any walls owned by this player
    activeWalls.removeIf(wall -> wall.getOwner().equals(player) && !wall.isDestroyed());
  }

  @EventHandler
  public void onBlockPlace(BlockPlaceEvent event) {
    if (event.isCancelled()) {
      return;
    }
    ItemStack itemInHand = event.getItemInHand();
    if (!itemInHand.isSimilar(getLoadoutItem().getAdjustedStack())) {
      return;
    }

    Player player = event.getPlayer();
    Location blockLocation = event.getBlock().getLocation();

    // Get player's lobby
    Lobby lobby = Main.getInstance().getServices().lobbyManager().getLobbyByPlayer(player);
    if (lobby == null || lobby.getMatch() == null) {
      return;
    }

    // Cancel the default block place
    event.setCancelled(true);
    EquipmentSlot eventHand = event.getHand();
    int itemAmount = itemInHand.getAmount();
    if (itemAmount > 1) {
      ItemStack clone = itemInHand.clone();
      clone.setAmount(itemAmount - 1);
      player.getInventory().setItem(eventHand, clone);
    } else {
      player.getInventory().setItem(eventHand, ItemStack.of(Material.AIR));
    }

    // Create wall instance
    BlockFace direction = getSimplifiedBlockFace(player.getYaw());
    WallInstance wall = new WallInstance(blockLocation, direction, player);

    // Spawn wall with animation
    spawnWallWithAnimation(wall, blockLocation, direction, player, lobby.getMatch());
  }

  private void spawnWallWithAnimation(
      WallInstance wall, Location center, BlockFace direction, Player player, Match<?> match) {
    int width = AbilitiesWrapper.Garrison.wallWidth();
    int height = AbilitiesWrapper.Garrison.wallHeight();
    int animationTicks = AbilitiesWrapper.Garrison.spawnAnimationTicks();

    // Calculate all wall block positions first
    List<WallBlockData> wallBlocksData = new ArrayList<>();
    int halfWidth = width / 2;

    for (int h = 0; h < height; h++) {
      for (int w = -halfWidth; w <= halfWidth; w++) {
        Location blockLocation = getWallBlockLocation(center.clone(), direction, w, h);
        Block block = blockLocation.getBlock();

        // Always include center block (w=0, h=0), or if block is air or replaceable decoration
        boolean isCenterBlock = (w == 0 && h == 0);
        boolean canPlace =
            block.getType() == Material.AIR
                || MatchListener.DESTRUCTIBLE_DECORATION.contains(block.getType())
                || isCenterBlock;

        if (canPlace && match.handleBlockPlace(player, block)) {
          // Determine material (outer edges are logs, inner are planks)
          boolean isEdge = (w == -halfWidth || w == halfWidth);
          Material material = isEdge ? Material.OAK_LOG : Material.OAK_PLANKS;

          wallBlocksData.add(new WallBlockData(block, material, h));
        }
      }
    }

    if (wallBlocksData.isEmpty()) {
      return;
    }

    // Sort by height for bottom-up animation
    wallBlocksData.sort(Comparator.comparingInt(data -> data.height));

    // Calculate blocks per tick for the animation
    int blocksPerTick = Math.max(1, wallBlocksData.size() / animationTicks);

    new BukkitRunnable() {
      int currentIndex = 0;

      @Override
      public void run() {
        if (currentIndex >= wallBlocksData.size()) {
          // Animation complete - start expiration timer
          wall.startExpirationTimer();
          activeWalls.add(wall);
          cancel();
          return;
        }

        int endIndex = Math.min(currentIndex + blocksPerTick, wallBlocksData.size());
        for (int i = currentIndex; i < endIndex; i++) {
          WallBlockData data = wallBlocksData.get(i);
          Block block = data.block;
          Location loc = block.getLocation().add(0.5, 0.5, 0.5);

          // Spawn particles
          block
              .getWorld()
              .spawnParticle(
                  Particle.BLOCK,
                  loc,
                  15,
                  0.3,
                  0.3,
                  0.3,
                  0.1,
                  Material.OAK_PLANKS.createBlockData());
          block.getWorld().spawnParticle(Particle.CLOUD, loc, 5, 0.2, 0.2, 0.2, 0.05);

          // Play sound
          block.getWorld().playSound(loc, Sound.BLOCK_WOOD_PLACE, 0.6f, 1.2f);

          // Place block and register with match
          block.setType(data.material);
          match.handleBlockPlace(player, block);
          wall.addBlock(block);
        }

        currentIndex = endIndex;
      }
    }.runTaskTimer(Main.getPlugin(Main.class), 0, 1);
  }

  @EventHandler(priority = EventPriority.HIGH)
  public void onBlockDamage(BlockDamageEvent event) {
    Block block = event.getBlock();
    Player player = event.getPlayer();

    // Find if this block belongs to any wall
    WallInstance wall = findWallByBlock(block);
    if (wall != null && !wall.isDestroyed()) {
      event.setCancelled(true);
      wall.startBreaking(block, player);
    }
  }

  @EventHandler(priority = EventPriority.HIGH)
  public void onBlockDamageAbort(BlockDamageAbortEvent event) {
    Block block = event.getBlock();
    Player player = event.getPlayer();

    // Find if this block belongs to any wall
    WallInstance wall = findWallByBlock(block);
    if (wall != null && !wall.isDestroyed()) {
      wall.stopBreaking(block, player);
    }
  }

  @EventHandler(priority = EventPriority.HIGH)
  public void onBlockBreak(BlockBreakEvent event) {
    Block block = event.getBlock();

    // Find if this block belongs to any wall
    WallInstance wall = findWallByBlock(block);
    if (wall != null && !wall.isDestroyed()) {
      event.setCancelled(true);
    }
  }

  @EventHandler(priority = EventPriority.HIGH)
  public void onEntityExplode(EntityExplodeEvent event) {
    if (event.isCancelled()) {
      return;
    }

    // Process all blocks in the explosion
    Iterator<Block> blockIterator = event.blockList().iterator();
    while (blockIterator.hasNext()) {
      Block block = blockIterator.next();
      WallInstance wall = findWallByBlock(block);

      if (wall != null && !wall.isDestroyed()) {
        // Allow the explosion to destroy this wall block
        // Notify the wall that a block was broken
        wall.onBlockBroken(block);

        // The block will be destroyed by the explosion naturally
        // (don't remove from blockList - let explosion handle it)
      }
    }
  }

  @EventHandler(priority = EventPriority.HIGH)
  public void onBlockExplode(BlockExplodeEvent event) {
    if (event.isCancelled()) {
      return;
    }

    // Process all blocks in the explosion
    Iterator<Block> blockIterator = event.blockList().iterator();
    while (blockIterator.hasNext()) {
      Block block = blockIterator.next();
      WallInstance wall = findWallByBlock(block);

      if (wall != null && !wall.isDestroyed()) {
        // Allow the explosion to destroy this wall block
        // Notify the wall that a block was broken
        wall.onBlockBroken(block);

        // The block will be destroyed by the explosion naturally
        // (don't remove from blockList - let explosion handle it)
      }
    }
  }

  private WallInstance findWallByBlock(Block block) {
    for (WallInstance wall : activeWalls) {
      if (wall.containsBlock(block)) {
        return wall;
      }
    }
    return null;
  }

  public void removeWall(WallInstance wall) {
    activeWalls.remove(wall);
  }

  /**
   * Converts yaw to simplified 8-directional BlockFace (45-degree increments). N, NE, E, SE, S, SW,
   * W, NW
   */
  private BlockFace getSimplifiedBlockFace(float yaw) {
    yaw = yaw % 360;
    if (yaw < 0) yaw += 360;

    // Round to nearest 45 degrees
    if (yaw >= 337.5 || yaw < 22.5) return BlockFace.SOUTH; // 0°
    else if (yaw < 67.5) return BlockFace.SOUTH_WEST; // 45°
    else if (yaw < 112.5) return BlockFace.WEST; // 90°
    else if (yaw < 157.5) return BlockFace.NORTH_WEST; // 135°
    else if (yaw < 202.5) return BlockFace.NORTH; // 180°
    else if (yaw < 247.5) return BlockFace.NORTH_EAST; // 225°
    else if (yaw < 292.5) return BlockFace.EAST; // 270°
    else return BlockFace.SOUTH_EAST; // 315°
  }

  /**
   * Gets the location for a wall block based on direction and offset.
   *
   * @param center The center bottom location
   * @param direction The direction the wall is facing
   * @param widthOffset Offset along the wall
   * @param heightOffset Height above the base
   * @return Location for the block
   */
  private Location getWallBlockLocation(
      Location center, BlockFace direction, int widthOffset, int heightOffset) {
    Location loc = center.clone();

    // Add height
    loc.add(0, heightOffset, 0);

    // Add width offset perpendicular to direction
    switch (direction) {
      case NORTH: // Facing North - wall runs East-West
      case SOUTH: // Facing South - wall runs East-West
        loc.add(widthOffset, 0, 0);
        break;
      case EAST: // Facing East - wall runs North-South
      case WEST: // Facing West - wall runs North-South
        loc.add(0, 0, widthOffset);
        break;
      case NORTH_EAST: // Facing NE - wall runs NW-SE (perpendicular)
        loc.add(-widthOffset, 0, -widthOffset);
        break;
      case NORTH_WEST: // Facing NW - wall runs NE-SW (perpendicular)
        loc.add(widthOffset, 0, -widthOffset);
        break;
      case SOUTH_EAST: // Facing SE - wall runs NE-SW (perpendicular)
        loc.add(-widthOffset, 0, widthOffset);
        break;
      case SOUTH_WEST: // Facing SW - wall runs NW-SE (perpendicular)
        loc.add(widthOffset, 0, widthOffset);
        break;
    }

    return loc;
  }

  @Override
  public LoadoutItem getLoadoutItem() {
    ItemStack stack =
        ItemStackHelper.builder(Material.BRICKS)
            .name(
                "&#903925&lG&#97422E&la&#9F4C36&lr&#A6553F&lr&#AE5E47&li&#B56750&ls&#BD7158&lo&#C47A61&ln")
            .addLore(
                "&7 - Deploys a "
                    + AbilitiesWrapper.Garrison.wallWidth()
                    + " wide x "
                    + AbilitiesWrapper.Garrison.wallHeight()
                    + " tall wall.")
            .addLore("&7 - Wall lasts " + AbilitiesWrapper.Garrison.duration() + " seconds.")
            .addLore("&7 - Harder to break, better tools work faster.")
            .build();
    stack.setAmount(AbilitiesWrapper.Garrison.amount());
    return new LoadoutItem(stack);
  }

  @Override
  public String getDefaultName() {
    return "Garrison";
  }

  @Override
  public String getDefaultDescription() {
    return "Deploys a reinforced "
        + AbilitiesWrapper.Garrison.wallWidth()
        + " x "
        + AbilitiesWrapper.Garrison.wallHeight()
        + " wall that lasts "
        + AbilitiesWrapper.Garrison.duration()
        + " seconds.";
  }

  /** Helper class to store wall block data during animation */
  private record WallBlockData(Block block, Material material, int height) {}
}
