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
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

public class Classes implements CRUD.Identifiable {
  private final String id;
  private Material icon;
  private String name;
  private String description;
  private final Set<LoadoutItem> loadout;
  private int cost;
  private final List<ConfiguredTrait> abilities;
  private final List<ConfiguredTrait> passives;

  @JsonCreator
  public Classes(
      @JsonProperty("id") String id,
      @JsonProperty("loadout") Set<LoadoutItem> loadout,
      @JsonProperty("abilities") List<ConfiguredTrait> abilities,
      @JsonProperty("passives") List<ConfiguredTrait> passives) {
    this.id = id;
    this.loadout = loadout == null ? new HashSet<>() : loadout;
    this.abilities = abilities == null ? new ArrayList<>() : abilities;
    this.passives = passives == null ? new ArrayList<>() : passives;
  }

  public static Classes create(String id) {
    Classes classes = new Classes(id, new HashSet<>(), new ArrayList<>(), new ArrayList<>());
    classes.setName(id);
    classes.setDescription("Default description.");
    classes.setIcon(Material.NETHER_STAR);
    return classes;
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
   * Adds an ability by its type identifier.
   *
   * @param abilityType The ability type (e.g., "pyres_bow")
   */
  public void addAbility(String abilityType) {
    abilities.add(new ConfiguredTrait(abilityType));
  }

  /**
   * Adds an ability with custom name and description.
   *
   * @param configuredTrait The configured trait
   */
  public void addAbility(ConfiguredTrait configuredTrait) {
    abilities.add(configuredTrait);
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
}
