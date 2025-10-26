package me.mortaldev.crusaders.modules.match.ctf;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.MainConfig;
import me.mortaldev.crusaders.configs.SidebarConfig;
import me.mortaldev.crusaders.modules.animations.UltimateAnimation;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.match.IMatchPhase;
import me.mortaldev.crusaders.modules.sidebar.ISidebarContext;
import me.mortaldev.crusaders.modules.sidebar.Placeholder;
import me.mortaldev.crusaders.modules.sidebar.PlaceholderData;
import me.mortaldev.crusaders.modules.sidebar.SidebarGroup;
import me.mortaldev.crusaders.modules.template.Template;
import me.mortaldev.crusaders.modules.template.TemplatePoint;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Rotatable;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Team;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

public class CTFPVPPhase implements IMatchPhase<CTFMatch>, ISidebarContext {

  public static final double FLAG_DISPLAY_BACK_HEIGHT = 1;
  // Sidebar and scoreboard
  private final SidebarGroup sidebarGroup = new SidebarGroup(this);
  private final PlaceholderData placeholderData = new PlaceholderData();

  // Data
  private CTFMatch match;

  // Game state
  private BukkitTask timerTask;
  private CTFScore redTeamScore = CTFScore.ZERO;
  private CTFScore blueTeamScore = CTFScore.ZERO;
  private FlagStatus redTeamFlag = FlagStatus.SAFE;
  private FlagStatus blueTeamFlag = FlagStatus.SAFE;
  private CapturePointStatus capturePointStatus1 = CapturePointStatus.UNCAPPED;
  private CapturePointStatus capturePointStatus2 = CapturePointStatus.UNCAPPED;
  private final CapturePointTypes capturePointType1;
  private final CapturePointTypes capturePointType2;

  // Tracking
  private BukkitTask ultimateTask;
  private Player ultimateHolder;
  private Player redFlagHolder;
  private Player blueFlagHolder;
  private BukkitTask ultimateHolderTask;
  private UltimateAnimation currentAnimation;
  private final Map<UUID, Location> lastSafeLocations = new HashMap<>();
  private final Map<UUID, BukkitTask> flagHolderTrackers = new HashMap<>();
  private final Map<CTFTeam, BlockDisplay> flagDisplays = new HashMap<>();
  private final Map<CTFTeam, BukkitTask> flagDisplayTasks = new HashMap<>();

  public CTFPVPPhase() {
    capturePointType1 = CapturePointTypes.getRandom();
    capturePointType2 = CapturePointTypes.getRandomWithExclusion(capturePointType1);
  }

  @Override
  public void start(CTFMatch match) {
    this.match = match;
    prepBoard(match);
    beginTimer(match);
    match.setAllowPVP(true);
    beginUltimateTimer(match);
  }

  public void prepBoard(CTFMatch match) {
    placeholderData.updateData(Placeholder.MAP_NAME, match.getLobby().getMap().getDisplayName());
    placeholderData.updateData(Placeholder.RED_SCORE, redTeamScore.getText());
    placeholderData.updateData(Placeholder.BLUE_SCORE, blueTeamScore.getText());
    placeholderData.updateData(
        Placeholder.RED_FLAG_STATUS, redTeamFlag.getColorCode() + "&l" + redTeamFlag.getName());
    placeholderData.updateData(
        Placeholder.BLUE_FLAG_STATUS, blueTeamFlag.getColorCode() + "&l" + blueTeamFlag.getName());
    placeholderData.updateData(Placeholder.CAPTURE_POINT_STATUS_1, capturePointStatus1.getName());
    placeholderData.updateData(Placeholder.CAPTURE_POINT_STATUS_2, capturePointStatus2.getName());
    placeholderData.updateData(Placeholder.CAPTURE_POINT_TYPE_1, capturePointType1.getName());
    placeholderData.updateData(Placeholder.CAPTURE_POINT_TYPE_2, capturePointType2.getName());
    match.getLobby().getPlayers().forEach(sidebarGroup::addPlayer);
  }

  // ========== Flag Holder Management ==========

  public void setFlagHolder(Player player) {
    CTFTeam team = match.getPlayerTeam(player);
    CTFTeam opposingTeam;
    switch (team) {
      case RED -> {
        opposingTeam = CTFTeam.BLUE;
        blueFlagHolder = player;
        blueTeamFlag = FlagStatus.TAKEN;
      }
      case BLUE -> {
        opposingTeam = CTFTeam.RED;
        redFlagHolder = player;
        redTeamFlag = FlagStatus.TAKEN;
      }
      default -> {
        return;
      }
    }
    startTrackingFlagHolder(player);
    setFlagDisplay(player, opposingTeam);
  }

