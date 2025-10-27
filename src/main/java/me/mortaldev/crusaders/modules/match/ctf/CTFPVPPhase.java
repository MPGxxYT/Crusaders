package me.mortaldev.crusaders.modules.match.ctf;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.MainConfig;
import me.mortaldev.crusaders.configs.SidebarConfig;
import me.mortaldev.crusaders.modules.animations.UltimateAnimation;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyStatus;
import me.mortaldev.crusaders.modules.match.IMatchPhase;
import me.mortaldev.crusaders.modules.match.SpectatorCameraManager;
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
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

public class CTFPVPPhase implements IMatchPhase<CTFMatch>, ISidebarContext {

  public static final double FLAG_DISPLAY_BACK_HEIGHT = 1;
  public static final int END_TIME_TIL_LOBBY_CLOSE = 15;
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
  private CapturePoint capturePoint1;
  private CapturePoint capturePoint2;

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
  private final DamageTracker damageTracker = new DamageTracker();
  private SpectatorCameraManager spectatorCameraManager;
  private BukkitTask capturePointTask;
  private BukkitTask buffApplicationTask;

  // Flag return mechanics
  private final Map<CTFTeam, Location> droppedFlagLocations = new HashMap<>();
  private final Map<CTFTeam, BukkitTask> flagAutoReturnTasks = new HashMap<>();
  private final Map<CTFTeam, AtomicInteger> flagAutoReturnTimers = new HashMap<>();
  private final Map<UUID, Integer> playerSneakTimers = new HashMap<>();
  private final Map<UUID, BukkitTask> playerSneakTasks = new HashMap<>();
  private BukkitTask flagReturnCheckTask;
  private BukkitTask flagIdleAnimationTask;
  private final Map<CTFTeam, List<BlockDisplay>> teamSpawnGlowingDisplays = new HashMap<>();
  private final Map<CTFTeam, org.bukkit.entity.TextDisplay> droppedFlagTextDisplays =
      new HashMap<>();

  public CTFPVPPhase() {}

  @Override
  public void start(CTFMatch match) {
    this.match = match;
    Template template = match.getLobby().getMap().getTemplate();
    World world = match.getLobby().getWorld();
    capturePoint1 =
        new CapturePoint(template.getPointWithWorld("capturePoint1", world).getLocation());
    capturePoint2 =
        new CapturePoint(template.getPointWithWorld("capturePoint2", world).getLocation());
    capturePoint2.setType(CapturePointTypes.getRandomWithExclusion(capturePoint1.getType()));
    this.spectatorCameraManager =
        new SpectatorCameraManager(
            match.getLobby(),
            player -> {
              // Get teammates for a player (excluding the player themselves)
              CTFTeam team = match.getPlayerTeam(player);
              if (team == null) {
                return new HashSet<>();
              }
              Set<Player> teammates = new HashSet<>(match.getTeam(team));
              teammates.remove(player);
              return teammates;
            },
            player -> {
              // Get spawn location for a player
              CTFTeam team = match.getPlayerTeam(player);
              if (team == null) {
                return null;
              }
              Location teamSpawn = getTeamSpawn(team);
              return Objects.requireNonNullElseGet(teamSpawn, player::getLocation);
            });
    prepBoard(match);
    beginTimer(match);
    match.setAllowPVP(true);
    beginUltimateTimer(match);
    beginCapturePointTracking(match);
    startFlagReturnCheckTask();
    startFlagIdleAnimation();
  }

  public void prepBoard(CTFMatch match) {
    placeholderData.updateData(Placeholder.MAP_NAME, match.getLobby().getMap().getDisplayName());
    placeholderData.updateData(Placeholder.RED_SCORE, redTeamScore.getText());
    placeholderData.updateData(Placeholder.BLUE_SCORE, blueTeamScore.getText());
    placeholderData.updateData(
        Placeholder.RED_FLAG_STATUS, redTeamFlag.getColorCode() + "&l" + redTeamFlag.getName());
    placeholderData.updateData(
        Placeholder.BLUE_FLAG_STATUS, blueTeamFlag.getColorCode() + "&l" + blueTeamFlag.getName());
    placeholderData.updateData(
        Placeholder.CAPTURE_POINT_STATUS_1, capturePoint1.getStatus().getName());
    placeholderData.updateData(
        Placeholder.CAPTURE_POINT_STATUS_2, capturePoint2.getStatus().getName());
    placeholderData.updateData(Placeholder.CAPTURE_POINT_TYPE_1, capturePoint1.getType().getName());
    placeholderData.updateData(Placeholder.CAPTURE_POINT_TYPE_2, capturePoint2.getType().getName());
    match
        .getLobby()
        .getPlayers()
        .forEach(
            player -> {
              sidebarGroup.addPlayer(player);
              // Re-apply team formatting after sidebar sets a new scoreboard
              match.setupPlayerTeamFormatting(player);
            });
  }

  // ========== Flag Holder Management ==========

  public void setFlagHolder(Player player) {
    CTFTeam team = match.getPlayerTeam(player);
    CTFTeam opposingTeam;
    switch (team) {
      case RED -> {
        opposingTeam = CTFTeam.BLUE;
        blueFlagHolder = player;
        setFlagStatus(FlagStatus.TAKEN, CTFTeam.BLUE);
      }
      case BLUE -> {
        opposingTeam = CTFTeam.RED;
        redFlagHolder = player;
        setFlagStatus(FlagStatus.TAKEN, CTFTeam.RED);
      }
      default -> {
        return;
      }
    }
    startTrackingFlagHolder(player);
    setFlagDisplay(player, opposingTeam);

    // Remove text display when flag is picked up
    removeDroppedFlagTextDisplay(opposingTeam);

    // Cancel auto-return timer when flag is picked up
    droppedFlagLocations.remove(opposingTeam);
    cancelFlagAutoReturnTimer(opposingTeam);
  }

