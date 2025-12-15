package me.mortaldev.crusaders.modules.classes.abilities;

import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.wrappers.AbilitiesWrapper;
import me.mortaldev.crusaders.modules.classes.LoadoutItem;
import me.mortaldev.crusaders.modules.classes.trait.Ability;
import me.mortaldev.crusaders.modules.classes.trait.Listen;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

public class Cobweb extends Ability implements Listen {
  @Override
  public void execute(PlayerInteractEvent event) {}

  @Override
  public void apply(Lobby lobby, Player player) {}

  @Override
  public void remove(Lobby lobby, Player player) {}

  @EventHandler
  public void onPlace(BlockPlaceEvent event) {
    if (event.isCancelled()) {
      return;
    }
    ItemStack itemInHand = event.getItemInHand();
    if (!itemInHand.isSimilar(getLoadoutItem().getAdjustedStack())) {
      return;
    }

    Player player = event.getPlayer();
    Location blockLocation = event.getBlock().getLocation();

    placeCobweb(blockLocation, player);
  }

  public void placeCobweb(Location location, Player player) {
    World world = location.getWorld();
    if (world == null) {
      return;
    }

    Location centerLocation = location.clone().add(0.5, 0.5, 0.5);
    int duration = AbilitiesWrapper.Cobweb.duration() * 20; // Convert seconds to ticks

    // Placement animation and sound
    world.playSound(centerLocation, Sound.BLOCK_COBWEB_PLACE, 1.0f, 0.8f);
    world.spawnParticle(Particle.CLOUD, centerLocation, 15, 0.3, 0.3, 0.3, 0.02);
    world.spawnParticle(Particle.WHITE_ASH, centerLocation, 10, 0.25, 0.25, 0.25, 0.01);

    // Ambient particle animation task
    BukkitRunnable ambientTask =
        new BukkitRunnable() {
          int ticksElapsed = 0;

          @Override
          public void run() {
            if (ticksElapsed >= duration || location.getBlock().getType() != Material.COBWEB) {
              cancel();
              return;
            }

            // Subtle white particles every 10 ticks
            if (ticksElapsed % 10 == 0) {
              world.spawnParticle(Particle.WHITE_ASH, centerLocation, 2, 0.2, 0.2, 0.2, 0.005);
            }

            // Very subtle cloud particles every 20 ticks
            if (ticksElapsed % 20 == 0) {
              world.spawnParticle(Particle.CLOUD, centerLocation, 1, 0.15, 0.15, 0.15, 0.01);
            }

            ticksElapsed++;
          }
        };
    ambientTask.runTaskTimer(Main.getInstance(), 0, 1);

    // Schedule despawn animation and removal
    Bukkit.getScheduler()
        .scheduleSyncDelayedTask(
            Main.getInstance(),
            () -> {
              ambientTask.cancel();

              // Only despawn if the cobweb is still there
              if (location.getBlock().getType() == Material.COBWEB) {
                // Despawn animation and sound
                world.playSound(centerLocation, Sound.BLOCK_COBWEB_BREAK, 1.0f, 1.2f);
                world.spawnParticle(Particle.CLOUD, centerLocation, 20, 0.3, 0.3, 0.3, 0.05);
                world.spawnParticle(
                    Particle.WHITE_ASH, centerLocation, 15, 0.35, 0.35, 0.35, 0.02);

                // Remove the cobweb block
                location.getBlock().setType(Material.AIR);
              }
            },
            duration);
  }

  @Override
  public LoadoutItem getLoadoutItem() {
    ItemStack cobweb = ItemStack.of(Material.COBWEB);
    cobweb.setAmount(AbilitiesWrapper.Cobweb.amount());
    return new LoadoutItem(cobweb)
        .setDisplayName("&f&lCobweb")
        .setDescription(
            "&7Place onto ground. Lasts " + AbilitiesWrapper.Cobweb.duration() + " seconds.");
  }

  @Override
  public String getDefaultName() {
    return "Cobweb";
  }

  @Override
  public String getDefaultDescription() {
    return "Deployable cobwebs to slow your targets down.";
  }

  private static class Singleton {
    private static final Cobweb INSTANCE = new Cobweb();
  }

  public static Cobweb getInstance() {
    return Singleton.INSTANCE;
  }

  private Cobweb() {}
}
