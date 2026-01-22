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

/**
 * Manages buttons for a specific context (e.g., a lobby or match). Each ButtonManager instance
 * maintains its own set of buttons and tracked players. This allows for proper lifecycle management
 * and prevents button ID collisions.
 */
public class ButtonManager {

  private static final NamespacedKey BUTTON_ID_KEY =
      new NamespacedKey(Main.getInstance(), "button_id");

  // Global registry to look up ButtonManager instances by button ID
  private static final Map<String, ButtonManager> globalRegistry = new ConcurrentHashMap<>();

  private final Map<String, Button> buttonMap = new ConcurrentHashMap<>();
  private final Map<UUID, Set<String>> playerButtons = new ConcurrentHashMap<>();
  private final String contextId; // Unique identifier for this manager's context

  /**
   * Creates a new ButtonManager for a specific context.
   *
   * @param contextId Unique identifier for this context (e.g., lobby ID, match ID)
   */
  public ButtonManager(String contextId) {
    this.contextId = contextId;
  }

  /**
   * Registers a button with this manager. The button ID will be automatically namespaced with the
   * context ID.
   *
   * @param button The button to register
   */
  public void registerButton(Button button) {
    if (button.getId() == null) {
      throw new IllegalArgumentException("Button ID cannot be null.");
    }

    String namespacedId = getNamespacedId(button.getId());

    if (buttonMap.containsKey(button.getId())) {
      throw new IllegalArgumentException(
          "Button with ID '"
              + button.getId()
              + "' is already registered in context '"
              + contextId
              + "'.");
    }

    buttonMap.put(button.getId(), button);
    globalRegistry.put(namespacedId, this);
  }

  /**
   * Creates a namespaced button ID unique to this context.
   *
   * @param buttonId The local button ID
   * @return The globally unique namespaced ID
   */
  private String getNamespacedId(String buttonId) {
    return contextId + ":" + buttonId;
  }

  /**
   * Gets the icon for a button, with the namespaced ID embedded in its metadata.
   *
   * @param buttonId The local button ID
   * @param player The player viewing the button
   * @return The button's ItemStack with embedded namespaced ID
   */
  public ItemStack getIcon(String buttonId, Player player) {
    Button button = buttonMap.get(buttonId);
    if (button == null) {
      throw new IllegalArgumentException(
          "No button registered with ID: " + buttonId + " in context: " + contextId);
    }

    ItemStack item = button.getIconCreator().apply(player);
    ItemMeta meta = item.getItemMeta();

    // Store the namespaced ID so we can find the right ButtonManager instance later
    String namespacedId = getNamespacedId(buttonId);
    meta.getPersistentDataContainer().set(BUTTON_ID_KEY, PersistentDataType.STRING, namespacedId);
    item.setItemMeta(meta);

    return item;
  }

  public void trackButton(Player player, String buttonId) {
    playerButtons
        .computeIfAbsent(player.getUniqueId(), k -> ConcurrentHashMap.newKeySet())
        .add(buttonId);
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

  /**
   * Gives a button to a player at the specified inventory slot.
   * Automatically tracks the button for updates.
   *
   * @param player The player to give the button to
   * @param buttonId The local button ID
   * @param slot The inventory slot (0-8 for hotbar)
   */
  public void giveButton(Player player, String buttonId, int slot) {
    ItemStack icon = getIcon(buttonId, player);
    player.getInventory().setItem(slot, icon);
    trackButton(player, buttonId);
  }

  public void updateButton(String buttonId) {
    // Create snapshot to avoid ConcurrentModificationException
    List<Map.Entry<UUID, Set<String>>> snapshot = new ArrayList<>(playerButtons.entrySet());

    // Get the namespaced ID that's actually stored in item metadata
    String namespacedId = getNamespacedId(buttonId);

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

        if (namespacedId.equals(itemId)) {
          player.getInventory().setItem(i, getIcon(buttonId, player));
          break; // Found and updated, no need to scan rest of inventory
        }
      }
    }
  }

  /**
   * Cleans up all buttons and tracked players for this context. Should be called when the context
   * (lobby/match) is destroyed.
   */
  public void cleanup() {
    // Remove from global registry
    for (String buttonId : buttonMap.keySet()) {
      String namespacedId = getNamespacedId(buttonId);
      globalRegistry.remove(namespacedId);
    }

    // Clear local data
    buttonMap.clear();
    playerButtons.clear();
  }

  /**
   * Gets the context ID for this ButtonManager.
   *
   * @return The context ID
   */
  public String getContextId() {
    return contextId;
  }

  public boolean isButton(ItemStack item, String slingToy) {
    if (item == null || !item.hasItemMeta()) {
      return false;
    }
    ItemMeta meta = item.getItemMeta();
    String namespacedId =
        meta.getPersistentDataContainer().get(BUTTON_ID_KEY, PersistentDataType.STRING);

    if (namespacedId == null) {
      return false;
    }

    // Check if the namespaced ID belongs to this manager and matches the buttonId
    return namespacedId.equals(getNamespacedId(slingToy));
  }

  // ========== Static Event Handler ==========

  /**
   * Global event handler that routes button clicks to the appropriate ButtonManager instance. This
   * must be registered as a Bukkit listener exactly once during plugin initialization.
   */
  public static class GlobalButtonListener implements Listener {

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
      String namespacedId =
          meta.getPersistentDataContainer().get(BUTTON_ID_KEY, PersistentDataType.STRING);

      if (namespacedId != null) {
        // Look up the ButtonManager instance that owns this button
        ButtonManager manager = globalRegistry.get(namespacedId);
        if (manager != null) {
          // Extract the local button ID by removing the context prefix
          // contextId is "lobby:KF94Q2", namespacedId is "lobby:KF94Q2:team_red"
          // We need to extract "team_red"
          String localButtonId = namespacedId.substring(manager.contextId.length() + 1);
          Button button = manager.buttonMap.get(localButtonId);
          if (button != null) {
            button.getEventConsumer().accept(event);
          }
        }
      }
    }
  }
}
