package me.mortaldev.crusaders.modules.animations;

import org.bukkit.Location;
import org.bukkit.entity.Item;
import org.bukkit.inventory.ItemStack;

import java.util.function.Consumer;

public interface IAnimation {
  void startAnimation(Location location, ItemStack itemStack, Consumer<Item> onItemLanded);
  void cancel();
}
