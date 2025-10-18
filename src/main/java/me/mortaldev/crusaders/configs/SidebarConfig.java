package me.mortaldev.crusaders.configs;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValue;
import me.mortaldev.crusaders.Main;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

public class SidebarConfig extends AbstractConfig {

  private static class Singleton {
    private static final SidebarConfig INSTANCE = new SidebarConfig();
  }

  public static SidebarConfig getInstance() {
    return Singleton.INSTANCE;
  }

  private SidebarConfig() {}

  private ConfigValue<String> lobbySidebarTitle = new ConfigValue<>("lobby-sidebar-title", "");
  private ConfigValue<List<String>> lobbySidebarText =
      new ConfigValue<>("lobby-sidebar-text", new ArrayList<>());
  private ConfigValue<String> ctfPvpSidebarTitle = new ConfigValue<>("ctf-pvp-sidebar-title", "");
  private ConfigValue<List<String>> ctfPvpSidebarText =
      new ConfigValue<>("ctf-pvp-sidebar-text", new ArrayList<>());
  private ConfigValue<String> ctfBuildSidebarTitle =
      new ConfigValue<>("ctf-build-sidebar-title", "");
  private ConfigValue<List<String>> ctfBuildSidebarText =
      new ConfigValue<>("ctf-build-sidebar-text", new ArrayList<>());
  private ConfigValue<String> spawnSidebarTitle = new ConfigValue<>("spawn-sidebar-title", "");
  private ConfigValue<List<String>> spawnSidebarText =
      new ConfigValue<>("spawn-sidebar-text", new ArrayList<>());

  @Override
  public void log(String message) {
    Main.log(message);
  }

  @Override
  public String getName() {
    return "sidebar";
  }

  @Override
  public JavaPlugin getMain() {
    return Main.getInstance();
  }

  @Override
  public void loadData() {
    lobbySidebarText = getConfigValue(lobbySidebarText);
    lobbySidebarTitle = getConfigValue(lobbySidebarTitle);
    ctfPvpSidebarText = getConfigValue(ctfPvpSidebarText);
    ctfPvpSidebarTitle = getConfigValue(ctfPvpSidebarTitle);
    ctfBuildSidebarText = getConfigValue(ctfBuildSidebarText);
    ctfBuildSidebarTitle = getConfigValue(ctfBuildSidebarTitle);
    spawnSidebarText = getConfigValue(spawnSidebarText);
    spawnSidebarTitle = getConfigValue(spawnSidebarTitle);
  }

  public List<String> getSpawnSidebarText() {
    return spawnSidebarText.getValue();
  }

  public String getSpawnSidebarTitle() {
    return spawnSidebarTitle.getValue();
  }

  public List<String> getLobbySidebarText() {
    return lobbySidebarText.getValue();
  }

  public List<String> getCtfPvpSidebarText() {
    return ctfPvpSidebarText.getValue();
  }

  public String getCtfPvpSidebarTitle() {
    return ctfPvpSidebarTitle.getValue();
  }

  public String getLobbySidebarTitle() {
    return lobbySidebarTitle.getValue();
  }

  public List<String> getCtfBuildSidebarText() {
    return ctfBuildSidebarText.getValue();
  }

  public String getCtfBuildSidebarTitle() {
    return ctfBuildSidebarTitle.getValue();
  }
}
