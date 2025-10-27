package me.mortaldev.crusaders.modules.match.core;

/**
 * Abstract base class for match components. Provides default no-op implementations for lifecycle
 * methods.
 *
 * @param <T> The type of match context this component operates on
 */
public abstract class AbstractMatchComponent<T extends MatchContext>
    implements IMatchComponent<T> {

  private boolean enabled = true;

  @Override
  public void initialize(T context) {
    // Override if needed
  }

  @Override
  public void start(T context) {
    // Override if needed
  }

  @Override
  public void end(T context) {
    // Override if needed
  }

  @Override
  public void cleanup(T context) {
    // Override if needed
  }

  @Override
  public boolean isEnabled() {
    return enabled;
  }

  /**
   * Sets whether this component is enabled.
   *
   * @param enabled true to enable, false to disable
   */
  public void setEnabled(boolean enabled) {
    this.enabled = enabled;
  }
}
