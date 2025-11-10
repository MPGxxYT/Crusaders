package me.mortaldev.crusaders.configs.components;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValidator;
import me.mortaldev.ConfigValue;
import me.mortaldev.crusaders.Main;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Configuration for SpawnComponent. Manages respawn behavior, death mechanics, and player
 * invulnerability settings.
 */
public class SpawnComponentConfig extends AbstractConfig {

  // ========== Respawn Settings ==========
  private ConfigValue<Boolean> enabled = new ConfigValue<>("respawn.enabled", Boolean.class, true);
  private ConfigValue<Integer> delay =
      new ConfigValue<>("respawn.delay", Integer.class, 5).setValidator(ConfigValidator.min(0));
  private ConfigValue<Double> invulnerabilityTime =
      new ConfigValue<>("respawn.invulnerability-time", Double.class, 0.5)
          .setValidator(ConfigValidator.min(0d));
  private ConfigValue<Boolean> spectatorMode =
      new ConfigValue<>("respawn.spectator-mode", Boolean.class, true);
  private ConfigValue<Boolean> clearEffectsOnDeath =
      new ConfigValue<>("respawn.clear-effects-on-death", Boolean.class, true);

  // ========== Respawn Scaling Settings ==========
  private ConfigValue<Boolean> scalingEnabled =
      new ConfigValue<>("respawn.scaling.enabled", Boolean.class, true);
  private ConfigValue<Double> scalingSecondsPerInterval =
      new ConfigValue<>("respawn.scaling.seconds-per-interval", Double.class, 2.0)
          .setValidator(ConfigValidator.min(0.0));
  private ConfigValue<Double> scalingIntervalMinutes =
      new ConfigValue<>("respawn.scaling.interval-minutes", Double.class, 1.0)
          .setValidator(ConfigValidator.min(0.1));

  // ========== Death Mechanics ==========
  private ConfigValue<Boolean> voidDeathEnabled =
      new ConfigValue<>("death.void-death-enabled", Boolean.class, true);
  private ConfigValue<Integer> deathFloor =
      new ConfigValue<>("death.death-floor", Integer.class, -64);
  private ConfigValue<Boolean> resetOnVoidFall =
      new ConfigValue<>("death.reset-on-void-fall", Boolean.class, true);
  private ConfigValue<Boolean> keepInventory =
      new ConfigValue<>("death.keep-inventory", Boolean.class, false);

  // Singleton
  private static class Singleton {
    private static final SpawnComponentConfig INSTANCE = new SpawnComponentConfig();
  }

  public static SpawnComponentConfig getInstance() {
    return Singleton.INSTANCE;
  }

  private SpawnComponentConfig() {}

  @Override
  public void log(String message) {
    Main.log(message);
  }

  @Override
  public String getName() {
    return "components/spawn";
  }

  @Override
  public JavaPlugin getMain() {
    return Main.getInstance();
  }

  @Override
  public void loadData() {
    // Respawn
    enabled = getConfigValue(enabled);
    delay = getConfigValue(delay);
    invulnerabilityTime = getConfigValue(invulnerabilityTime);
    spectatorMode = getConfigValue(spectatorMode);
    clearEffectsOnDeath = getConfigValue(clearEffectsOnDeath);

    // Respawn scaling
    scalingEnabled = getConfigValue(scalingEnabled);
    scalingSecondsPerInterval = getConfigValue(scalingSecondsPerInterval);
    scalingIntervalMinutes = getConfigValue(scalingIntervalMinutes);

    // Death mechanics
    voidDeathEnabled = getConfigValue(voidDeathEnabled);
    deathFloor = getConfigValue(deathFloor);
    resetOnVoidFall = getConfigValue(resetOnVoidFall);
    keepInventory = getConfigValue(keepInventory);
  }

  // ========== Getters ==========

  public boolean isEnabled() {
    return enabled.getValue();
  }

  public int getRespawnDelay() {
    return delay.getValue();
  }

  public double getInvulnerabilityTime() {
    return invulnerabilityTime.getValue();
  }

  public boolean isSpectatorMode() {
    return spectatorMode.getValue();
  }

  public boolean isClearEffectsOnDeath() {
    return clearEffectsOnDeath.getValue();
  }

  public boolean isVoidDeathEnabled() {
    return voidDeathEnabled.getValue();
  }

  public int getDeathFloor() {
    return deathFloor.getValue();
  }

  public boolean isResetOnVoidFall() {
    return resetOnVoidFall.getValue();
  }

  public boolean isKeepInventory() {
    return keepInventory.getValue();
  }

  public boolean isScalingEnabled() {
    return scalingEnabled.getValue();
  }

  public double getScalingSecondsPerInterval() {
    return scalingSecondsPerInterval.getValue();
  }

  public double getScalingIntervalMinutes() {
    return scalingIntervalMinutes.getValue();
  }
}
