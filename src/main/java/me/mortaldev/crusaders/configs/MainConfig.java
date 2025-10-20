package me.mortaldev.crusaders.configs;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValue;
import me.mortaldev.crusaders.Main;
import org.bukkit.plugin.java.JavaPlugin;

public class MainConfig extends AbstractConfig {

  private ConfigValue<Integer> ctfGameLength = new ConfigValue<>("ctf.game-length", 15);
  private ConfigValue<Integer> ctfUltimateSpawnTime =
      new ConfigValue<>("ctf.ultimate-spawn-time", 60);
  private ConfigValue<Integer> ctfBuildModeLength = new ConfigValue<>("ctf.build-mode-length", 45);

  private static class Singleton {
    private static final MainConfig INSTANCE = new MainConfig();
  }

  public static MainConfig getInstance() {
    return Singleton.INSTANCE;
  }

  private MainConfig() {}

  @Override
  public void log(String message) {
    Main.log(message);
  }

  @Override
  public String getName() {
    return "config";
  }

  @Override
  public JavaPlugin getMain() {
    return Main.getInstance();
  }

  @Override
  public void loadData() {
    ctfGameLength = getConfigValue(ctfGameLength);
    ctfUltimateSpawnTime = getConfigValue(ctfUltimateSpawnTime);
    ctfBuildModeLength = getConfigValue(ctfBuildModeLength);

    // Validate configuration values
    validateConfig();
  }

  /**
   * Validates that all configuration values are within acceptable ranges.
   *
   * <p>Logs warnings for invalid values and clamps them to safe defaults.
   */
  private void validateConfig() {
    // Validate CTF game length (must be positive, reasonable range: 1-60 minutes)
    if (ctfGameLength.getValue() <= 0) {
      Main.warn(
          "Invalid ctf.game-length: "
              + ctfGameLength.getValue()
              + " (must be > 0). Using default: 15");
      ctfGameLength = new ConfigValue<>("ctf.game-length", 15);
    } else if (ctfGameLength.getValue() > 60) {
      Main.warn(
          "CTF game length is very long: "
              + ctfGameLength.getValue()
              + " minutes. Consider reducing for better gameplay.");
    }

    // Validate ultimate spawn time (must be positive, reasonable range: 5-300 seconds)
    if (ctfUltimateSpawnTime.getValue() <= 0) {
      Main.warn(
          "Invalid ctf.ultimate-spawn-time: "
              + ctfUltimateSpawnTime.getValue()
              + " (must be > 0). Using default: 60");
      ctfUltimateSpawnTime = new ConfigValue<>("ctf.ultimate-spawn-time", 60);
    } else if (ctfUltimateSpawnTime.getValue() < 5) {
      Main.warn(
          "Ultimate spawn time is very short: "
              + ctfUltimateSpawnTime.getValue()
              + " seconds. This may cause balance issues.");
    }

    // Validate build mode length (must be positive, reasonable range: 10-180 seconds)
    if (ctfBuildModeLength.getValue() <= 0) {
      Main.warn(
          "Invalid ctf.build-mode-length: "
              + ctfBuildModeLength.getValue()
              + " (must be > 0). Using default: 45");
      ctfBuildModeLength = new ConfigValue<>("ctf.build-mode-length", 45);
    } else if (ctfBuildModeLength.getValue() < 10) {
      Main.warn(
          "Build mode length is very short: "
              + ctfBuildModeLength.getValue()
              + " seconds. Players may not have enough time to build.");
    }

    Main.log("Configuration validated successfully");
  }

  public int getCtfGameLength() {
    return ctfGameLength.getValue();
  }

  public int getCtfUltimateSpawnTime() {
    return ctfUltimateSpawnTime.getValue();
  }

  public int getCtfBuildModeLength() {
    return ctfBuildModeLength.getValue();
  }
}
