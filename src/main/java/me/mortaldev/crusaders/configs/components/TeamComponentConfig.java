package me.mortaldev.crusaders.configs.components;

import java.util.List;
import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValidator;
import me.mortaldev.ConfigValue;
import me.mortaldev.ListValidators;
import me.mortaldev.crusaders.Main;
import org.bukkit.Material;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Configuration for TeamComponent.
 * Manages team-specific settings including display names, colors, materials, and spawn points.
 */
public class TeamComponentConfig extends AbstractConfig {

  // ========== Red Team Configuration ==========
  private ConfigValue<String> redTeamDisplayName =
      new ConfigValue<>("teams.red.display-name", String.class, "RED");
  private ConfigValue<String> redTeamColorCode =
      new ConfigValue<>("teams.red.color-code", String.class, "&c");
  private ConfigValue<List> redTeamRgbColor =
      new ConfigValue<>("teams.red.rgb-color", List.class, List.of(255, 0, 0))
          .setValidator(ListValidators.integerList(3, 3, 0, 255));
  private ConfigValue<String> redTeamBlockMaterial =
      new ConfigValue<>("teams.red.block-material", String.class, "RED_CONCRETE");
  private ConfigValue<String> redTeamFlagMaterial =
      new ConfigValue<>("teams.red.flag-material", String.class, "RED_BANNER");
  private ConfigValue<String> redTeamSpawnPoint =
      new ConfigValue<>("teams.red.spawn-point", String.class, "redSpawn");
  private ConfigValue<String> redTeamFlagPoint =
      new ConfigValue<>("teams.red.flag-point", String.class, "redFlag");

  // ========== Blue Team Configuration ==========
  private ConfigValue<String> blueTeamDisplayName =
      new ConfigValue<>("teams.blue.display-name", String.class, "BLUE");
  private ConfigValue<String> blueTeamColorCode =
      new ConfigValue<>("teams.blue.color-code", String.class, "&9");
  private ConfigValue<List> blueTeamRgbColor =
      new ConfigValue<>("teams.blue.rgb-color", List.class, List.of(0, 0, 255))
          .setValidator(ListValidators.integerList(3, 3, 0, 255));
  private ConfigValue<String> blueTeamBlockMaterial =
      new ConfigValue<>("teams.blue.block-material", String.class, "BLUE_CONCRETE");
  private ConfigValue<String> blueTeamFlagMaterial =
      new ConfigValue<>("teams.blue.flag-material", String.class, "BLUE_BANNER");
  private ConfigValue<String> blueTeamSpawnPoint =
      new ConfigValue<>("teams.blue.spawn-point", String.class, "blueSpawn");
  private ConfigValue<String> blueTeamFlagPoint =
      new ConfigValue<>("teams.blue.flag-point", String.class, "blueFlag");

  // Singleton
  private static class Singleton {
    private static final TeamComponentConfig INSTANCE = new TeamComponentConfig();
  }

  public static TeamComponentConfig getInstance() {
    return Singleton.INSTANCE;
  }

  private TeamComponentConfig() {}

  @Override
  public void log(String message) {
    Main.log(message);
  }

  @Override
  public String getName() {
    return "components/team";
  }

  @Override
  public JavaPlugin getMain() {
    return Main.getInstance();
  }

  @Override
  public void loadData() {
    // Red Team
    redTeamDisplayName = getConfigValue(redTeamDisplayName);
    redTeamColorCode = getConfigValue(redTeamColorCode);
    redTeamRgbColor = getConfigValue(redTeamRgbColor);
    redTeamBlockMaterial = getConfigValue(redTeamBlockMaterial);
    redTeamFlagMaterial = getConfigValue(redTeamFlagMaterial);
    redTeamSpawnPoint = getConfigValue(redTeamSpawnPoint);
    redTeamFlagPoint = getConfigValue(redTeamFlagPoint);

    // Blue Team
    blueTeamDisplayName = getConfigValue(blueTeamDisplayName);
    blueTeamColorCode = getConfigValue(blueTeamColorCode);
    blueTeamRgbColor = getConfigValue(blueTeamRgbColor);
    blueTeamBlockMaterial = getConfigValue(blueTeamBlockMaterial);
    blueTeamFlagMaterial = getConfigValue(blueTeamFlagMaterial);
    blueTeamSpawnPoint = getConfigValue(blueTeamSpawnPoint);
    blueTeamFlagPoint = getConfigValue(blueTeamFlagPoint);
  }

  // ========== Red Team Getters ==========

  public String getRedTeamDisplayName() {
    return redTeamDisplayName.getValue();
  }

  public String getRedTeamColorCode() {
    return redTeamColorCode.getValue();
  }

  public List<Integer> getRedTeamRgbColor() {
    return (List<Integer>) (List<?>) redTeamRgbColor.getValue();
  }

  public Material getRedTeamBlockMaterial() {
    return Material.valueOf(redTeamBlockMaterial.getValue());
  }

  public Material getRedTeamFlagMaterial() {
    return Material.valueOf(redTeamFlagMaterial.getValue());
  }

  public String getRedTeamSpawnPoint() {
    return redTeamSpawnPoint.getValue();
  }

  public String getRedTeamFlagPoint() {
    return redTeamFlagPoint.getValue();
  }

  // ========== Blue Team Getters ==========

  public String getBlueTeamDisplayName() {
    return blueTeamDisplayName.getValue();
  }

  public String getBlueTeamColorCode() {
    return blueTeamColorCode.getValue();
  }

  public List<Integer> getBlueTeamRgbColor() {
    return (List<Integer>) (List<?>) blueTeamRgbColor.getValue();
  }

  public Material getBlueTeamBlockMaterial() {
    return Material.valueOf(blueTeamBlockMaterial.getValue());
  }

  public Material getBlueTeamFlagMaterial() {
    return Material.valueOf(blueTeamFlagMaterial.getValue());
  }

  public String getBlueTeamSpawnPoint() {
    return blueTeamSpawnPoint.getValue();
  }

  public String getBlueTeamFlagPoint() {
    return blueTeamFlagPoint.getValue();
  }
}