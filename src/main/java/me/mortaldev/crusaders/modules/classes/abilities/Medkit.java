package me.mortaldev.crusaders.modules.classes.abilities;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import me.mortaldev.config2.ConfigManager;
import me.mortaldev.config2.ConfigSection;
import me.mortaldev.crusaders.Main;
import me.mortaldev.crusaders.configs.wrappers.AbilitiesWrapper;
import me.mortaldev.crusaders.modules.classes.LoadoutItem;
import me.mortaldev.crusaders.modules.classes.trait.Ability;
import me.mortaldev.crusaders.modules.classes.trait.Listen;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import me.mortaldev.crusaders.modules.lobby.LobbyManager;
import me.mortaldev.crusaders.modules.match.components.TeamComponent;
import me.mortaldev.crusaders.modules.match.ctf.CTFContext;
import me.mortaldev.crusaders.modules.match.ctf.CTFMatch;
import me.mortaldev.crusaders.modules.match.BaseTeams;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;

public class Medkit extends Ability implements Listen {

  private static final NamespacedKey MEDKIT_TAG = new NamespacedKey(Main.getInstance(), "medkit");

  private static class Singleton {
    private static final Medkit INSTANCE = new Medkit();
  }

  public static Medkit getInstance() {
    return Singleton.INSTANCE;
  }

  private Medkit() {
    lobbyCharges = new ConcurrentHashMap<>();
  }

  private final ConcurrentHashMap<Lobby, Map<UUID, Integer>> lobbyCharges;
  private LobbyManager lobbyManager;

  private LobbyManager getLobbyManager() {
    if (lobbyManager == null) {
      lobbyManager = Main.getInstance().getServices().require(LobbyManager.class);
    }
    return lobbyManager;
  }

  public ConfigSection getConfig() {
    return ConfigManager.getInstance().getSection("abilities", "medkit");
  }

  public int getTotalCharges() {
    return AbilitiesWrapper.Medkit.totalCharges();
  }

  public int getCooldown() {
    return AbilitiesWrapper.Medkit.cooldown();
  }

  public int getTargetRange() {
    return AbilitiesWrapper.Medkit.targetRange();
  }

  @Override
  public void apply(Lobby lobby, Player player) {
    lobbyCharges
        .computeIfAbsent(lobby, k -> new ConcurrentHashMap<>())
        .put(player.getUniqueId(), getTotalCharges());
  }

  @Override
  public void remove(Lobby lobby, Player player) {
    Map<UUID, Integer> charges = lobbyCharges.get(lobby);
    if (charges != null) {
      charges.remove(player.getUniqueId());
      // Clean up empty lobby entries to prevent memory leaks
      if (charges.isEmpty()) {
        lobbyCharges.remove(lobby);
      }
    }
  }

  @Override
  public void cleanup(Lobby lobby) {
    lobbyCharges.remove(lobby);
  }

  @Override
  public String getDefaultName() {
    return "Medkit";
  }

  @Override
  public String getDefaultDescription() {
    return "&fHeal yourself and your teammates. (" + getTotalCharges() + " charges)";
  }

  @Override
  public LoadoutItem getLoadoutItem() {
    LoadoutItem loadoutItem =
        new LoadoutItem(Material.RED_DYE)
            .setDisplayName("&c&lMed&f&lkit &7(" + getTotalCharges() + " Uses)")
            .setDescription(
                "&8&o[" + getCooldown() + "s Cooldown];;;;&cHeals " + AbilitiesWrapper.Medkit.firstHealAmount() + "❤&f on &3first use.;;&fThen &cheals " + AbilitiesWrapper.Medkit.subsequentHealAmount() + "❤&f on &3remaining uses&f.;;;;&eShift-click&7 to heal self.;;&eClick teammate&7 to heal them.");
    loadoutItem.addTag(MEDKIT_TAG);
    loadoutItem.getItemStack().setAmount(getTotalCharges());
    return loadoutItem;
  }

  @EventHandler
  public static void onPlayerInteract(PlayerInteractEvent event) {
    if (event.getAction() != Action.RIGHT_CLICK_AIR
        && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
      return;
    }
    if (event.getHand() != EquipmentSlot.HAND) {
      return;
    }

    Medkit medkit = getInstance();
    ItemStack item = event.getItem();

    if (item == null
        || !item.hasItemMeta()
        || !item.getItemMeta()
            .getPersistentDataContainer()
            .has(MEDKIT_TAG, PersistentDataType.BYTE)) {
      return;
    }

    // The conditions are met, execute the ability logic
    medkit.execute(event);
  }

  @Override
  public void execute(PlayerInteractEvent event) {
    Player caster = event.getPlayer();
    ItemStack medkitItem = event.getItem();

    if (caster.getCooldown(medkitItem.getType()) > 0) {
      caster.sendMessage(TextUtil.format("&cMedkit on cooldown!"));
      Main.playDenySound(caster);
      return;
    }

    Lobby lobby = getLobbyManager().getLobbyByPlayer(caster);
    if (lobby == null) {
      return;
    }

    Map<UUID, Integer> charges = lobbyCharges.get(lobby);
    if (charges == null || !charges.containsKey(caster.getUniqueId())) {
      return;
    }

    int chargesLeft = charges.get(caster.getUniqueId());

    double healAmount;
    if (chargesLeft == getTotalCharges()) {
      healAmount = AbilitiesWrapper.Medkit.firstHealAmount(); // First use
    } else {
      healAmount = AbilitiesWrapper.Medkit.subsequentHealAmount(); // Subsequent uses
    }

    // Mode 1: Self-heal on sneak-click
    if (caster.isSneaking()) {
      healPlayer(caster, healAmount);
      caster.sendMessage(TextUtil.format("&fYou &c&lhealed&f yourself for &c" + healAmount + "❤."));
      useCharge(caster, medkitItem);
    } else {
      // Mode 2: Target-heal on normal click
      performTargetHeal(caster, healAmount, medkitItem);
    }
  }

