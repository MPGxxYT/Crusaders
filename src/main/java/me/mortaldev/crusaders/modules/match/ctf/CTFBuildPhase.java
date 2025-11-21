package me.mortaldev.crusaders.modules.match.ctf;

import java.util.*;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.CTFConfig;
import me.mortaldev.crusaders.configs.PhaseConfig;
import me.mortaldev.crusaders.configs.SidebarConfig;
import me.mortaldev.crusaders.configs.components.BuildingComponentConfig;
import me.mortaldev.crusaders.modules.match.components.SpawnComponent;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import me.mortaldev.crusaders.modules.match.core.MatchPhase;
import me.mortaldev.crusaders.modules.sidebar.ISidebarContext;
import me.mortaldev.crusaders.modules.sidebar.Placeholder;
import me.mortaldev.crusaders.modules.sidebar.PlaceholderData;
import me.mortaldev.crusaders.modules.sidebar.SidebarGroup;
import me.mortaldev.crusaders.modules.template.Template;
import me.mortaldev.crusaders.modules.template.TemplatePoint;
import me.mortaldev.crusaders.utils.TextUtil;
import me.mortaldev.crusaders.utils.Utils;
import net.kyori.adventure.text.Component;
import org.bukkit.*;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Rotatable;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/**
 * Component-based CTF Build Phase. Delegates to components for spawning, team management, and
 * building. Focuses on timer management, announcements, and UI.
 */
public class CTFBuildPhase implements MatchPhase<CTFContext>, ISidebarContext {

  private final SidebarGroup sidebarGroup = new SidebarGroup(this);
  private final PlaceholderData placeholderData = new PlaceholderData();
  private Map<Location, BlockData> wallBlocks = new HashMap<>();
  private BukkitTask timerTask;
  private PhaseConfig phaseConfig;
  private BuildingComponentConfig buildingConfig;
  private CTFConfig ctfConfig;

  // Flag glow displays - maps team to their glow display
  private final Map<CTFTeam, BlockDisplay> flagGlowDisplays = new EnumMap<>(CTFTeam.class);

  @Override
  public void start(CTFContext context) {
    phaseConfig = PhaseConfig.getInstance();
    buildingConfig = BuildingComponentConfig.getInstance();
    ctfConfig = CTFConfig.getInstance();

    // Setup sidebar
    setupSidebar(context);

    // Place dividing walls
    placeWalls(context);

    // Spawns players and equips classes.
    setupPlayers(context);

    // Create flag glow displays for each team
    createFlagGlowDisplays(context);

    // Announce phase start
    announceStart(context);

    // Start countdown timer
    beginTimer(context);
  }

  private void setupPlayers(CTFContext context) {
    TeamComponent<CTFTeam, CTFContext> teamComponent = context.getTeamComponent();
    SpawnComponent<CTFTeam, CTFContext> spawnComponent = context.getSpawnComponent();
    Optional<CTFMatch> match = context.getData("match");
    if (match.isEmpty()) {
      Main.warn("Failed to setup players, no match found.");
      return;
    }
    CTFMatch ctfMatch = match.get();
    for (CTFTeam team : CTFTeam.values()) {
      for (Player player : teamComponent.getTeamPlayers(team)) {
        spawnComponent.spawnPlayer(player, team);
        ctfMatch.equipClass(player, team);
      }
    }

  }

  @Override
  public void end(CTFContext context) {
    // Remove walls
    Utils.revertBlocks(wallBlocks);
    wallBlocks.clear();

    // Cancel timer
    if (timerTask != null && !timerTask.isCancelled()) {
      timerTask.cancel();
      timerTask = null;
    }

    // Clean up flag glow displays
    cleanupFlagGlowDisplays();

    // Clear sidebar
    sidebarGroup.clear();

    // Clear tab footer
    for (Player player : context.getLobby().getPlayers()) {
      player.sendPlayerListFooter(Component.empty());
    }

    Main.debugLog("Build phase ended for lobby: " + context.getLobby().getId());
  }

  // ========== Sidebar Setup ==========

