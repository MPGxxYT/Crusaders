package me.mortaldev.crusaders.configs;

import java.util.ArrayList;
import java.util.List;
import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValidator;
import me.mortaldev.ConfigValue;
import me.mortaldev.ListValidators;
import me.mortaldev.crusaders.Main;
import org.bukkit.plugin.java.JavaPlugin;

public class SidebarConfig extends AbstractConfig {

  private static class Singleton {
    private static final SidebarConfig INSTANCE = new SidebarConfig();
  }

  public static SidebarConfig getInstance() {
    return Singleton.INSTANCE;
  }

  private SidebarConfig() {}

  private ConfigValue<String> lobbySidebarTitle =
      new ConfigValue<>("lobby-sidebar-title", String.class, "")
          .setValidator(ConfigValidator.notNull());
  private ConfigValue<List> lobbySidebarText =
      new ConfigValue<>("lobby-sidebar-text", List.class, new ArrayList<>())
          .setValidator(ListValidators.allStringsNotEmpty());
  private ConfigValue<String> ctfPvpSidebarTitle =
      new ConfigValue<>("ctf-pvp-sidebar-title", String.class, "")
          .setValidator(ConfigValidator.notNull());
  private ConfigValue<List> ctfPvpSidebarText =
      new ConfigValue<>("ctf-pvp-sidebar-text", List.class, new ArrayList<>())
          .setValidator(ListValidators.allStringsNotEmpty());
  private ConfigValue<String> ctfBuildSidebarTitle =
      new ConfigValue<>("ctf-build-sidebar-title", String.class, "")
          .setValidator(ConfigValidator.notNull());
  private ConfigValue<List> ctfBuildSidebarText =
      new ConfigValue<>("ctf-build-sidebar-text", List.class, new ArrayList<>())
          .setValidator(ListValidators.allStringsNotEmpty());
  private ConfigValue<String> spawnSidebarTitle =
      new ConfigValue<>("spawn-sidebar-title", String.class, "")
          .setValidator(ConfigValidator.notNull());
  private ConfigValue<List> spawnSidebarText =
      new ConfigValue<>("spawn-sidebar-text", List.class, new ArrayList<>())
          .setValidator(ListValidators.allStringsNotEmpty());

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

  @SuppressWarnings("unchecked")
  public List<String> getSpawnSidebarText() {
    return (List<String>) (List<?>) spawnSidebarText.getValue();
  }

  public String getSpawnSidebarTitle() {
    return spawnSidebarTitle.getValue();
  }

  @SuppressWarnings("unchecked")
  public List<String> getLobbySidebarText() {
    return (List<String>) (List<?>)  lobbySidebarText.getValue();
  }

  @SuppressWarnings("unchecked")
  public List<String> getCtfCombatSidebarLines() {
    return (List<String>) (List<?>)  ctfPvpSidebarText.getValue();
  }

  public String getCtfCombatSidebarTitle() {
    return ctfPvpSidebarTitle.getValue();
  }

  public String getLobbySidebarTitle() {
    return lobbySidebarTitle.getValue();
  }

  @SuppressWarnings("unchecked")
  public List<String> getCtfBuildSidebarText() {
    return (List<String>) (List<?>)  ctfBuildSidebarText.getValue();
  }

  public String getCtfBuildSidebarTitle() {
    return ctfBuildSidebarTitle.getValue();
  }
}
