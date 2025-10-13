package me.mortaldev.crusaders.modules.classes.abilities;

import me.mortaldev.crusaders.modules.classes.LoadoutItem;
import me.mortaldev.crusaders.modules.classes.trait.Listen;
import me.mortaldev.crusaders.modules.classes.trait.Ability;
import me.mortaldev.crusaders.modules.lobby.Lobby;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.RayTraceResult;
import org.bukkit.inventory.meta.Damageable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class Medkit extends Ability implements Listen {

  private static final Medkit instance = new Medkit();

  // --- Configuration ---
  private static final int TARGET_RANGE = 20;
  private static final int COOLDOWN_TICKS = 20; // 1 second
  private static final int TOTAL_CHARGES = 3;

  // Stores remaining charges for each player.
  private final Map<UUID, Integer> playerCharges = new HashMap<>();

  private Medkit() {}

  public static Medkit getInstance() {
    return instance;
  }

  @Override
  public void apply(Lobby lobby, Player player) {
    // Initialize charges when the ability is applied.
    playerCharges.put(player.getUniqueId(), TOTAL_CHARGES);
  }

  @Override
  public void remove(Lobby lobby, Player player) {
    playerCharges.remove(player.getUniqueId());
  }

  @Override
  public LoadoutItem getLoadoutItem() {
    return new LoadoutItem(Material.RED_DYE)
        .setDisplayName("&c&lMed&f&lkit &7(3 Uses)")
        .setDescription(
            "&8&o[1s Cooldown];;;;&cHeals 3❤&f on &3first use.;;&fThen &cheals 2❤&f on &3last 2 uses&f.;;;;&eShift-click&7 to heal self.;;&eClick teammate&7 to heal them.");
  }

  @EventHandler
  public void onPlayerInteract(PlayerInteractEvent event) {
    // Condition 1: Action must be a right-click.
    if (event.getAction() != Action.RIGHT_CLICK_AIR
        && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
      return;
    }

    // Condition 2: Player must be holding the item in their main hand.
    if (event.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) {
      return;
    }

    ItemStack item = event.getItem();

    // Condition 3: The held item must be our specific medkit.
    // We use isSimilar to check for custom names, lore, etc., not just material type.
    if (item == null || !item.isSimilar(getLoadoutItem().getItemStack())) {
      return;
    }

    // The conditions are met, execute the ability logic
    execute(event);
  }

  @Override
  public void execute(PlayerInteractEvent event) {
    Player caster = event.getPlayer();
    ItemStack medkitItem = event.getItem();

    // If player has no charges, they shouldn't be able to use it.
    if (!playerCharges.containsKey(caster.getUniqueId())) {
      return;
    }

    int chargesLeft = playerCharges.get(caster.getUniqueId());

    // Determine heal amount based on charges.
    double healAmount;
    if (chargesLeft == 3) {
      healAmount = 3.0; // First use
    } else {
      healAmount = 2.0; // Second and third use
    }

    // Mode 1: Self-heal on sneak-click
    if (caster.isSneaking()) {
      healPlayer(caster, healAmount);
      caster.sendMessage("You healed yourself.");
      useCharge(caster, medkitItem);
    } else {
      // Mode 2: Target-heal on normal click
      performTargetHeal(caster, healAmount, medkitItem);
    }
  }

  private void performTargetHeal(Player caster, double healAmount, ItemStack medkitItem) {
    RayTraceResult rayTrace = caster.rayTraceEntities(TARGET_RANGE);
    if (rayTrace != null && rayTrace.getHitEntity() instanceof Player target) {

      // Don't heal the caster this way
      if (target.equals(caster)) {
        caster.sendMessage("You can't target yourself! Sneak-click to self-heal.");
        return;
      }

      healPlayer(target, healAmount);
      caster.sendMessage("You healed " + target.getName() + ".");
      target.sendMessage("You have been healed by " + caster.getName() + ".");
      useCharge(caster, medkitItem);
    } else {
      caster.sendMessage("No player targeted.");
    }
  }

  private void healPlayer(Player player, double amount) {
    double maxHealth =
        player.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH).getValue();
    double newHealth = Math.min(player.getHealth() + amount, maxHealth);
    player.setHealth(newHealth);
  }

  /** Manages charge depletion, item durability, and cooldowns. */
  private void useCharge(Player caster, ItemStack medkitItem) {
    // Apply the 1-second visual and functional cooldown
    caster.setCooldown(getLoadoutItem().getItemStack().getType(), COOLDOWN_TICKS);

    int newCharges = playerCharges.get(caster.getUniqueId()) - 1;

    if (newCharges <= 0) {
      // Last charge used, remove item and player state
      caster.getInventory().removeItem(medkitItem);
      playerCharges.remove(caster.getUniqueId());
      caster.sendMessage("Your medkit has run out of charges.");
    } else {
      // Update charges and visual durability
      playerCharges.put(caster.getUniqueId(), newCharges);
      short maxDurability = medkitItem.getType().getMaxDurability();
      short newDurability = (short) (maxDurability - (maxDurability * newCharges / TOTAL_CHARGES));
      medkitItem.editMeta(
          meta -> {
            Damageable damageable = meta instanceof Damageable ? ((Damageable) meta) : null;
            if (damageable == null) {
              return;
            }
            damageable.setDamage(newDurability);
          });
    }
  }
}
