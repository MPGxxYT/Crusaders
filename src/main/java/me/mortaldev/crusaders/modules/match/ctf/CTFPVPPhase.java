package me.mortaldev.crusaders.modules.match.ctf;

import java.util.*;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.CTFConfig;
import me.mortaldev.crusaders.configs.PhaseConfig;
import me.mortaldev.crusaders.configs.SidebarConfig;
import me.mortaldev.crusaders.configs.components.CapturePointComponentConfig;
import me.mortaldev.crusaders.configs.components.ScoringComponentConfig;
import me.mortaldev.crusaders.modules.holos.Hologram;
import me.mortaldev.crusaders.modules.holos.HologramElement;
import me.mortaldev.crusaders.modules.holos.HologramManager;
import me.mortaldev.crusaders.modules.holos.HologramRow;
import me.mortaldev.crusaders.modules.match.SpectatorCameraManager;
import me.mortaldev.crusaders.modules.match.components.*;
import me.mortaldev.crusaders.modules.match.components.flag.FlagComponent;
import me.mortaldev.crusaders.modules.profile.stats.StatType;
import me.mortaldev.crusaders.modules.match.core.MatchPhase;
import me.mortaldev.crusaders.modules.sidebar.ISidebarContext;
import me.mortaldev.crusaders.modules.sidebar.Placeholder;
import me.mortaldev.crusaders.modules.sidebar.PlaceholderData;
import me.mortaldev.crusaders.modules.sidebar.SidebarGroup;
import me.mortaldev.crusaders.modules.spectator.SpectatorManager;
import me.mortaldev.crusaders.utils.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

/**
 * Component-based CTF PVP Phase. Delegates gameplay logic to components and focuses on UI, timers,
 * and phase coordination.
 */
public class CTFPVPPhase implements MatchPhase<CTFContext>, ISidebarContext {

  public static final double DISTANCE_TO_CAPTURE = 1.5;
  private final SidebarGroup sidebarGroup = new SidebarGroup(this);
  private final PlaceholderData placeholderData = new PlaceholderData();
  private BukkitTask gameTimerTask;
  private BukkitTask flagCaptureCheckTask;
  private SpectatorCameraManager spectatorCameraManager;
  private PhaseConfig phaseConfig;
  private CTFConfig ctfConfig;
  private CapturePointComponentConfig capturePointConfig;
  private ScoringComponentConfig scoringConfig;
  private int elapsedGameTime = 0;

  @Override
  public void start(CTFContext context) {
    phaseConfig = PhaseConfig.getInstance();
    ctfConfig = CTFConfig.getInstance();
    capturePointConfig = CapturePointComponentConfig.getInstance();
    scoringConfig = ScoringComponentConfig.getInstance();

    // Get components from context
    TeamComponent<CTFTeam, CTFContext> teamComp = context.getTeamComponent();
    FlagComponent<CTFTeam, CTFContext> flagComp = context.getFlagComponent();
    ScoringComponent<CTFTeam, CTFContext> scoringComp = context.getScoringComponent();
    SpawnComponent<CTFTeam, CTFContext> spawnComp = context.getSpawnComponent();
    CapturePointComponent<CTFTeam, CTFContext> captureComp = context.getCapturePointComponent();
    UltimateComponent<CTFContext> ultimateComponent = context.getUltimateComponent();

    if (teamComp == null
        || flagComp == null
        || scoringComp == null
        || spawnComp == null
        || ultimateComponent == null) {
      Main.severe("Critical components missing in CTFPVPPhase");
      return;
    }

    ultimateComponent.startUltimateTimer();

    // Setup spectator camera manager
    setupSpectatorCamera(context, teamComp, spawnComp);

    // Wire up spectator check for spawn component
    spawnComp.setSpectatorCheckProvider(
        player -> SpectatorManager.getInstance().isSpectating(player));

    // Wire up game time provider for spawn component
    spawnComp.setGameTimeProvider(() -> elapsedGameTime);

    // Setup capture points with buffs
    if (capturePointConfig.isEnabled()) {
      setupCapturePoints(context, captureComp);
      // Note: Capture points are already protected during match start from template data
    }

    // Setup sidebar
    setupSidebar(context, teamComp, scoringComp, flagComp, captureComp);

    // Announce phase start
    announceStart(context);

    // Start game timer
    beginGameTimer(context);

    // Start flag capture check
    startFlagCaptureCheck(context);

    Main.debugLog("PVP phase started for lobby: " + context.getLobby().getId());
  }

