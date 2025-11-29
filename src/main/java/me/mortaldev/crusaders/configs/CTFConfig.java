package me.mortaldev.crusaders.configs;

import me.mortaldev.AbstractConfig;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.containers.ctf.DebugConfigContainer;
import me.mortaldev.crusaders.configs.containers.ctf.GameConfigContainer;
import me.mortaldev.crusaders.configs.containers.ctf.MessagesConfigContainer;
import me.mortaldev.crusaders.configs.containers.ctf.VisualsConfigContainer;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Shared CTF configuration for game-wide settings.
 * Component-specific settings are in their respective config classes.
 *
 * @see me.mortaldev.crusaders.configs.components for component configs
 * @see me.mortaldev.crusaders.configs.PhaseConfig for phase settings
 */
public class CTFConfig extends AbstractConfig {

  // ========== Config Containers ==========
  @ConfigContainer("game")
  private GameConfigContainer game;

  @ConfigContainer("visuals")
  private VisualsConfigContainer visuals;

  @ConfigContainer("messages")
  private MessagesConfigContainer messages;

  @ConfigContainer("debug")
  private DebugConfigContainer debug;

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
    // Set file header
    setFileHeader(
        "====================================================================\n" +
        "                   CTF (Capture The Flag) - Shared Configuration\n" +
        "====================================================================\n" +
        "This file contains ONLY shared game settings that don't belong to\n" +
        "specific components. Component-specific settings are in:\n" +
        "  - resources/components/*.yml\n" +
        "  - resources/phases.yml\n" +
        "===================================================================="
    );

    // Automatically load all @ConfigContainer annotated fields
    loadAllContainers();
  }

  // ========== Container Getters ==========

  public GameConfigContainer getGame() {
    return game;
  }

  public VisualsConfigContainer getVisuals() {
    return visuals;
  }

  public MessagesConfigContainer getMessages() {
    return messages;
  }

  public DebugConfigContainer getDebug() {
    return debug;
  }

  // ========== Legacy Getters (for backwards compatibility) ==========
  // These delegate to the containers but maintain the old API

  // General game settings
  public int getGameLength() {
    return game.getLength();
  }

  public int getMinPlayers() {
    return game.getMinPlayers();
  }

  public int getMaxPlayers() {
    return game.getMaxPlayers();
  }

  public int getMaxPlayersPerTeam() {
    return game.getMaxPlayersPerTeam();
  }

  public boolean isEnableFriendlyFire() {
    return game.isEnableFriendlyFire();
  }

  // Visuals
  public int getVisualsSpawnGlowRadius() {
    return visuals.getSpawnGlowRadius();
  }

  public boolean isVisualsParticleEffects() {
    return visuals.isParticleEffects();
  }

  public boolean isVisualsSoundEffects() {
    return visuals.isSoundEffects();
  }

  // Messages
  public String getMessageFlagTaken() {
    return messages.getFlagTaken();
  }

  public String getMessageFlagReturned() {
    return messages.getFlagReturned();
  }

  public String getMessageFlagCaptured() {
    return messages.getFlagCaptured();
  }

  public String getMessageTeamWin() {
    return messages.getTeamWin();
  }

  public String getMessageGameDraw() {
    return messages.getGameDraw();
  }

  public String getMessageTimeWarning() {
    return messages.getTimeWarning();
  }

  // Debug
  public boolean isDebugLogPhaseTransitions() {
    return debug.isLogPhaseTransitions();
  }

  public boolean isDebugLogFlagEvents() {
    return debug.isLogFlagEvents();
  }

  public boolean isDebugLogCaptureEvents() {
    return debug.isLogCaptureEvents();
  }

  public boolean isDebugVerboseLogging() {
    return debug.isVerboseLogging();
  }
}
