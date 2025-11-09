package me.mortaldev.crusaders.configs.components;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValidator;
import me.mortaldev.ConfigValue;
import me.mortaldev.crusaders.Main;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Configuration for ScoringComponent.
 * Manages win conditions, point values, and rewards for capturing flags and winning games.
 */
public class ScoringComponentConfig extends AbstractConfig {

  // ========== Win Conditions ==========
  private ConfigValue<Integer> pointsToWin =
      new ConfigValue<>("scoring.points-to-win", Integer.class, 3)
          .setValidator(ConfigValidator.min(1));
  private ConfigValue<Integer> pointsPerCapture =
      new ConfigValue<>("scoring.points-per-capture", Integer.class, 1)
          .setValidator(ConfigValidator.min(1));
  private ConfigValue<Boolean> allowDraw =
      new ConfigValue<>("scoring.allow-draw", Boolean.class, true);
  private ConfigValue<Integer> endGameDelay =
      new ConfigValue<>("scoring.end-game-delay", Integer.class, 15)
          .setValidator(ConfigValidator.min(0));

  // ========== Rewards - Capture Flag ==========
  private ConfigValue<Integer> captureFlagCoins =
      new ConfigValue<>("scoring.rewards.capture-flag.coins", Integer.class, 10)
          .setValidator(ConfigValidator.min(0));
  private ConfigValue<Integer> captureFlagXp =
      new ConfigValue<>("scoring.rewards.capture-flag.xp", Integer.class, 15)
          .setValidator(ConfigValidator.min(0));

  // ========== Rewards - Win Game ==========
  private ConfigValue<Integer> winGameCoins =
      new ConfigValue<>("scoring.rewards.win-game.coins", Integer.class, 30)
          .setValidator(ConfigValidator.min(0));
  private ConfigValue<Integer> winGameXp =
      new ConfigValue<>("scoring.rewards.win-game.xp", Integer.class, 20)
          .setValidator(ConfigValidator.min(0));

  // ========== Rewards - Lose Game ==========
  private ConfigValue<Integer> loseGameCoins =
      new ConfigValue<>("scoring.rewards.lose-game.coins", Integer.class, 5)
          .setValidator(ConfigValidator.min(0));
  private ConfigValue<Integer> loseGameXp =
      new ConfigValue<>("scoring.rewards.lose-game.xp", Integer.class, 5)
          .setValidator(ConfigValidator.min(0));

  // Singleton
  private static class Singleton {
    private static final ScoringComponentConfig INSTANCE = new ScoringComponentConfig();
  }

  public static ScoringComponentConfig getInstance() {
    return Singleton.INSTANCE;
  }

  private ScoringComponentConfig() {}

  @Override
  public void log(String message) {
    Main.log(message);
  }

  @Override
  public String getName() {
    return "components/scoring";
  }

  @Override
  public JavaPlugin getMain() {
    return Main.getInstance();
  }

  @Override
  public void loadData() {
    // Win conditions
    pointsToWin = getConfigValue(pointsToWin);
    pointsPerCapture = getConfigValue(pointsPerCapture);
    allowDraw = getConfigValue(allowDraw);
    endGameDelay = getConfigValue(endGameDelay);

    // Rewards
    captureFlagCoins = getConfigValue(captureFlagCoins);
    captureFlagXp = getConfigValue(captureFlagXp);
    winGameCoins = getConfigValue(winGameCoins);
    winGameXp = getConfigValue(winGameXp);
    loseGameCoins = getConfigValue(loseGameCoins);
    loseGameXp = getConfigValue(loseGameXp);
  }

  // ========== Getters ==========

  public int getPointsToWin() {
    return pointsToWin.getValue();
  }

  public int getPointsPerCapture() {
    return pointsPerCapture.getValue();
  }

  public boolean isAllowDraw() {
    return allowDraw.getValue();
  }

  public int getEndGameDelay() {
    return endGameDelay.getValue();
  }

  public int getCaptureFlagCoins() {
    return captureFlagCoins.getValue();
  }

  public int getCaptureFlagXp() {
    return captureFlagXp.getValue();
  }

  public int getWinGameCoins() {
    return winGameCoins.getValue();
  }

  public int getWinGameXp() {
    return winGameXp.getValue();
  }

  public int getLoseGameCoins() {
    return loseGameCoins.getValue();
  }

  public int getLoseGameXp() {
    return loseGameXp.getValue();
  }
}