  @Override
  public void end(CTFContext context) {
    // Cancel game timer
    if (gameTimerTask != null && !gameTimerTask.isCancelled()) {
      gameTimerTask.cancel();
      gameTimerTask = null;
    }

    // Cancel flag capture check
    if (flagCaptureCheckTask != null && !flagCaptureCheckTask.isCancelled()) {
      flagCaptureCheckTask.cancel();
      flagCaptureCheckTask = null;
    }

    // Cleanup spectator camera
    if (spectatorCameraManager != null) {
      // spectatorCameraManager.cleanup(); // Add cleanup method if needed
      spectatorCameraManager = null;
    }

    // Clear sidebar
    sidebarGroup.clear();

    // Clear tab footer
    for (Player player : context.getLobby().getPlayers()) {
      player.sendPlayerListFooter(Component.empty());
    }

    Main.debugLog("PVP phase ended for lobby: " + context.getLobby().getId());
  }

  // ========== Setup Methods ==========

  private void setupSpectatorCamera(
      CTFContext context,
      TeamComponent<CTFTeam, CTFContext> teamComp,
      SpawnComponent<CTFTeam, CTFContext> spawnComp) {
    // Get spawn location for respawning
    spectatorCameraManager =
        new SpectatorCameraManager(
            context.getLobby(),
            player -> {
              // Get teammates for spectator cycling
              CTFTeam team = teamComp.getPlayerTeam(player);
              if (team == null) {
                return new HashSet<>();
              }
              Set<Player> teammates = new HashSet<>(teamComp.getTeamPlayers(team));
              teammates.remove(player);
              return teammates;
            },
            spawnComp::getPlayerSpawnLocation,
            player -> {
              // Get formatted team info for player
              CTFTeam team = teamComp.getPlayerTeam(player);
              if (team == null) {
                return "&7" + player.getName();
              }
              return team.getColorCode()
                  + "&l"
                  + team.getDisplayName()
                  + " "
                  + team.getColorCode()
                  + player.getName();
            });
  }

  private void setupCapturePoints(
      CTFContext context, CapturePointComponent<CTFTeam, CTFContext> captureComp) {
    TeamComponent<CTFTeam, CTFContext> teamComp = context.getTeamComponent();

    // Setup providers for capture point logic
    captureComp.setTeamColorProvider(CTFTeam::getColor);
    captureComp.setTeamNameProvider(CTFTeam::getDisplayName);
    captureComp.setTeamColorCodeProvider(CTFTeam::getColorCode);
    captureComp.setPlayerTeamProvider(teamComp::getPlayerTeam);
    captureComp.setTeamPlayersProvider(teamComp::getTeamPlayers);
    captureComp.setSpectatorCheckProvider(
        player -> SpectatorManager.getInstance().isSpectating(player));

    // Create buffs based on config
    List<PotionEffect> buffs = new ArrayList<>();
    if (capturePointConfig.isSpeedEnabled()) {
      buffs.add(
          new PotionEffect(
              PotionEffectType.SPEED,
              capturePointConfig.getSpeedDuration(),
              capturePointConfig.getSpeedAmplifier(),
              false,
              false));
    }
    if (capturePointConfig.isRegenerationEnabled()) {
      buffs.add(
          new PotionEffect(
              PotionEffectType.REGENERATION,
              capturePointConfig.getRegenerationDuration(),
              capturePointConfig.getRegenerationAmplifier(),
              false,
              false));
    }
    if (capturePointConfig.isResistanceEnabled()) {
      buffs.add(
          new PotionEffect(
              PotionEffectType.RESISTANCE,
              capturePointConfig.getResistanceDuration(),
              capturePointConfig.getResistanceAmplifier(),
              false,
              false));
    }

    // Register capture points from configuration
    List<Map<String, Object>> points = capturePointConfig.getPoints();
    Collections.shuffle(buffs);
    Queue<PotionEffect> buffsQueue = new ArrayDeque<>(buffs);
    for (Map<String, Object> pointMap : points) {
      String name = (String) pointMap.get("name");
      double radius = ((Number) pointMap.get("radius")).doubleValue();
      int captureTime = ((Number) pointMap.get("capture-time")).intValue();

      // Get location from template
      Location location =
          context
              .getLobby()
              .getMap()
              .getTemplate()
              .getPointWithWorld(name, context.getLobby().getWorld())
              .getLocation();

      // Register the capture point
      captureComp.registerCapturePoint(name, location, radius, captureTime, buffsQueue.poll());
    }
  }