  public void clearFlagHolder(CTFTeam team) {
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

  private void returnFlag(CTFTeam team, boolean sendMessage) {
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
    if (sendMessage) {
      lobby
          .getWorld()
          .sendMessage(
              TextUtil.format(
                  team.getColorCode()
                      + "&l"
                      + team.getName()
                      + " Flag&f has been &2&lRETURNED&f."));
      playFlagReturnSound(flagSpawnLocation);
      playFlagReturnAnimation(flagSpawnLocation, team);
    }

    // Clear the old dropped flag block if it exists
    Location droppedLocation = droppedFlagLocations.get(team);
    if (droppedLocation != null && droppedLocation.getWorld() != null) {
      Block droppedBlock = droppedLocation.getBlock();
      if (droppedBlock.getType() == team.getFlagMaterial()) {
        droppedBlock.setType(Material.AIR);
      }
    }

    // Remove text display for dropped flag
    removeDroppedFlagTextDisplay(team);

    Location ultLocation = ultSpawn.getLocation();
    BlockFace face = getBlockFaceFromDirection(ultLocation, flagSpawnLocation);
    placeFlag(flagSpawnLocation, face, team);

    // Clear dropped flag data and cancel auto-return timer
    droppedFlagLocations.remove(team);
    cancelFlagAutoReturnTimer(team);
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

    clearFlagDisplay(team);
    clearFlagHolder(team);
    setFlagStatus(FlagStatus.DROPPED, team);
    placeFlag(dropLocation.clone(), face, team);

    // Add text display above the dropped flag
    createDroppedFlagTextDisplay(team, dropLocation.clone());

    // Start auto-return timer (which also stores the dropped flag location)
    startFlagAutoReturnTimer(team, dropLocation.clone());
  }

  /**
   * Handles a flag holder disconnecting or leaving the world. Drops the flag at their last safe
   * location.
   *
   * @param player The player who disconnected or left the world
   */
  public void handleFlagHolderDisconnect(Player player) {
    Optional<CTFTeam> flagHolder = isFlagHolder(player);
    if (flagHolder.isEmpty()) {
      return;
    }

    // Player is holding a flag - drop it at their last safe location
    dropFlag(player);
  }

  public void setFlagStatus(FlagStatus status, CTFTeam team) {
    switch (team) {
      case BLUE -> {
        blueTeamFlag = status;
        placeholderData.updateData(
            Placeholder.BLUE_FLAG_STATUS,
            blueTeamFlag.getColorCode() + "&l" + blueTeamFlag.getName());
        sidebarGroup.updateAll(
            Placeholder.BLUE_FLAG_STATUS,
            blueTeamFlag.getColorCode() + "&l" + blueTeamFlag.getName());
      }
      case RED -> {
        redTeamFlag = status;
        placeholderData.updateData(
            Placeholder.RED_FLAG_STATUS, redTeamFlag.getColorCode() + "&l" + redTeamFlag.getName());
        sidebarGroup.updateAll(
            Placeholder.RED_FLAG_STATUS, redTeamFlag.getColorCode() + "&l" + redTeamFlag.getName());
      }
    }
  }

  public Optional<CTFTeam> isFlagHolder(Player player) {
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
      currentAnimation.startAnimation(
          ultSpawn,
          itemStack,
          item -> {
            world.sendMessage(TextUtil.format("&3The &lUltimate Perk&3 has spawned!"));
            world.sendMessage(TextUtil.format("&7&oFind it at the center of the map."));
          });
    } catch (Exception e) {
      Main.severe("Error spawning ultimate in CTFPVPPhase");
      e.printStackTrace();
    }
  }

  // ========== Capture Point Management ==========

