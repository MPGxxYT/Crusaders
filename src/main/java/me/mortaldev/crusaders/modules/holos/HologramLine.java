package me.mortaldev.crusaders.modules.holos;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import dev.lone.itemsadder.api.FontImages.FontImageWrapper;
import me.mortaldev.crusaders.modules.itemsadder.ItemsAdderAPI;
import me.mortaldev.crusaders.utils.TextUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Color;

/**
 * Represents a single line of content in a hologram.
 * Supports text, ItemsAdder font images, and Adventure components.
 */
public class HologramLine {

  public enum LineType {
    TEXT,
    FONT_IMAGE,
    COMPONENT
  }

  private LineType type;
  private String content;
  private Color color;
  private transient Component cachedComponent;

  @JsonCreator
  public HologramLine(
      @JsonProperty("type") LineType type,
      @JsonProperty("content") String content,
      @JsonProperty("color") Color color) {
    this.type = type;
    this.content = content;
    this.color = color;
  }

  // Static factory methods

  /**
   * Creates a text line with color code support.
   *
   * @param text The text content (supports &amp; color codes)
   * @return A new HologramLine
   */
  public static HologramLine text(String text) {
    return new HologramLine(LineType.TEXT, text, null);
  }

  /**
   * Creates a text line with a specific color.
   *
   * @param text The text content
   * @param color The text color
   * @return A new HologramLine
   */
  public static HologramLine text(String text, Color color) {
    return new HologramLine(LineType.TEXT, text, color);
  }

  /**
   * Creates a font image line from ItemsAdder.
   *
   * @param imageKey The ItemsAdder font image key (without namespace)
   * @return A new HologramLine
   */
  public static HologramLine fontImage(String imageKey) {
    return new HologramLine(LineType.FONT_IMAGE, imageKey, null);
  }

  /**
   * Creates a line from an existing Adventure Component.
   * Note: Component content is serialized to legacy format for storage.
   *
   * @param component The Adventure component
   * @return A new HologramLine
   */
  public static HologramLine component(Component component) {
    String serialized = LegacyComponentSerializer.legacyAmpersand().serialize(component);
    HologramLine line = new HologramLine(LineType.COMPONENT, serialized, null);
    line.cachedComponent = component;
    return line;
  }

  /**
   * Converts this line to an Adventure Component for rendering.
   *
   * @return The rendered Component
   */
  @JsonIgnore
  public Component toComponent() {
    if (cachedComponent != null) {
      return cachedComponent;
    }

    Component result;
    switch (type) {
      case TEXT:
        result = TextUtil.format(content);
        break;
      case FONT_IMAGE:
        result = getFontImageComponent();
        break;
      case COMPONENT:
        result = LegacyComponentSerializer.legacyAmpersand().deserialize(content);
        break;
      default:
        result = Component.empty();
    }

    cachedComponent = result;
    return result;
  }

  private Component getFontImageComponent() {
    String namespacedId = ItemsAdderAPI.NAMESPACE + ":" + content;
    FontImageWrapper fontImage = new FontImageWrapper(namespacedId);
    if (!fontImage.exists()) {
      return Component.text("[Missing: " + content + "]");
    }
    return Component.text(fontImage.getString());
  }

  /**
   * Gets the estimated character width of this line for hitbox calculations.
   * Used for positioning inline buttons.
   *
   * @param scale The display scale factor
   * @return Estimated width in blocks
   */
  @JsonIgnore
  public float getEstimatedWidth(float scale) {
    float baseWidth;
    switch (type) {
      case FONT_IMAGE:
        String namespacedId = ItemsAdderAPI.NAMESPACE + ":" + content;
        FontImageWrapper fontImage = new FontImageWrapper(namespacedId);
        if (fontImage.exists()) {
          // Font images have a known width, typically around 8-16 pixels
          // Convert to blocks (1 block = ~8 characters at scale 1)
          baseWidth = fontImage.getWidth() / 8.0f;
        } else {
          baseWidth = 1.0f;
        }
        break;
      case TEXT:
      case COMPONENT:
      default:
        // Estimate based on character count
        // Average character is about 6 pixels, space is 4
        String plainText = getPlainText();
        baseWidth = plainText.length() * 0.075f;
        break;
    }
    return baseWidth * scale;
  }

  /**
   * Gets the plain text content without formatting codes.
   *
   * @return Plain text string
   */
  @JsonIgnore
  public String getPlainText() {
    switch (type) {
      case TEXT:
      case COMPONENT:
        // Strip color codes
        return content.replaceAll("&[0-9a-fk-or]", "").replaceAll("§[0-9a-fk-or]", "");
      case FONT_IMAGE:
        return content;
      default:
        return "";
    }
  }

  /**
   * Invalidates the cached component, forcing recalculation on next toComponent() call.
   */
  public void invalidateCache() {
    cachedComponent = null;
  }

  // Getters and setters

  public LineType getType() {
    return type;
  }

  public void setType(LineType type) {
    this.type = type;
    invalidateCache();
  }

  public String getContent() {
    return content;
  }

  public void setContent(String content) {
    this.content = content;
    invalidateCache();
  }

  public Color getColor() {
    return color;
  }

  public void setColor(Color color) {
    this.color = color;
    invalidateCache();
  }

  /**
   * Creates a copy of this HologramLine.
   *
   * @return A new HologramLine with the same properties
   */
  public HologramLine copy() {
    return new HologramLine(type, content, color);
  }
}
