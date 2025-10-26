package me.mortaldev.crusaders.modules.match.ctf;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;

public class CTFListener implements Listener {

  @EventHandler
  public void onFlagGrab(PlayerInteractEvent event) {
    if (!event.hasBlock()) {
      return;
    }
    Player player = event.getPlayer();
    Lobby lobby = LobbyManager.getInstance().getLobbyByPlayer(player);
    if (lobby == null || !(lobby.getiMatch() instanceof CTFMatch ctfMatch)) {
      return;
    }
    if (!(ctfMatch.getCurrentPhase() instanceof CTFPVPPhase phase)) {
      return;
    }

    CTFTeam team = ctfMatch.getPlayerTeam(player);
    Block clickedBlock = event.getClickedBlock();
    if (clickedBlock.getType() == Material.BLUE_BANNER) {
      if (team == CTFTeam.BLUE) {
        return;
      }
      phase.setFlagHolder(player);
      clickedBlock.setBlockData(Bukkit.createBlockData(Material.AIR));
    } else if (clickedBlock.getType() == Material.RED_BANNER) {
      if (team == CTFTeam.RED) {
        return;
      }
      phase.setFlagHolder(player);
      clickedBlock.setBlockData(Bukkit.createBlockData(Material.AIR));
    }
  }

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
        phase.dropFlag(player);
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
