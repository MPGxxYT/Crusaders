package me.mortaldev.crusaders.modules.classes.passives;

import me.mortaldev.crusaders.modules.classes.trait.Passive;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class SpeedTwo extends Passive {

  private static final SpeedTwo instance = new SpeedTwo();
  public static final PotionEffect SPEED_EFFECT =
      new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 1, false, false);

  private SpeedTwo() {}

  public static SpeedTwo getInstance() {
    return instance;
  }

  @Override
  public String getDefaultName() {
    return "Lightfoot";
  }

  @Override
  public String getDefaultDescription() {
    return "&fSpeed II";
  }

  @Override
  public void apply(Lobby lobby, Player player) {
    player.removePotionEffect(PotionEffectType.SPEED);
    player.addPotionEffect(SPEED_EFFECT);
  }

  @Override
  public void cleanup(Lobby lobby) {
    for (Player player : lobby.getPlayers()) {
      if (!player.hasPotionEffect(PotionEffectType.SPEED)) {
        continue;
      }
      remove(lobby, player);
    }
  }

  @Override
  public void remove(Lobby lobby, Player player) {
    player.removePotionEffect(PotionEffectType.SPEED);
  }
}
