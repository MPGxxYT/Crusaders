package me.mortaldev.crusaders.modules.holos;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/**
 * Represents a row in a hologram that can contain multiple elements (text and buttons).
 * Elements are rendered inline from left to right.
 */
public class HologramRow {

  private final List<HologramElement> elements;

  @JsonCreator
  public HologramRow(@JsonProperty("elements") List<HologramElement> elements) {
    this.elements = elements != null ? new ArrayList<>(elements) : new ArrayList<>();
  }

  public HologramRow() {
    this.elements = new ArrayList<>();
  }

  // Static factory methods

  /**
   * Creates an empty row.
   *
   * @return A new empty HologramRow
   */
  public static HologramRow empty() {
    return new HologramRow();
  }

  /**
   * Creates a row with a single text element.
   *
   * @param text The text content
   * @return A new HologramRow
   */
  public static HologramRow text(String text) {
    HologramRow row = new HologramRow();
    row.addText(text);
    return row;
  }

  /**
   * Creates a row with a single font image element.
   *
   * @param imageKey The ItemsAdder font image key
   * @return A new HologramRow
   */
  public static HologramRow image(String imageKey) {
    HologramRow row = new HologramRow();
    row.addImage(imageKey);
    return row;
  }

  /**
   * Creates a row using a builder pattern.
   *
   * @param builder Consumer to configure the row
   * @return A new HologramRow
   */
  public static HologramRow build(Consumer<HologramRow> builder) {
    HologramRow row = new HologramRow();
    builder.accept(row);
    return row;
  }

  // Element manipulation

  /**
   * Adds a text element to the row.
   *
   * @param text The text content
   * @return This row for chaining
   */
  public HologramRow addText(String text) {
    elements.add(HologramLineElement.text(text));
    return this;
  }

  /**
   * Adds a font image element to the row.
   *
   * @param imageKey The ItemsAdder font image key
   * @return This row for chaining
   */
  public HologramRow addImage(String imageKey) {
    elements.add(HologramLineElement.fontImage(imageKey));
    return this;
  }

  /**
   * Adds a HologramLine element to the row.
   *
   * @param line The line to add
   * @return This row for chaining
   */
  public HologramRow addLine(HologramLine line) {
    elements.add(HologramLineElement.of(line));
    return this;
  }

  /**
   * Adds a text button to the row.
   *
   * @param id Button identifier
   * @param text Button text
   * @param onClick Click handler
   * @return This row for chaining
   */
  public HologramRow addButton(String id, String text, Consumer<Player> onClick) {
    elements.add(HologramButtonElement.of(HologramButton.text(id, text, onClick)));
    return this;
  }

  /**
   * Adds a font image button to the row.
   *
   * @param id Button identifier
   * @param imageKey ItemsAdder font image key
   * @param onClick Click handler
   * @return This row for chaining
   */
  public HologramRow addButtonImage(String id, String imageKey, Consumer<Player> onClick) {
    elements.add(HologramButtonElement.of(HologramButton.image(id, imageKey, onClick)));
    return this;
  }

  /**
   * Adds a pre-built button to the row.
   *
   * @param button The button to add
   * @return This row for chaining
   */
  public HologramRow addButton(HologramButton button) {
    elements.add(HologramButtonElement.of(button));
    return this;
  }

  /**
   * Adds spacing between elements.
   *
   * @param spaces Number of space characters
   * @return This row for chaining
   */
  public HologramRow addSpace(int spaces) {
    String space = " ".repeat(Math.max(0, spaces));
    elements.add(HologramLineElement.text(space));
    return this;
  }

  /**
   * Sets an element at a specific index.
   *
   * @param index The index
   * @param element The element to set
   */
  public void set(int index, HologramElement element) {
    if (index >= 0 && index < elements.size()) {
      elements.set(index, element);
    }
  }

  /**
   * Removes an element at a specific index.
   *
   * @param index The index to remove
   */
  public void remove(int index) {
    if (index >= 0 && index < elements.size()) {
      elements.remove(index);
    }
  }

  /**
   * Clears all elements from the row.
   */
  public void clear() {
    elements.clear();
  }

  /**
   * Gets an element at a specific index.
   *
   * @param index The index
   * @return The element, or null if out of bounds
   */
  public HologramElement get(int index) {
    if (index >= 0 && index < elements.size()) {
      return elements.get(index);
    }
    return null;
  }

  /**
   * Gets an unmodifiable view of all elements.
   *
   * @return List of elements
   */
  public List<HologramElement> getElements() {
    return Collections.unmodifiableList(elements);
  }

  /**
   * Gets all buttons in this row.
   *
   * @return List of buttons
   */
  @JsonIgnore
  public List<HologramButton> getButtons() {
    List<HologramButton> buttons = new ArrayList<>();
    for (HologramElement element : elements) {
      if (element instanceof HologramButtonElement) {
        buttons.add(((HologramButtonElement) element).getButton());
      }
    }
    return buttons;
  }

  /**
   * Gets the number of elements in this row.
   *
   * @return Element count
   */
  public int size() {
    return elements.size();
  }

  /**
   * Checks if the row is empty.
   *
   * @return True if empty
   */
  @JsonIgnore
  public boolean isEmpty() {
    return elements.isEmpty();
  }

  /**
   * Combines all elements into a single Component for rendering.
   *
   * @return The combined Component
   */
  @JsonIgnore
  public Component toComponent() {
    if (elements.isEmpty()) {
      return Component.empty();
    }

    Component result = Component.empty();
    for (HologramElement element : elements) {
      result = result.append(element.toComponent());
    }
    return result;
  }

  /**
   * Gets the total estimated width of this row.
   *
   * @param scale The display scale factor
   * @return Total width in blocks
   */
  public float getTotalWidth(float scale) {
    float width = 0;
    for (HologramElement element : elements) {
      width += element.getEstimatedWidth(scale);
    }
    return width;
  }

  /**
   * Calculates the X offset for each element based on their widths.
   * Used for positioning interaction entities for buttons.
   *
   * @param scale The display scale factor
   * @return List of X offsets for each element
   */
  @JsonIgnore
  public List<Float> calculateElementOffsets(float scale) {
    List<Float> offsets = new ArrayList<>();
    float totalWidth = getTotalWidth(scale);
    float currentOffset = -totalWidth / 2; // Start from left edge (centered)

    for (HologramElement element : elements) {
      float elementWidth = element.getEstimatedWidth(scale);
      // Offset is the center of this element
      offsets.add(currentOffset + elementWidth / 2);
      currentOffset += elementWidth;
    }

    return offsets;
  }

  /**
   * Creates a copy of this row.
   *
   * @return A new HologramRow with copied elements
   */
  public HologramRow copy() {
    List<HologramElement> copiedElements = new ArrayList<>();
    for (HologramElement element : elements) {
      copiedElements.add(element.copy());
    }
    return new HologramRow(copiedElements);
  }
}
