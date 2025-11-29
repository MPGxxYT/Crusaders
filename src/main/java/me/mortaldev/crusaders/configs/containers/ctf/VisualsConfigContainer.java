package me.mortaldev.crusaders.configs.containers.ctf;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValidator;
import me.mortaldev.ConfigValue;
import me.mortaldev.ConfigValueContainer;

/**
 * Container for visual and audio-related configuration values.
 */
public class VisualsConfigContainer extends ConfigValueContainer {
  private ConfigValue<Integer> spawnGlowRadius;
  private ConfigValue<Boolean> particleEffects;
  private ConfigValue<Boolean> soundEffects;

  public VisualsConfigContainer(AbstractConfig config, String pathPrefix) {
    super(config, pathPrefix);
  }

  @Override
  protected void load() {
    setHeaderComment("Visual & Audio (General)");
    spawnGlowRadius = loadValue("spawn-glow-radius", Integer.class, 1, ConfigValidator.min(0), "Radius of glowing spawn blocks");
    particleEffects = loadValue("particle-effects", Boolean.class, true, "Enable particle effects");
    soundEffects = loadValue("sound-effects", Boolean.class, true, "Enable sound effects");
  }

  public int getSpawnGlowRadius() {
    return spawnGlowRadius.getValue();
  }

  public boolean isParticleEffects() {
    return particleEffects.getValue();
  }

  public boolean isSoundEffects() {
    return soundEffects.getValue();
  }
}
