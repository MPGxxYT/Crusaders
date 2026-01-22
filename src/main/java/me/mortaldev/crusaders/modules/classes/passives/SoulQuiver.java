package me.mortaldev.crusaders.modules.classes.passives;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.wrappers.PassivesWrapper;
import me.mortaldev.crusaders.modules.classes.LoadoutItem;
import me.mortaldev.crusaders.modules.classes.trait.Listen;
import me.mortaldev.crusaders.modules.classes.trait.Passive;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.core.Match;
import me.mortaldev.crusaders.modules.match.components.DamageComponent;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;

public class SoulQuiver extends Passive implements Listen {

  private static final SoulQuiver instance = new SoulQuiver();

  // Store UUIDs of players who currently have the passive active
  private final static Set<UUID> activePlayers = new HashSet<>();

  private SoulQuiver() {}

  public static SoulQuiver getInstance() {
    return instance;
  }

  @Override
  public String getDefaultName() {
    return "Soul Quiver";
  }

  @Override
  public String getDefaultDescription() {
    return "&fGain an arrow for every kill.";
  }

  @Override
  public void apply(Lobby lobby, Player player) {
    activePlayers.add(player.getUniqueId());
  }

  @Override
  public void remove(Lobby lobby, Player player) {
    activePlayers.remove(player.getUniqueId());
  }

  @EventHandler
  public void onPlayerDeath(PlayerDeathEvent event) {
    Player victim = event.getEntity();

    Main.debugLog("SoulQuiver: Player died - " + victim.getName());

    // Get the lobby and match
    Lobby lobby = Main.getInstance().getServices().lobbyManager().getLobbyByPlayer(victim);
    if (lobby == null || lobby.getMatch() == null) {
      Main.debugLog("SoulQuiver: No lobby or match found");
      return;
    }

    Match<?> match = lobby.getMatch();

    // Get damage tracker component from context
    DamageComponent<?> damageTracker =
        match.getContext().<DamageComponent<?>>getComponent("damage").orElse(null);

    // Check if this match supports damage tracking
    if (damageTracker == null) {
      Main.debugLog("SoulQuiver: No damage tracker found");
      return;
    }

    // Get killer and assist
    Player killer = damageTracker.getKiller(victim);
    Player assist = damageTracker.getAssist(victim);

    Main.debugLog(
        "SoulQuiver: Killer="
            + (killer != null ? killer.getName() : "null")
            + ", Assist="
            + (assist != null ? assist.getName() : "null"));

    // Give arrow to killer if they have the passive
    if (killer != null && activePlayers.contains(killer.getUniqueId())) {
      Main.log("SoulQuiver: Giving arrow to killer " + killer.getName());
      giveArrow(killer);
    } else if (killer != null) {
      Main.debugLog("SoulQuiver: Killer " + killer.getName() + " (UUID: " + killer.getUniqueId() + ") doesn't have SoulQuiver");
      Main.debugLog("SoulQuiver: Active players: " + activePlayers);
    }

    // Give arrow to assist if they have the passive and aren't the killer
    if (assist != null && activePlayers.contains(assist.getUniqueId()) && !assist.equals(killer)) {
      Main.log("SoulQuiver: Giving arrow to assist " + assist.getName());
      giveArrows(assist, PassivesWrapper.SoulQuiver.arrowsPerAssist());
    }
  }

  private void giveArrow(Player player) {
    giveArrows(player, PassivesWrapper.SoulQuiver.arrowsPerKill());
  }

  private void giveArrows(Player player, int amount) {
    ItemStack arrow = new ItemStack(Material.ARROW, amount);
    arrow = new LoadoutItem(arrow).getAdjustedStack();
    player.getInventory().addItem(arrow);

    // Play particle animation - soul particles spiraling upward from player
    player.getWorld().spawnParticle(
        Particle.SOUL,
        player.getLocation().add(0, 1, 0),
        15,
        0.3,
        0.5,
        0.3,
        0.02
    );

    // Play sound effect - subtle soul/arrow sound
    player.playSound(player.getLocation(), Sound.BLOCK_SOUL_SAND_BREAK, 0.3f, 1.8f);

    Main.debugLog("SoulQuiver: Gave " + amount + " arrow(s) to " + player.getName());
  }

  @Override
  public void cleanup(Lobby lobby) {
    for (Player player : lobby.getPlayers()) {
      activePlayers.remove(player.getUniqueId());
    }
  }
}
