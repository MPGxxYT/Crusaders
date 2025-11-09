package me.mortaldev.crusaders.modules.classes.abilities;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.AbilitiesConfig;
import me.mortaldev.crusaders.modules.classes.LoadoutItem;
import me.mortaldev.crusaders.modules.classes.trait.Ability;
import me.mortaldev.crusaders.modules.classes.trait.Listen;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

public class WraithWater extends Ability implements Listen {

  private static final WraithWater instance = new WraithWater();

  private final Set<UUID> invulnerablePlayers = new HashSet<>();
  private final Map<UUID, BukkitTask> particleTasks = new ConcurrentHashMap<>();

  private WraithWater() {}

  public static WraithWater getInstance() {
    return instance;
  }

  @Override
  public void execute(PlayerInteractEvent event) {}

  @Override
  public void apply(Lobby lobby, Player player) {}

  @Override
  public void remove(Lobby lobby, Player player) {
    UUID playerUUID = player.getUniqueId();
    invulnerablePlayers.remove(playerUUID);
    BukkitTask task = particleTasks.remove(playerUUID);
    if (task != null) {
      task.cancel();
    }
  }

  @EventHandler
  public void onPlayerConsume(PlayerItemConsumeEvent event) {
    ItemStack consumedItem = event.getItem();
    if (!consumedItem.isSimilar(getLoadoutItem().getAdjustedStack())) {
      return;
    }

    Player player = event.getPlayer();
    UUID playerUUID = player.getUniqueId();

    event.setItem(new ItemStack(Material.AIR));
    String displayName = getLoadoutItem().getDisplayName().replace("&7 (consume)", "");
    player.sendMessage(TextUtil.format(displayName + "&f has activated!"));
    player.sendActionBar(TextUtil.format(displayName + "&f has activated!"));

    invulnerablePlayers.add(playerUUID);
    player
        .getWorld()
        .playSound(player.getLocation(), Sound.ENTITY_ZOMBIE_VILLAGER_CURE, 1.0F, 0.8F);

    // Particle effect task
    BukkitTask task =
        new BukkitRunnable() {
          @Override
          public void run() {
            if (invulnerablePlayers.contains(playerUUID)) {
              player
                  .getWorld()
                  .spawnParticle(
                      Particle.SOUL, player.getLocation().add(0, 1, 0), 10, 0.5, 0.5, 0.5, 0);
            } else {
              this.cancel();
            }
          }
        }.runTaskTimer(Main.getInstance(), 0L, 5L); // every 1/4 second
    particleTasks.put(playerUUID, task);

    // Schedule removal of invulnerability
    Bukkit.getScheduler()
        .runTaskLater(
            Main.getInstance(),
            () -> {
              invulnerablePlayers.remove(playerUUID);
              particleTasks.remove(playerUUID).cancel();
              player.sendMessage(TextUtil.format("&7Your Invulnerability has worn off."));
              player.sendActionBar(TextUtil.format("&7Your Invulnerability has worn off."));
            },
            AbilitiesConfig.getInstance().getWraithWaterDuration() * 20L);
  }

  @EventHandler
  public void onEntityDamage(EntityDamageEvent event) {
    if (event.getEntity() instanceof Player
        && invulnerablePlayers.contains(event.getEntity().getUniqueId())) {
      event.setCancelled(true);
    }
  }

  @Override
  public String getDefaultName() {
    return "Wraith Water";
  }

  @Override
  public String getDefaultDescription() {
    return "&fApplies &e5s&f of&e&l \uD83D\uDCA0&e Invulnerability&f when consumed.";
  }

  @Override
  public LoadoutItem getLoadoutItem() {
    ItemStack potion =
        ItemStackHelper.builder(Material.POTION).build();
    potion.editMeta(PotionMeta.class, meta -> meta.setColor(org.bukkit.Color.PURPLE));
    return new LoadoutItem(potion)
        .setDisplayName(
            "&#722D6D&lW&#772E74&lr&#7D2F7B&la&#823081&li&#873188&lt&#8C328F&lh &#97339D&lW&#9C34A4&la&#A135AA&lt&#A736B1&le&#AC37B8&lr&7 (consume)")
        .setDescription("&fApplies &e5s&f of&e&l \uD83D\uDCA0&e Invulnerability&f when consumed.");
  }
}
