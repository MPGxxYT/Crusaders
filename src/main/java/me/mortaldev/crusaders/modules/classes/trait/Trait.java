package me.mortaldev.crusaders.modules.classes.trait;

/**
 * Base class for all traits (abilities and passives). Traits define behavior for player classes.
 * Instances are registered in TraitRegistry and referenced via ConfiguredTrait wrappers.
 */
public abstract class Trait {

  /**
   * Gets the default name for this trait.
   *
   * @return The default name
   */
  public abstract String getDefaultName();

  /**
   * Gets the default description for this trait.
   *
   * @return The default description
   */
  public abstract String getDefaultDescription();
}
