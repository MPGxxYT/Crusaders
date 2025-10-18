package me.mortaldev.crusaders.modules.classes;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public class LoadoutItem {
  private ItemStack itemStack;
  private String displayName;
  private String description;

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
    ItemStack clone = itemStack.clone();
    clone.editMeta(
        meta -> {
          meta.displayName(TextUtil.format(displayName));
          meta.lore(convertLore(description));
        });
    return clone;
  }

  public void setItemStack(ItemStack itemStack) {
    this.itemStack = itemStack;
  }

  public String getDisplayName() {
    return displayName;
  }

  public LoadoutItem setDisplayName(String displayName) {
    this.displayName = displayName;
    return this;
  }

  public String getDescription() {
    return description;
  }

  public LoadoutItem setDescription(String description) {
    this.description = description;
    return this;
  }
}
