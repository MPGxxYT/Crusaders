package me.mortaldev.crusaders.utils;

import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemAttributeModifiers;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.TypedKey;
import java.util.*;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.Registry;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Utility class for handling ItemStack objects, including serialization, deserialization, and
 * building with custom properties.
 *
 * <p>For Paper 1.21.8+ DataComponentTypes examples, see DataComponentTypes.md
 *
 * <p>v1.2.0
 */
public class ItemStackHelper {

  public record NameHolder(String stringName, Component componentName) {
    public boolean hasComponent() {
      return componentName != null;
    }

    public Component asComponent() {
      if (hasComponent()) {
        return componentName;
      } else {
        return Component.text(stringName);
      }
    }

    public String asString() {
      if (hasComponent()) {
        return TextUtil.deformat(componentName);
      } else {
        return stringName;
      }
    }
  }

  private static final Set<Character> VOWELS = Set.of('a', 'e', 'i', 'o', 'u');

  /**
   * Converts the given ItemStack into a grammatically correct item name string.
   *
   * @param itemStack The ItemStack to convert.
   * @return The grammatically correct item name string.
   */
  public static String grammarItem(@NotNull ItemStack itemStack) {
    String name = itemName(itemStack);
    if (name.isEmpty()) {
      return "an Item";
    }

    if (itemStack.getAmount() > 1) {
      return itemStack.getAmount() + " " + pluralize(name);
    }

    String lowerName = name.toLowerCase();
    char lastChar = lowerName.charAt(lowerName.length() - 1);

    // Items ending in 's' don't need article modification
    if (lastChar == 's') {
      return name;
    }

    char firstChar = lowerName.charAt(0);
    return (VOWELS.contains(firstChar) ? "an " : "a ") + name;
  }

  /**
   * Converts a singular item name to its plural form.
   *
   * @param name The singular name to pluralize.
   * @return The pluralized name.
   */
  private static String pluralize(@NotNull String name) {
    String lowerName = name.toLowerCase();
    char lastChar = lowerName.charAt(lowerName.length() - 1);

    if (lastChar == 's'
        || lastChar == 'x'
        || lastChar == 'z'
        || lowerName.endsWith("sh")
        || lowerName.endsWith("ch")) {
      return name + "es";
    }
    return name + "s";
  }

  /**
   * Retrieves the name of an ItemStack, including both its formatted string name and its Component
   * display name.
   *
   * @param item The ItemStack to retrieve the name from.
   * @return A NameHolder record containing the string name and Component display name (if present).
   */
  public static NameHolder getName(@NotNull ItemStack item) {
    if (item.hasItemMeta()) {
      Component displayName = item.getItemMeta().displayName();
      if (item.getItemMeta().hasDisplayName() && displayName != null) {
        return new NameHolder(itemName(item), displayName);
      } else {
        return new NameHolder(itemName(item), null);
      }
    } else {
      return new NameHolder(itemName(item), null);
    }
  }

  /**
   * Converts the given ItemStack into a formatted item name string.
   *
   * @param itemStack The ItemStack to convert.
   * @return The formatted item name string.
   */
  public static String itemName(@NotNull ItemStack itemStack) {
    String key = itemStack.getType().getKey().getKey();
    String[] parts = key.split("_");

    if (parts.length == 0) {
      return "";
    }

    if (parts.length == 1) {
      return capitalize(parts[0]);
    }

    StringBuilder result = new StringBuilder(key.length() + parts.length);
    for (int i = 0; i < parts.length; i++) {
      if (!parts[i].isEmpty()) {
        if (i > 0) {
          result.append(' ');
        }
        result.append(capitalize(parts[i]));
      }
    }
    return result.toString();
  }

  /**
   * Capitalizes the first character of a string.
   *
   * @param str The string to capitalize.
   * @return The capitalized string.
   */
  private static String capitalize(@NotNull String str) {
    if (str.isEmpty()) {
      return str;
    }
    return Character.toUpperCase(str.charAt(0)) + str.substring(1);
  }

