package me.mortaldev.crusaders.modules.holos;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import me.mortaldev.crudapi.CRUD;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;

/**
 * Represents a hologram that can display text, images, and interactive buttons.
 * Supports per-player visibility and content, auto-updating, and persistence.
 */
public class Hologram implements CRUD.Identifiable {

  // Identity and persistence
  private String id;
  private boolean persistent;

  // Display properties
  private Location location;
  private List<HologramRow> rows;
  private Display.Billboard billboard;
  private float scale;

  // Per-player settings
  private boolean perPlayer;
  private Set<UUID> visibleTo; // null = visible to all, empty = visible to none

  // Transient runtime fields
  @JsonIgnore
  private UUID textDisplayUUID;
  @JsonIgnore
  private int updateInterval;
  @JsonIgnore
  private Consumer<Hologram> updateConsumer;
  @JsonIgnore
  private Map<UUID, List<HologramRow>> playerOverrides; // Per-player content

  @JsonCreator
  public Hologram(
      @JsonProperty("id") String id,
      @JsonProperty("persistent") boolean persistent,
      @JsonProperty("location") Location location,
      @JsonProperty("rows") List<HologramRow> rows,
      @JsonProperty("billboard") Display.Billboard billboard,
      @JsonProperty("scale") float scale,
      @JsonProperty("perPlayer") boolean perPlayer,
      @JsonProperty("visibleTo") Set<UUID> visibleTo) {
    this.id = id;
    this.persistent = persistent;
    this.location = location;
    this.rows = rows != null ? new ArrayList<>(rows) : new ArrayList<>();
    this.billboard = billboard != null ? billboard : Display.Billboard.VERTICAL;
    this.scale = scale > 0 ? scale : 1.0f;
    this.perPlayer = perPlayer;
    this.visibleTo = visibleTo;

    // Initialize transient fields
    this.playerOverrides = new HashMap<>();
  }

  /**
   * Creates a new hologram with default settings.
   *
   * @param id Unique identifier
   * @return A new Hologram
   */
  public static Hologram create(String id) {
    return new Hologram(
        id,
        false,
        null,
        new ArrayList<>(),
        Display.Billboard.VERTICAL,
        1.0f,
        false,
        null
    );
  }

  // Row management

  /**
   * Adds a row to the hologram.
   *
   * @param row The row to add
   */
  public void addRow(HologramRow row) {
    rows.add(row);
  }

  /**
   * Adds a simple text row.
   *
   * @param text The text content
   */
  public void addRow(String text) {
    rows.add(HologramRow.text(text));
  }

  /**
   * Sets a row at a specific index.
   * STARTS AT 0
   *
   * @param index The index
   * @param row The row to set
   */
  public void setRow(int index, HologramRow row) {
    if (index >= 0 && index < rows.size()) {
      rows.set(index, row);
    }
  }

  /**
   * Sets a simple text row at a specific index.
   *
   * @param index The index
   * @param text The text content
   */
  public void setRow(int index, String text) {
    setRow(index, HologramRow.text(text));
  }

  /**
   * Gets a row at a specific index.
   *
   * @param index The index
   * @return The row, or null if out of bounds
   */
  public HologramRow getRow(int index) {
    if (index >= 0 && index < rows.size()) {
      return rows.get(index);
    }
    return null;
  }

  /**
   * Gets an unmodifiable view of all rows.
   *
   * @return List of rows
   */
  public List<HologramRow> getRows() {
    return Collections.unmodifiableList(rows);
  }

  /**
   * Removes a row at a specific index.
   *
   * @param index The index to remove
   */
  public void removeRow(int index) {
    if (index >= 0 && index < rows.size()) {
      rows.remove(index);
    }
  }

  /**
   * Clears all rows from the hologram.
   */
  public void clearRows() {
    rows.clear();
  }

  /**
   * Gets the number of rows.
   *
   * @return Row count
   */
  @JsonIgnore
  public int getRowCount() {
    return rows.size();
  }

  // Button access

  /**
   * Gets a button by ID, searching all rows.
   *
   * @param buttonId The button ID
   * @return The button, or null if not found
   */
  @JsonIgnore
  public HologramButton getButton(String buttonId) {
    for (HologramRow row : rows) {
      for (HologramButton button : row.getButtons()) {
        if (button.getId().equals(buttonId)) {
          return button;
        }
      }
    }
    return null;
  }

  /**
   * Gets all buttons in the hologram.
   *
   * @return List of all buttons
   */
  @JsonIgnore
  public List<HologramButton> getAllButtons() {
    List<HologramButton> buttons = new ArrayList<>();
    for (HologramRow row : rows) {
      buttons.addAll(row.getButtons());
    }
    return buttons;
  }

  // Per-player content

  /**
   * Sets player-specific row overrides.
   *
   * @param playerUUID The player's UUID
   * @param overrideRows The rows to show this player
   */
  public void setPlayerContent(UUID playerUUID, List<HologramRow> overrideRows) {
    if (playerOverrides == null) {
      playerOverrides = new HashMap<>();
    }
    playerOverrides.put(playerUUID, new ArrayList<>(overrideRows));
  }

  /**
   * Clears player-specific overrides.
   *
   * @param playerUUID The player's UUID
   */
  public void clearPlayerContent(UUID playerUUID) {
    if (playerOverrides != null) {
      playerOverrides.remove(playerUUID);
    }
  }

  /**
   * Gets the rows to display for a specific player.
   *
   * @param playerUUID The player's UUID
   * @return The player's rows (override or default)
   */
  @JsonIgnore
  public List<HologramRow> getRowsForPlayer(UUID playerUUID) {
    if (playerOverrides != null && playerOverrides.containsKey(playerUUID)) {
      return playerOverrides.get(playerUUID);
    }
    return rows;
  }

