package me.mortaldev.crusaders.modules.holos;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.entity.Player;

/**
 * Represents a clickable button element in a hologram.
 * Uses an Interaction entity for click detection.
 */
public class HologramButton {

  private final String id;
  private HologramLine content;
  private float hitboxWidth;
  private float hitboxHeight;
  private boolean autoHitbox;

  // Transient fields - not persisted
  @JsonIgnore
  private Consumer<Player> onClick;
  @JsonIgnore
  private UUID interactionUUID;

  @JsonCreator
  public HologramButton(
      @JsonProperty("id") String id,
      @JsonProperty("content") HologramLine content,
      @JsonProperty("hitboxWidth") float hitboxWidth,
      @JsonProperty("hitboxHeight") float hitboxHeight,
      @JsonProperty("autoHitbox") boolean autoHitbox) {
    this.id = id;
    this.content = content;
    this.hitboxWidth = hitboxWidth;
    this.hitboxHeight = hitboxHeight;
    this.autoHitbox = autoHitbox;
  }

  // Static factory methods

  /**
   * Creates a text button with auto-calculated hitbox.
   *
   * @param id Unique button identifier
   * @param text Button text (supports color codes)
   * @param onClick Click handler
   * @return A new HologramButton
   */
  public static HologramButton text(String id, String text, Consumer<Player> onClick) {
    HologramButton button = new HologramButton(
        id,
        HologramLine.text(text),
        0,
        0,
        true
    );
    button.onClick = onClick;
    return button;
  }

  /**
   * Creates a font image button with auto-calculated hitbox.
   *
   * @param id Unique button identifier
   * @param imageKey ItemsAdder font image key
   * @param onClick Click handler
   * @return A new HologramButton
   */
  public static HologramButton image(String id, String imageKey, Consumer<Player> onClick) {
    HologramButton button = new HologramButton(
        id,
        HologramLine.fontImage(imageKey),
        0,
        0,
        true
    );
    button.onClick = onClick;
    return button;
  }

  /**
   * Creates a new builder for a button.
   *
   * @param id Unique button identifier
   * @return A new Builder
   */
  public static Builder builder(String id) {
    return new Builder(id);
  }

  /**
   * Calculates the hitbox dimensions based on content and scale.
   * Only applies if autoHitbox is true.
   *
   * @param scale The hologram scale factor
   */
  public void calculateHitbox(float scale) {
    if (!autoHitbox) {
      return;
    }

    // Width based on content
    hitboxWidth = content.getEstimatedWidth(scale);
    // Minimum width
    if (hitboxWidth < 0.3f) {
      hitboxWidth = 0.3f;
    }

    // Height is typically one line height
    // At scale 1, a line is about 0.25 blocks tall
    hitboxHeight = 0.25f * scale;
    if (hitboxHeight < 0.2f) {
      hitboxHeight = 0.2f;
    }
  }

  /**
   * Gets the effective hitbox width, calculating if needed.
   *
   * @param scale The hologram scale factor
   * @return Hitbox width in blocks
   */
  @JsonIgnore
  public float getEffectiveWidth(float scale) {
    if (autoHitbox) {
      calculateHitbox(scale);
    }
    return hitboxWidth;
  }

  /**
   * Gets the effective hitbox height, calculating if needed.
   *
   * @param scale The hologram scale factor
   * @return Hitbox height in blocks
   */
  @JsonIgnore
  public float getEffectiveHeight(float scale) {
    if (autoHitbox) {
      calculateHitbox(scale);
    }
    return hitboxHeight;
  }

  /**
   * Executes the click handler for a player.
   *
   * @param player The player who clicked
   */
  public void click(Player player) {
    if (onClick != null) {
      onClick.accept(player);
    }
  }

  // Getters and setters

  public String getId() {
    return id;
  }

  public HologramLine getContent() {
    return content;
  }

  public void setContent(HologramLine content) {
    this.content = content;
  }

  public float getHitboxWidth() {
    return hitboxWidth;
  }

  public void setHitboxWidth(float hitboxWidth) {
    this.hitboxWidth = hitboxWidth;
    this.autoHitbox = false;
  }

  public float getHitboxHeight() {
    return hitboxHeight;
  }

  public void setHitboxHeight(float hitboxHeight) {
    this.hitboxHeight = hitboxHeight;
    this.autoHitbox = false;
  }

  public boolean isAutoHitbox() {
    return autoHitbox;
  }

  public void setAutoHitbox(boolean autoHitbox) {
    this.autoHitbox = autoHitbox;
  }

  @JsonIgnore
  public Consumer<Player> getOnClick() {
    return onClick;
  }

  public void setOnClick(Consumer<Player> onClick) {
    this.onClick = onClick;
  }

  @JsonIgnore
  public UUID getInteractionUUID() {
    return interactionUUID;
  }

  public void setInteractionUUID(UUID interactionUUID) {
    this.interactionUUID = interactionUUID;
  }

  /**
   * Creates a copy of this button.
   * Note: onClick handler is not copied.
   *
   * @return A new HologramButton with the same properties
   */
  public HologramButton copy() {
    return new HologramButton(id, content.copy(), hitboxWidth, hitboxHeight, autoHitbox);
  }

  /**
   * Builder for creating HologramButtons with full control.
   */
  public static class Builder {
    private final String id;
    private HologramLine content;
    private float hitboxWidth = 0;
    private float hitboxHeight = 0;
    private boolean autoHitbox = true;
    private Consumer<Player> onClick;

    private Builder(String id) {
      this.id = id;
    }

    /**
     * Sets the button content.
     *
     * @param content The HologramLine content
     * @return This builder
     */
    public Builder content(HologramLine content) {
      this.content = content;
      return this;
    }

    /**
     * Sets the button content as text.
     *
     * @param text The text content
     * @return This builder
     */
    public Builder text(String text) {
      this.content = HologramLine.text(text);
      return this;
    }

    /**
     * Sets the button content as a font image.
     *
     * @param imageKey The ItemsAdder font image key
     * @return This builder
     */
    public Builder image(String imageKey) {
      this.content = HologramLine.fontImage(imageKey);
      return this;
    }

    /**
     * Sets manual hitbox dimensions (disables auto-calculation).
     *
     * @param width Hitbox width in blocks
     * @param height Hitbox height in blocks
     * @return This builder
     */
    public Builder hitbox(float width, float height) {
      this.hitboxWidth = width;
      this.hitboxHeight = height;
      this.autoHitbox = false;
      return this;
    }

    /**
     * Sets the click handler.
     *
     * @param onClick The click handler
     * @return This builder
     */
    public Builder onClick(Consumer<Player> onClick) {
      this.onClick = onClick;
      return this;
    }

    /**
     * Builds the HologramButton.
     *
     * @return The built HologramButton
     * @throws IllegalStateException if content is not set
     */
    public HologramButton build() {
      if (content == null) {
        throw new IllegalStateException("Button content must be set");
      }
      HologramButton button = new HologramButton(id, content, hitboxWidth, hitboxHeight, autoHitbox);
      button.onClick = onClick;
      return button;
    }
  }
}