  /**
   * Serializes an ItemStack object into a Base64 encoded string.
   *
   * @param itemStack The ItemStack object to be serialized.
   * @return A Base64 encoded string representation of the serialized ItemStack object.
   */
  public static String serialize(@NotNull ItemStack itemStack) {
    byte[] itemStackAsBytes = itemStack.serializeAsBytes();
    return Base64.getEncoder().encodeToString(itemStackAsBytes);
  }

  /**
   * Deserializes a Base64 encoded string into an ItemStack object.
   *
   * @param string The Base64 encoded string to be deserialized.
   * @return The deserialized ItemStack object.
   */
  public static ItemStack deserialize(@NotNull String string) {
    byte[] bytes = Base64.getDecoder().decode(string);
    return ItemStack.deserializeBytes(bytes);
  }

  /**
   * Converts an ItemStack object to a String Notation Base64 (SNBT) string.
   *
   * <p>If {@code asHover} is true, the returned string will be in the format of "{@code
   * material}:{@code amount}:{@code itemMeta}".
   *
   * <p>If {@code asHover} is false, the returned string will be the result of calling {@link
   * ItemStack#getItemMeta()}{@code .getAsString()}.
   *
   * <p>Usage in hover:
   *
   * <p>"##itm:"+toSNBT(itemStack, true)
   *
   * @param itemStack The ItemStack object to be converted.
   * @param asHover Whether to format the returned string for a Hover ShowItem Event.
   * @return The converted SNBT string.
   */
  public static String toSNBT(@NotNull ItemStack itemStack, boolean asHover) {
    StringBuilder sb = new StringBuilder();
    if (asHover) {
      sb.append(itemStack.getType().getKey().getKey());
      sb.append(":").append(itemStack.getAmount());
      if (itemStack.hasItemMeta()) {
        String meta = itemStack.getItemMeta().getAsString().replace("\"", "\\\"");
        sb.append(":\"").append(meta).append("\"");
      }
    } else {
      if (itemStack.hasItemMeta()) {
        sb.append(itemStack.getItemMeta().getAsString());
      }
    }
    return sb.toString();
  }

  /**
   * Returns a new instance of the Builder class with the given ItemStack.
   *
   * @param itemStack The ItemStack to be used in the Builder.
   * @return A new instance of the Builder class.
   */
  public static Builder builder(@NotNull ItemStack itemStack) {
    return new Builder(itemStack);
  }

  /**
   * Returns a new instance of the Builder class with the given Material.
   *
   * @param material The Material to be used in the Builder.
   * @return A new instance of the Builder class.
   */
  public static Builder builder(@NotNull Material material) {
    return new Builder(material);
  }

  /**
   * Builder class for creating ItemStack objects with customized properties. Provides a fluent API
   * for setting display name, lore, item flags, and other attributes.
   */
  public static class Builder {

    private final ItemStack itemStack;

    private Builder(@NotNull ItemStack itemStack) {
      this.itemStack = itemStack;
    }

    private Builder(@NotNull Material material) {
      this.itemStack = new ItemStack(material);
    }

    /**
     * Enables or disables the enchantment glint effect on the item. When true, the item will glow
     * without enchants. When false, the item won't glow even with enchants. When null, default
     * behavior is used.
     *
     * @param glowing The glowing state to set, or null to reset.
     * @return The builder instance.
     */
    public Builder setGlowing(Boolean glowing) {
      this.itemStack.editMeta(itemMeta -> itemMeta.setEnchantmentGlintOverride(glowing));
      return this;
    }

    /**
     * Sets the lore of the item.
     *
     * @param lore The list of Components to set as the lore.
     * @return The builder instance.
     */
    public Builder lore(@NotNull List<Component> lore) {
      this.itemStack.editMeta(itemMeta -> itemMeta.lore(lore));
      return this;
    }

