package me.mortaldev.crusaders.configs;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValidator;
import me.mortaldev.ConfigValue;
import me.mortaldev.crusaders.Main;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Shared CTF configuration for game-wide settings.
 * Component-specific settings are in their respective config classes.
 *
 * @see me.mortaldev.crusaders.configs.components for component configs
 * @see me.mortaldev.crusaders.configs.PhaseConfig for phase settings
 */
public class CTFConfig extends AbstractConfig {

  // ========== General Game Settings ==========
  private ConfigValue<Integer> gameLength =
      new ConfigValue<>("game.length", Integer.class, 900).setValidator(ConfigValidator.min(1));
  private ConfigValue<Integer> minPlayers =
      new ConfigValue<>("game.min-players", Integer.class, 2).setValidator(ConfigValidator.min(1));
  private ConfigValue<Integer> maxPlayers =
      new ConfigValue<>("game.max-players", Integer.class, 12).setValidator(ConfigValidator.min(1));
  private ConfigValue<Integer> maxPlayersPerTeam =
      new ConfigValue<>("game.max-players-per-team", Integer.class, 6)
          .setValidator(ConfigValidator.min(1));
  private ConfigValue<Boolean> enableFriendlyFire =
      new ConfigValue<>("game.enable-friendly-fire", Boolean.class, false);

  // ========== Visual & Audio ==========
  private ConfigValue<Integer> visualsSpawnGlowRadius =
      new ConfigValue<>("visuals.spawn-glow-radius", Integer.class, 1)
          .setValidator(ConfigValidator.min(0));
  private ConfigValue<Boolean> visualsParticleEffects =
      new ConfigValue<>("visuals.particle-effects", Boolean.class, true);
  private ConfigValue<Boolean> visualsSoundEffects =
      new ConfigValue<>("visuals.sound-effects", Boolean.class, true);

  // ========== Messages ==========
  private ConfigValue<String> messageFlagTaken =
      new ConfigValue<>(
          "messages.flag-taken",
          String.class,
          "{team_color}&l{player_name} &fhas taken the {opposing_team_color}&l{opposing_team} Flag");
  private ConfigValue<String> messageFlagReturned =
      new ConfigValue<>(
          "messages.flag-returned",
          String.class,
          "{team_color}&l{team} Flag&f has been &2&lRETURNED&f.");
  private ConfigValue<String> messageFlagCaptured =
      new ConfigValue<>(
          "messages.flag-captured",
          String.class,
          "{team_color}&l{player_name} &fhas captured the {opposing_team_color}&l{opposing_team} Flag");
  private ConfigValue<String> messageTeamWin =
      new ConfigValue<>(
          "messages.team-win", String.class, "&f&lGame Over! {team_color}{team} Team has won!");
  private ConfigValue<String> messageGameDraw =
      new ConfigValue<>("messages.game-draw", String.class, "&f&lGame Over! &3It's a draw!");
  private ConfigValue<String> messageTimeWarning =
      new ConfigValue<>("messages.time-warning", String.class, "&e{time} remaining!");

  // ========== Debug ==========
  private ConfigValue<Boolean> debugLogPhaseTransitions =
      new ConfigValue<>("debug.log-phase-transitions", Boolean.class, true);
  private ConfigValue<Boolean> debugLogFlagEvents =
      new ConfigValue<>("debug.log-flag-events", Boolean.class, true);
  private ConfigValue<Boolean> debugLogCaptureEvents =
      new ConfigValue<>("debug.log-capture-events", Boolean.class, true);
  private ConfigValue<Boolean> debugVerboseLogging =
      new ConfigValue<>("debug.verbose-logging", Boolean.class, false);

  // Singleton
  private static class Singleton {
    private static final CTFConfig INSTANCE = new CTFConfig();
  }

  public static CTFConfig getInstance() {
    return Singleton.INSTANCE;
  }

  private CTFConfig() {}

  @Override
  public void log(String message) {
    Main.log(message);
  }

  @Override
  public String getName() {
    return "ctf";
  }

  @Override
  public JavaPlugin getMain() {
    return Main.getInstance();
  }

  @Override
  public void loadData() {
    // General game settings
    gameLength = getConfigValue(gameLength);
    minPlayers = getConfigValue(minPlayers);
    maxPlayers = getConfigValue(maxPlayers);
    maxPlayersPerTeam = getConfigValue(maxPlayersPerTeam);
    enableFriendlyFire = getConfigValue(enableFriendlyFire);

    // Visuals
    visualsSpawnGlowRadius = getConfigValue(visualsSpawnGlowRadius);
    visualsParticleEffects = getConfigValue(visualsParticleEffects);
    visualsSoundEffects = getConfigValue(visualsSoundEffects);

    // Messages
    messageFlagTaken = getConfigValue(messageFlagTaken);
    messageFlagReturned = getConfigValue(messageFlagReturned);
    messageFlagCaptured = getConfigValue(messageFlagCaptured);
    messageTeamWin = getConfigValue(messageTeamWin);
    messageGameDraw = getConfigValue(messageGameDraw);
    messageTimeWarning = getConfigValue(messageTimeWarning);

    // Debug
    debugLogPhaseTransitions = getConfigValue(debugLogPhaseTransitions);
    debugLogFlagEvents = getConfigValue(debugLogFlagEvents);
    debugLogCaptureEvents = getConfigValue(debugLogCaptureEvents);
    debugVerboseLogging = getConfigValue(debugVerboseLogging);
  }

  // ========== Getters ==========

  // General game settings
  public int getGameLength() {
    return gameLength.getValue();
  }

  public int getMinPlayers() {
    return minPlayers.getValue();
  }

  public int getMaxPlayers() {
    return maxPlayers.getValue();
  }

  public int getMaxPlayersPerTeam() {
    return maxPlayersPerTeam.getValue();
  }

  public boolean isEnableFriendlyFire() {
    return enableFriendlyFire.getValue();
  }

  // Visuals
  public int getVisualsSpawnGlowRadius() {
    return visualsSpawnGlowRadius.getValue();
  }

  public boolean isVisualsParticleEffects() {
    return visualsParticleEffects.getValue();
  }

  public boolean isVisualsSoundEffects() {
    return visualsSoundEffects.getValue();
  }

  // Messages
  public String getMessageFlagTaken() {
    return messageFlagTaken.getValue();
  }

  public String getMessageFlagReturned() {
    return messageFlagReturned.getValue();
  }

  public String getMessageFlagCaptured() {
    return messageFlagCaptured.getValue();
  }

  public String getMessageTeamWin() {
    return messageTeamWin.getValue();
  }

  public String getMessageGameDraw() {
    return messageGameDraw.getValue();
  }

  public String getMessageTimeWarning() {
    return messageTimeWarning.getValue();
  }

  // Debug
  public boolean isDebugLogPhaseTransitions() {
    return debugLogPhaseTransitions.getValue();
  }

  public boolean isDebugLogFlagEvents() {
    return debugLogFlagEvents.getValue();
  }

  public boolean isDebugLogCaptureEvents() {
    return debugLogCaptureEvents.getValue();
  }

  public boolean isDebugVerboseLogging() {
    return debugVerboseLogging.getValue();
  }
}