  public void beginCapturePointTracking(CTFMatch match) {
    if (capturePoint1 == null || capturePoint2 == null) {
      return;
    }

    // Task to tick capture points every tick
    capturePointTask =
        new BukkitRunnable() {
          @Override
          public void run() {
            if (match == null || match.getLobby() == null) {
              this.cancel();
              return;
            }

            // Tick both capture points
            CapturePointStatus oldStatus1 = capturePoint1.getStatus();
            CapturePointStatus oldStatus2 = capturePoint2.getStatus();

            capturePoint1.tick(match);
            capturePoint2.tick(match);

            // Update sidebar if status changed
            if (oldStatus1 != capturePoint1.getStatus()) {
              placeholderData.updateData(
                  Placeholder.CAPTURE_POINT_STATUS_1, capturePoint1.getStatus().getName());
              sidebarGroup.updateAll(
                  Placeholder.CAPTURE_POINT_STATUS_1, capturePoint1.getStatus().getName());
            }

            if (oldStatus2 != capturePoint2.getStatus()) {
              placeholderData.updateData(
                  Placeholder.CAPTURE_POINT_STATUS_2, capturePoint2.getStatus().getName());
              sidebarGroup.updateAll(
                  Placeholder.CAPTURE_POINT_STATUS_2, capturePoint2.getStatus().getName());
            }
          }
        }.runTaskTimer(Main.getInstance(), 0L, 1L); // Run every tick

    // Task to apply buffs every second
    buffApplicationTask =
        new BukkitRunnable() {
          @Override
          public void run() {
            if (match == null || match.getLobby() == null) {
              this.cancel();
              return;
            }

            // Apply buffs from owned capture points
            if (capturePoint1.getStatus() == CapturePointStatus.RED_TEAM) {
              capturePoint1.applyBuffsToTeam(match, CTFTeam.RED);
            } else if (capturePoint1.getStatus() == CapturePointStatus.BLUE_TEAM) {
              capturePoint1.applyBuffsToTeam(match, CTFTeam.BLUE);
            }

            if (capturePoint2.getStatus() == CapturePointStatus.RED_TEAM) {
              capturePoint2.applyBuffsToTeam(match, CTFTeam.RED);
            } else if (capturePoint2.getStatus() == CapturePointStatus.BLUE_TEAM) {
              capturePoint2.applyBuffsToTeam(match, CTFTeam.BLUE);
            }
          }
        }.runTaskTimer(Main.getInstance(), 0L, 20L); // Run every second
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
              CTFTeam teamWithHighestScore = getTeamWithHighestScore();
              if (teamWithHighestScore == null) {
                gameDraw();
              } else {
                teamWin(teamWithHighestScore);
              }
              this.cancel();
            }
          }
        }.runTaskTimer(Main.getInstance(), 0, 20);
  }

  private CTFTeam getTeamWithHighestScore() {
    if (redTeamScore.asNumber() > blueTeamScore.asNumber()) {
      return CTFTeam.RED;
    } else if (redTeamScore.asNumber().equals(blueTeamScore.asNumber())) {
      return null;
    } else {
      return CTFTeam.BLUE;
    }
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

    // Get player's team to make their spawn glow
    CTFTeam playerTeam = match.getPlayerTeam(player);
    if (playerTeam != null) {
      makeSpawnGlow(playerTeam, player, true);
    }

    // Create new tracker for this flag holder
    BukkitTask tracker =
        new BukkitRunnable() {
          int particleTick = 0;

          @Override
          public void run() {
            if (!player.isOnline()) {
              this.cancel();
              flagHolderTrackers.remove(playerId);
              return;
            }

            Location loc = player.getLocation();
            if (isSafeLocation(loc)) {
              lastSafeLocations.put(playerId, loc.clone());
            }
            if (isScoring(player)) {
              playerScored(player);
            }

            // Show spawn point particles to flag holder
            if (playerTeam != null) {
              particleTick++;
              showSpawnPointParticles(playerTeam, player, particleTick);
            }
          }
        }.runTaskTimer(Main.getInstance(), 0L, 5L); // Check every 5 ticks (4 times per second)

    flagHolderTrackers.put(playerId, tracker);
  }

  private void addPoint(CTFTeam team) {
    switch (team) {
      case RED -> {
        CTFScore nextScore = redTeamScore.nextScore();
        redTeamScore = nextScore;
        placeholderData.updateData(Placeholder.RED_SCORE, redTeamScore.getText());
        sidebarGroup.updateAll(Placeholder.RED_SCORE, redTeamScore.getText());
        if (nextScore == CTFScore.THREE) {
          teamWin(team);
        }
      }
      case BLUE -> {
        CTFScore nextScore = blueTeamScore.nextScore();
        blueTeamScore = nextScore;
        placeholderData.updateData(Placeholder.BLUE_SCORE, blueTeamScore.getText());
        sidebarGroup.updateAll(Placeholder.BLUE_SCORE, blueTeamScore.getText());
        if (nextScore == CTFScore.THREE) {
          teamWin(team);
        }
      }
    }
  }

  private void gameDraw() {
    runEndGameRoutine(
        () -> {
          match
              .getLobby()
              .getWorld()
              .sendMessage(TextUtil.format("&f&lGame Over! " + "&3It's a draw!"));
        });
  }

  private void teamWin(CTFTeam team) {
    runEndGameRoutine(
        () -> {
          match
              .getLobby()
              .getWorld()
              .sendMessage(
                  TextUtil.format(
                      "&f&lGame Over! " + team.getColorCode() + team.getName() + " Team has won!"));
          match
              .getTeam(team)
              .forEach(
                  player -> {
                    player.sendMessage(TextUtil.format("&6+30 Coins for Winning"));
                    player.sendMessage(TextUtil.format("&3+20XP for Winning"));
                  });
        });
  }

  private void runEndGameRoutine(Runnable teamRunnable) {
    match.getLobby().setStatus(LobbyStatus.CLOSED);
    teamRunnable.run();
    // map review

    match
        .getLobby()
        .getWorld()
        .sendMessage(TextUtil.format("&7This game will close in 15 seconds."));
    match
        .getLobby()
        .getWorld()
        .sendMessage(
            TextUtil.format(
                "&3&lNew Game? ##&2&l[YES]##cmd:/play ctf##ttp:&7Click to play another match!## - ##&c&l[NO]##cmd:/spawn##ttp:&7Click to return to spawn##"));
    Bukkit.getScheduler()
        .scheduleSyncDelayedTask(
            Main.getInstance(), match::nextPhase, END_TIME_TIL_LOBBY_CLOSE * 20L);
  }

  private boolean isScoring(Player player) {
    if (player == null) {
      return false;
    }

    // Check if player is holding a flag first
    Optional<CTFTeam> flagHolder = isFlagHolder(player);
    if (flagHolder.isEmpty()) {
      return false;
    }

    Location location = player.getLocation();
    if (location.getWorld() == null) {
      return false;
    }
    CTFTeam playerTeam = match.getPlayerTeam(player);
    Location teamSpawn = getTeamSpawn(playerTeam);
    if (teamSpawn == null) {
      return false;
    }
    return location.distance(teamSpawn) <= 1;
  }

  private Location getTeamSpawn(CTFTeam team) {
    Template template = match.getLobby().getMap().getTemplate();
    World world = match.getLobby().getWorld();
    if (template == null || world == null) {
      return null;
    }
    return template.getPointWithWorld(team.getName().toLowerCase() + "Spawn", world).getLocation();
  }

  private void playerScored(Player player) {
    if (player == null) {
      return;
    }
    stopTrackingFlagHolder(player);
    CTFTeam playerTeam = match.getPlayerTeam(player);
    CTFTeam opposingTeam = playerTeam == CTFTeam.RED ? CTFTeam.BLUE : CTFTeam.RED;

    // Play scoring animation and sound
    playScoreAnimation(playerTeam);
    playScoringSound();

    addPoint(playerTeam);
    match
        .getLobby()
        .getWorld()
        .sendMessage(
            TextUtil.format(
                playerTeam.getColorCode()
                    + "&l"
                    + player.getName()
                    + " &fhas captured the "
                    + opposingTeam.getColorCode()
                    + "&l"
                    + opposingTeam.getName()
                    + " Flag"));
    clearFlagHolder(opposingTeam);
    // give coins and xp
    returnFlag(opposingTeam, false);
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

    // Remove spawn glow effect
    CTFTeam playerTeam = match.getPlayerTeam(player);
    if (playerTeam != null) {
      removeSpawnGlow(playerTeam);
    }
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

  // ========== Dropped Flag Text Display ==========

  public void createDroppedFlagTextDisplay(CTFTeam team, Location flagLocation) {
    if (flagLocation == null || flagLocation.getWorld() == null) {
      return;
    }

    // Remove any existing text display for this team
    removeDroppedFlagTextDisplay(team);

    World world = flagLocation.getWorld();
    Location textLocation = flagLocation.clone().add(0.5, 2.5, 0.5); // Above the flag

    org.bukkit.entity.TextDisplay textDisplay =
        world.spawn(
            textLocation,
            org.bukkit.entity.TextDisplay.class,
            display -> {
              // Set the text content
              display.text(TextUtil.format("&7&o[hold sneak to return]"));

              // Configure display properties
              display.setBillboard(Display.Billboard.CENTER); // Always face the player
              display.setAlignment(org.bukkit.entity.TextDisplay.TextAlignment.CENTER);
              display.setBackgroundColor(
                  Color.fromARGB(100, 0, 0, 0)); // Semi-transparent black background
              display.setSeeThrough(false); // Don't show through walls
              display.setViewRange(32.0f); // Visible from 32 blocks away
              display.setBrightness(new Display.Brightness(15, 15)); // Full brightness
            });

    droppedFlagTextDisplays.put(team, textDisplay);
  }

  public void removeDroppedFlagTextDisplay(CTFTeam team) {
    org.bukkit.entity.TextDisplay textDisplay = droppedFlagTextDisplays.remove(team);
    if (textDisplay != null && !textDisplay.isDead()) {
      textDisplay.remove();
    }
  }

  // ========== Spawn Point Visual Effects ==========

  private void makeSpawnGlow(CTFTeam team, Player flagHolder, boolean glow) {
    Location spawnLocation = getTeamSpawn(team);
    if (spawnLocation == null || spawnLocation.getWorld() == null) {
      return;
    }

    if (glow) {
      if (flagHolder == null) {
        return; // No flag holder provided
      }

      // Remove any existing glow displays
      removeSpawnGlow(team);

      World world = spawnLocation.getWorld();
      List<BlockDisplay> glowingDisplays = new ArrayList<>();
      int radius = 1;

      // Find solid blocks around spawn and create glowing BlockDisplay copies
      for (int x = -radius; x <= radius; x++) {
        for (int z = -radius; z <= radius; z++) {
          Block block = spawnLocation.clone().add(x, 0, z).getBlock();
          if (block.getType().isSolid() && block.getType() != Material.AIR) {
            // Create a BlockDisplay at the same location as the block
            Location displayLoc = block.getLocation();

            BlockDisplay blockDisplay =
                world.spawn(
                    displayLoc,
                    BlockDisplay.class,
                    display -> {
                      // Set the block data to match the actual block
                      display.setBlock(block.getBlockData());

                      // Make it glow
                      display.setGlowing(true);
                      display.setGlowColorOverride(team.getColor());

                      // Set brightness to full
                      display.setBrightness(new Display.Brightness(15, 15));

                      // Set view range
                      display.setViewRange(64.0f);

                      // No transformation needed - default is 1x1x1 block size
                    });

            // Hide the glowing block from everyone EXCEPT the flag holder
            for (Player p : match.getLobby().getPlayers()) {
              if (!p.equals(flagHolder)) {
                p.hideEntity(Main.getInstance(), blockDisplay);
              }
            }

            glowingDisplays.add(blockDisplay);
          }
        }
      }

      teamSpawnGlowingDisplays.put(team, glowingDisplays);
    } else {
      // Remove glow effect
      removeSpawnGlow(team);
    }
  }

  private void removeSpawnGlow(CTFTeam team) {
    List<BlockDisplay> displays = teamSpawnGlowingDisplays.remove(team);
    if (displays != null) {
      for (BlockDisplay display : displays) {
        if (display != null && !display.isDead()) {
          display.remove();
        }
      }
    }
  }

  private void showSpawnPointParticles(CTFTeam team, Player player, int tick) {
    Location spawnLocation = getTeamSpawn(team);
    if (spawnLocation == null || spawnLocation.getWorld() == null) {
      return;
    }

    World world = spawnLocation.getWorld();
    Location center = spawnLocation.clone().toCenterLocation();

    // Create a spiral particle effect rising from the spawn point
    double angle = tick * 0.3;
    double height = (tick % 40) * 0.1; // Rise up to 4 blocks over 40 ticks, then reset
    double radius = 1.5;

    for (int i = 0; i < 2; i++) {
      double spiralAngle = angle + (i * Math.PI);
      double x = center.getX() + Math.cos(spiralAngle) * radius;
      double z = center.getZ() + Math.sin(spiralAngle) * radius;
      double y = center.getY() + height;

      Location particleLoc = new Location(world, x, y, z);

      // Use team colors for particles
      Color color = team.getColor();
      world.spawnParticle(
          Particle.DUST, particleLoc, 1, 0, 0, 0, 0, new Particle.DustOptions(color, 1.2f));
    }

    // Add a beacon-like beam every 20 ticks (1 second)
    if (tick % 20 == 0) {
      for (int i = 0; i < 10; i++) {
        Location beamLoc = center.clone().add(0, i * 0.5, 0);
        world.spawnParticle(Particle.END_ROD, beamLoc, 1, 0.1, 0.1, 0.1, 0);
      }
    }
  }

  // ========== Flag Idle Animation ==========

  private void startFlagIdleAnimation() {
    if (flagIdleAnimationTask != null && !flagIdleAnimationTask.isCancelled()) {
      flagIdleAnimationTask.cancel();
    }

    flagIdleAnimationTask =
        new BukkitRunnable() {
          int tick = 0;

          @Override
          public void run() {
            tick++;

            // Animate flags in their home base
            for (CTFTeam team : CTFTeam.values()) {
              FlagStatus flagStatus =
                  switch (team) {
                    case RED -> redTeamFlag;
                    case BLUE -> blueTeamFlag;
                  };

              // Only animate if flag is safe (at home base)
              if (flagStatus == FlagStatus.SAFE) {
                animateFlagAtHome(team, tick);
              }
            }
          }
        }.runTaskTimer(Main.getInstance(), 0L, 5L); // Run every 5 ticks
  }

  private void animateFlagAtHome(CTFTeam team, int tick) {
    Template template = match.getLobby().getMap().getTemplate();
    World world = match.getLobby().getWorld();
    if (template == null || world == null) {
      return;
    }

    TemplatePoint flagPoint =
        template.getPointWithWorld(team.getName().toLowerCase() + "Flag", world);
    if (flagPoint == null) {
      return;
    }

    Location flagLocation = flagPoint.getLocation();
    if (flagLocation == null || flagLocation.getWorld() == null) {
      return;
    }

    // Create a gentle swirling particle effect around the flag
    double angle = tick * 0.15;
    double radius = 0.8;
    double heightOffset = Math.sin(tick * 0.1) * 0.2; // Gentle up/down motion

    Location center = flagLocation.clone().add(0.5, 1.5 + heightOffset, 0.5);

    // Spiral particles around the flag
    for (int i = 0; i < 3; i++) {
      double spiralAngle = angle + (i * (2 * Math.PI / 3));
      double x = center.getX() + Math.cos(spiralAngle) * radius;
      double z = center.getZ() + Math.sin(spiralAngle) * radius;
      Location particleLoc = new Location(world, x, center.getY(), z);

      Color color = team.getColor();
      world.spawnParticle(
          Particle.DUST,
          particleLoc,
          1,
          0.05,
          0.05,
          0.05,
          0,
          new Particle.DustOptions(color, 1.0f));
    }

    // Add a subtle sparkle effect every second
    if (tick % 20 == 0) {
      world.spawnParticle(Particle.END_ROD, center, 3, 0.3, 0.3, 0.3, 0.02);
    }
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

  private void playScoreAnimation(CTFTeam team) {
    Location spawnLocation = getTeamSpawn(team);
    if (spawnLocation == null || spawnLocation.getWorld() == null) {
      return;
    }

    World world = spawnLocation.getWorld();

    // Create a particle burst animation at the team spawn
    new BukkitRunnable() {
      int ticks = 0;
      final int maxTicks = 40; // 2 seconds of animation

      @Override
      public void run() {
        if (ticks >= maxTicks) {
          this.cancel();
          return;
        }

        // Spawn particles in a circle pattern that rises up
        double height = (ticks / (double) maxTicks) * 3; // Rise up to 3 blocks
        double radius =
            1.5 - (ticks / (double) maxTicks) * 0.5; // Shrink from 1.5 to 1 block radius

        for (int i = 0; i < 8; i++) {
          double angle = (i / 8.0) * 2 * Math.PI + (ticks * 0.3); // Rotating effect
          double x = spawnLocation.getX() + Math.cos(angle) * radius;
          double z = spawnLocation.getZ() + Math.sin(angle) * radius;
          double y = spawnLocation.getY() + height;

          Location particleLoc = new Location(world, x, y, z);

          // Use team-colored particles
          if (team == CTFTeam.RED) {
            world.spawnParticle(Particle.FLAME, particleLoc, 3, 0.1, 0.1, 0.1, 0.02);
            world.spawnParticle(
                Particle.DUST,
                particleLoc,
                2,
                0.1,
                0.1,
                0.1,
                new Particle.DustOptions(org.bukkit.Color.RED, 1.5f));
          } else {
            world.spawnParticle(Particle.SOUL, particleLoc, 2, 0.1, 0.1, 0.1, 0.02);
            world.spawnParticle(
                Particle.DUST,
                particleLoc,
                2,
                0.1,
                0.1,
                0.1,
                new Particle.DustOptions(org.bukkit.Color.BLUE, 1.5f));
          }
        }

        // Add some sparkle at the center
        if (ticks % 5 == 0) {
          world.spawnParticle(
              Particle.END_ROD, spawnLocation.clone().add(0, height, 0), 5, 0.3, 0.3, 0.3, 0.05);
        }

        ticks++;
      }
    }.runTaskTimer(Main.getInstance(), 0L, 1L);
  }

  private void playScoringSound() {
    World world = match.getLobby().getWorld();
    if (world == null) {
      return;
    }

    // Play triumphant sounds to all players in the match
    match
        .getLobby()
        .getPlayers()
        .forEach(
            player -> {
              player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.2f);
              player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.5f);

              // Delayed second sound for dramatic effect
              Bukkit.getScheduler()
                  .scheduleSyncDelayedTask(
                      Main.getInstance(),
                      () -> {
                        if (player.isOnline()) {
                          player.playSound(player.getLocation(), Sound.BLOCK_BELL_USE, 1.0f, 1.8f);
                        }
                      },
                      5L);
            });
  }

  // ========== Flag Return Mechanics ==========

  public void startFlagAutoReturnTimer(CTFTeam team, Location dropLocation) {
    // Cancel any existing timer for this team
    cancelFlagAutoReturnTimer(team);

    if (dropLocation == null || dropLocation.getWorld() == null) {
      return;
    }

    // Store the dropped flag location
    droppedFlagLocations.put(team, dropLocation);

    final int returnTimeSeconds = 15; // Total duration
    final int returnTimeTicks = returnTimeSeconds * 20; // 300 ticks
    final AtomicInteger ticksRemaining = new AtomicInteger(returnTimeTicks);

    // Store the timer reference so we can check remaining time
    flagAutoReturnTimers.put(team, ticksRemaining);

    BukkitTask autoReturnTask =
        new BukkitRunnable() {
          @Override
          public void run() {
            int currentTicksLeft = ticksRemaining.get();
            int secondsLeft = currentTicksLeft / 20;

            // Only show the ground circle if there are 3+ seconds remaining
            if (secondsLeft >= 3) {
              showFlagReturnGroundCircle(team, dropLocation);
            }

            // Only show the top particles and play sound on the second (every 1s)
            if (currentTicksLeft % 20 == 0) {
              showFlagReturnTopParticles(team, dropLocation, secondsLeft);
            }

            // Return the flag when timer expires
            if (currentTicksLeft <= 0) {
              returnFlag(team, true);
              this.cancel();
              flagAutoReturnTasks.remove(team);
              flagAutoReturnTimers.remove(team);
            }

            // Decrement by 10 ticks for the next run
            ticksRemaining.addAndGet(-10);
          }
        }.runTaskTimer(Main.getInstance(), 10L, 10L); // Run every half-second (10 ticks)

    flagAutoReturnTasks.put(team, autoReturnTask);
  }

  public void cancelFlagAutoReturnTimer(CTFTeam team) {
    if (!flagAutoReturnTasks.containsKey(team)) {
      return;
    }
    BukkitTask task = flagAutoReturnTasks.remove(team);
    if (task != null && !task.isCancelled()) {
      task.cancel();
    }
    flagAutoReturnTimers.remove(team);
  }

  private void showFlagReturnTopParticles(
      CTFTeam team, Location flagLocation, int secondsRemaining) {
    if (flagLocation == null || flagLocation.getWorld() == null) {
      return;
    }

    World world = flagLocation.getWorld();

    Particle particleType = team == CTFTeam.RED ? Particle.FLAME : Particle.SOUL_FIRE_FLAME;
    Location particleLoc = flagLocation.clone().add(0.5, 1.8, 0.5);

    // Create a tight ring of 15 particles, one disappears each second
    double topRadius = 0.6; // Smaller and tighter radius
    for (int i = 0; i < secondsRemaining; i++) {
      double angle = (i / 15.0) * 2 * Math.PI;
      double x = particleLoc.getX() + Math.cos(angle) * topRadius;
      double z = particleLoc.getZ() + Math.sin(angle) * topRadius;
      Location ringLoc = new Location(world, x, particleLoc.getY(), z);

      world.spawnParticle(particleType, ringLoc, 3, 0.02, 0.02, 0.02, 0);
    }

    // Play warning sound when time is running low
    if (secondsRemaining > 0 && secondsRemaining <= 5) {
      world.playSound(
          flagLocation, Sound.BLOCK_NOTE_BLOCK_HAT, 0.5f, 1.0f + (5 - secondsRemaining) * 0.2f);
    }
  }

  private void showFlagReturnGroundCircle(CTFTeam team, Location flagLocation) {
    if (flagLocation == null || flagLocation.getWorld() == null) {
      return;
    }

    World world = flagLocation.getWorld();
    // Draw a circle at the base showing the sneak radius (2 blocks)
    Location baseLoc = flagLocation.clone().add(0.5, 0.1, 0.5);
    double sneakRadius = 2.0;
    int circlePoints = 20;

    for (int i = 0; i < circlePoints; i++) {
      double angle = (i / (double) circlePoints) * 2 * Math.PI;
      double x = baseLoc.getX() + Math.cos(angle) * sneakRadius;
      double z = baseLoc.getZ() + Math.sin(angle) * sneakRadius;
      Location circleLoc = new Location(world, x, baseLoc.getY(), z);

      // Use green particles for the sneak radius indicator
      world.spawnParticle(
          Particle.DUST, circleLoc, 1, 0, 0, 0, 0, new Particle.DustOptions(team.getColor(), 1));
    }
  }

  private void playFlagReturnAnimation(Location location, CTFTeam team) {
    if (location == null || location.getWorld() == null) {
      return;
    }

    World world = location.getWorld();
    Location center = location.clone().add(0.5, 0, 0.5);

    // Create an upward spiral of particles
    new BukkitRunnable() {
      int ticks = 0;
      final int maxTicks = 30; // 1.5 seconds

      @Override
      public void run() {
        if (ticks >= maxTicks) {
          // Final burst at the end
          Color color = team == CTFTeam.RED ? org.bukkit.Color.RED : org.bukkit.Color.BLUE;
          for (int i = 0; i < 20; i++) {
            double angle = (i / 20.0) * 2 * Math.PI;
            double radius = 1.0;
            double x = center.getX() + Math.cos(angle) * radius;
            double z = center.getZ() + Math.sin(angle) * radius;
            Location burstLoc = new Location(world, x, center.getY() + 1, z);

            world.spawnParticle(
                Particle.DUST, burstLoc, 3, 0.1, 0.1, 0.1, new Particle.DustOptions(color, 1.2f));
          }
          world.spawnParticle(
              Particle.FIREWORK, center.clone().add(0, 1, 0), 10, 0.3, 0.3, 0.3, 0.1);

          this.cancel();
          return;
        }

        // Spiral particles moving upward
        double height = (ticks / (double) maxTicks) * 2.5;
        double angle = ticks * 0.5;

        for (int i = 0; i < 2; i++) {
          double spiralAngle = angle + (i * Math.PI);
          double radius = 0.5 + (height * 0.2);
          double x = center.getX() + Math.cos(spiralAngle) * radius;
          double z = center.getZ() + Math.sin(spiralAngle) * radius;
          Location spiralLoc = new Location(world, x, center.getY() + height, z);

          Color color = team == CTFTeam.RED ? org.bukkit.Color.RED : org.bukkit.Color.BLUE;
          world.spawnParticle(
              Particle.DUST, spiralLoc, 1, 0.05, 0.05, 0.05, new Particle.DustOptions(color, 1.0f));
        }

        ticks++;
      }
    }.runTaskTimer(Main.getInstance(), 0L, 1L);
  }

  private void playFlagReturnSound(Location location) {
    if (location == null || location.getWorld() == null) {
      return;
    }

    World world = location.getWorld();

    // Play a distinct "return" sound with a magical chime
    world.playSound(location, Sound.ITEM_TRIDENT_RETURN, 1.2f, 1.0f);
    world.playSound(location, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 1.2f);

    // Delayed sparkle for emphasis
    Bukkit.getScheduler()
        .scheduleSyncDelayedTask(
            Main.getInstance(),
            () -> {
              world.playSound(location, Sound.ENTITY_FIREWORK_ROCKET_TWINKLE, 0.8f, 1.5f);
            },
            8L);
  }

  public void startFlagReturnCheckTask() {
    if (flagReturnCheckTask != null && !flagReturnCheckTask.isCancelled()) {
      flagReturnCheckTask.cancel();
    }

    flagReturnCheckTask =
        new BukkitRunnable() {
          @Override
          public void run() {
            // Check each team's dropped flag
            for (CTFTeam team : CTFTeam.values()) {
              Location flagLocation = droppedFlagLocations.get(team);
              if (flagLocation == null) {
                continue;
              }

              FlagStatus flagStatus =
                  switch (team) {
                    case RED -> redTeamFlag;
                    case BLUE -> blueTeamFlag;
                  };

              // Only check if flag is actually dropped
              if (flagStatus != FlagStatus.DROPPED) {
                continue;
              }

              // Check for sneaking teammates near the flag
              for (Player player : match.getLobby().getPlayers()) {
                if (!player.isOnline() || !player.isSneaking()) {
                  // Player stopped sneaking, reset their timer
                  if (playerSneakTimers.containsKey(player.getUniqueId())) {
                    cancelPlayerSneakTimer(player);
                  }
                  continue;
                }

                // Skip spectators
                if (spectatorCameraManager != null && spectatorCameraManager.isSpectating(player)) {
                  continue;
                }

                CTFTeam playerTeam = match.getPlayerTeam(player);
                if (playerTeam != team) {
                  // Not their team's flag
                  continue;
                }

                // Check remaining time on auto-return timer
                AtomicInteger timerRef = flagAutoReturnTimers.get(team);
                if (timerRef != null) {
                  int ticksRemaining = timerRef.get();
                  int secondsRemaining = ticksRemaining / 20;

                  // Prevent sneak returning if less than 3 seconds remain
                  if (secondsRemaining < 3) {
                    // Cancel any ongoing sneak timer
                    if (playerSneakTimers.containsKey(player.getUniqueId())) {
                      cancelPlayerSneakTimer(player);
                    }
                    continue;
                  }
                }

                // Check if player is close enough to the flag (2 block radius)
                double distance = player.getLocation().distance(flagLocation);
                if (distance <= 2.0) {
                  startPlayerSneakTimer(player, team, flagLocation);
                } else {
                  // Player moved away, cancel their timer
                  if (playerSneakTimers.containsKey(player.getUniqueId())) {
                    cancelPlayerSneakTimer(player);
                  }
                }
              }
            }
          }
        }.runTaskTimer(Main.getInstance(), 0L, 5L); // Check every 5 ticks
  }

  private void startPlayerSneakTimer(Player player, CTFTeam team, Location flagLocation) {
    UUID playerId = player.getUniqueId();

    // Initialize timer if not already tracking
    if (!playerSneakTimers.containsKey(playerId)) {
      playerSneakTimers.put(playerId, 0);

      // Start a task to increment the timer
      BukkitTask timerTask =
          new BukkitRunnable() {
            @Override
            public void run() {
              if (!player.isOnline()
                  || !player.isSneaking()
                  || player.getLocation().distance(flagLocation) > 2.0) {
                // Player stopped sneaking or moved away, cancel timer
                cancelPlayerSneakTimer(player);
                this.cancel();
                return;
              }

              int currentTime = playerSneakTimers.getOrDefault(playerId, 0);
              currentTime += 5; // Increment by 5 ticks (0.25 seconds)
              playerSneakTimers.put(playerId, currentTime);

              // Show progress with action bar progress bar and particles
              // 3 seconds * 4 blocks per second = 12 total blocks
              // Fills 1 block every 5 ticks (quarter second)
              int totalBars = 12;
              int filledBars = currentTime / 5; // Every 5 ticks = 1 filled bar
              int emptyBars = totalBars - filledBars;

              StringBuilder progressBar = new StringBuilder();
              if (filledBars < totalBars) {
                // Create progress bar with format: &f[(team color)████████████&7████&f]
                progressBar.append("&f[");
                progressBar.append(team.getColorCode()); // Team color for filled bars
                for (int i = 0; i < filledBars; i++) {
                  progressBar.append("█");
                }
                progressBar.append("&7"); // Gray color for empty bars
                for (int i = 0; i < emptyBars; i++) {
                  progressBar.append("█");
                }
                progressBar.append("&f]");

                player.sendActionBar(TextUtil.format(progressBar.toString()));

                // Spawn progress particles
                Color color = team == CTFTeam.RED ? org.bukkit.Color.RED : org.bukkit.Color.BLUE;
                Location particleLoc = player.getLocation().add(0, 1, 0);
                player
                    .getWorld()
                    .spawnParticle(
                        Particle.DUST,
                        particleLoc,
                        3,
                        0.3,
                        0.3,
                        0.3,
                        new Particle.DustOptions(color, 0.8f));
              }

              // Check if 3 seconds have passed (60 ticks)
              if (currentTime >= 60) {
                // Return the flag!
                player.sendActionBar(TextUtil.format(progressBar.toString()));
                returnFlag(team, true);
                cancelPlayerSneakTimer(player);
                this.cancel();
              }
            }
          }.runTaskTimer(Main.getInstance(), 5L, 5L); // Run every 5 ticks

      playerSneakTasks.put(playerId, timerTask);
    }
  }

  private void cancelPlayerSneakTimer(Player player) {
    UUID playerId = player.getUniqueId();
    playerSneakTimers.remove(playerId);

    BukkitTask task = playerSneakTasks.remove(playerId);
    if (task != null && !task.isCancelled()) {
      task.cancel();
    }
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

    // Cancel capture point tasks
    if (capturePointTask != null) {
      try {
        if (!capturePointTask.isCancelled()) {
          capturePointTask.cancel();
        }
      } catch (Exception e) {
        Main.severe("Error cancelling capture point task in CTFPVPPhase");
        e.printStackTrace();
      }
      capturePointTask = null;
    }

    if (buffApplicationTask != null) {
      try {
        if (!buffApplicationTask.isCancelled()) {
          buffApplicationTask.cancel();
        }
      } catch (Exception e) {
        Main.severe("Error cancelling buff application task in CTFPVPPhase");
        e.printStackTrace();
      }
      buffApplicationTask = null;
    }

    // Clean up capture points
    if (capturePoint1 != null) {
      try {
        capturePoint1.cleanup();
      } catch (Exception e) {
        Main.severe("Error cleaning up capture point 1 in CTFPVPPhase");
        e.printStackTrace();
      }
    }

    if (capturePoint2 != null) {
      try {
        capturePoint2.cleanup();
      } catch (Exception e) {
        Main.severe("Error cleaning up capture point 2 in CTFPVPPhase");
        e.printStackTrace();
      }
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

    // Clear damage tracker
    try {
      damageTracker.clearAll();
    } catch (Exception e) {
      Main.severe("Error clearing damage tracker in CTFPVPPhase");
      e.printStackTrace();
    }

    // Clear spectator camera manager
    try {
      if (spectatorCameraManager != null) {
        spectatorCameraManager.cleanup();
      }
    } catch (Exception e) {
      Main.severe("Error clearing spectator camera manager in CTFPVPPhase");
      e.printStackTrace();
    }

    // Cancel flag return check task
    if (flagReturnCheckTask != null) {
      try {
        if (!flagReturnCheckTask.isCancelled()) {
          flagReturnCheckTask.cancel();
        }
      } catch (Exception e) {
        Main.severe("Error cancelling flag return check task in CTFPVPPhase");
        e.printStackTrace();
      }
      flagReturnCheckTask = null;
    }

    // Cancel flag idle animation task
    if (flagIdleAnimationTask != null) {
      try {
        if (!flagIdleAnimationTask.isCancelled()) {
          flagIdleAnimationTask.cancel();
        }
      } catch (Exception e) {
        Main.severe("Error cancelling flag idle animation task in CTFPVPPhase");
        e.printStackTrace();
      }
      flagIdleAnimationTask = null;
    }

    // Clear spawn glowing block displays
    for (CTFTeam team : CTFTeam.values()) {
      try {
        removeSpawnGlow(team);
      } catch (Exception e) {
        Main.severe("Error removing spawn glow for team " + team + " in CTFPVPPhase");
        e.printStackTrace();
      }
    }

    // Clear all dropped flag text displays
    for (CTFTeam team : CTFTeam.values()) {
      try {
        removeDroppedFlagTextDisplay(team);
      } catch (Exception e) {
        Main.severe(
            "Error removing dropped flag text display for team " + team + " in CTFPVPPhase");
        e.printStackTrace();
      }
    }

    // Cancel all flag auto-return timers
    for (BukkitTask task : flagAutoReturnTasks.values()) {
      try {
        if (task != null && !task.isCancelled()) {
          task.cancel();
        }
      } catch (Exception e) {
        Main.severe("Error cancelling flag auto-return task in CTFPVPPhase");
        e.printStackTrace();
      }
    }
    flagAutoReturnTasks.clear();
    flagAutoReturnTimers.clear();

    // Cancel all player sneak timers
    for (BukkitTask task : playerSneakTasks.values()) {
      try {
        if (task != null && !task.isCancelled()) {
          task.cancel();
        }
      } catch (Exception e) {
        Main.severe("Error cancelling player sneak task in CTFPVPPhase");
        e.printStackTrace();
      }
    }
    playerSneakTasks.clear();
    playerSneakTimers.clear();
    droppedFlagLocations.clear();
  }

  // ========== Getters ==========

  public DamageTracker getDamageTracker() {
    return damageTracker;
  }

  public SpectatorCameraManager getSpectatorCameraManager() {
    return spectatorCameraManager;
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
