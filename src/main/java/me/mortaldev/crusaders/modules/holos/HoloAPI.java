package me.mortaldev.crusaders.modules.holos;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import me.mortaldev.crusaders.Main;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;

/**
 * Fluent API for creating and managing holograms. Provides a builder pattern for easy hologram
 * construction.
 */
public class HoloAPI {
  private final HologramManager hologramManager;

  private HoloAPI() {
    this.hologramManager = Main.getInstance().getServices().require(HologramManager.class);
  }

  /**
   * Creates a new hologram builder.
   *
   * @param id Unique identifier for the hologram
   * @return A new Builder
   */
  public static Builder create(String id) {
    return new Builder(id);
  }

  /**
   * Gets the HologramManager instance.
   *
   * @return The manager
   */
  public static HologramManager manager() {
    return Main.getInstance().getServices().require(HologramManager.class);
  }

  /**
   * Gets a hologram by ID.
   *
   * @param id The hologram ID
   * @return The hologram, or null if not found
   */
  public static Hologram get(String id) {
    return Main.getInstance().getServices().require(HologramManager.class).get(id).orElse(null);
  }

  /**
   * Despawns a hologram by ID.
   *
   * @param id The hologram ID
   */
  public static void despawn(String id) {
    Main.getInstance().getServices().require(HologramManager.class).despawn(id);
  }

  public static void despawn(Hologram holo) {
    Main.getInstance().getServices().require(HologramManager.class).despawn(holo.getId());
  }

  /** Despawns all holograms. */
  public static void despawnAll() {
    Main.getInstance().getServices().require(HologramManager.class).despawnAll();
  }

  /** Builder for creating holograms with a fluent API. */
  public static class Builder {
    private final Hologram hologram;

    private Builder(String id) {
      this.hologram = Hologram.create(id);
    }

    /**
     * Sets the hologram location.
     *
     * @param location The spawn location
     * @return This builder
     */
    public Builder at(Location location) {
      hologram.setLocation(location);
      return this;
    }

    /**
     * Sets the billboard mode.
     *
     * @param billboard The billboard mode
     * @return This builder
     */
    public Builder billboard(Display.Billboard billboard) {
      hologram.setBillboard(billboard);
      return this;
    }

    /**
     * Sets the display scale.
     *
     * @param scale The scale factor
     * @return This builder
     */
    public Builder scale(float scale) {
      hologram.setScale(scale);
      return this;
    }

    /**
     * Sets whether this hologram should be persisted.
     *
     * @param persistent True to save to disk
     * @return This builder
     */
    public Builder persistent(boolean persistent) {
      hologram.setPersistent(persistent);
      return this;
    }

    /**
     * Makes this a per-player hologram.
     *
     * @param perPlayer True for per-player mode
     * @return This builder
     */
    public Builder perPlayer(boolean perPlayer) {
      if (perPlayer) {
        hologram.setVisibleTo(new HashSet<>());
      } else {
        hologram.setVisibleToAll();
      }
      return this;
    }

    /**
     * Sets visibility to specific players.
     *
     * @param players The players who can see this hologram
     * @return This builder
     */
    public Builder visibleTo(Player... players) {
      Set<UUID> uuids = new HashSet<>();
      for (Player player : players) {
        uuids.add(player.getUniqueId());
      }
      hologram.setVisibleTo(uuids);
      return this;
    }

    /**
     * Sets visibility to specific player UUIDs.
     *
     * @param uuids The UUIDs of players who can see this hologram
     * @return This builder
     */
    public Builder visibleTo(Set<UUID> uuids) {
      hologram.setVisibleTo(uuids);
      return this;
    }

    // Row additions

    /**
     * Adds a text row.
     *
     * @param text The text content (supports color codes)
     * @return This builder
     */
    public Builder addText(String text) {
      hologram.addRow(HologramRow.text(text));
      return this;
    }

    /**
     * Adds a font image row.
     *
     * @param imageKey The ItemsAdder font image key
     * @return This builder
     */
    public Builder addImage(String imageKey) {
      hologram.addRow(HologramRow.image(imageKey));
      return this;
    }

