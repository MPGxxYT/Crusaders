package me.mortaldev.crusaders.modules.ultimates;

import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.ctf.CTFMatch;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class BerserkerUltimate extends Ultimate {

  protected BerserkerUltimate() {
    super(
        "berserker",
        "Berserker",
        "Gives your team Strength 1 for 3 seconds!",
        Material.NETHERITE_AXE);
  }

  @Override
  public void execute(PlayerInteractEvent event) {
    Player player = event.getPlayer();
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (!(lobby.getiMatch() instanceof CTFMatch ctfMatch)) {
      return;
    }
    PotionEffect potionEffect =
        new PotionEffect(PotionEffectType.STRENGTH, 3 * 20, 1, false, false);
    ctfMatch
        .getTeam(ctfMatch.getPlayerTeam(player))
        .forEach(teammate -> teammate.addPotionEffect(potionEffect));
  }
}
