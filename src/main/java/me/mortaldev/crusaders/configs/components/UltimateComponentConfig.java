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
 * Configuration for UltimateComponent.
 * Manages ultimate perk spawning, timing, and visual/audio announcements.
 */
public class UltimateComponentConfig extends AbstractConfig {

  // ========== Ultimate Settings ==========
  private ConfigValue<Boolean> enabled =
      new ConfigValue<>("ultimate.enabled", Boolean.class, true);
  private ConfigValue<Integer> spawnInterval =
      new ConfigValue<>("ultimate.spawn-interval", Integer.class, 60)
          .setValidator(ConfigValidator.min(1));
  private ConfigValue<String> spawnPoint =
      new ConfigValue<>("ultimate.spawn-point", String.class, "ultSpawn");

  // ========== Ultimate Item ==========
  private ConfigValue<String> material =
      new ConfigValue<>("ultimate.material", String.class, "NETHER_STAR");
  private ConfigValue<String> buttonName =
      new ConfigValue<>("ultimate.name", String.class, "&5&lUltimate Perk");

  // ========== Visual & Audio ==========
  private ConfigValue<Boolean> showSpawnAnimation =
      new ConfigValue<>("ultimate.show-spawn-animation", Boolean.class, true);
  private ConfigValue<Boolean> announceSpawn =
      new ConfigValue<>("ultimate.announce-spawn", Boolean.class, true);
  private ConfigValue<List> spawnMessages =
      new ConfigValue<>(
              "ultimate.spawn-messages",
              List.class,
              List.of(
                  "&3The &lUltimate Perk&3 has spawned!", "&7&oFind it at the center of the map."))
          .setValidator(ListValidators.allInstanceOf(String.class));

  // Singleton
  private static class Singleton {
    private static final UltimateComponentConfig INSTANCE = new UltimateComponentConfig();
  }

  public static UltimateComponentConfig getInstance() {
    return Singleton.INSTANCE;
  }

  private UltimateComponentConfig() {}

  @Override
  public void log(String message) {
    Main.log(message);
  }

  @Override
  public String getName() {
    return "components/ultimate";
  }

  @Override
  public JavaPlugin getMain() {
    return Main.getInstance();
  }

  @Override
  public void loadData() {
    // Ultimate settings
    enabled = getConfigValue(enabled);
    spawnInterval = getConfigValue(spawnInterval);
    spawnPoint = getConfigValue(spawnPoint);

    // Ultimate item
    material = getConfigValue(material);
    buttonName = getConfigValue(buttonName);

    // Visual & audio
    showSpawnAnimation = getConfigValue(showSpawnAnimation);
    announceSpawn = getConfigValue(announceSpawn);
    spawnMessages = getConfigValue(spawnMessages);
  }

  // ========== Getters ==========

  public boolean isEnabled() {
    return enabled.getValue();
  }

  public int getSpawnInterval() {
    return spawnInterval.getValue();
  }

  public String getSpawnPoint() {
    return spawnPoint.getValue();
  }

  public Material getMaterial() {
    return Material.valueOf(material.getValue());
  }
  public String getButtonName() {
    return buttonName.getValue();
  }

  public boolean isShowSpawnAnimation() {
    return showSpawnAnimation.getValue();
  }

  public boolean isAnnounceSpawn() {
    return announceSpawn.getValue();
  }

  public List<String> getSpawnMessages() {
    return (List<String>) (List<?>) spawnMessages.getValue();
  }
}
