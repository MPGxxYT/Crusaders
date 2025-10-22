package me.mortaldev.crusaders.modules.ultimates;

import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.ctf.CTFMatch;
import me.mortaldev.crusaders.modules.match.ctf.CTFTeam;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;

public class ZuesWrathUltimate extends Ultimate {

  protected ZuesWrathUltimate() {
    super(
        "zues_wrath",
        "Zues' Wrath",
        "Strikes lightning at all enemy players for 2.5",
        Material.BLAZE_ROD);
  }

  @Override
  public void execute(PlayerInteractEvent event) {
    Player player = event.getPlayer();
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (!(lobby.getiMatch() instanceof CTFMatch ctfMatch)) {
      return;
    }
    player
        .getWorld()
        .playSound(
            player.getLocation(), Sound.BLOCK_CHISELED_BOOKSHELF_INSERT_ENCHANTED, 2.0f, 0.75f);
    for (Player lobbyPlayer : lobby.getWorld().getPlayers()) {
      lobby.getWorld().playSound(lobbyPlayer, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1, 1);
    }
    CTFTeam playerTeam = ctfMatch.getPlayerTeam(player);
    ctfMatch
        .getEnemyTeam(playerTeam)
        .forEach(
            enemy -> {
              enemy.getWorld().strikeLightningEffect(enemy.getLocation());
              lobby
                  .getWorld()
                  .playSound(
                      enemy.getLocation().clone().add(0, -1, 0),
                      Sound.ENTITY_LIGHTNING_BOLT_IMPACT,
                      1,
                      1);
              enemy.damage(2.5 * 2);
            });
  }
}
