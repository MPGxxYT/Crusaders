package me.mortaldev.crusaders.modules.gear;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import me.mortaldev.crusaders.Main;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class AttributeSet {
  private static final String PDC_PREFIX = "attr_";

  private final Map<ItemAttribute, Double> attributes;
  private final Set<ItemAttribute> hiddenAttributes;

  public AttributeSet() {
    this.attributes = new EnumMap<>(ItemAttribute.class);
    this.hiddenAttributes = EnumSet.noneOf(ItemAttribute.class);
  }

  @JsonCreator
  public AttributeSet(
      @JsonProperty("attributes") Map<ItemAttribute, Double> attributes,
      @JsonProperty("hiddenAttributes") Set<ItemAttribute> hiddenAttributes) {
    if (attributes == null || attributes.isEmpty()) {
      this.attributes = new EnumMap<>(ItemAttribute.class);
    } else {
      this.attributes = new EnumMap<>(attributes);
    }
    if (hiddenAttributes == null || hiddenAttributes.isEmpty()) {
      this.hiddenAttributes = EnumSet.noneOf(ItemAttribute.class);
    } else {
      this.hiddenAttributes = EnumSet.copyOf(hiddenAttributes);
    }
  }

  public AttributeSet set(ItemAttribute attribute, double value) {
    attributes.put(attribute, value);
    return this;
  }

  public AttributeSet remove(ItemAttribute attribute) {
    attributes.remove(attribute);
    hiddenAttributes.remove(attribute);
    return this;
  }

  public double get(ItemAttribute attribute) {
    return attributes.getOrDefault(attribute, attribute.getDefaultValue());
  }

  public boolean has(ItemAttribute attribute) {
    return attributes.containsKey(attribute);
  }

  public boolean isHidden(ItemAttribute attribute) {
    return hiddenAttributes.contains(attribute);
  }

  public boolean isVisible(ItemAttribute attribute) {
    return !hiddenAttributes.contains(attribute);
  }

  public AttributeSet setHidden(ItemAttribute attribute, boolean hidden) {
    if (hidden) {
      hiddenAttributes.add(attribute);
    } else {
      hiddenAttributes.remove(attribute);
    }
    return this;
  }

  public AttributeSet toggleVisibility(ItemAttribute attribute) {
    if (hiddenAttributes.contains(attribute)) {
      hiddenAttributes.remove(attribute);
    } else {
      hiddenAttributes.add(attribute);
    }
    return this;
  }

  @JsonProperty("attributes")
  public Map<ItemAttribute, Double> getAttributes() {
    return new EnumMap<>(attributes);
  }

  @JsonProperty("hiddenAttributes")
  public Set<ItemAttribute> getHiddenAttributes() {
    return EnumSet.copyOf(hiddenAttributes);
  }

  @JsonIgnore
  public boolean isEmpty() {
    return attributes.isEmpty();
  }

  public AttributeSet copy() {
    AttributeSet copy = new AttributeSet(this.attributes, this.hiddenAttributes);
    return copy;
  }

  @JsonIgnore
  public List<String> toLoreDev() {
    List<String> lore = new ArrayList<>();

    // Group by category for organized display
    for (ItemAttribute.AttributeCategory category : ItemAttribute.AttributeCategory.values()) {
      for (ItemAttribute attr : ItemAttribute.values()) {
        if (attr.getCategory() == category && attributes.containsKey(attr)) {
          double value = attributes.get(attr);
          String formatted = attr.formatValue(value);
          String line = attr.getIcon() + " " + attr.getDisplayName() + ": " + formatted;
          lore.add("<" + toHex(attr.getColor()) + ">" + line);
        }
      }
    }

    return lore;
  }

  @JsonIgnore
  public List<String> toLore() {
    List<String> lore = new ArrayList<>();

    // Group by category for organized display
    for (ItemAttribute.AttributeCategory category : ItemAttribute.AttributeCategory.values()) {
      for (ItemAttribute attr : ItemAttribute.values()) {
        if (attr.getCategory() == category && attributes.containsKey(attr) && !hiddenAttributes.contains(attr)) {
          double value = attributes.get(attr);
          String formatted = attr.formatValue(value);
          String line = attr.getIcon() + " " + attr.getDisplayName() + ": " + formatted;
          lore.add("<" + toHex(attr.getColor()) + ">" + line);
        }
      }
    }

    return lore;
  }

  private String toHex(net.kyori.adventure.text.format.TextColor color) {
    return String.format("#%06X", color.value());
  }

  public void writeToPDC(ItemStack itemStack) {
    itemStack.editMeta(meta -> {
      PersistentDataContainer pdc = meta.getPersistentDataContainer();
      for (Map.Entry<ItemAttribute, Double> entry : attributes.entrySet()) {
        NamespacedKey key = new NamespacedKey(Main.getInstance(), PDC_PREFIX + entry.getKey().getPdcKey());
        pdc.set(key, PersistentDataType.DOUBLE, entry.getValue());
      }
    });
  }

  public static AttributeSet readFromPDC(ItemStack itemStack) {
    if (itemStack == null || !itemStack.hasItemMeta()) {
      return null;
    }

    ItemMeta meta = itemStack.getItemMeta();
    PersistentDataContainer pdc = meta.getPersistentDataContainer();
    AttributeSet set = new AttributeSet();
    boolean hasAny = false;

    for (ItemAttribute attr : ItemAttribute.values()) {
      NamespacedKey key = new NamespacedKey(Main.getInstance(), PDC_PREFIX + attr.getPdcKey());
      if (pdc.has(key, PersistentDataType.DOUBLE)) {
        Double value = pdc.get(key, PersistentDataType.DOUBLE);
        if (value != null) {
          set.set(attr, value);
          hasAny = true;
        }
      }
    }

    return hasAny ? set : null;
  }

  public static boolean hasAttributes(ItemStack itemStack) {
    return readFromPDC(itemStack) != null;
  }
}