  private void setupSidebar(
      CTFContext context,
      TeamComponent<CTFTeam, CTFContext> teamComp,
      ScoringComponent<CTFTeam, CTFContext> scoringComp,
      FlagComponent<CTFTeam, CTFContext> flagComp,
      CapturePointComponent<CTFTeam, CTFContext> captureComp) {

    placeholderData.updateData(Placeholder.MAP_NAME, context.getLobby().getMap().getDisplayName());

    // Initial scores
    updateScoreDisplay(scoringComp);

    // Initial flag status
    updateFlagDisplay(flagComp);

    // Initial flag status
    updateCapturePointDisplay(captureComp);

    // Add all players to sidebar
    for (Player player : context.getLobby().getPlayers()) {
      sidebarGroup.addPlayer(player);

      // Re-apply team formatting
      teamComp.setupPlayerTeamFormatting(player, context.getLobby());

      // Update player's team display
      CTFTeam playerTeam = teamComp.getPlayerTeam(player);
      if (playerTeam != null) {
        sidebarGroup.updatePlayer(
            player,
            Placeholder.PLAYER_TEAM,
            playerTeam.getColorCode() + "&l" + playerTeam.getDisplayName());
      }
    }
  }

  // ========== Announcements ==========

  private void announceStart(CTFContext context) {
    int gameLength = ctfConfig.getGameLength();
    String timeDisplay = formatTime(gameLength);

    for (Player player : context.getLobby().getPlayers()) {
      player.sendMessage(TextUtil.format("&8&m                                           "));
      player.sendMessage(TextUtil.format("&c&lPVP MODE STARTED!"));
      player.sendMessage(TextUtil.format("&8&m                                           "));
      player.playSound(player.getLocation(), Sound.ENTITY_WITHER_SPAWN, 1.0f, 1.0f);

      // Initial tab footer
      player.sendPlayerListFooter(
          TextUtil.format(
              "&8&m                    &r\n"
                  + "&c&lGame Time: "
                  + timeDisplay
                  + "\n"
                  + "&8&m                    "));
    }
  }

  // ========== Flag Capture Check ==========

  private void startFlagCaptureCheck(CTFContext context) {
    FlagComponent<CTFTeam, CTFContext> flagComp = context.getFlagComponent();
    TeamComponent<CTFTeam, CTFContext> teamComp = context.getTeamComponent();
    ScoringComponent<CTFTeam, CTFContext> scoringComp = context.getScoringComponent();

    if (flagComp == null || teamComp == null || scoringComp == null) {
      Main.warn("Cannot start flag capture check - missing components");
      return;
    }

    flagCaptureCheckTask =
        new BukkitRunnable() {
          @Override
          public void run() {
            // Check if match ended
            if (context.isEnded()) {
              cancel();
              return;
            }

            // Check each team for flag captures
            for (CTFTeam team : CTFTeam.values()) {
              checkFlagCapture(team, context, flagComp, teamComp, scoringComp);
            }
          }
        }.runTaskTimer(Main.getInstance(), 0L, 5L); // Check every 5 ticks (4 times per second)
  }

