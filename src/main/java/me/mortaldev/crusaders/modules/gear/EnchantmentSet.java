package me.mortaldev.crusaders.modules.gear;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;

/**
 * Manages enchantments for gear items. Supports all Minecraft enchantments and allows fine-grained
 * control over enchantment levels.
 */
public class EnchantmentSet {
  private final Map<Enchantment, Integer> enchantments;

  public EnchantmentSet() {
    this.enchantments = new HashMap<>();
  }

  @JsonCreator
  public EnchantmentSet(@JsonProperty("enchantments") Map<String, Integer> enchantmentStrings) {
    this.enchantments = new HashMap<>();
    if (enchantmentStrings != null && !enchantmentStrings.isEmpty()) {
      // Deserialize from string keys (e.g., "minecraft:sharpness") to Enchantment objects
      for (Map.Entry<String, Integer> entry : enchantmentStrings.entrySet()) {
        Enchantment enchant = Enchantment.getByKey(NamespacedKey.fromString(entry.getKey()));
        if (enchant != null) {
          this.enchantments.put(enchant, entry.getValue());
        }
      }
    }
  }

  /**
   * Sets an enchantment to a specific level.
   *
   * @param enchantment The enchantment to set
   * @param level The level (1-255)
   * @return This EnchantmentSet for chaining
   */
  public EnchantmentSet set(Enchantment enchantment, int level) {
    if (level <= 0) {
      enchantments.remove(enchantment);
    } else {
      enchantments.put(enchantment, Math.min(level, 255));
    }
    return this;
  }

  /**
   * Removes an enchantment.
   *
   * @param enchantment The enchantment to remove
   * @return This EnchantmentSet for chaining
   */
  public EnchantmentSet remove(Enchantment enchantment) {
    enchantments.remove(enchantment);
    return this;
  }

  /**
   * Gets the level of an enchantment, or 0 if not present.
   *
   * @param enchantment The enchantment to check
   * @return The level (0 if not present)
   */
  public int get(Enchantment enchantment) {
    return enchantments.getOrDefault(enchantment, 0);
  }

  /**
   * Checks if an enchantment is present.
   *
   * @param enchantment The enchantment to check
   * @return True if the enchantment is present
   */
  public boolean has(Enchantment enchantment) {
    return enchantments.containsKey(enchantment);
  }

  @JsonProperty("enchantments")
  public Map<String, Integer> getEnchantments() {
    // Serialize to string keys (e.g., "minecraft:sharpness") for JSON compatibility
    Map<String, Integer> enchantmentStrings = new HashMap<>();
    for (Map.Entry<Enchantment, Integer> entry : enchantments.entrySet()) {
      enchantmentStrings.put(entry.getKey().getKey().toString(), entry.getValue());
    }
    return enchantmentStrings;
  }

  @JsonIgnore
  public Map<Enchantment, Integer> getEnchantmentsMap() {
    return new HashMap<>(enchantments);
  }

  @JsonIgnore
  public boolean isEmpty() {
    return enchantments.isEmpty();
  }

  public EnchantmentSet copy() {
    EnchantmentSet copy = new EnchantmentSet();
    copy.enchantments.putAll(this.enchantments);
    return copy;
  }

  /**
   * Applies all enchantments to an ItemStack. Uses addUnsafeEnchantment to bypass vanilla
   * restrictions (e.g., Loyalty on non-tridents, high levels, conflicting enchants).
   *
   * @param itemStack The item to enchant
   */
  public void applyTo(ItemStack itemStack) {
    for (Map.Entry<Enchantment, Integer> entry : enchantments.entrySet()) {
      itemStack.addUnsafeEnchantment(entry.getKey(), entry.getValue());
    }
  }
}