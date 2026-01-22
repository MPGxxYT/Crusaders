package me.mortaldev.crusaders.modules.classes;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonValue;
import me.mortaldev.crudapi.CRUD;
import me.mortaldev.crusaders.modules.classes.trait.Ability;
import me.mortaldev.crusaders.modules.classes.trait.ConfiguredTrait;
import me.mortaldev.crusaders.modules.classes.trait.Passive;
import me.mortaldev.crusaders.modules.classes.trait.TraitRegistry;
import me.mortaldev.crusaders.modules.gear.AttributeSet;
import me.mortaldev.crusaders.modules.gear.GearSlot;
import me.mortaldev.crusaders.modules.gear.GearType;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

public class Classes implements CRUD.Identifiable {
  private final String id;
  private Material icon;
  private String name;
  private String description;
  private final Set<LoadoutItem> loadout;
  private final List<GearSlot> gear;
  private AttributeSet globalAttributes;
  private int cost;
  private final List<ConfiguredTrait> abilities;
  private final List<ConfiguredTrait> passives;
  private String defaultSkinSetId; // Default skin set for this class

  @JsonCreator
  public Classes(
      @JsonProperty("id") String id,
      @JsonProperty("loadout") Set<LoadoutItem> loadout,
      @JsonProperty("gear") List<GearSlot> gear,
      @JsonProperty("globalAttributes") AttributeSet globalAttributes,
      @JsonProperty("abilities") List<ConfiguredTrait> abilities,
      @JsonProperty("passives") List<ConfiguredTrait> passives,
      @JsonProperty("defaultSkinSetId") String defaultSkinSetId) {
    this.id = id;
    this.loadout = loadout == null ? new HashSet<>() : loadout;
    this.gear = gear == null ? new ArrayList<>() : gear;
    this.globalAttributes = globalAttributes == null ? new AttributeSet() : globalAttributes;
    this.abilities = abilities == null ? new ArrayList<>() : abilities;
    this.passives = passives == null ? new ArrayList<>() : passives;
    this.defaultSkinSetId = defaultSkinSetId;
  }

  public static Classes create(String id) {
    Classes classes =
        new Classes(
            id,
            new HashSet<>(),
            new ArrayList<>(),
            new AttributeSet(),
            new ArrayList<>(),
            new ArrayList<>(),
            null);
    classes.setName(id);
    classes.setDescription("Default description.");
    classes.setIcon(Material.NETHER_STAR);
    return classes;
  }

  @JsonIgnore
  public boolean isValid() {
    return name != null
        && !name.isEmpty()
        && description != null
        && !description.isEmpty()
        && icon != null;
  }

  @Override
  public String getId() {
    return id;
  }