  private void performTargetHeal(Player caster, double healAmount, ItemStack medkitItem) {
    var rayTrace = caster.rayTraceEntities(getTargetRange());
    if (rayTrace != null && rayTrace.getHitEntity() instanceof Player target) {

      if (target.equals(caster)) {
        caster.sendMessage(
            TextUtil.format("&fYou can't target yourself! &7Sneak-click to self-heal."));
        return;
      }

      // Teammate check
      Lobby lobby = getLobbyManager().getLobbyByPlayer(caster);
      if (lobby == null) {
        return;
      }

      BaseTeams casterTeam = BaseTeams.RED;
      if (lobby.getMatch() instanceof CTFMatch ctfMatch) {
        TeamComponent<BaseTeams, CTFContext> teamComponent = ctfMatch.getTeamComponent();
        casterTeam = teamComponent.getPlayerTeam(caster);
        BaseTeams targetTeam = teamComponent.getPlayerTeam(target);
        if (targetTeam != casterTeam) {
          caster.sendMessage(TextUtil.format("&cYou can only heal your teammates!"));
          Main.playDenySound(caster);
          return;
        }
      }

      healPlayer(target, healAmount);
      caster.sendMessage(
          TextUtil.format(
              "&fYou &c&lhealed&f "
                  + casterTeam.getColorCode()
                  + "&l"
                  + caster.getName()
                  + "&f for &c"
                  + healAmount
                  + "❤."));
      target.sendMessage(
          TextUtil.format(
              "&fYou have been &c&lhealed&f by "
                  + casterTeam.getColorCode()
                  + "&l"
                  + caster.getName()
                  + "&f for &c"
                  + healAmount
                  + "❤."));
      useCharge(caster, medkitItem);
    } else {
      caster.sendMessage(TextUtil.format("&7No player targeted."));
    }
  }

  private void healPlayer(Player player, double amount) {
    double maxHealth = player.getAttribute(Attribute.MAX_HEALTH).getValue();
    double newHealth = Math.min(player.getHealth() + (amount * 2), maxHealth);
    player.setHealth(newHealth);
    playHealAnimation(player);
  }

  /**
   * Plays a swirling, rising particle animation on the target player.
   *
   * @param player The player to play the animation on.
   */
  private void playHealAnimation(Player player) {
    new BukkitRunnable() {
      double radius = 0.8; // The radius of the particle circle
      double y = 0; // The starting height offset
      int ticks = 0; // Animation duration counter

      @Override
      public void run() {
        if (ticks > AbilitiesWrapper.Medkit.animationDuration()) { // Run for configured duration
          this.cancel();
          return;
        }
        Location loc = player.getLocation();
        // Spawn 6 particles per tick in a rotating circle
        for (int i = 0; i < 6; i++) {
          double angle =
              2 * Math.PI * i / 6 + (ticks * 0.3); // The angle for this particle, with rotation
          double x = loc.getX() + radius * Math.cos(angle);
          double z = loc.getZ() + radius * Math.sin(angle);
          player
              .getWorld()
              .spawnParticle(Particle.HAPPY_VILLAGER, x, loc.getY() + y, z, 1, 0, 0, 0, 0);
        }
        y += 0.1; // Rise up
        ticks++;
      }
    }.runTaskTimer(Main.getInstance(), 0L, 1L);
  }

  /** Manages charge depletion, item durability, and cooldowns. */
  private void useCharge(Player caster, ItemStack medkitItem) {
    // Apply the 1-second visual and functional cooldown
    caster.setCooldown(getLoadoutItem().getItemStack().getType(), getCooldown());

    Lobby lobby = getLobbyManager().getLobbyByPlayer(caster);
    if (lobby == null) {
      return;
    }

    Map<UUID, Integer> charges = lobbyCharges.get(lobby);
    if (charges == null) {
      return;
    }

    int currentCharges = charges.getOrDefault(caster.getUniqueId(), 0);
    int newCharges = currentCharges - 1;

    if (newCharges <= 0) {
      // Last charge used, remove item and player state
      medkitItem.setAmount(0);
      charges.remove(caster.getUniqueId());
      // Clean up empty lobby entries
      if (charges.isEmpty()) {
        lobbyCharges.remove(lobby);
      }
      caster.sendMessage(TextUtil.format("&cYour medkit has run out of charges!"));
    } else {
      // Update charges and visual durability
      charges.put(caster.getUniqueId(), newCharges);
      medkitItem.setAmount(newCharges);
    }
  }

  @EventHandler
  public void onInventoryClick(InventoryClickEvent event) {
    if (!(event.getWhoClicked() instanceof Player)) {
      return;
    }

    ItemStack cursorItem = event.getCursor();
    ItemStack currentItem = event.getCurrentItem();

    boolean cursorIsMedkit =
        cursorItem.hasItemMeta()
            && cursorItem
                .getItemMeta()
                .getPersistentDataContainer()
                .has(MEDKIT_TAG, PersistentDataType.BYTE);

    boolean currentIsMedkit =
        currentItem != null
            && currentItem.hasItemMeta()
            && currentItem
                .getItemMeta()
                .getPersistentDataContainer()
                .has(MEDKIT_TAG, PersistentDataType.BYTE);

    if ((cursorIsMedkit || currentIsMedkit)
        && (event.getAction() == InventoryAction.PICKUP_SOME
            || event.getAction() == InventoryAction.PICKUP_HALF
            || event.getAction() == InventoryAction.PICKUP_ONE)) {
      event.setCancelled(true);
    }
  }
}