  private void clearFlagHolder(CTFTeam team) {
    Player holder =
        switch (team) {
          case BLUE -> blueFlagHolder;
          case RED -> redFlagHolder;
        };

    switch (team) {
      case BLUE -> blueFlagHolder = null;
      case RED -> redFlagHolder = null;
    }

    // Stop tracking when flag holder is cleared
    if (holder != null) {
      stopTrackingFlagHolder(holder);
    }

    // Clear the flag display for the opposing team's flag
    clearFlagDisplay(team);
  }

  private void returnFlag(CTFTeam team) {
    setFlagStatus(FlagStatus.SAFE, team);
    Lobby lobby = match.getLobby();
    Template template = lobby.getMap().getTemplate();
    TemplatePoint flagSpawn =
        template.getPointWithWorld(team.getName().toLowerCase() + "Flag", lobby.getWorld());
    TemplatePoint ultSpawn = template.getPointWithWorld("ultSpawn", lobby.getWorld());
    if (flagSpawn == null || ultSpawn == null) {
      Main.warn("Points not found in template.");
      return;
    }
    Location flagSpawnLocation = flagSpawn.getLocation();
    if (flagSpawnLocation == null) {
      Main.warn("Location is null.");
      return;
    }
    Location ultLocation = ultSpawn.getLocation();
    BlockFace face = getBlockFaceFromDirection(ultLocation, flagSpawnLocation);
    placeFlag(flagSpawnLocation, face, team);
  }

  public void placeFlag(Location location, CTFTeam team) {
    BlockData blockData =
        Bukkit.createBlockData(
            team.getFlagMaterial(),
            (oldData) -> {
              if (!(oldData instanceof Rotatable data)) {
                Main.warn("BlockData is not Rotatable. Cannot set flag rotation.");
                return;
              }
              // Calculate direction from flag to ultSpawn
              BlockFace blockFaceFromYaw = getBlockFaceFromYaw(location.getYaw());
              data.setRotation(blockFaceFromYaw);
            });
    location.getBlock().setBlockData(blockData);
  }

  public void placeFlag(Location location, BlockFace face, CTFTeam team) {
    BlockData blockData =
        Bukkit.createBlockData(
            team.getFlagMaterial(),
            (oldData) -> {
              if (!(oldData instanceof Rotatable data)) {
                Main.warn("BlockData is not Rotatable. Cannot set flag rotation.");
                return;
              }
              // Calculate direction from flag to ultSpawn
              data.setRotation(face);
            });
    location.getBlock().setBlockData(blockData);
  }

  public void dropFlag(Player player) {
    Optional<CTFTeam> flagHolder = isFlagHolder(player);
    if (flagHolder.isEmpty()) {
      return;
    }
    CTFTeam team = flagHolder.get();

    // Get last safe location before clearing (and removing tracking data)
    Location dropLocation =
        lastSafeLocations.getOrDefault(player.getUniqueId(), player.getLocation()).clone();
    float yaw = dropLocation.getYaw();
    BlockFace face = getBlockFaceFromYaw(yaw);

    clearFlagHolder(team); // This stops tracking and clears safe location
    setFlagStatus(FlagStatus.DROPPED, team);
    placeFlag(dropLocation, face, team);
  }

  private void setFlagStatus(FlagStatus status, CTFTeam team) {
    switch (team) {
      case BLUE -> blueTeamFlag = status;
      case RED -> redTeamFlag = status;
    }
  }

  private Optional<CTFTeam> isFlagHolder(Player player) {
    if (blueFlagHolder != player && redFlagHolder != player) {
      return Optional.empty();
    }
    return Optional.of(blueFlagHolder == player ? CTFTeam.BLUE : CTFTeam.RED);
  }