  private void setupSidebar(CTFContext context) {
    TeamComponent<CTFTeam, CTFContext> teamComp = context.getTeamComponent();
    if (teamComp == null) {
      Main.warn("TeamComponent not found in CTFContext");
      return;
    }

    SpawnComponent<CTFTeam, CTFContext> spawnComp = context.getSpawnComponent();
    if (spawnComp == null) {
      Main.warn("SpawnComponent not found in CTFContext");
      return;
    }

    placeholderData.updateData(Placeholder.MAP_NAME, context.getLobby().getMap().getDisplayName());
    placeholderData.updateData(
        Placeholder.UPDATING_MESSAGE, "&7" + phaseConfig.getBuildDuration() + " second(s)");

    for (Player player : context.getLobby().getPlayers()) {
      // Add to sidebar
      sidebarGroup.addPlayer(player);

      // Re-apply team formatting after sidebar changes scoreboard
      teamComp.setupPlayerTeamFormatting(player, context.getLobby());

      // Update player's team display
      CTFTeam playerTeam = teamComp.getPlayerTeam(player);
      if (playerTeam != null) {
        sidebarGroup.updatePlayer(
            player,
            Placeholder.PLAYER_TEAM,
            playerTeam.getColorCode() + "&l" + playerTeam.getDisplayName());
      }

      // Spawn player at team spawn
      Location spawnLoc = spawnComp.getPlayerSpawnLocation(player);
      if (spawnLoc != null) {
        player.teleport(spawnLoc);
      }
    }
  }

  // ========== Wall Placement ==========

  private void placeWalls(CTFContext context) {
    Template template = context.getLobby().getMap().getTemplate();
    World world = context.getLobby().getWorld();

    Location corner1 =
        template.getPointWithWorld(buildingConfig.getWallCorners().get(0), world).getLocation();
    Location corner2 =
        template.getPointWithWorld(buildingConfig.getWallCorners().get(1), world).getLocation();

    wallBlocks =
        Utils.setBlocksInRegion(
            corner1, corner2, buildingConfig.getWallMaterial(), new HashSet<>(), 1);

    Main.debugLog("Placed " + wallBlocks.size() + " wall blocks for build phase");
  }

  // ========== Announcements ==========