  private void checkFlagCapture(
      CTFTeam team,
      CTFContext context,
      FlagComponent<CTFTeam, CTFContext> flagComp,
      TeamComponent<CTFTeam, CTFContext> teamComp,
      ScoringComponent<CTFTeam, CTFContext> scoringComp) {

    // Get all players on this team
    Set<Player> teamPlayers = teamComp.getTeamPlayers(team);

    for (Player player : teamPlayers) {
      // Skip spectators
      if (SpectatorManager.getInstance().isSpectating(player)) {
        continue;
      }

      // Check if player is holding an enemy flag
      Optional<CTFTeam> heldFlagOpt = flagComp.getFlagHeldByPlayer(player);
      if (heldFlagOpt.isEmpty()) {
        continue;
      }

      CTFTeam heldFlagTeam = heldFlagOpt.get();

      // Can't score with own flag
      if (heldFlagTeam == team) {
        continue;
      }

      Location teamSpawnLocation = context.getSpawnComponent().getTeamSpawnLocation(team);
      if (teamSpawnLocation == null) {
        continue;
      }

      Location playerLocation = player.getLocation();

      // Check if both locations are in the same world
      if (playerLocation.getWorld() == null
          || teamSpawnLocation.getWorld() == null
          || !playerLocation.getWorld().equals(teamSpawnLocation.getWorld())) {
        continue;
      }

      // Check if player is within 1 block of their team spawn
      double distance = playerLocation.distance(teamSpawnLocation);
      if (distance <= DISTANCE_TO_CAPTURE) {
        // Score!
        handleFlagCapture(player, team, heldFlagTeam, context, flagComp, scoringComp);
      }
    }
  }

  private void handleFlagCapture(
      Player carrier,
      CTFTeam scoringTeam,
      CTFTeam capturedFlagTeam,
      CTFContext context,
      FlagComponent<CTFTeam, CTFContext> flagComp,
      ScoringComponent<CTFTeam, CTFContext> scoringComp) {

    // Delegate to match to handle scoring and flag return
    // The match will call onFlagCaptured callback which handles everything
    context
        .getData("match")
        .ifPresent(
            match -> {
              if (match instanceof CTFMatch ctfMatch) {
                ctfMatch.handleFlagCapture(scoringTeam, capturedFlagTeam, carrier);
              }
            });

    // Update sidebar displays
    updateScoreDisplay(scoringComp);
    updateFlagDisplay(flagComp);
  }

  private Location getFlagSpawnLocation(CTFTeam team, CTFContext context) {
    try {
      return context
          .getLobby()
          .getMap()
          .getTemplate()
          .getPointWithWorld(
              team.getDisplayName().toLowerCase() + "Flag", context.getLobby().getWorld())
          .getLocation();
    } catch (Exception e) {
      Main.warn(
          "Failed to get flag spawn location for team " + team.name() + ": " + e.getMessage());
      return null;
    }
  }

  // ========== Game Timer ==========

  private void beginGameTimer(CTFContext context) {
    gameTimerTask =
        new BukkitRunnable() {
          private int timeRemaining = ctfConfig.getGameLength();
          private final List<Integer> warningTimes = phaseConfig.getCombatCountdownWarnings();

          @Override
          public void run() {
            // Check if match ended
            if (context.isEnded()) {
              cancel();
              return;
            }

            // Time's up - end with draw or highest score wins
            if (timeRemaining <= 0) {
              handleTimeUp(context);
              cancel();
              return;
            }

            // Update elapsed game time
            elapsedGameTime = ctfConfig.getGameLength() - timeRemaining;

            // Update displays
            updateGameTimerDisplays(context, timeRemaining);

            // Send warning messages
            if (warningTimes.contains(timeRemaining)) {
              sendTimeWarning(context, timeRemaining);
            }

            timeRemaining--;
          }
        }.runTaskTimer(Main.getInstance(), 0L, 20L);
  }

  private void updateGameTimerDisplays(CTFContext context, int timeRemaining) {
    String timeDisplay = formatTime(timeRemaining);
    String colorCode = getTimeColorCode(timeRemaining);

    // Update sidebar
    placeholderData.updateData(Placeholder.UPDATING_MESSAGE, "&7" + timeRemaining + " second(s)");
    sidebarGroup.updateAll(Placeholder.UPDATING_MESSAGE, "&7" + timeRemaining + " second(s)");

    // Get match stats component
    MatchStatsComponent<CTFContext> statsComp = context.getMatchStatsComponent();

    // Update all players
    for (Player player : context.getLobby().getPlayers()) {
      // Get player's K/D/A
      int kills = statsComp != null ? statsComp.getInt(player, StatType.KILLS) : 0;
      int deaths = statsComp != null ? statsComp.getInt(player, StatType.DEATHS) : 0;
      int assists = statsComp != null ? statsComp.getInt(player, StatType.ASSISTS) : 0;

      // Tab footer with K/D/A
      player.sendPlayerListFooter(
          TextUtil.format(
              "&8&m                    &r\n"
                  + "&fK: &a" + kills + "  &fD: &c" + deaths + "  &fA: &e" + assists + "\n"
                  + colorCode
                  + "&lGame Time: "
                  + timeDisplay
                  + "\n"
                  + "&8&m                    "));
    }
  }