  public void setFlagDisplay(Player player, CTFTeam team) {
    if (player == null || team == null) {
      return;
    }

    // Clear any existing display for this team
    clearFlagDisplay(team);

    // Create the BlockDisplay entity
    World world = player.getWorld();
    Location spawnLoc = player.getLocation();

    // Calculate the position behind the player using body yaw
    float bodyYaw = player.getBodyYaw();
    double angle = Math.toRadians(bodyYaw + 90); // +90 to get behind
    double offsetX = Math.cos(angle) * -0.3;
    double offsetZ = Math.sin(angle) * -0.3;

    spawnLoc.add(offsetX, FLAG_DISPLAY_BACK_HEIGHT, offsetZ); // Add Y offset for back height

    BlockDisplay flagDisplay =
        world.spawn(
            spawnLoc,
            BlockDisplay.class,
            display -> {
              // Set the block data to the flag material
              BlockData blockData = Bukkit.createBlockData(team.getFlagMaterial());
              display.setBlock(blockData);

              // Configure the transformation to place it on the player's back
              // Scale: Normal size (1x1x0.1 - thin like a banner)
              Vector3f scale = new Vector3f(1.0f, 1.0f, 0.1f);

              // Translation: Centered at origin since we positioned it via spawn location
              Vector3f translation = new Vector3f(-0.5f, 0f, -0.05f); // Center the block

              // Rotation: No rotation (stays upright regardless of player looking direction)
              AxisAngle4f leftRotation = new AxisAngle4f(0, 0, 0, 1);
              AxisAngle4f rightRotation = new AxisAngle4f(0, 0, 0, 1);

              Transformation transformation =
                  new Transformation(translation, leftRotation, scale, rightRotation);
              display.setTransformation(transformation);

              // Additional display properties
              display.setBrightness(new Display.Brightness(15, 15)); // Full brightness
              display.setViewRange(64.0f); // Visible from 64 blocks away
            });

    // Hide the flag from the player carrying it to prevent glitching into their face
//    player.hideEntity(Main.getInstance(), flagDisplay); // Will enable after done tweaking

    flagDisplays.put(team, flagDisplay);

    // Create a task to update the flag position to follow the player
    BukkitTask updateTask =
        new BukkitRunnable() {
          @Override
          public void run() {
            if (!player.isOnline() || flagDisplay.isDead()) {
              this.cancel();
              flagDisplayTasks.remove(team);
              return;
            }

            // Update the flag display to follow the player
            Location playerLoc = player.getLocation().clone();
            playerLoc.setPitch(0);
            playerLoc.setYaw(player.getBodyYaw());

            // Calculate position behind the player based on their body yaw
            double angle = Math.toRadians(player.getBodyYaw() + 90);
            double offsetX = Math.cos(angle) * -0.3;
            double offsetZ = Math.sin(angle) * -0.3;

            playerLoc.add(offsetX, FLAG_DISPLAY_BACK_HEIGHT, offsetZ);
            flagDisplay.teleport(playerLoc);
          }
        }.runTaskTimer(Main.getInstance(), 0L, 1L); // Update every tick

    flagDisplayTasks.put(team, updateTask);
  }

  public void clearFlagDisplay(CTFTeam team) {
    // Cancel the update task
    BukkitTask task = flagDisplayTasks.remove(team);
    if (task != null && !task.isCancelled()) {
      task.cancel();
    }

    // Remove the BlockDisplay entity
    BlockDisplay display = flagDisplays.remove(team);
    if (display != null && !display.isDead()) {
      display.remove();
    }
  }

  // ========== Ultimate Holder Management ==========

  public void setUltimateHolder(Player player) {
    this.ultimateHolder = player;

    if (ultimateHolderTask != null) {
      ultimateHolderTask.cancel();
    }

    ultimateHolderTask =
        new BukkitRunnable() {
          @Override
          public void run() {
            if (ultimateHolder == null || !ultimateHolder.isOnline()) {
              this.cancel();
              return;
            }
            ultimateHolder
                .getWorld()
                .spawnParticle(
                    Particle.END_ROD, ultimateHolder.getLocation().add(0, 0.5, 0), 1, 0, 0, 0, 0);
          }
        }.runTaskTimer(Main.getInstance(), 0L, 10L);
  }

  public void clearUltimateHolder() {
    if (ultimateHolder != null) {
      match.getLobby().getButtonManager().untrackButton(ultimateHolder, "ultDiamond");
    }
    this.ultimateHolder = null;

    if (ultimateHolderTask != null) {
      ultimateHolderTask.cancel();
      ultimateHolderTask = null;
    }
  }

  public void dropUltimate(Player player) {
    clearUltimateHolder();
  }

  public Optional<Player> getUltimateHolder() {
    return Optional.ofNullable(ultimateHolder);
  }

  // ========== Ultimate Spawning ==========

  public void beginUltimateTimer(CTFMatch match) {
    clearUltimateHolder();

    if (ultimateTask != null) {
      ultimateTask.cancel();
    }

    int ctfUltimateSpawnTime = MainConfig.getInstance().getCtfUltimateSpawnTime();
    AtomicInteger secondsCounter = new AtomicInteger(ctfUltimateSpawnTime);

    ultimateTask =
        new BukkitRunnable() {
          @Override
          public void run() {
            if (secondsCounter.getAndDecrement() <= 0) {
              spawnUltimate(match);
              this.cancel();
            }
          }
        }.runTaskTimer(Main.getInstance(), 0, 20L);
  }

