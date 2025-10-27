package me.mortaldev.crusaders.modules.match.ctf;

import java.util.*;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.CTFConfig;
import me.mortaldev.crusaders.configs.SidebarConfig;
import me.mortaldev.crusaders.modules.match.SpectatorCameraManager;
import me.mortaldev.crusaders.modules.match.components.*;
import me.mortaldev.crusaders.modules.match.core.MatchPhase;
import me.mortaldev.crusaders.modules.sidebar.ISidebarContext;
import me.mortaldev.crusaders.modules.sidebar.Placeholder;
import me.mortaldev.crusaders.modules.sidebar.PlaceholderData;
import me.mortaldev.crusaders.modules.sidebar.SidebarGroup;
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

  private final SidebarGroup sidebarGroup = new SidebarGroup(this);
  private final PlaceholderData placeholderData = new PlaceholderData();
  private BukkitTask gameTimerTask;
  private SpectatorCameraManager spectatorCameraManager;
  private CTFConfig config;

  @Override
  public void start(CTFContext context) {
    config = CTFConfig.getInstance();

    // Get components from context
    TeamComponent<CTFTeam> teamComp = context.getComponent("team").orElse(null);
    FlagComponent<CTFTeam> flagComp = context.getComponent("flag").orElse(null);
    ScoringComponent<CTFTeam> scoringComp = context.getComponent("scoring").orElse(null);
    SpawnComponent<CTFTeam> spawnComp = context.getComponent("spawn").orElse(null);
    CapturePointComponent<CTFTeam> captureComp = context.getComponent("capturepoint").orElse(null);
    UltimateComponent ultimateComp = context.getComponent("ultimate").orElse(null);

    if (teamComp == null || flagComp == null || scoringComp == null || spawnComp == null) {
      Main.severe("Critical components missing in CTFPVPPhase");
      return;
    }

    // Setup spectator camera manager
    setupSpectatorCamera(context, teamComp, spawnComp);

    // Setup capture points with buffs
    if (captureComp != null && config.isCapturePointsEnabled()) {
      setupCapturePoints(context, captureComp);
    }

    // Setup sidebar
    setupSidebar(context, teamComp, scoringComp, flagComp);

    // Announce phase start
    announceStart(context);

    // Start game timer
    beginGameTimer(context);

    Main.log("PVP phase started for lobby: " + context.getLobby().getId());
  }

  @Override
  public void end(CTFContext context) {
    // Cancel game timer
    if (gameTimerTask != null && !gameTimerTask.isCancelled()) {
      gameTimerTask.cancel();
      gameTimerTask = null;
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

    Main.log("PVP phase ended for lobby: " + context.getLobby().getId());
  }

  // ========== Setup Methods ==========

  private void setupSpectatorCamera(
      CTFContext context, TeamComponent<CTFTeam> teamComp, SpawnComponent<CTFTeam> spawnComp) {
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
            player -> {
              // Get spawn location for respawning
              return spawnComp.getPlayerSpawnLocation(player);
            });
  }

  private void setupCapturePoints(CTFContext context, CapturePointComponent<CTFTeam> captureComp) {
    // Load capture point locations from template
    Location cp1Loc =
        context
            .getLobby()
            .getMap()
            .getTemplate()
            .getPointWithWorld("capturePoint1", context.getLobby().getWorld())
            .getLocation();
    Location cp2Loc =
        context
            .getLobby()
            .getMap()
            .getTemplate()
            .getPointWithWorld("capturePoint2", context.getLobby().getWorld())
            .getLocation();

    // Create buffs based on config
    List<PotionEffect> buffs = new ArrayList<>();
    if (config.isCapturePointsEnableSpeedBuff()) {
      buffs.add(
          new PotionEffect(
              PotionEffectType.SPEED,
              999999,
              config.getCapturePointsSpeedLevel() - 1,
              false,
              false));
    }
    if (config.isCapturePointsEnableStrengthBuff()) {
      buffs.add(
          new PotionEffect(
              PotionEffectType.STRENGTH,
              999999,
              config.getCapturePointsStrengthLevel() - 1,
              false,
              false));
    }

    // Register capture points
    captureComp.registerCapturePoint(
        "capturePoint1",
        cp1Loc,
        config.getCapturePointsRadius(),
        config.getCapturePointsCaptureTime(),
        buffs);
    captureComp.registerCapturePoint(
        "capturePoint2",
        cp2Loc,
        config.getCapturePointsRadius(),
        config.getCapturePointsCaptureTime(),
        buffs);

    Main.log("Registered 2 capture points with buffs");
  }

  private void setupSidebar(
      CTFContext context,
      TeamComponent<CTFTeam> teamComp,
      ScoringComponent<CTFTeam> scoringComp,
      FlagComponent<CTFTeam> flagComp) {

    placeholderData.updateData(
        Placeholder.MAP_NAME, context.getLobby().getMap().getDisplayName());

    // Initial scores
    updateScoreDisplay(scoringComp);

    // Initial flag status
    updateFlagDisplay(flagComp);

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
            playerTeam.getColorCode() + "&l" + playerTeam.getName());
      }
    }
  }

  // ========== Announcements ==========

  private void announceStart(CTFContext context) {
    int gameLength = config.getGameLength();
    String timeDisplay = formatTime(gameLength);

    for (Player player : context.getLobby().getPlayers()) {
      player.sendMessage(TextUtil.format("&8&m                                           "));
      player.sendMessage(TextUtil.format("&c&lPVP MODE STARTED!"));
      player.sendMessage(TextUtil.format("&7Game time: &c" + timeDisplay));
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

  // ========== Game Timer ==========

  private void beginGameTimer(CTFContext context) {
    gameTimerTask =
        new BukkitRunnable() {
          private int timeRemaining = config.getGameLength();
          private final List<Integer> warningTimes = config.getCombatPhaseCountdownWarnings();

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

    // Update all players
    for (Player player : context.getLobby().getPlayers()) {
      // Action bar
      player.sendActionBar(TextUtil.format(colorCode + "&lGame Time: " + timeDisplay));

      // Tab footer
      player.sendPlayerListFooter(
          TextUtil.format(
              "&8&m                    &r\n"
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
    ScoringComponent<CTFTeam> scoringComp = context.getComponent("scoring").orElse(null);
    if (scoringComp == null) {
      Main.warn("ScoringComponent not found when time expired");
      return;
    }

    CTFTeam winner = scoringComp.getTeamWithHighestScore();
    if (winner != null) {
      // Highest score wins
      String message = config.getMessageTimeUpWinner().replace("{team}", winner.getName());
      context.getLobby().broadcast(message);
    } else if (scoringComp.isTied()) {
      // Draw
      String message = config.getMessageTimeUpDraw();
      context.getLobby().broadcast(message);
    }

    // End the match
    context.getData("match").ifPresent(match -> {
      if (match instanceof CTFMatch ctfMatch) {
        ctfMatch.end();
      }
    });
  }

  // ========== Sidebar Updates ==========

  private void updateScoreDisplay(ScoringComponent<CTFTeam> scoringComp) {
    int redScore = scoringComp.getScore(CTFTeam.RED);
    int blueScore = scoringComp.getScore(CTFTeam.BLUE);
    int maxScore = config.getScoringPointsToWin();

    String redScoreText = "&c" + redScore + "&7/&c" + maxScore;
    String blueScoreText = "&9" + blueScore + "&7/&9" + maxScore;

    placeholderData.updateData(Placeholder.RED_SCORE, redScoreText);
    placeholderData.updateData(Placeholder.BLUE_SCORE, blueScoreText);
    sidebarGroup.updateAll(Placeholder.RED_SCORE, redScoreText);
    sidebarGroup.updateAll(Placeholder.BLUE_SCORE, blueScoreText);
  }

  private void updateFlagDisplay(FlagComponent<CTFTeam> flagComp) {
    String redFlagStatus = getFlagStatusText(CTFTeam.RED, flagComp);
    String blueFlagStatus = getFlagStatusText(CTFTeam.BLUE, flagComp);

    placeholderData.updateData(Placeholder.RED_FLAG_STATUS, redFlagStatus);
    placeholderData.updateData(Placeholder.BLUE_FLAG_STATUS, blueFlagStatus);
    sidebarGroup.updateAll(Placeholder.RED_FLAG_STATUS, redFlagStatus);
    sidebarGroup.updateAll(Placeholder.BLUE_FLAG_STATUS, blueFlagStatus);
  }

  private String getFlagStatusText(CTFTeam team, FlagComponent<CTFTeam> flagComp) {
    FlagComponent.FlagStatus status = flagComp.getFlagStatus(team);
    String colorCode = team.getColorCode();

    return switch (status) {
      case SAFE -> colorCode + "&l✓ SAFE";
      case TAKEN -> "&c&l✗ TAKEN";
      case DROPPED -> "&6&l⚠ DROPPED";
    };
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
    return SidebarConfig.getInstance().getCtfCombatSidebarText();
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
