package me.mortaldev.crusaders.listeners;

import dev.lone.itemsadder.api.Events.ItemsAdderLoadDataEvent;
import me.mortaldev.crusaders.Main;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class ItemsAdderListener implements Listener {
  private static boolean itemsAdderLoaded = false;

  public static boolean isItemsAdderLoaded() {
    return itemsAdderLoaded;
  }

  @EventHandler
  public void onItemsAdderLoadData(ItemsAdderLoadDataEvent event) {
    itemsAdderLoaded = true;
    Main.log("ItemsAdder data loaded successfully!");
  }
}