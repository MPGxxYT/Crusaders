package me.mortaldev.crusaders.modules.animations;

import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.entity.Item;
import org.bukkit.inventory.ItemStack;

public interface IAnimation {
  void startAnimation(Location location, ItemStack itemStack, Consumer<Item> onItemLanded);

  void cancel();
}