    /**
     * Adds item flags to the item.
     *
     * <p>Note: HIDE_ADDITIONAL_TOOLTIP is deprecated in Paper 1.21.8+. Use {@link
     * #setTooltipDisplay(TooltipDisplay)} instead for modern component-based tooltip hiding.
     *
     * @param itemFlags The array of item flags to add.
     * @return The builder instance.
     */
    public Builder addItemFlags(@NotNull ItemFlag... itemFlags) {
      this.itemStack.editMeta(itemMeta -> itemMeta.addItemFlags(itemFlags));
      return this;
    }

    /**
     * Hides specific tooltip components using TypedKeys from the registry.
     *
     * <p>This method is useful for hiding components that aren't available as constants in
     * DataComponentTypes. Use TypedKeys from DataComponentTypeKeys (e.g.,
     * DataComponentTypeKeys.BEES).
     *
     * <p>Example:
     *
     * <pre>{@code
     * ItemStack beeNest = ItemStackHelper.builder(Material.BEE_NEST)
     *     .hideComponents(DataComponentTypeKeys.BEES)
     *     .build();
     * }</pre>
     *
     * @param dataComponentTypeKeys The component type keys to hide from the tooltip.
     * @return The builder instance.
     */
    @SafeVarargs
    public final Builder hideComponentsByKey(TypedKey<DataComponentType>... dataComponentTypeKeys) {
      Registry<DataComponentType> registry =
          RegistryAccess.registryAccess().getRegistry(RegistryKey.DATA_COMPONENT_TYPE);
      List<DataComponentType> dataComponentTypes = new ArrayList<>();
      for (TypedKey<DataComponentType> dataComponentTypeKey : dataComponentTypeKeys) {
        dataComponentTypes.add(registry.get(dataComponentTypeKey));
      }
      return setTooltipDisplay(
          TooltipDisplay.tooltipDisplay()
              .addHiddenComponents(dataComponentTypes.toArray(new DataComponentType[0]))
              .build());
    }

    /**
     * Hides specific tooltip components using DataComponentType instances.
     *
     * <p>This method is for hiding common components available in DataComponentTypes. For less
     * common components, use the TypedKey variant with DataComponentTypeKeys.
     *
     * <p>Example:
     *
     * <pre>{@code
     * ItemStack sword = ItemStackHelper.builder(Material.DIAMOND_SWORD)
     *     .hideComponents(
     *         DataComponentTypes.ATTRIBUTE_MODIFIERS,
     *         DataComponentTypes.ENCHANTMENTS
     *     )
     *     .build();
     * }</pre>
     *
     * @param dataComponentTypes The component types to hide from the tooltip.
     * @return The builder instance.
     */
    public Builder hideComponents(DataComponentType... dataComponentTypes) {
      return setTooltipDisplay(
          TooltipDisplay.tooltipDisplay().addHiddenComponents(dataComponentTypes).build());
    }

    /**
     * Sets a custom tooltip display configuration.
     *
     * <p>This allows fine-grained control over what tooltip components are shown. Use
     * TooltipDisplay.tooltipDisplay() to build a custom configuration.
     *
     * @param tooltipDisplay The tooltip display configuration.
     * @return The builder instance.
     */
    public Builder setTooltipDisplay(@NotNull TooltipDisplay tooltipDisplay) {
      this.itemStack.setData(DataComponentTypes.TOOLTIP_DISPLAY, tooltipDisplay);
      return this;
    }

    /**
     * Removes the specified item flags from the item.
     *
     * @param itemFlags The item flags to remove from the item.
     * @return The updated builder instance.
     */
    public Builder removeItemFlag(@NotNull ItemFlag... itemFlags) {
      this.itemStack.editMeta(itemMeta -> itemMeta.removeItemFlags(itemFlags));
      return this;
    }

    /**
     * Adds a lore to the item. Empty will add blank lore.
     *
     * @return The builder instance.
     */
    public Builder addLore() {
      return addLore("");
    }

