package me.mortaldev.crusaders.modules.holos;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import net.kyori.adventure.text.Component;

/**
 * Wrapper for HologramButton to implement HologramElement interface.
 */
public class HologramButtonElement implements HologramElement {

  private HologramButton button;

  @JsonCreator
  public HologramButtonElement(@JsonProperty("button") HologramButton button) {
    this.button = button;
  }

  public static HologramButtonElement of(HologramButton button) {
    return new HologramButtonElement(button);
  }

  @Override
  public Component toComponent() {
    return button.getContent().toComponent();
  }

  @Override
  public float getEstimatedWidth(float scale) {
    return button.getContent().getEstimatedWidth(scale);
  }

  @Override
  public HologramElement copy() {
    return new HologramButtonElement(button.copy());
  }

  public HologramButton getButton() {
    return button;
  }

  public void setButton(HologramButton button) {
    this.button = button;
  }
}
