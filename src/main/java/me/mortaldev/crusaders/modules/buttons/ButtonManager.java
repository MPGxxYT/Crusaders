package me.mortaldev.crusaders.modules.buttons;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import me.mortaldev.crusaders.Main;
import org.bukkit.Bukkit;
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

  private final Map<String, Button> buttonMap = new ConcurrentHashMap<>();
  private final Map<UUID, Set<String>> playerButtons = new ConcurrentHashMap<>();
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

  public void trackButton(Player player, String buttonId) {
    playerButtons.computeIfAbsent(player.getUniqueId(), k -> ConcurrentHashMap.newKeySet()).add(buttonId);
  }

  public void untrackButton(Player player, String buttonId) {
    Set<String> buttons = playerButtons.get(player.getUniqueId());
    if (buttons != null) {
      buttons.remove(buttonId);
      if (buttons.isEmpty()) {
        playerButtons.remove(player.getUniqueId());
      }
    }
  }

  public void untrackButton(Player player) {
    playerButtons.remove(player.getUniqueId());
  }

  public void updateButton(String buttonId) {
    // Create snapshot to avoid ConcurrentModificationException
    List<Map.Entry<UUID, Set<String>>> snapshot = new ArrayList<>(playerButtons.entrySet());

    for (Map.Entry<UUID, Set<String>> entry : snapshot) {
      if (!entry.getValue().contains(buttonId)) {
        continue;
      }

      Player player = Bukkit.getPlayer(entry.getKey());
      if (player == null || !player.isOnline()) continue;

      // Scan the tracked player's inventory for the button
      for (int i = 0; i < player.getInventory().getSize(); i++) {
        ItemStack item = player.getInventory().getItem(i);
        if (item == null || !item.hasItemMeta()) {
          continue;
        }
        String itemId =
            item.getItemMeta()
                .getPersistentDataContainer()
                .get(BUTTON_ID_KEY, PersistentDataType.STRING);

        if (buttonId.equals(itemId)) {
          player.getInventory().setItem(i, getIcon(buttonId, player));
          break; // Found and updated, no need to scan rest of inventory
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