    /**
     * Adds lore components to the item.
     *
     * @param components The Components to add as the lore.
     * @return The builder instance.
     */
    public Builder addLore(@NotNull Component... components) {
      if (components.length == 0) return this;
      this.itemStack.editMeta(
          itemMeta -> {
            List<Component> loreList = itemMeta.lore();
            if (loreList == null) {
              loreList = new ArrayList<>(components.length);
            }
            Collections.addAll(loreList, components);
            itemMeta.lore(loreList);
          });
      return this;
    }

    /**
     * Adds formatted string lore to the item.
     *
     * @param strings The strings to format and add as lore.
     * @return The builder instance.
     */
    public Builder addLore(@NotNull String... strings) {
      if (strings.length == 0) return this;
      Component[] components =
          Arrays.stream(strings).map(TextUtil::format).toArray(Component[]::new);
      return addLore(components);
    }

    /**
     * Adds formatted string lore from a list to the item.
     *
     * @param strings The list of strings to format and add as lore.
     * @return The builder instance.
     */
    public Builder addLore(@NotNull List<String> strings) {
      if (strings.isEmpty()) return this;
      return addLore(strings.toArray(String[]::new));
    }

    /**
     * Adds a lore to the item. Empty will add blank lore.
     *
     * @param lore The Component to add as the lore.
     * @return The builder instance.
     */
    public Builder addLore(@NotNull Component lore) {
      this.itemStack.editMeta(
          itemMeta -> {
            List<Component> loreList = itemMeta.lore();
            if (loreList == null) {
              loreList = new ArrayList<>();
            }
            loreList.add(lore);
            itemMeta.lore(loreList);
          });
      return this;
    }

    /**
     * Inserts a lore component at the specified index in the item's lore list.
     *
     * @param lore The Component to insert as the lore.
     * @param index The index at which to insert the lore component.
     * @return The builder instance.
     */
    public Builder insertLore(@NotNull Component lore, int index) {
      this.itemStack.editMeta(
          itemMeta -> {
            List<Component> loreList = itemMeta.lore();
            if (loreList == null) {
              loreList = new ArrayList<>();
            }
            if (index >= 0 && index <= loreList.size()) {
              loreList.add(index, lore);
            }
            itemMeta.lore(loreList);
          });
      return this;
    }

    /**
     * Sets the lore of the item at specified indexes.
     *
     * @param lore The Component to set as the lore.
     * @param indexes The indexes of the lore items to be set.
     * @return The builder instance.
     */
    public Builder setLore(@NotNull Component lore, int... indexes) {
      this.itemStack.editMeta(
          itemMeta -> {
            List<Component> loreList = itemMeta.lore();
            if (loreList == null) {
              return;
            }
            for (int i : indexes) {
              if (i >= 0 && i < loreList.size()) {
                loreList.set(i, lore);
              }
            }
            itemMeta.lore(loreList);
          });
      return this;
    }

    /**
     * Removes the specified lore from the item.
     *
     * @param lore The Component to remove from the item's lore.
     * @return The updated builder instance.
     */
    public Builder removeLore(@NotNull String lore) {
      return removeLore(TextUtil.format(lore));
    }

    public Builder removeLastLore(int amount) {
      this.itemStack.editMeta(
          itemMeta -> {
            List<Component> lore = itemMeta.lore();
            if (lore == null || lore.isEmpty()) {
              return;
            }
            for (int i = 0; i < amount; i++) {
              if (!lore.isEmpty()) {
                lore.removeLast();
              }
            }
            itemMeta.lore(lore);
          });
      return this;
    }

    /**
     * Removes the specified Component from the item's lore.
     *
     * @param lore The Component to remove from the item's lore.
     * @return The updated builder instance.
     */
    public Builder removeLore(@NotNull Component lore) {
      this.itemStack.editMeta(
          itemMeta -> {
            List<Component> loreList = itemMeta.lore();
            if (loreList == null) {
              return;
            }
            loreList.remove(lore);
            itemMeta.lore(loreList);
          });
      return this;
    }

