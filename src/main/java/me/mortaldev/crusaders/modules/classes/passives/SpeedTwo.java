package me.mortaldev.crusaders.modules.classes.passives;

import me.mortaldev.crusaders.configs.wrappers.PassivesWrapper;
import me.mortaldev.crusaders.modules.classes.trait.Passive;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class SpeedTwo extends Passive {

  private static final SpeedTwo instance = new SpeedTwo();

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
    return "&fSpeed " + getRomanNumeral(PassivesWrapper.SpeedTwo.speedLevel() + 1);
  }

  private String getRomanNumeral(int num) {
    return switch (num) {
      case 1 -> "I";
      case 2 -> "II";
      case 3 -> "III";
      case 4 -> "IV";
      case 5 -> "V";
      default -> String.valueOf(num);
    };
  }

  @Override
  public void apply(Lobby lobby, Player player) {
    player.removePotionEffect(PotionEffectType.SPEED);
    PotionEffect speedEffect = new PotionEffect(
        PotionEffectType.SPEED,
        Integer.MAX_VALUE,
        PassivesWrapper.SpeedTwo.speedLevel(),
        false,
        false);
    player.addPotionEffect(speedEffect);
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