  private void announceStart(CTFContext context) {
    int buildTime = phaseConfig.getBuildDuration();
    String timeDisplay = formatTime(buildTime);

    for (Player player : context.getLobby().getPlayers()) {
      player.sendMessage(TextUtil.format("&8&m                                           "));
      player.sendMessage(TextUtil.format("&a&lBUILD MODE STARTED!"));
      player.sendMessage(TextUtil.format("&7You have &a" + timeDisplay + " &7to prepare!"));
      player.sendMessage(TextUtil.format("&8&m                                           "));
      player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.5f);

      // Initial tab footer
      player.sendPlayerListFooter(
          TextUtil.format(
              "&8&m                    &r\n"
                  + "&a&lBuild Time: "
                  + timeDisplay
                  + "\n"
                  + "&8&m                    "));
    }
  }

  // ========== Timer ==========

  private void beginTimer(CTFContext context) {
    timerTask =
        new BukkitRunnable() {
          private int timeRemaining = phaseConfig.getBuildDuration();
          private final List<Integer> warningTimes = phaseConfig.getBuildCountdownWarnings();

          @Override
          public void run() {
            // Check if match ended
            if (context.isEnded()) {
              cancel();
              return;
            }

            // Time's up - transition to next phase
            if (timeRemaining <= 0) {
              announcePhaseTransition(context);
              // Get the match from context to call nextPhase
              context
                  .getData("match")
                  .ifPresent(
                      match -> {
                        if (match instanceof CTFMatch ctfMatch) {
                          ctfMatch.nextPhase();
                        }
                      });
              cancel();
              return;
            }

            // Update displays
            updateTimerDisplays(context, timeRemaining);

            // Send warning messages at configured times
            if (warningTimes.contains(timeRemaining)) {
              sendWarningMessage(context, timeRemaining);
            }

            timeRemaining--;
          }
        }.runTaskTimer(Main.getInstance(), 0L, 20L);
  }

  private void updateTimerDisplays(CTFContext context, int timeRemaining) {
    String timeDisplay = formatTime(timeRemaining);
    String colorCode = getColorCode(timeRemaining);

    // Update sidebar
    String sidebarMessage = "&7" + timeRemaining + " second(s)";
    placeholderData.updateData(Placeholder.UPDATING_MESSAGE, sidebarMessage);
    sidebarGroup.updateAll(Placeholder.UPDATING_MESSAGE, sidebarMessage);

    // Update all players
    for (Player player : context.getLobby().getPlayers()) {

      // Tab footer
      player.sendPlayerListFooter(
          TextUtil.format(
              "&8&m                    &r\n"
                  + colorCode
                  + "&lBuild Time: "
                  + timeDisplay
                  + "\n"
                  + "&8&m                    "));
    }
  }

  private void sendWarningMessage(CTFContext context, int timeRemaining) {
    String message = ctfConfig.getMessageTimeWarning().replace("{time}", timeRemaining + "s");
    if (message.isEmpty()) {
      return;
    }

    Sound sound = getWarningSound(timeRemaining);
    float pitch = getWarningPitch(timeRemaining);

    for (Player player : context.getLobby().getPlayers()) {
      player.sendMessage(TextUtil.format(message));
      player.playSound(player.getLocation(), sound, 1.0f, pitch);
    }
  }

  private void announcePhaseTransition(CTFContext context) {
    for (Player player : context.getLobby().getPlayers()) {
      player.sendMessage(TextUtil.format("&c&lTIME TO FIGHT!"));
      player.playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.5f, 1.0f);
    }
  }

  // ========== Player Rejoin ==========

  @Override
  public void handlePlayerRejoin(Player player, CTFContext context) {
    Main.debugLog("Handling player rejoin in Build phase for: " + player.getName());

    // Get components
    TeamComponent<CTFTeam, CTFContext> teamComp = context.getTeamComponent();
    SpawnComponent<CTFTeam, CTFContext> spawnComp = context.getSpawnComponent();
    Optional<CTFMatch> matchOpt = context.getData("match");

    if (teamComp == null || spawnComp == null || matchOpt.isEmpty()) {
      Main.warn("Missing components during player rejoin for " + player.getName());
      return;
    }

    CTFMatch match = matchOpt.get();
    CTFTeam playerTeam = teamComp.getPlayerTeam(player);

    if (playerTeam == null) {
      Main.warn("Player " + player.getName() + " has no team during rejoin");
      return;
    }

    // Add to sidebar
    sidebarGroup.addPlayer(player);

    // Setup team formatting
    teamComp.setupPlayerTeamFormatting(player, context.getLobby());

    // Update player's team display in sidebar
    sidebarGroup.updatePlayer(
        player,
        Placeholder.PLAYER_TEAM,
        playerTeam.getColorCode() + "&l" + playerTeam.getDisplayName());

    // Spawn the player at their team spawn
    spawnComp.spawnPlayer(player, playerTeam);

    // Equip their class
    match.equipClass(player, playerTeam);

    Main.debugLog("Player " + player.getName() + " successfully rejoined Build phase");

    // Show the flag glow display for the rejoining player's team
    updateFlagGlowVisibilityForPlayer(player, playerTeam);
  }

  // ========== Flag Glow Display ==========

  /**
   * Creates glowing BlockDisplays around each team's flag location.
   * Each display is only visible to players on that team.
   */
  private void createFlagGlowDisplays(CTFContext context) {
    TeamComponent<CTFTeam, CTFContext> teamComp = context.getTeamComponent();
    World world = context.getLobby().getWorld();
    Template template = context.getLobby().getMap().getTemplate();

    if (teamComp == null || world == null) {
      Main.warn("Cannot create flag glow displays - missing components");
      return;
    }

    // Create a glow display for each team's flag
    for (CTFTeam team : CTFTeam.values()) {
      // Get flag spawn location from template
      TemplatePoint flagPoint =
          template.getPointWithWorld(team.getDisplayName().toLowerCase() + "Flag", world);
      if (flagPoint == null) {
        Main.warn("Cannot find flag location for team " + team.name());
        continue;
      }

      Location flagLocation = flagPoint.getLocation();
      if (flagLocation == null) {
        continue;
      }

      // Get the flag's facing direction
      TemplatePoint ultSpawn = template.getPointWithWorld("ultSpawn", world);
      Location ultLocation = ultSpawn.getLocation();
      float yaw = getYawFromDirection(ultLocation, flagLocation);
      BlockFace face = getBlockFaceFromYaw(yaw);

      // Create the glow display at the flag location
      Location displayLocation = flagLocation.clone().add(0.5, 0, 0.5);
      displayLocation.setYaw(yaw);

      BlockDisplay glowDisplay =
          world.spawn(
              displayLocation,
              BlockDisplay.class,
              display -> {
                // Use the team's flag material with proper rotation
                BlockData blockData =
                    Bukkit.createBlockData(
                        team.getFlagMaterial(),
                        data -> {
                          if (data instanceof Rotatable rotatable) {
                            rotatable.setRotation(face);
                          }
                        });
                display.setBlock(blockData);

                // Center the display on the flag location
                Vector3f translation = new Vector3f(-0.5f, 0, -0.5f);
                Vector3f scaleVec = new Vector3f(1, 1, 1);
                Transformation transformation =
                    new Transformation(
                        translation,
                        new AxisAngle4f(0, 0, 0, 1),
                        scaleVec,
                        new AxisAngle4f(0, 0, 0, 1));
                display.setTransformation(transformation);

                // Make it glow with team color
                display.setGlowing(true);
                display.setGlowColorOverride(team.getColor());
                display.setBrightness(new Display.Brightness(15, 15));
                display.setViewRange(64.0f);
              });

      flagGlowDisplays.put(team, glowDisplay);

      // Hide the display from all players initially
      for (Player player : world.getPlayers()) {
        player.hideEntity(Main.getInstance(), glowDisplay);
      }

      // Show the display only to players on this team
      for (Player player : teamComp.getTeamPlayers(team)) {
        player.showEntity(Main.getInstance(), glowDisplay);
      }
    }

    Main.debugLog("Created flag glow displays for build phase");
  }

  /** Gets the yaw angle from one location to another. */
  private float getYawFromDirection(Location location1, Location location) {
    double dx = location1.getX() - location.getX();
    double dz = location1.getZ() - location.getZ();

    double yaw = Math.toDegrees(Math.atan2(-dx, dz));

    if (yaw < 0) {
      yaw += 360;
    }

    return (float) yaw;
  }

  /** Converts a yaw angle to a BlockFace direction. */
  private BlockFace getBlockFaceFromYaw(double yaw) {
    yaw = yaw % 360;
    if (yaw < 0) yaw += 360;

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

  /**
   * Updates flag glow visibility for a specific player (used for rejoining players).
   */
  private void updateFlagGlowVisibilityForPlayer(Player player, CTFTeam playerTeam) {
    for (Map.Entry<CTFTeam, BlockDisplay> entry : flagGlowDisplays.entrySet()) {
      CTFTeam team = entry.getKey();
      BlockDisplay display = entry.getValue();

      if (display == null || display.isDead()) {
        continue;
      }

      if (team == playerTeam) {
        player.showEntity(Main.getInstance(), display);
      } else {
        player.hideEntity(Main.getInstance(), display);
      }
    }
  }

  /**
   * Cleans up all flag glow displays.
   */
  private void cleanupFlagGlowDisplays() {
    // Remove all displays
    for (BlockDisplay display : flagGlowDisplays.values()) {
      if (display != null && !display.isDead()) {
        display.remove();
      }
    }
    flagGlowDisplays.clear();

    Main.debugLog("Cleaned up flag glow displays");
  }

  // ========== Helper Methods ==========

  private String formatTime(int seconds) {
    int minutes = seconds / 60;
    int remainingSeconds = seconds % 60;
    if (minutes > 0) {
      return String.format("%d:%02d", minutes, remainingSeconds);
    } else {
      return String.valueOf(remainingSeconds);
    }
  }

  private String getColorCode(int timeRemaining) {
    if (timeRemaining <= 10) {
      return "&c"; // Red for last 10 seconds
    } else if (timeRemaining <= 30) {
      return "&6"; // Gold for last 30 seconds
    } else {
      return "&a"; // Green otherwise
    }
  }

  private Sound getWarningSound(int timeRemaining) {
    if (timeRemaining <= 5) {
      return Sound.BLOCK_NOTE_BLOCK_HAT;
    } else if (timeRemaining <= 10) {
      return Sound.BLOCK_NOTE_BLOCK_PLING;
    } else {
      return Sound.BLOCK_NOTE_BLOCK_PLING;
    }
  }

  private float getWarningPitch(int timeRemaining) {
    if (timeRemaining <= 5) {
      return 2.0f;
    } else if (timeRemaining <= 10) {
      return 2.0f;
    } else if (timeRemaining <= 30) {
      return 1.7f;
    } else {
      return 1.5f;
    }
  }

  // ========== ISidebarContext Implementation ==========

  @Override
  public String getContextId() {
    return "ctfbuildphase";
  }

  @Override
  public List<String> getSidebarLines() {
    return SidebarConfig.getInstance().getCtfBuildSidebarText();
  }

  @Override
  public String getSidebarTitle() {
    return SidebarConfig.getInstance().getCtfBuildSidebarTitle();
  }

  @Override
  public PlaceholderData getInitialPlaceholderData(Player player) {
    return placeholderData;
  }
}