    /**
     * Removes the lore at the specified index from the item's lore list.
     *
     * @param index The index of the lore to remove.
     * @return The updated builder instance.
     */
    public Builder removeLore(int index) {
      this.itemStack.editMeta(
          itemMeta -> {
            List<Component> loreList = itemMeta.lore();
            if (loreList == null) {
              return;
            }
            if (index >= 0 && index < loreList.size()) {
              loreList.remove(index);
            }
            itemMeta.lore(loreList);
          });
      return this;
    }

    /**
     * Replaces all occurrences of specified lore components with a replacement component in the
     * item's lore.
     *
     * @param replacement The Component to replace the existing lore components with.
     * @param lores The array of Components representing the lore components to be replaced.
     * @return The updated builder instance.
     */
    public Builder replaceAllLore(@NotNull String replacement, @NotNull Component... lores) {
      return replaceAllLore(TextUtil.format(replacement), lores);
    }

    /**
     * Replaces all occurrences of specified lore components with a replacement component in the
     * item's lore.
     *
     * @param replacement The Component to replace the existing lore components with.
     * @param lores The array of Components representing the lore components to be replaced.
     * @return The updated builder instance.
     */
    public Builder replaceAllLore(@NotNull String replacement, @NotNull String... lores) {
      Component[] components = Arrays.stream(lores).map(TextUtil::format).toArray(Component[]::new);
      return replaceAllLore(TextUtil.format(replacement), components);
    }

    /**
     * Replaces all occurrences of specified lore components with a replacement component in the
     * item's lore.
     *
     * @param replacement The Component to replace the existing lore components with.
     * @param lores The array of Components representing the lore components to be replaced.
     * @return The updated builder instance.
     */
    public Builder replaceAllLore(@NotNull Component replacement, @NotNull String... lores) {
      Component[] components = Arrays.stream(lores).map(TextUtil::format).toArray(Component[]::new);
      return replaceAllLore(replacement, components);
    }

    /**
     * Replaces all occurrences of specified lore components with a replacement component in the
     * item's lore.
     *
     * @param replacement The Component to replace the existing lore components with.
     * @param lores The array of Components representing the lore components to be replaced.
     * @return The updated builder instance.
     */
    public Builder replaceAllLore(@NotNull Component replacement, @NotNull Component... lores) {
      if (lores.length == 0) return this;

      this.itemStack.editMeta(
          itemMeta -> {
            List<Component> loreList = itemMeta.lore();
            if (loreList == null || loreList.isEmpty()) {
              return;
            }

            Set<Component> loresToReplace = Set.of(lores);
            for (int i = 0; i < loreList.size(); i++) {
              if (loresToReplace.contains(loreList.get(i))) {
                loreList.set(i, replacement);
              }
            }
            itemMeta.lore(loreList);
          });
      return this;
    }

    /**
     * Replaces the first occurrence of a given lore component with a replacement component in the
     * item's lore list.
     *
     * @param lore The Component to be replaced.
     * @param replacement The Component to replace the existing lore component with.
     * @param offset The starting index to search for the lore component in the lore list.
     * @return The updated builder instance.
     */
    public Builder replaceFirstLore(
        @NotNull Component lore, @NotNull Component replacement, int offset) {
      this.itemStack.editMeta(
          itemMeta -> {
            List<Component> loreList = itemMeta.lore();
            if (loreList == null) {
              return;
            }
            for (int i = offset; i < loreList.size(); i++) {
              if (loreList.get(i).equals(lore)) {
                loreList.set(i, replacement);
                break;
              }
            }
            itemMeta.lore(loreList);
          });
      return this;
    }

    /**
     * Replaces the first occurrence of a given lore component with a replacement component in the
     * item's lore list.
     *
     * @param lore The Component to be replaced.
     * @param replacement The Component to replace the existing lore component with.
     * @return The updated builder instance.
     */
    public Builder replaceFirstLore(@NotNull Component lore, @NotNull Component replacement) {
      return replaceFirstLore(lore, replacement, 0);
    }

