package me.mortaldev.crusaders.modules.classes.trait;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Wrapper for a Trait that includes customizable name and description. The actual trait behavior is
 * looked up from the TraitRegistry using the type identifier.
 */
public class ConfiguredTrait {

  private String type; // e.g., "soul_quiver", "pyres_bow"
  private String name;
  private String description;

  // Cached instance - not serialized to JSON
  private transient Trait cachedInstance;

  /** Default constructor for Jackson deserialization. */
  @JsonCreator
  public ConfiguredTrait(
      @JsonProperty("type") String type,
      @JsonProperty("name") String name,
      @JsonProperty("description") String description) {
    this.type = type;
    this.name = name;
    this.description = description;
  }

  /**
   * Creates a ConfiguredTrait with default name and description from the trait instance.
   *
   * @param type The trait type identifier
   */
  public ConfiguredTrait(String type) {
    this.type = type;
    Trait trait = TraitRegistry.get(type);
    this.name = trait.getDefaultName();
    this.description = trait.getDefaultDescription();
  }

  /**
   * Gets the actual trait instance from the registry.
   *
   * @return The trait instance
   */
  public Trait getInstance() {
    if (cachedInstance == null) {
      cachedInstance = TraitRegistry.get(type);
    }
    return cachedInstance;
  }

  public String getType() {
    return type;
  }

  public void setType(String type) {
    this.type = type;
    this.cachedInstance = null; // Clear cache when type changes
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }
}