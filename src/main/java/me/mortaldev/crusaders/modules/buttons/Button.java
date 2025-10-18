package me.mortaldev.crusaders.modules.buttons;

import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

import java.util.function.Consumer;
import java.util.function.Function;

public class Button {
  private String id;
  private Function<Player, ItemStack> iconCreator;
  private Consumer<PlayerInteractEvent> eventConsumer;

  public Button(String id) {
    this.id = id;
  }

  public Button() {}

  public Button creator(Function<Player, ItemStack> iconCreator) {
    this.iconCreator = iconCreator;
    return this;
  }


  public Button consumer(Consumer<PlayerInteractEvent> eventConsumer) {
    this.eventConsumer = eventConsumer;
    return this;
  }

  public String getId() {
    return id;
  }

  public Function<Player, ItemStack> getIconCreator() {
    return iconCreator;
  }

  public Consumer<PlayerInteractEvent> getEventConsumer() {
    return eventConsumer;
  }
}
