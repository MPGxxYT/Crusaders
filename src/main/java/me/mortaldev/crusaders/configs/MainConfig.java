package me.mortaldev.crusaders.configs;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValue;
import me.mortaldev.crusaders.Main;
import org.bukkit.plugin.java.JavaPlugin;

public class MainConfig extends AbstractConfig {

  private ConfigValue<Integer> ctfGameLength = new ConfigValue<>("ctf.game-length", 15);
  private ConfigValue<Integer> ctfUltimateSpawnTime =
      new ConfigValue<>("ctf.ultimate-spawn-time", 1);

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
  }

  public int getCtfGameLength() {
    return ctfGameLength.getValue();
  }

  public int getCtfUltimateSpawnTime() {
    return ctfUltimateSpawnTime.getValue();
  }
}
