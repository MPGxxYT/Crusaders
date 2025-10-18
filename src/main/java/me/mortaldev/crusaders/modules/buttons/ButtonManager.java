package me.mortaldev.crusaders.modules.buttons;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import me.mortaldev.crusaders.Main;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public class ButtonManager implements Listener {

  private static class Singleton {
    private static final ButtonManager INSTANCE = new ButtonManager();
  }

  public static ButtonManager getInstance() {
    return Singleton.INSTANCE;
  }

  private ButtonManager() {}

  private final Map<String, Button> buttonMap = new HashMap<>();
  private final Map<UUID, Map<Integer, String>> playerButtons = new HashMap<>();
  private static final NamespacedKey BUTTON_ID_KEY =
      new NamespacedKey(Main.getInstance(), "button_id");

  public void registerButton(Button button) {
    if (button.getId() == null) {
      throw new IllegalArgumentException("Button ID cannot be null.");
    }
    if (buttonMap.containsKey(button.getId())) {
      throw new IllegalArgumentException(
          "Button with ID '" + button.getId() + "' is already registered.");
    }
    buttonMap.put(button.getId(), button);
  }

  public ItemStack getIcon(String buttonId, Player player) {
    Button button = buttonMap.get(buttonId);
    if (button == null) {
      throw new IllegalArgumentException("No button registered with ID: " + buttonId);
    }
    ItemStack item = button.getIconCreator().apply(player);
    ItemMeta meta = item.getItemMeta();
    meta.getPersistentDataContainer().set(BUTTON_ID_KEY, PersistentDataType.STRING, buttonId);
    item.setItemMeta(meta);
    return item;
  }

  public void trackButton(Player player, int slot, String buttonId) {
    playerButtons.computeIfAbsent(player.getUniqueId(), k -> new HashMap<>()).put(slot, buttonId);
  }

  public void untrackButton(Player player, int slot) {
    Map<Integer, String> buttons = playerButtons.get(player.getUniqueId());
    if (buttons != null) {
      buttons.remove(slot);
    }
  }

  public void updateButton(String buttonId) {
    for (Map.Entry<UUID, Map<Integer, String>> entry : playerButtons.entrySet()) {
      Player player = Main.getInstance().getServer().getPlayer(entry.getKey());
      if (player == null || !player.isOnline()) continue;

      for (Map.Entry<Integer, String> buttonEntry : entry.getValue().entrySet()) {
        if (buttonEntry.getValue().equals(buttonId)) {
          player.getInventory().setItem(buttonEntry.getKey(), getIcon(buttonId, player));
        }
      }
    }
  }

  @EventHandler
  public void onPlayerInteract(PlayerInteractEvent event) {
    if (event.getAction() != Action.RIGHT_CLICK_AIR
        && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
      return;
    }
    if (event.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) {
      return;
    }

    ItemStack item = event.getItem();
    if (item == null || !item.hasItemMeta()) {
      return;
    }

    ItemMeta meta = item.getItemMeta();
    String buttonId =
        meta.getPersistentDataContainer().get(BUTTON_ID_KEY, PersistentDataType.STRING);

    if (buttonId != null) {
      Button button = buttonMap.get(buttonId);
      if (button != null) {
        button.getEventConsumer().accept(event);
      }
    }
  }
}