  private void sendTimeWarning(CTFContext context, int timeRemaining) {
    String message = getTimeWarningMessage(timeRemaining);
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

  private void handleTimeUp(CTFContext context) {
    // End the match - decideOutcome() in CTFMatch.end() will handle
    // announcing the winner/draw and giving rewards
    context
        .getData("match")
        .ifPresent(
            match -> {
              if (match instanceof CTFMatch ctfMatch) {
                ctfMatch.end();
              }
            });
  }

  // ========== Sidebar Updates ==========

  private void updateCapturePointDisplay(CapturePointComponent<CTFTeam, CTFContext> captureComp) {
    CapturePoint<CTFTeam, CTFContext> capturePoint1 = captureComp.getCapturePoint("capturePoint1");
    CapturePoint<CTFTeam, CTFContext> capturePoint2 = captureComp.getCapturePoint("capturePoint2");

    placeholderData.updateData(
        Placeholder.CAPTURE_POINT_STATUS_1, getCapturePointStatusString(capturePoint1));
    placeholderData.updateData(
        Placeholder.CAPTURE_POINT_STATUS_2, getCapturePointStatusString(capturePoint2));
    placeholderData.updateData(Placeholder.CAPTURE_POINT_TYPE_1, capturePoint1.getBuffName());
    placeholderData.updateData(Placeholder.CAPTURE_POINT_TYPE_2, capturePoint2.getBuffName());
  }

  public void updateCapturePointStatus(CapturePointComponent<CTFTeam, CTFContext> captureComp) {
    CapturePoint<CTFTeam, CTFContext> capturePoint1 = captureComp.getCapturePoint("capturePoint1");
    CapturePoint<CTFTeam, CTFContext> capturePoint2 = captureComp.getCapturePoint("capturePoint2");

    updateCapturePointHologram(captureComp, capturePoint1);
    updateCapturePointHologram(captureComp, capturePoint2);

    String status1 = getCapturePointStatusString(capturePoint1);
    String status2 = getCapturePointStatusString(capturePoint2);

    placeholderData.updateData(Placeholder.CAPTURE_POINT_STATUS_1, status1);
    placeholderData.updateData(Placeholder.CAPTURE_POINT_STATUS_2, status2);
    sidebarGroup.updateAll(Placeholder.CAPTURE_POINT_STATUS_1, status1);
    sidebarGroup.updateAll(Placeholder.CAPTURE_POINT_STATUS_2, status2);
  }

  private static void updateCapturePointHologram(
      CapturePointComponent<CTFTeam, CTFContext> captureComp,
      CapturePoint<CTFTeam, CTFContext> point) {
    CTFTeam controllingTeam = point.getControllingTeam();
    String teamName = "neutral";
    if (controllingTeam != null) {
      teamName = controllingTeam.getDisplayName().toLowerCase();
    }
    Main.debugLog(point.getBuffNameFormatted() + "_perk_" + teamName);
    Hologram hologram = captureComp.getHologramByPoint(point);
    Main.debugLog(hologram.getId());
    hologram.setRow(0, HologramRow.image(point.getBuffNameFormatted() + "_perk_" + teamName));
    HologramManager.getInstance().refresh(hologram);
  }

  private String getCapturePointStatusString(CapturePoint<CTFTeam, CTFContext> point) {
    CTFTeam controllingTeam = point.getControllingTeam();
    return controllingTeam == null
        ? "&fUncapped"
        : controllingTeam.getColorCode() + "&l" + controllingTeam.getDisplayName() + " Team";
  }

  public void updateScoreDisplay(ScoringComponent<CTFTeam, CTFContext> scoringComp) {
    int redScore = scoringComp.getScore(CTFTeam.RED);
    int blueScore = scoringComp.getScore(CTFTeam.BLUE);

    String redScoreString = CTFScore.fromNumber(redScore).getText();
    String blueScoreString = CTFScore.fromNumber(blueScore).getText();
    placeholderData.updateData(Placeholder.RED_SCORE, redScoreString);
    placeholderData.updateData(Placeholder.BLUE_SCORE, blueScoreString);
    sidebarGroup.updateAll(Placeholder.RED_SCORE, redScoreString);
    sidebarGroup.updateAll(Placeholder.BLUE_SCORE, blueScoreString);
  }

  public void updateFlagDisplay(FlagComponent<CTFTeam, CTFContext> flagComp) {
    String redFlagStatus = getFlagStatusText(CTFTeam.RED, flagComp);
    String blueFlagStatus = getFlagStatusText(CTFTeam.BLUE, flagComp);

    placeholderData.updateData(Placeholder.RED_FLAG_STATUS, redFlagStatus);
    placeholderData.updateData(Placeholder.BLUE_FLAG_STATUS, blueFlagStatus);
    sidebarGroup.updateAll(Placeholder.RED_FLAG_STATUS, redFlagStatus);
    sidebarGroup.updateAll(Placeholder.BLUE_FLAG_STATUS, blueFlagStatus);
  }

  private String getFlagStatusText(CTFTeam team, FlagComponent<CTFTeam, CTFContext> flagComp) {
    FlagComponent.FlagStatus status = flagComp.getFlagStatus(team);
    return status.getColorCode() + "&l" + status.getName();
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

  private String getTimeColorCode(int timeRemaining) {
    if (timeRemaining <= 30) {
      return "&c"; // Red for last 30 seconds
    } else if (timeRemaining <= 60) {
      return "&6"; // Gold for last minute
    } else {
      return "&a"; // Green otherwise
    }
  }

  private String getTimeWarningMessage(int timeRemaining) {
    if (timeRemaining == 60) {
      return "&e&l⚠ &61 minute remaining!";
    } else if (timeRemaining == 30) {
      return "&e&l⚠ &630 seconds remaining!";
    } else if (timeRemaining == 10) {
      return "&c&l⚠ &c10 seconds remaining!";
    } else if (timeRemaining <= 5 && timeRemaining > 0) {
      return "&c&l" + timeRemaining;
    }
    return "";
  }

  private Sound getWarningSound(int timeRemaining) {
    if (timeRemaining <= 5) {
      return Sound.BLOCK_NOTE_BLOCK_HAT;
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

  // ========== Player Rejoin ==========

  @Override
  public void handlePlayerRejoin(Player player, CTFContext context) {
    Main.debugLog("Handling player rejoin in PVP phase for: " + player.getName());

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
        player, Placeholder.PLAYER_TEAM, playerTeam.getColorCode() + playerTeam.getDisplayName());

    // Calculate respawn time
    int respawnTimeSeconds = spawnComp.calculateRespawnDelay();
    int respawnTimeTicks = respawnTimeSeconds * 20;

    // Start spectating using new SpectatorManager (same as when they die normally)
    SpectatorManager.getInstance()
        .spectateAsDeadPlayer(player, match, playerTeam, respawnTimeSeconds);

    // Schedule respawn after timer (same as CTFListener death flow)
    org.bukkit.Bukkit.getScheduler()
        .scheduleSyncDelayedTask(
            me.mortaldev.crusaders.Main.getInstance(),
            () -> {
              // Stop spectating and respawn
              org.bukkit.Bukkit.getScheduler()
                  .scheduleSyncDelayedTask(
                      me.mortaldev.crusaders.Main.getInstance(),
                      () -> {
                        SpectatorManager.getInstance().stopSpectating(player);
                        spawnComp.respawnPlayer(player);
                      },
                      1);
            },
            respawnTimeTicks);

    Main.debugLog(
        "Player "
            + player.getName()
            + " successfully rejoined PVP phase (on respawn timer with spectator camera)");
  }

  // ========== Getters ==========

  public SpectatorCameraManager getSpectatorCameraManager() {
    return spectatorCameraManager;
  }

  // ========== ISidebarContext Implementation ==========

  @Override
  public String getContextId() {
    return "ctfpvpphase";
  }

  @Override
  public List<String> getSidebarLines() {
    return SidebarConfig.getInstance().getCtfCombatSidebarLines();
  }

  @Override
  public String getSidebarTitle() {
    return SidebarConfig.getInstance().getCtfCombatSidebarTitle();
  }

  @Override
  public PlaceholderData getInitialPlaceholderData(Player player) {
    return placeholderData;
  }
}