  public Material getIcon() {
    return icon;
  }

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }

  public Set<LoadoutItem> getLoadout() {
    return loadout;
  }

  public List<GearSlot> getGear() {
    return gear;
  }

  public AttributeSet getGlobalAttributes() {
    return globalAttributes;
  }

  public void setGlobalAttributes(AttributeSet globalAttributes) {
    this.globalAttributes = globalAttributes;
  }

  public GearSlot getGearSlot(String id) {
    return gear.stream().filter(slot -> slot.getId().equals(id)).findFirst().orElse(null);
  }

  public void addGearSlot(GearSlot gearSlot) {
    gear.add(gearSlot);
  }

  public void removeGearSlot(GearSlot gearSlot) {
    gear.remove(gearSlot);
  }

  public void removeGearSlot(String id) {
    gear.removeIf(slot -> slot.getId().equals(id));
  }

  /**
   * Gets a GearSlot by its linked ability type.
   *
   * @param abilityType The ability type identifier
   * @return The GearSlot linked to this ability, or null if not found
   */
  public GearSlot getGearSlotByAbility(String abilityType) {
    return gear.stream()
        .filter(slot -> abilityType.equals(slot.getAbilityType()))
        .findFirst()
        .orElse(null);
  }

  /** Generates a unique GearSlot ID for an ability. */
  private String generateAbilityGearSlotId(String abilityType) {
    return id + "_" + abilityType + "_gear";
  }

  public void setIcon(Material icon) {
    this.icon = icon;
  }

  public void setName(String name) {
    this.name = name;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public void setCost(int cost) {
    this.cost = cost;
  }

  public int getCost() {
    return cost;
  }

  /**
   * Gets the actual Ability instances from configured traits.
   *
   * @return List of ability instances
   */
  @JsonIgnore
  public List<Ability> getAbilities() {
    return abilities.stream().map(ct -> (Ability) ct.getInstance()).collect(Collectors.toList());
  }

  /**
   * Gets the actual Passive instances from configured traits.
   *
   * @return List of passive instances
   */
  @JsonIgnore
  public List<Passive> getPassives() {
    return passives.stream().map(ct -> (Passive) ct.getInstance()).collect(Collectors.toList());
  }

  /**
   * Gets the configured ability traits (with custom names/descriptions).
   *
   * @return List of configured ability traits
   */
  @JsonProperty("abilities")
  public List<ConfiguredTrait> getConfiguredAbilities() {
    return abilities;
  }

  /**
   * Gets the configured passive traits (with custom names/descriptions).
   *
   * @return List of configured passive traits
   */
  @JsonProperty("passives")
  public List<ConfiguredTrait> getConfiguredPassives() {
    return passives;
  }

  public void addLoadoutItem(LoadoutItem loadoutItem) {
    loadout.add(loadoutItem);
  }

  public void addLoadoutItem(ItemStack itemStack) {
    loadout.add(new LoadoutItem(itemStack));
  }

  public void removeLoadoutItem(LoadoutItem loadoutItem) {
    loadout.remove(loadoutItem);
  }

  public void removeLoadoutItem(ItemStack itemStack) {
    loadout.removeIf(loadoutItem -> loadoutItem.getItemStack().equals(itemStack));
  }

  /**
   * Adds an ability by its type identifier. If the ability provides gear (has a GearType), a
   * GearSlot is automatically created.
   *
   * @param abilityType The ability type (e.g., "pyres_bow")
   */
  public void addAbility(String abilityType) {
    ConfiguredTrait configuredTrait = new ConfiguredTrait(abilityType);
    abilities.add(configuredTrait);
    createGearSlotForAbilityIfNeeded(abilityType, configuredTrait);
  }

  /**
   * Adds an ability with custom name and description. If the ability provides gear (has a
   * GearType), a GearSlot is automatically created.
   *
   * @param configuredTrait The configured trait
   */
  public void addAbility(ConfiguredTrait configuredTrait) {
    abilities.add(configuredTrait);
    createGearSlotForAbilityIfNeeded(configuredTrait.getType(), configuredTrait);
  }

  /** Creates a GearSlot for an ability if it provides gear. */
  private void createGearSlotForAbilityIfNeeded(
      String abilityType, ConfiguredTrait configuredTrait) {
    Ability ability = (Ability) TraitRegistry.get(abilityType);
    if (ability == null) {
      return;
    }

    GearType gearType = ability.getGearType();
    if (gearType == null) {
      return; // Ability doesn't provide gear
    }

    // Check if GearSlot already exists for this ability
    if (getGearSlotByAbility(abilityType) != null) {
      return;
    }

    // Create a new GearSlot for this ability
    String gearSlotId = generateAbilityGearSlotId(abilityType);
    String displayName =
        configuredTrait.getName() != null ? configuredTrait.getName() : ability.getDefaultName();
    GearSlot gearSlot = GearSlot.createForAbility(gearSlotId, gearType, abilityType, displayName);
    gear.add(gearSlot);
  }

  /**
   * Removes an ability and its associated GearSlot if it has one.
   *
   * @param abilityType The ability type to remove
   */
  public void removeAbility(String abilityType) {
    abilities.removeIf(ct -> ct.getType().equals(abilityType));
    // Also remove the associated GearSlot
    gear.removeIf(slot -> abilityType.equals(slot.getAbilityType()));
  }

  /**
   * Adds a passive by its type identifier.
   *
   * @param passiveType The passive type (e.g., "soul_quiver")
   */
  public void addPassive(String passiveType) {
    passives.add(new ConfiguredTrait(passiveType));
  }

  /**
   * Adds a passive with custom name and description.
   *
   * @param configuredTrait The configured trait
   */
  public void addPassive(ConfiguredTrait configuredTrait) {
    passives.add(configuredTrait);
  }

  public String getDefaultSkinSetId() {
    return defaultSkinSetId;
  }

  public void setDefaultSkinSetId(String defaultSkinSetId) {
    this.defaultSkinSetId = defaultSkinSetId;
  }
}