  public void spawnUltimate(CTFMatch match) {
    try {
      if (match == null || match.getLobby() == null) {
        Main.warn("Cannot spawn ultimate - match or lobby is null");
        return;
      }

      World world = match.getLobby().getWorld();
      if (world == null) {
        Main.warn("Cannot spawn ultimate - world is null");
        return;
      }

      Template template = match.getLobby().getMap().getTemplate();
      if (template == null) {
        Main.warn("Cannot spawn ultimate - template is null");
        return;
      }

      var point = template.getPointWithWorld("ultSpawn", world);
      if (point == null) {
        Main.warn("Cannot spawn ultimate - ultSpawn point not found in template");
        return;
      }

      Location ultSpawn = point.getLocation();
      if (ultSpawn == null) {
        Main.warn("Cannot spawn ultimate - ultSpawn location is null");
        return;
      }

      // Get the ultimate item
      ItemStack itemStack = match.getLobby().getButtonManager().getIcon("ultDiamond", null);
      if (itemStack == null) {
        Main.warn("Cannot spawn ultimate - ultDiamond button icon is null");
        return;
      }

      // Cancel any existing animation
      if (currentAnimation != null) {
        currentAnimation.cancel();
      }

      // Create and start new animation
      currentAnimation = new UltimateAnimation();
      currentAnimation.startAnimation(ultSpawn, itemStack, item -> {});
    } catch (Exception e) {
      Main.severe("Error spawning ultimate in CTFPVPPhase");
      e.printStackTrace();
    }
  }

  // ========== Game Timer ==========

  public void beginTimer(CTFMatch match) {
    AtomicInteger gameLength = new AtomicInteger(MainConfig.getInstance().getCtfGameLength() * 60);

    timerTask =
        new BukkitRunnable() {
          @Override
          public void run() {
            int remainingSeconds = gameLength.get();

            if (remainingSeconds > 0) {
              announceTimeRemaining(match, remainingSeconds);
            }

            if (gameLength.getAndDecrement() <= 0) {
              match.nextPhase();
            }
          }
        }.runTaskTimer(Main.getInstance(), 0, 20);
  }

  private void announceTimeRemaining(CTFMatch match, int seconds) {
    String message = null;

    if (seconds % 60 == 0 && seconds > 60) {
      int minutes = seconds / 60;
      if (minutes == 5) {
        message = "&e" + minutes + " minutes remaining!";
      }
    } else if (seconds == 60) {
      message = "&e1 minute remaining!";
    } else if (seconds == 30 || seconds <= 10) {
      message = "&e" + seconds + " seconds remaining!";
    }

    if (message != null) {
      String finalMessage = message;
      match.getLobby().getPlayers().forEach(p -> p.sendMessage(TextUtil.format(finalMessage)));
    }
  }

  // ========== Safe Location Tracking ==========

  private void startTrackingFlagHolder(Player player) {
    if (player == null) {
      return;
    }

    UUID playerId = player.getUniqueId();

    // Cancel existing tracker if one exists
    stopTrackingFlagHolder(player);

    // Create new tracker for this flag holder
    BukkitTask tracker =
        new BukkitRunnable() {
          @Override
          public void run() {
            if (player == null || !player.isOnline()) {
              this.cancel();
              flagHolderTrackers.remove(playerId);
              return;
            }

            Location loc = player.getLocation();
            if (isSafeLocation(loc)) {
              lastSafeLocations.put(playerId, loc.clone());
            }
          }
        }.runTaskTimer(Main.getInstance(), 0L, 5L); // Check every 5 ticks (4 times per second)

    flagHolderTrackers.put(playerId, tracker);
  }

  private void stopTrackingFlagHolder(Player player) {
    if (player == null) {
      return;
    }

    UUID playerId = player.getUniqueId();
    BukkitTask tracker = flagHolderTrackers.remove(playerId);
    if (tracker != null && !tracker.isCancelled()) {
      tracker.cancel();
    }
    lastSafeLocations.remove(playerId);
  }

  private boolean isSafeLocation(Location loc) {
    if (loc == null || loc.getWorld() == null) {
      return false;
    }

    // Check if the block below the player is solid (not air, water, lava, or void)
    Block blockBelow = loc.clone().subtract(0, 1, 0).getBlock();
    Material blockType = blockBelow.getType();

    // Return true if the block below is solid
    return blockType.isSolid()
        && blockType != Material.WATER
        && blockType != Material.LAVA
        && loc.getY() > 0; // Not in the void
  }

  // ========== Helper Methods ==========

