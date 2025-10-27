package me.mortaldev.crusaders.configs;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValidator;
import me.mortaldev.ConfigValue;
import me.mortaldev.crusaders.Main;
import org.bukkit.plugin.java.JavaPlugin;

public class MainConfig extends AbstractConfig {

  private ConfigValue<Integer> ctfGameLength =
      new ConfigValue<>("ctf.game-length", Integer.class, 15).setValidator(ConfigValidator.min(0));
  private ConfigValue<Integer> ctfUltimateSpawnTime =
      new ConfigValue<>("ctf.ultimate-spawn-time", Integer.class, 60)
          .setValidator(ConfigValidator.min(0));
  private ConfigValue<Integer> ctfBuildModeLength =
      new ConfigValue<>("ctf.build-mode-length", Integer.class, 45)
          .setValidator(ConfigValidator.min(0));
  private ConfigValue<Integer> lobbyCountdown =
      new ConfigValue<>("lobby.countdown", Integer.class, 15).setValidator(ConfigValidator.min(0));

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
    lobbyCountdown = getConfigValue(lobbyCountdown);
  }

  public int getLobbyCountdown() {
    return lobbyCountdown.getValue();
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
