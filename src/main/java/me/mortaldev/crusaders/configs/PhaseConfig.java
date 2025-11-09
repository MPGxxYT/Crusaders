package me.mortaldev.crusaders.configs;

import java.util.List;
import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValidator;
import me.mortaldev.ConfigValue;
import me.mortaldev.ListValidators;
import me.mortaldev.crusaders.Main;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Configuration for match phases (Build and Combat).
 * Manages phase durations, permissions, and countdown warnings.
 */
public class PhaseConfig extends AbstractConfig {

  // ========== Build Phase ==========
  private ConfigValue<Boolean> buildEnabled =
      new ConfigValue<>("phases.build.enabled", Boolean.class, true);
  private ConfigValue<Integer> buildDuration =
      new ConfigValue<>("phases.build.duration", Integer.class, 45)
          .setValidator(ConfigValidator.min(0));
  private ConfigValue<Boolean> buildAllowPVP =
      new ConfigValue<>("phases.build.allow-pvp", Boolean.class, false);
  private ConfigValue<Boolean> buildAllowBlockBreaking =
      new ConfigValue<>("phases.build.allow-block-breaking", Boolean.class, true);
  private ConfigValue<List> buildCountdownWarnings =
      new ConfigValue<>(
              "phases.build.countdown-warnings", List.class, List.of(60, 30, 10, 5, 4, 3, 2, 1))
          .setValidator(ListValidators.allInstanceOf(Integer.class));

  // ========== Combat Phase ==========
  private ConfigValue<Integer> combatDuration =
      new ConfigValue<>("phases.combat.duration", Integer.class, 600)
          .setValidator(ConfigValidator.min(1));
  private ConfigValue<Boolean> combatAllowPVP =
      new ConfigValue<>("phases.combat.allow-pvp", Boolean.class, true);
  private ConfigValue<List> combatCountdownWarnings =
      new ConfigValue<>("phases.combat.countdown-warnings", List.class, List.of(300, 60, 30, 10))
          .setValidator(ListValidators.allInstanceOf(Integer.class));

  // Singleton
  private static class Singleton {
    private static final PhaseConfig INSTANCE = new PhaseConfig();
  }

  public static PhaseConfig getInstance() {
    return Singleton.INSTANCE;
  }

  private PhaseConfig() {}

  @Override
  public void log(String message) {
    Main.log(message);
  }

  @Override
  public String getName() {
    return "phases";
  }

  @Override
  public JavaPlugin getMain() {
    return Main.getInstance();
  }

  @Override
  public void loadData() {
    // Build phase
    buildEnabled = getConfigValue(buildEnabled);
    buildDuration = getConfigValue(buildDuration);
    buildAllowPVP = getConfigValue(buildAllowPVP);
    buildAllowBlockBreaking = getConfigValue(buildAllowBlockBreaking);
    buildCountdownWarnings = getConfigValue(buildCountdownWarnings);

    // Combat phase
    combatDuration = getConfigValue(combatDuration);
    combatAllowPVP = getConfigValue(combatAllowPVP);
    combatCountdownWarnings = getConfigValue(combatCountdownWarnings);
  }

  // ========== Getters ==========

  public boolean isBuildEnabled() {
    return buildEnabled.getValue();
  }

  public int getBuildDuration() {
    return buildDuration.getValue();
  }

  public boolean isBuildAllowPVP() {
    return buildAllowPVP.getValue();
  }

  public boolean isBuildAllowBlockBreaking() {
    return buildAllowBlockBreaking.getValue();
  }

  public List<Integer> getBuildCountdownWarnings() {
    return (List<Integer>) (List<?>) buildCountdownWarnings.getValue();
  }

  public int getCombatDuration() {
    return combatDuration.getValue();
  }

  public boolean isCombatAllowPVP() {
    return combatAllowPVP.getValue();
  }

  public List<Integer> getCombatCountdownWarnings() {
    return (List<Integer>) (List<?>) combatCountdownWarnings.getValue();
  }
}
