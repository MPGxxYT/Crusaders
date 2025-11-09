package me.mortaldev.crusaders.modules.classes;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.util.ArrayList;
import java.util.List;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public class LoadoutItem {
  private ItemStack itemStack;
  private String displayName;
  private String description;
  private transient ItemStack adjustedStack;
  private transient boolean adjustedStackNeedsUpdate = true;

  @JsonCreator
  public LoadoutItem() {}

  @JsonIgnore
  public LoadoutItem(ItemStack itemStack) {
    this.itemStack = itemStack;
    ItemStackHelper.NameHolder name = ItemStackHelper.getName(itemStack);
    this.displayName = name.asString();
    this.description =
        itemStack.getItemMeta() != null && itemStack.getItemMeta().hasLore()
            ? convertLore(itemStack.getItemMeta().lore())
            : null;
  }

  public void addTag(NamespacedKey tag) {
    itemStack.editMeta(
        meta -> meta.getPersistentDataContainer().set(tag, PersistentDataType.BYTE, (byte) 1));
  }

  private List<Component> convertLore(String string) {
    if (string == null) {
      return new ArrayList<>();
    }
    List<Component> components = new ArrayList<>();
    for (String str : string.split(";;")) {
      components.add(TextUtil.format(str));
    }
    return components;
  }

  private String convertLore(List<Component> components) {
    if (components == null) {
      return "";
    }
    StringBuilder builder = new StringBuilder();
    for (Component component : components) {
      builder.append(TextUtil.deformat(component)).append(";;");
    }
    return builder.toString();
  }

  public LoadoutItem(Material material) {
    this.itemStack = new ItemStack(material);
  }

  public ItemStack getItemStack() {
    return itemStack;
  }

  @JsonIgnore
  public ItemStack getAdjustedStack() {
    if (adjustedStack == null || adjustedStackNeedsUpdate) {
      adjustedStack =
          ItemStackHelper.builder(itemStack.clone())
              .name(displayName)
              .lore(convertLore(description))
              .build();
      adjustedStack = applyFlagsAndComponents(adjustedStack);
    }
    return adjustedStack;
  }

  public static ItemStack applyFlagsAndComponents(ItemStack itemStack) {
    return ItemStackHelper.builder(itemStack.clone())
        .hideComponents(DataComponentTypes.DYED_COLOR)
        .addItemFlags(ItemFlag.HIDE_ATTRIBUTES)
        .build();
  }

  public void setItemStack(ItemStack itemStack) {
    this.itemStack = itemStack;
    adjustedStackNeedsUpdate = true;
  }

  public String getDisplayName() {
    return displayName;
  }

  public LoadoutItem setDisplayName(String displayName) {
    this.displayName = displayName;
    adjustedStackNeedsUpdate = true;
    return this;
  }

  public String getDescription() {
    return description;
  }

  public LoadoutItem setDescription(String description) {
    this.description = description;
    adjustedStackNeedsUpdate = true;
    return this;
  }
}
