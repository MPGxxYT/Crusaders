package me.mortaldev.crusaders.configs.containers.ctf;

import me.mortaldev.AbstractConfig;
import me.mortaldev.ConfigValue;
import me.mortaldev.ConfigValueContainer;

/**
 * Container for debug-related configuration values.
 */
public class DebugConfigContainer extends ConfigValueContainer {
  private ConfigValue<Boolean> logPhaseTransitions;
  private ConfigValue<Boolean> logFlagEvents;
  private ConfigValue<Boolean> logCaptureEvents;
  private ConfigValue<Boolean> verboseLogging;

  public DebugConfigContainer(AbstractConfig config, String pathPrefix) {
    super(config, pathPrefix);
  }

  @Override
  protected void load() {
    setHeaderComment("Debug Settings");
    logPhaseTransitions = loadValue("log-phase-transitions", Boolean.class, true, "Log when game phases change");
    logFlagEvents = loadValue("log-flag-events", Boolean.class, true, "Log flag pickup/drop events");
    logCaptureEvents = loadValue("log-capture-events", Boolean.class, true, "Log flag capture events");
    verboseLogging = loadValue("verbose-logging", Boolean.class, false, "Enable verbose debug logging");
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