  private BlockFace getBlockFaceFromYaw(double yaw) {
    // Normalize yaw to 0-360
    yaw = yaw % 360;
    if (yaw < 0) yaw += 360;

    // Map yaw to one of 16 BlockFaces
    // South = 0, West = 90, North = 180, East = 270
    if (yaw >= 348.75 || yaw < 11.25) return BlockFace.SOUTH;
    else if (yaw < 33.75) return BlockFace.SOUTH_SOUTH_WEST;
    else if (yaw < 56.25) return BlockFace.SOUTH_WEST;
    else if (yaw < 78.75) return BlockFace.WEST_SOUTH_WEST;
    else if (yaw < 101.25) return BlockFace.WEST;
    else if (yaw < 123.75) return BlockFace.WEST_NORTH_WEST;
    else if (yaw < 146.25) return BlockFace.NORTH_WEST;
    else if (yaw < 168.75) return BlockFace.NORTH_NORTH_WEST;
    else if (yaw < 191.25) return BlockFace.NORTH;
    else if (yaw < 213.75) return BlockFace.NORTH_NORTH_EAST;
    else if (yaw < 236.25) return BlockFace.NORTH_EAST;
    else if (yaw < 258.75) return BlockFace.EAST_NORTH_EAST;
    else if (yaw < 281.25) return BlockFace.EAST;
    else if (yaw < 303.75) return BlockFace.EAST_SOUTH_EAST;
    else if (yaw < 326.25) return BlockFace.SOUTH_EAST;
    else return BlockFace.SOUTH_SOUTH_EAST;
  }

  private BlockFace getBlockFaceFromDirection(Location location1, Location location) {
    double dx = location1.getX() - location.getX();
    double dz = location1.getZ() - location.getZ();

    // Calculate yaw angle (in degrees)
    double yaw = Math.toDegrees(Math.atan2(-dx, dz));

    // Normalize yaw to 0-360 range
    if (yaw < 0) {
      yaw += 360;
    }

    // Convert yaw to BlockFace (Minecraft banners use 16 rotations)
    // Each rotation is 22.5 degrees (360 / 16)
    return getBlockFaceFromYaw(yaw);
  }

  // ========== Phase Lifecycle ==========

  @Override
  public void end(CTFMatch match) {
    // Cancel timer task with null safety
    if (timerTask != null) {
      try {
        if (!timerTask.isCancelled()) {
          timerTask.cancel();
        }
      } catch (Exception e) {
        Main.severe("Error cancelling timer task in CTFPVPPhase");
        e.printStackTrace();
      }
      timerTask = null;
    }

    // Clear ultimate holder
    clearUltimateHolder();

    // Cancel ultimate task with null safety
    if (ultimateTask != null) {
      try {
        if (!ultimateTask.isCancelled()) {
          ultimateTask.cancel();
        }
      } catch (Exception e) {
        Main.severe("Error cancelling ultimate task in CTFPVPPhase");
        e.printStackTrace();
      }
      ultimateTask = null;
    }

    // Cancel animation with null safety
    if (currentAnimation != null) {
      try {
        currentAnimation.cancel();
      } catch (Exception e) {
        Main.severe("Error cancelling animation in CTFPVPPhase");
        e.printStackTrace();
      }
      currentAnimation = null;
    }

    // Cancel all flag holder trackers
    for (BukkitTask tracker : flagHolderTrackers.values()) {
      try {
        if (tracker != null && !tracker.isCancelled()) {
          tracker.cancel();
        }
      } catch (Exception e) {
        Main.severe("Error cancelling flag holder tracker in CTFPVPPhase");
        e.printStackTrace();
      }
    }
    flagHolderTrackers.clear();

    // Clear safe location data
    lastSafeLocations.clear();

    // Clear all flag displays
    for (CTFTeam team : CTFTeam.values()) {
      try {
        clearFlagDisplay(team);
      } catch (Exception e) {
        Main.severe("Error clearing flag display for team " + team + " in CTFPVPPhase");
        e.printStackTrace();
      }
    }

    // Clear sidebar
    try {
      sidebarGroup.clear();
    } catch (Exception e) {
      Main.severe("Error clearing sidebar in CTFPVPPhase");
      e.printStackTrace();
    }
  }

  // ========== Sidebar Implementation ==========

  @Override
  public String getContextId() {
    return "ctfpvpphase";
  }

  @Override
  public List<String> getSidebarLines() {
    return SidebarConfig.getInstance().getCtfPvpSidebarText();
  }

  @Override
  public String getSidebarTitle() {
    return SidebarConfig.getInstance().getCtfPvpSidebarTitle();
  }

  @Override
  public PlaceholderData getInitialPlaceholderData(Player player) {
    return placeholderData;
  }
}
