package me.mortaldev.crusaders.modules.holos;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import net.kyori.adventure.text.Component;

/**
 * Marker interface for elements that can be placed in a HologramRow.
 * Enables polymorphic JSON serialization of row contents.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "elementType")
@JsonSubTypes({
    @JsonSubTypes.Type(value = HologramLineElement.class, name = "line"),
    @JsonSubTypes.Type(value = HologramButtonElement.class, name = "button")
})
public interface HologramElement {

  /**
   * Converts this element to an Adventure Component for rendering.
   *
   * @return The rendered Component
   */
  Component toComponent();

  /**
   * Gets the estimated width of this element for positioning calculations.
   *
   * @param scale The display scale factor
   * @return Estimated width in blocks
   */
  float getEstimatedWidth(float scale);

  /**
   * Creates a copy of this element.
   *
   * @return A new HologramElement with the same properties
   */
  HologramElement copy();
}
