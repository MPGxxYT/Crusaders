package me.mortaldev.crusaders.configs.containers.ctf;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValue;
import me.mortaldev.ValueContainer;

/**
 * Container for debug-related configuration values.
 */
public class DebugContainer extends ValueContainer {
  private ConfigValue<Boolean> logPhaseTransitions;
  private ConfigValue<Boolean> logFlagEvents;
  private ConfigValue<Boolean> logCaptureEvents;
  private ConfigValue<Boolean> verboseLogging;

  public DebugContainer(AbstractConfig config, String pathPrefix) {
    super(config, pathPrefix);
  }

  @Override
  protected void load() {
    logPhaseTransitions = loadValue("log-phase-transitions", Boolean.class, true);
    logFlagEvents = loadValue("log-flag-events", Boolean.class, true);
    logCaptureEvents = loadValue("log-capture-events", Boolean.class, true);
    verboseLogging = loadValue("verbose-logging", Boolean.class, false);
  }

  public boolean isLogPhaseTransitions() {
    return logPhaseTransitions.getValue();
  }

  public boolean isLogFlagEvents() {
    return logFlagEvents.getValue();
  }

  public boolean isLogCaptureEvents() {
    return logCaptureEvents.getValue();
  }

  public boolean isVerboseLogging() {
    return verboseLogging.getValue();
  }
}