    /**
     * Adds a pre-built row.
     *
     * @param row The row to add
     * @return This builder
     */
    public Builder addRow(HologramRow row) {
      hologram.addRow(row);
      return this;
    }

    /**
     * Adds a row using a builder consumer.
     *
     * @param rowBuilder Consumer to build the row
     * @return This builder
     */
    public Builder addRow(Consumer<RowBuilder> rowBuilder) {
      RowBuilder rb = new RowBuilder();
      rowBuilder.accept(rb);
      hologram.addRow(rb.build());
      return this;
    }

    /**
     * Adds an empty row (blank line).
     *
     * @return This builder
     */
    public Builder addEmptyRow() {
      hologram.addRow(HologramRow.text(""));
      return this;
    }

    // Button additions

    /**
     * Adds a text button as its own row.
     *
     * @param id Button identifier
     * @param text Button text
     * @param onClick Click handler
     * @return This builder
     */
    public Builder addButton(String id, String text, Consumer<Player> onClick) {
      HologramRow row = new HologramRow();
      row.addButton(id, text, onClick);
      hologram.addRow(row);
      return this;
    }

    /**
     * Adds a font image button as its own row.
     *
     * @param id Button identifier
     * @param imageKey ItemsAdder font image key
     * @param onClick Click handler
     * @return This builder
     */
    public Builder addButtonImage(String id, String imageKey, Consumer<Player> onClick) {
      HologramRow row = new HologramRow();
      row.addButtonImage(id, imageKey, onClick);
      hologram.addRow(row);
      return this;
    }

    // Update system

    /**
     * Sets up auto-updating.
     *
     * @param ticks Interval in ticks
     * @param updater Consumer called each interval
     * @return This builder
     */
    public Builder updateEvery(int ticks, Consumer<Hologram> updater) {
      hologram.setUpdateTask(ticks, updater);
      return this;
    }

    // Build methods

    /**
     * Builds the hologram without spawning.
     *
     * @return The built Hologram
     */
    public Hologram build() {
      return hologram;
    }

    /**
     * Builds and spawns the hologram.
     *
     * @return The spawned Hologram
     */
    public Hologram spawn() {
      return Main.getInstance().getServices().require(HologramManager.class).spawn(hologram);
    }
  }

  /** Builder for creating rows with mixed content. */
  public static class RowBuilder {
    private final HologramRow row = new HologramRow();

    /**
     * Adds text to the row.
     *
     * @param text The text content
     * @return This builder
     */
    public RowBuilder text(String text) {
      row.addText(text);
      return this;
    }

    /**
     * Adds a font image to the row.
     *
     * @param imageKey The ItemsAdder font image key
     * @return This builder
     */
    public RowBuilder image(String imageKey) {
      row.addImage(imageKey);
      return this;
    }

    /**
     * Adds a text button to the row.
     *
     * @param id Button identifier
     * @param text Button text
     * @param onClick Click handler
     * @return This builder
     */
    public RowBuilder button(String id, String text, Consumer<Player> onClick) {
      row.addButton(id, text, onClick);
      return this;
    }

    /**
     * Adds a font image button to the row.
     *
     * @param id Button identifier
     * @param imageKey ItemsAdder font image key
     * @param onClick Click handler
     * @return This builder
     */
    public RowBuilder buttonImage(String id, String imageKey, Consumer<Player> onClick) {
      row.addButtonImage(id, imageKey, onClick);
      return this;
    }

    /**
     * Adds a pre-built button to the row.
     *
     * @param button The button to add
     * @return This builder
     */
    public RowBuilder button(HologramButton button) {
      row.addButton(button);
      return this;
    }

    /**
     * Adds spacing.
     *
     * @param spaces Number of space characters
     * @return This builder
     */
    public RowBuilder space(int spaces) {
      row.addSpace(spaces);
      return this;
    }

    /**
     * Builds the row.
     *
     * @return The built HologramRow
     */
    public HologramRow build() {
      return row;
    }
  }
}
