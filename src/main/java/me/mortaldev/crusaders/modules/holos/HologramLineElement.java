package me.mortaldev.crusaders.modules.holos;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import net.kyori.adventure.text.Component;

/**
 * Wrapper for HologramLine to implement HologramElement interface.
 */
public class HologramLineElement implements HologramElement {

  private HologramLine line;

  @JsonCreator
  public HologramLineElement(@JsonProperty("line") HologramLine line) {
    this.line = line;
  }

  public static HologramLineElement of(HologramLine line) {
    return new HologramLineElement(line);
  }

  public static HologramLineElement text(String text) {
    return new HologramLineElement(HologramLine.text(text));
  }

  public static HologramLineElement fontImage(String imageKey) {
    return new HologramLineElement(HologramLine.fontImage(imageKey));
  }

  @Override
  public Component toComponent() {
    return line.toComponent();
  }

  @Override
  public float getEstimatedWidth(float scale) {
    return line.getEstimatedWidth(scale);
  }

  @Override
  public HologramElement copy() {
    return new HologramLineElement(line.copy());
  }

  public HologramLine getLine() {
    return line;
  }

  public void setLine(HologramLine line) {
    this.line = line;
  }
}
