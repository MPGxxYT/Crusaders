package me.mortaldev.crusaders.configs.components;

import java.util.List;
import java.util.Map;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValidator;
import me.mortaldev.ConfigValue;
import me.mortaldev.ListValidators;
import me.mortaldev.crusaders.Main;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Configuration for CapturePointComponent.
 * Manages capture point locations, capture mechanics, and buff rewards for controlling points.
 */
public class CapturePointComponentConfig extends AbstractConfig {

  // ========== Capture Point Settings ==========
  private ConfigValue<Boolean> enabled =
      new ConfigValue<>("capture-points.enabled", Boolean.class, true);
  private ConfigValue<Integer> count =
      new ConfigValue<>("capture-points.count", Integer.class, 2)
          .setValidator(ConfigValidator.min(0));
  private ConfigValue<List> points =
      new ConfigValue<>("capture-points.points", List.class, List.of())
          .setValidator(ListValidators.allInstanceOf(java.util.Map.class));

  // ========== Speed Buff ==========
  private ConfigValue<Boolean> speedEnabled =
      new ConfigValue<>("capture-points.buffs.speed.enabled", Boolean.class, true);
  private ConfigValue<Integer> speedAmplifier =
      new ConfigValue<>("capture-points.buffs.speed.amplifier", Integer.class, 0)
          .setValidator(ConfigValidator.min(0));
  private ConfigValue<Integer> speedDuration =
      new ConfigValue<>("capture-points.buffs.speed.duration", Integer.class, 25)
          .setValidator(ConfigValidator.min(1));

  // ========== Regeneration Buff ==========
  private ConfigValue<Boolean> regenerationEnabled =
      new ConfigValue<>("capture-points.buffs.regeneration.enabled", Boolean.class, true);
  private ConfigValue<Integer> regenerationAmplifier =
      new ConfigValue<>("capture-points.buffs.regeneration.amplifier", Integer.class, 0)
          .setValidator(ConfigValidator.min(0));
  private ConfigValue<Integer> regenerationDuration =
      new ConfigValue<>("capture-points.buffs.regeneration.duration", Integer.class, 25)
          .setValidator(ConfigValidator.min(1));

  // ========== Resistance Buff ==========
  private ConfigValue<Boolean> resistanceEnabled =
      new ConfigValue<>("capture-points.buffs.resistance.enabled", Boolean.class, false);
  private ConfigValue<Integer> resistanceAmplifier =
      new ConfigValue<>("capture-points.buffs.resistance.amplifier", Integer.class, 0)
          .setValidator(ConfigValidator.min(0));
  private ConfigValue<Integer> resistanceDuration =
      new ConfigValue<>("capture-points.buffs.resistance.duration", Integer.class, 25)
          .setValidator(ConfigValidator.min(1));

  // Singleton
  private static class Singleton {
    private static final CapturePointComponentConfig INSTANCE = new CapturePointComponentConfig();
  }

  public static CapturePointComponentConfig getInstance() {
    return Singleton.INSTANCE;
  }

  private CapturePointComponentConfig() {}

  @Override
  public void log(String message) {
    Main.log(message);
  }

  @Override
  public String getName() {
    return "components/capturepoint";
  }

  @Override
  public JavaPlugin getMain() {
    return Main.getInstance();
  }

  @Override
  public void loadData() {
    // Capture point settings
    enabled = getConfigValue(enabled);
    count = getConfigValue(count);
    points = getConfigValue(points);

    // Speed buff
    speedEnabled = getConfigValue(speedEnabled);
    speedAmplifier = getConfigValue(speedAmplifier);
    speedDuration = getConfigValue(speedDuration);

    // Regeneration buff
    regenerationEnabled = getConfigValue(regenerationEnabled);
    regenerationAmplifier = getConfigValue(regenerationAmplifier);
    regenerationDuration = getConfigValue(regenerationDuration);

    // Resistance buff
    resistanceEnabled = getConfigValue(resistanceEnabled);
    resistanceAmplifier = getConfigValue(resistanceAmplifier);
    resistanceDuration = getConfigValue(resistanceDuration);
  }

  // ========== Getters ==========

  public boolean isEnabled() {
    return enabled.getValue();
  }

  public int getCount() {
    return count.getValue();
  }

  public List<Map<String, Object>> getPoints() {
    return (List<Map<String, Object>>) (List<?>) points.getValue();
  }

  public boolean isSpeedEnabled() {
    return speedEnabled.getValue();
  }

  public int getSpeedAmplifier() {
    return speedAmplifier.getValue();
  }

  public int getSpeedDuration() {
    return speedDuration.getValue();
  }

  public boolean isRegenerationEnabled() {
    return regenerationEnabled.getValue();
  }

  public int getRegenerationAmplifier() {
    return regenerationAmplifier.getValue();
  }

  public int getRegenerationDuration() {
    return regenerationDuration.getValue();
  }

  public boolean isResistanceEnabled() {
    return resistanceEnabled.getValue();
  }

  public int getResistanceAmplifier() {
    return resistanceAmplifier.getValue();
  }

  public int getResistanceDuration() {
    return resistanceDuration.getValue();
  }
}
