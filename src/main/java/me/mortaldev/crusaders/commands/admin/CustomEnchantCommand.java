package me.mortaldev.crusaders.commands.admin;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandCompletion;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Default;
import me.mortaldev.crusaders.utils.ItemStackHelper;
import me.mortaldev.crusaders.utils.TextUtil;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

@CommandAlias("customenchant||cench")
@CommandPermission("crusaders.admin")
public class CustomEnchantCommand extends BaseCommand {

  @Default
  @CommandCompletion("@enchantment @range:1-5 @nothing")
  public void onDefault(Player player, Enchantment enchantment, int level) {
    ItemStack itemInMainHand = player.getInventory().getItemInMainHand();
    if (itemInMainHand.isEmpty()) {
      player.sendMessage(TextUtil.format("&cMust have something in your hand to enchant."));
      return;
    }
    if (enchantment == null) {
      player.sendMessage(TextUtil.format("&cFailed to enchant."));
      return;
    }
    itemInMainHand.addUnsafeEnchantment(enchantment, level);
    player.sendMessage(
        TextUtil.format(
            "Enchanted "
                + ItemStackHelper.getName(itemInMainHand).asString()
                + "&r with "
                + enchantment.getKey().value()
                + "&r "
                + level));
  }
}
