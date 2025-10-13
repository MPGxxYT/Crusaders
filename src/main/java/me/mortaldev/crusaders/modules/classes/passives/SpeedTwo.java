package me.mortaldev.crusaders.modules.classes.passives;

import me.mortaldev.crusaders.modules.classes.trait.Passive;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class SpeedTwo extends Passive {

  private static final SpeedTwo instance = new SpeedTwo();

  // Use Integer.MAX_VALUE for a "permanent" effect that is still removable.
  public static final PotionEffect SPEED_EFFECT =
      new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 1, false, false);

  private SpeedTwo() {}

  public static SpeedTwo getInstance() {
    return instance;
  }

  @Override
  public void apply(Lobby lobby, Player player) {
    player.removePotionEffect(PotionEffectType.SPEED);
    player.addPotionEffect(SPEED_EFFECT);
  }

  @Override
  public void remove(Lobby lobby, Player player) {
    player.removePotionEffect(PotionEffectType.SPEED);
  }
}