    /**
     * Replaces the first occurrence of a given lore component with a replacement component in the
     * item's lore list.
     *
     * @param lore The Component to be replaced.
     * @param replacement The Component to replace the existing lore component with.
     * @return The updated builder instance.
     */
    public Builder replaceFirstLore(@NotNull String lore, @NotNull Component replacement) {
      return replaceFirstLore(TextUtil.format(lore), replacement);
    }

    /**
     * Replaces the first occurrence of a given lore component with a replacement component in the
     * item's lore list.
     *
     * @param lore The Component to be replaced.
     * @param replacement The Component to replace the existing lore component with.
     * @param offset The starting index to search for the lore component in the lore list.
     * @return The updated builder instance.
     */
    public Builder replaceFirstLore(
        @NotNull String lore, @NotNull Component replacement, int offset) {
      return replaceFirstLore(TextUtil.format(lore), replacement, offset);
    }

    /**
     * Replaces the first occurrence of a given lore component with a replacement component in the
     * item's lore list.
     *
     * @param lore The Component to be replaced.
     * @param replacement The Component to replace the existing lore component with.
     * @return The updated builder instance.
     */
    public Builder replaceFirstLore(@NotNull String lore, @NotNull String replacement) {
      return replaceFirstLore(TextUtil.format(lore), TextUtil.format(replacement));
    }

    /**
     * Replaces the first occurrence of a given lore component with a replacement component in the
     * item's lore list.
     *
     * @param lore The Component to be replaced.
     * @param replacement The Component to replace the existing lore component with.
     * @param offset The starting index to search for the lore component in the lore list.
     * @return The updated builder instance.
     */
    public Builder replaceFirstLore(@NotNull String lore, @NotNull String replacement, int offset) {
      return replaceFirstLore(TextUtil.format(lore), TextUtil.format(replacement), offset);
    }

    /**
     * Replaces the first occurrence of a given lore component with a replacement component in the
     * item's lore list.
     *
     * @param lore The Component to be replaced.
     * @param replacement The Component to replace the existing lore component with.
     * @return The updated builder instance.
     */
    public Builder replaceFirstLore(@NotNull Component lore, @NotNull String replacement) {
      return replaceFirstLore(lore, TextUtil.format(replacement));
    }

    /**
     * Replaces the first occurrence of a given lore component with a replacement component in the
     * item's lore list.
     *
     * @param lore The Component to be replaced.
     * @param replacement The Component to replace the existing lore component with.
     * @param offset The starting index to search for the lore component in the lore list.
     * @return The updated builder instance.
     */
    public Builder replaceFirstLore(
        @NotNull Component lore, @NotNull String replacement, int offset) {
      return replaceFirstLore(lore, TextUtil.format(replacement), offset);
    }

    /**
     * Sets the name of the item. Empty will set the name to "&7"
     *
     * @return The builder instance.
     */
    public Builder name() {
      return name(TextUtil.format("&7"));
    }

    /**
     * Sets the name of the item. Empty will set the name to "&7"
     *
     * @return The builder instance.
     */
    public Builder emptyName() {
      this.itemStack.editMeta(itemMeta -> itemMeta.displayName(TextUtil.format("")));
      return this;
    }

    /**
     * Sets the name of the item. Empty will set the name to "&7"
     *
     * @param name The Component to set as the name.
     * @return The builder instance.
     */
    public Builder name(@NotNull String name) {
      return name(TextUtil.format(name));
    }

    /**
     * Sets the name of the item. Empty will set the name to "&7"
     *
     * @param name The Component to set as the name.
     * @return The builder instance.
     */
    public Builder name(@NotNull Component name) {
      this.itemStack.editMeta(itemMeta -> itemMeta.displayName(name));
      return this;
    }

    /**
     * Builds and returns the ItemStack.
     *
     * @return The instance of ItemStack built.
     */
    public ItemStack build() {
      return itemStack;
    }
  }
}
