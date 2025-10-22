package me.mortaldev.crusaders.modules.match.ctf;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.buttons.ButtonManager;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.PlayerDeathEvent;

public class CTFListener implements Listener {

  @EventHandler
  public void onUltimatePickup(EntityPickupItemEvent event) {
    if (!(event.getEntity() instanceof Player player)) {
      return;
    }
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null || !(lobby.getiMatch() instanceof CTFMatch ctfMatch)) {
      return;
    }

    if (!(ctfMatch.getCurrentPhase() instanceof CTFPVPPhase phase)) {
      return;
    }

    if (lobby
        .getButtonManager()
        .getIcon("ultDiamond", player)
        .isSimilar(event.getItem().getItemStack())) {
      // Animation on pickup
      lobby.getButtonManager().trackButton(player, "ultDiamond");
      player
          .getWorld()
          .playSound(
              player.getLocation(), Sound.BLOCK_CHISELED_BOOKSHELF_PICKUP_ENCHANTED, 2.0f, 0.75f);
      phase.setUltimateHolder(player);
      player.sendMessage(TextUtil.format("&3You picked up the &lUltimate Perk&3!"));
      player.sendActionBar(TextUtil.format("&3You picked up the &lUltimate Perk&3!"));
    }
  }

  @EventHandler
  public void onPlayerDeath(PlayerDeathEvent event) {
    Player player = event.getEntity();
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null || !(lobby.getiMatch() instanceof CTFMatch ctfMatch)) {
      return;
    }

    if (ctfMatch.getCurrentPhase() instanceof CTFPVPPhase phase) {
      if (phase.getUltimateHolder().isPresent() && phase.getUltimateHolder().get().equals(player)) {
        phase.dropUltimate(player);
      }
    }

    event.setCancelled(true);
    event.getDrops().clear();
    Bukkit.getScheduler()
        .scheduleSyncDelayedTask(
            Main.getInstance(),
            () -> {
              ctfMatch.clearPlayerEffects(player);
              ctfMatch.equipClass(player);
              ctfMatch.spawn(player);
            },
            1L);
  }
}
