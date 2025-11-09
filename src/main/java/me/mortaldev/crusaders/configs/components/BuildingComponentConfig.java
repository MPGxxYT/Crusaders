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
 * Configuration for BuildingComponent.
 * Manages block placement limits, build restrictions, and dividing wall settings.
 */
public class BuildingComponentConfig extends AbstractConfig {

  // ========== Block Limits ==========
  private ConfigValue<Integer> blocksPerPlayer =
      new ConfigValue<>("building.blocks-per-player", Integer.class, 10)
          .setValidator(ConfigValidator.min(0));
  private ConfigValue<Boolean> allowCustomBlocks =
      new ConfigValue<>("building.allow-custom-blocks", Boolean.class, false);

  // ========== Height Restrictions ==========
  private ConfigValue<Integer> maxHeight =
      new ConfigValue<>("building.max-height", Integer.class, 320)
          .setValidator(ConfigValidator.min(1));
  private ConfigValue<Integer> minHeight =
      new ConfigValue<>("building.min-height", Integer.class, -64);

  // ========== Build Protection ==========
  private ConfigValue<Boolean> protectTeamBlocks =
      new ConfigValue<>("building.protect-team-blocks", Boolean.class, true);

  // ========== Dividing Wall ==========
  private ConfigValue<Boolean> wallEnabled =
      new ConfigValue<>("building.wall-enabled", Boolean.class, true);
  private ConfigValue<List> wallCorners =
      new ConfigValue<>("building.wall-corners", List.class, List.of("wallCorner1", "wallCorner2"))
          .setValidator(ListValidators.allInstanceOf(String.class));
  private ConfigValue<String> wallMaterial =
      new ConfigValue<>("building.wall-material", String.class, "GREEN_CONCRETE");

  // Singleton
  private static class Singleton {
    private static final BuildingComponentConfig INSTANCE = new BuildingComponentConfig();
  }

  public static BuildingComponentConfig getInstance() {
    return Singleton.INSTANCE;
  }

  private BuildingComponentConfig() {}

  @Override
  public void log(String message) {
    Main.log(message);
  }

  @Override
  public String getName() {
    return "components/building";
  }

  @Override
  public JavaPlugin getMain() {
    return Main.getInstance();
  }

  @Override
  public void loadData() {
    // Block limits
    blocksPerPlayer = getConfigValue(blocksPerPlayer);
    allowCustomBlocks = getConfigValue(allowCustomBlocks);

    // Height restrictions
    maxHeight = getConfigValue(maxHeight);
    minHeight = getConfigValue(minHeight);

    // Build protection
    protectTeamBlocks = getConfigValue(protectTeamBlocks);

    // Dividing wall
    wallEnabled = getConfigValue(wallEnabled);
    wallCorners = getConfigValue(wallCorners);
    wallMaterial = getConfigValue(wallMaterial);
  }

  // ========== Getters ==========

  public int getBlocksPerPlayer() {
    return blocksPerPlayer.getValue();
  }

  public boolean isAllowCustomBlocks() {
    return allowCustomBlocks.getValue();
  }

  public int getMaxHeight() {
    return maxHeight.getValue();
  }

  public int getMinHeight() {
    return minHeight.getValue();
  }

  public boolean isProtectTeamBlocks() {
    return protectTeamBlocks.getValue();
  }

  public boolean isWallEnabled() {
    return wallEnabled.getValue();
  }

  public List<String> getWallCorners() {
    return (List<String>) (List<?>) wallCorners.getValue();
  }

  public Material getWallMaterial() {
    return Material.valueOf(wallMaterial.getValue());
  }
}
