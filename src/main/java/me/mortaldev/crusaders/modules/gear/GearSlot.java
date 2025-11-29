package me.mortaldev.crusaders.modules.gear;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import me.mortaldev.crudapi.CRUD;

@JsonIgnoreProperties(ignoreUnknown = true)
public class GearSlot implements CRUD.Identifiable {
  private final String id;
  private GearType gearType;
  private String displayName;
  private String description;
  private AttributeSet attributes;
  private String defaultSkinId;
  private int inventorySlot;
  private String abilityType; // If non-null, this GearSlot is managed by an ability

  @JsonCreator
  public GearSlot(
      @JsonProperty("id") String id,
      @JsonProperty("gearType") GearType gearType,
      @JsonProperty("displayName") String displayName,
      @JsonProperty("description") String description,
      @JsonProperty("attributes") AttributeSet attributes,
      @JsonProperty("defaultSkinId") String defaultSkinId,
      @JsonProperty("inventorySlot") int inventorySlot,
      @JsonProperty("abilityType") String abilityType) {
    this.id = id;
    this.gearType = gearType;
    this.displayName = displayName;
    this.description = description;
    this.attributes = attributes != null ? attributes : new AttributeSet();
    this.defaultSkinId = defaultSkinId;
    this.inventorySlot = inventorySlot;
    this.abilityType = abilityType;
  }

  public static GearSlot create(String id, GearType gearType) {
    GearSlot slot = new GearSlot(
        id,
        gearType,
        gearType.getDisplayName(),
        "No description set.",
        new AttributeSet(),
        null,
        -1,  // Default to auto-slot
        null // Not ability-managed
    );

    // Set default attributes based on gear type
    if (gearType.isWeapon()) {
      slot.getAttributes().set(ItemAttribute.DAMAGE, 1.0);
    } else if (gearType.isArmor()) {
      slot.getAttributes().set(ItemAttribute.ARMOR, 1.0);
    } else if (gearType.isTool()) {
      slot.getAttributes().set(ItemAttribute.MINING_SPEED, 1.0);
    }

    return slot;
  }

  /**
   * Creates a GearSlot that is managed by an ability.
   * These slots cannot be manually deleted and are tied to the ability lifecycle.
   *
   * @param id The unique identifier for this gear slot
   * @param gearType The type of gear
   * @param abilityType The ability type identifier (e.g., "keraunos", "pyres_bow")
   * @param displayName The display name for this gear
   * @return A new ability-managed GearSlot
   */
  public static GearSlot createForAbility(String id, GearType gearType, String abilityType, String displayName) {
    GearSlot slot = new GearSlot(
        id,
        gearType,
        displayName,
        "Ability weapon",
        new AttributeSet(),
        null,
        -1,  // Default to auto-slot
        abilityType
    );

    // Set default attributes based on gear type
    if (gearType.isWeapon()) {
      slot.getAttributes().set(ItemAttribute.DAMAGE, 1.0);
    } else if (gearType.isArmor()) {
      slot.getAttributes().set(ItemAttribute.ARMOR, 1.0);
    } else if (gearType.isTool()) {
      slot.getAttributes().set(ItemAttribute.MINING_SPEED, 1.0);
    }

    return slot;
  }

  @Override
  public String getId() {
    return id;
  }

  public GearType getGearType() {
    return gearType;
  }

  public void setGearType(GearType gearType) {
    this.gearType = gearType;
  }

  public String getDisplayName() {
    return displayName;
  }

  public void setDisplayName(String displayName) {
    this.displayName = displayName;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public AttributeSet getAttributes() {
    return attributes;
  }

  public void setAttributes(AttributeSet attributes) {
    this.attributes = attributes;
  }

  public String getDefaultSkinId() {
    return defaultSkinId;
  }

  public void setDefaultSkinId(String defaultSkinId) {
    this.defaultSkinId = defaultSkinId;
  }

  public int getInventorySlot() {
    return inventorySlot;
  }

  public void setInventorySlot(int inventorySlot) {
    this.inventorySlot = inventorySlot;
  }

  public String getAbilityType() {
    return abilityType;
  }

  public void setAbilityType(String abilityType) {
    this.abilityType = abilityType;
  }

  /**
   * Returns true if this GearSlot is managed by an ability.
   * Ability-managed GearSlots cannot be manually deleted.
   */
  public boolean isAbilityManaged() {
    return abilityType != null && !abilityType.isEmpty();
  }
}
