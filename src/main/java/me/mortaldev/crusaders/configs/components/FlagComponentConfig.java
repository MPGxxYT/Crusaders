package me.mortaldev.crusaders.configs.components;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValidator;
import me.mortaldev.ConfigValue;
import me.mortaldev.crusaders.Main;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Configuration for FlagComponent.
 * Manages flag mechanics including auto-return, sneak-return, visual effects, and drop behavior.
 */
public class FlagComponentConfig extends AbstractConfig {

  // ========== Auto-Return Settings ==========
  private ConfigValue<Boolean> autoReturnEnabled =
      new ConfigValue<>("flags.auto-return-enabled", Boolean.class, true);
  private ConfigValue<Integer> autoReturnTime =
      new ConfigValue<>("flags.auto-return-time", Integer.class, 15)
          .setValidator(ConfigValidator.min(1));

  // ========== Sneak-Return Settings ==========
  private ConfigValue<Boolean> enableSneakReturn =
      new ConfigValue<>("flags.enable-sneak-return", Boolean.class, true);
  private ConfigValue<Integer> sneakReturnTime =
      new ConfigValue<>("flags.sneak-return-time", Integer.class, 3)
          .setValidator(ConfigValidator.min(1));
  private ConfigValue<Double> sneakReturnRadius =
      new ConfigValue<>("flags.sneak-return-radius", Double.class, 2.0)
          .setValidator(ConfigValidator.min(0.1));
  private ConfigValue<Integer> preventSneakReturnFinalSeconds =
      new ConfigValue<>("flags.prevent-sneak-return-final-seconds", Integer.class, 3)
          .setValidator(ConfigValidator.min(0));

  // ========== Visual Effects ==========
  private ConfigValue<Boolean> showHolderGlow =
      new ConfigValue<>("flags.show-holder-glow", Boolean.class, true);
  private ConfigValue<Boolean> showSpawnParticles =
      new ConfigValue<>("flags.show-spawn-particles", Boolean.class, true);
  private ConfigValue<Boolean> showIdleAnimation =
      new ConfigValue<>("flags.show-idle-animation", Boolean.class, true);
  private ConfigValue<Boolean> displayOnBack =
      new ConfigValue<>("flags.display-on-back", Boolean.class, true);
  private ConfigValue<Double> displayHeight =
      new ConfigValue<>("flags.display-height", Double.class, 1.0)
          .setValidator(ConfigValidator.min(0.0));

  // ========== Drop Behavior ==========
  private ConfigValue<Boolean> dropOnDeath =
      new ConfigValue<>("flags.drop-on-death", Boolean.class, true);
  private ConfigValue<Boolean> dropOnDisconnect =
      new ConfigValue<>("flags.drop-on-disconnect", Boolean.class, true);

  // Singleton
  private static class Singleton {
    private static final FlagComponentConfig INSTANCE = new FlagComponentConfig();
  }

  public static FlagComponentConfig getInstance() {
    return Singleton.INSTANCE;
  }

  private FlagComponentConfig() {}

  @Override
  public void log(String message) {
    Main.log(message);
  }

  @Override
  public String getName() {
    return "components/flag";
  }

  @Override
  public JavaPlugin getMain() {
    return Main.getInstance();
  }

  @Override
  public void loadData() {
    // Auto-return
    autoReturnEnabled = getConfigValue(autoReturnEnabled);
    autoReturnTime = getConfigValue(autoReturnTime);

    // Sneak-return
    enableSneakReturn = getConfigValue(enableSneakReturn);
    sneakReturnTime = getConfigValue(sneakReturnTime);
    sneakReturnRadius = getConfigValue(sneakReturnRadius);
    preventSneakReturnFinalSeconds = getConfigValue(preventSneakReturnFinalSeconds);

    // Visual effects
    showHolderGlow = getConfigValue(showHolderGlow);
    showSpawnParticles = getConfigValue(showSpawnParticles);
    showIdleAnimation = getConfigValue(showIdleAnimation);
    displayOnBack = getConfigValue(displayOnBack);
    displayHeight = getConfigValue(displayHeight);

    // Drop behavior
    dropOnDeath = getConfigValue(dropOnDeath);
    dropOnDisconnect = getConfigValue(dropOnDisconnect);
  }

  // ========== Getters ==========

  public boolean isAutoReturnEnabled() {
    return autoReturnEnabled.getValue();
  }

  public int getAutoReturnTime() {
    return autoReturnTime.getValue();
  }

  public boolean isEnableSneakReturn() {
    return enableSneakReturn.getValue();
  }

  public int getSneakReturnTime() {
    return sneakReturnTime.getValue();
  }

  public double getSneakReturnRadius() {
    return sneakReturnRadius.getValue();
  }

  public int getPreventSneakReturnFinalSeconds() {
    return preventSneakReturnFinalSeconds.getValue();
  }

  public boolean isShowHolderGlow() {
    return showHolderGlow.getValue();
  }

  public boolean isShowSpawnParticles() {
    return showSpawnParticles.getValue();
  }

  public boolean isShowIdleAnimation() {
    return showIdleAnimation.getValue();
  }

  public boolean isDisplayOnBack() {
    return displayOnBack.getValue();
  }

  public double getDisplayHeight() {
    return displayHeight.getValue();
  }

  public boolean isDropOnDeath() {
    return dropOnDeath.getValue();
  }

  public boolean isDropOnDisconnect() {
    return dropOnDisconnect.getValue();
  }
}