  /**
   * Checks if this hologram has per-player overrides.
   *
   * @return True if any player overrides exist
   */
  @JsonIgnore
  public boolean hasPlayerOverrides() {
    return playerOverrides != null && !playerOverrides.isEmpty();
  }

  /**
   * Checks if a player can see this hologram.
   *
   * @param playerUUID The player's UUID
   * @return True if visible
   */
  @JsonIgnore
  public boolean isVisibleTo(UUID playerUUID) {
    if (visibleTo == null) {
      return true; // Visible to all
    }
    return visibleTo.contains(playerUUID);
  }

  /**
   * Checks if a player can see this hologram.
   *
   * @param player The player
   * @return True if visible
   */
  @JsonIgnore
  public boolean isVisibleTo(Player player) {
    return isVisibleTo(player.getUniqueId());
  }

  // Visibility

  /**
   * Sets visibility to specific players only.
   *
   * @param playerUUIDs Set of player UUIDs who can see this hologram
   */
  public void setVisibleTo(Set<UUID> playerUUIDs) {
    this.visibleTo = playerUUIDs != null ? new HashSet<>(playerUUIDs) : null;
    this.perPlayer = playerUUIDs != null;
  }

  /**
   * Makes the hologram visible to all players.
   */
  public void setVisibleToAll() {
    this.visibleTo = null;
    this.perPlayer = false;
  }

  /**
   * Adds a player to the visibility list.
   *
   * @param playerUUID The player's UUID
   */
  public void addViewer(UUID playerUUID) {
    if (visibleTo == null) {
      visibleTo = new HashSet<>();
    }
    visibleTo.add(playerUUID);
    perPlayer = true;
  }

  /**
   * Removes a player from the visibility list.
   *
   * @param playerUUID The player's UUID
   */
  public void removeViewer(UUID playerUUID) {
    if (visibleTo != null) {
      visibleTo.remove(playerUUID);
    }
  }

  // Update system

  /**
   * Sets up an auto-update task.
   *
   * @param intervalTicks Ticks between updates
   * @param updater Consumer called each interval
   */
  public void setUpdateTask(int intervalTicks, Consumer<Hologram> updater) {
    this.updateInterval = intervalTicks;
    this.updateConsumer = updater;
  }

  /**
   * Clears the auto-update task.
   */
  public void clearUpdateTask() {
    this.updateInterval = 0;
    this.updateConsumer = null;
  }

  /**
   * Checks if this hologram has an update task configured.
   *
   * @return True if update task is set
   */
  @JsonIgnore
  public boolean hasUpdateTask() {
    return updateInterval > 0 && updateConsumer != null;
  }

  /**
   * Runs the update consumer.
   */
  public void runUpdate() {
    if (updateConsumer != null) {
      updateConsumer.accept(this);
    }
  }

  // Component generation

  /**
   * Generates the combined component for rendering.
   * Joins all rows with newlines.
   *
   * @return The combined Component
   */
  @JsonIgnore
  public Component toComponent() {
    if (rows.isEmpty()) {
      return Component.empty();
    }

    Component result = rows.get(0).toComponent();
    for (int i = 1; i < rows.size(); i++) {
      result = result.append(Component.newline()).append(rows.get(i).toComponent());
    }
    return result;
  }

  /**
   * Generates the combined component for a specific player.
   *
   * @param playerUUID The player's UUID
   * @return The combined Component for that player
   */
  @JsonIgnore
  public Component toComponentForPlayer(UUID playerUUID) {
    List<HologramRow> playerRows = getRowsForPlayer(playerUUID);
    if (playerRows.isEmpty()) {
      return Component.empty();
    }

    Component result = playerRows.get(0).toComponent();
    for (int i = 1; i < playerRows.size(); i++) {
      result = result.append(Component.newline()).append(playerRows.get(i).toComponent());
    }
    return result;
  }

  // Getters and setters

  @Override
  public String getId() {
    return id;
  }

  public boolean isPersistent() {
    return persistent;
  }

  public void setPersistent(boolean persistent) {
    this.persistent = persistent;
  }

  public Location getLocation() {
    return location;
  }

  public void setLocation(Location location) {
    this.location = location;
  }

  public Display.Billboard getBillboard() {
    return billboard;
  }

  public void setBillboard(Display.Billboard billboard) {
    this.billboard = billboard;
  }

  public float getScale() {
    return scale;
  }

  public void setScale(float scale) {
    this.scale = scale;
  }

  public boolean isPerPlayer() {
    return perPlayer;
  }

  public Set<UUID> getVisibleTo() {
    return visibleTo;
  }

  @JsonIgnore
  public UUID getTextDisplayUUID() {
    return textDisplayUUID;
  }

  public void setTextDisplayUUID(UUID textDisplayUUID) {
    this.textDisplayUUID = textDisplayUUID;
  }

  @JsonIgnore
  public int getUpdateInterval() {
    return updateInterval;
  }

  @JsonIgnore
  public Consumer<Hologram> getUpdateConsumer() {
    return updateConsumer;
  }

  /**
   * Creates a copy of this hologram with a new ID.
   * Note: Transient fields (consumers, UUIDs) are not copied.
   *
   * @param newId The new ID
   * @return A new Hologram copy
   */
  public Hologram copy(String newId) {
    List<HologramRow> copiedRows = new ArrayList<>();
    for (HologramRow row : rows) {
      copiedRows.add(row.copy());
    }

    Set<UUID> copiedVisibleTo = visibleTo != null ? new HashSet<>(visibleTo) : null;

    return new Hologram(
        newId,
        persistent,
        location != null ? location.clone() : null,
        copiedRows,
        billboard,
        scale,
        perPlayer,
        copiedVisibleTo
    );
  }
}
