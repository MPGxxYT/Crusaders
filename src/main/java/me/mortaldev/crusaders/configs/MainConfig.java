package me.mortaldev.crusaders.configs;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValidator;
import me.mortaldev.ConfigValue;
import me.mortaldev.crusaders.Main;
import org.bukkit.plugin.java.JavaPlugin;

public class MainConfig extends AbstractConfig {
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
    lobbyCountdown = getConfigValue(lobbyCountdown);
  }

  public int getLobbyCountdown() {
    return lobbyCountdown.getValue();
  }
}
