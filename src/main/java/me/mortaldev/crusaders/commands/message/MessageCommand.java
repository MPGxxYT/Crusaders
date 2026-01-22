package me.mortaldev.crusaders.commands.message;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandCompletion;
import co.aikar.commands.annotation.Default;
import me.mortaldev.crusaders.modules.messenger.MessageManager;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

@CommandAlias("message||pm||msg||dm")
public class MessageCommand extends BaseCommand {

  private final MessageManager messageManager;

  public MessageCommand(MessageManager messageManager) {
    this.messageManager = messageManager;
  }


  @Default
  @CommandCompletion("@allPlayers @nothing")
  public void onMessage(Player sender, OfflinePlayer receiver, String message) {
    if (!receiver.isOnline() || receiver.getPlayer() == null) {
      sender.sendMessage("&c" + receiver.getName() + " is not online.");
      return;
    }
    messageManager.sendMessage(sender, receiver.getPlayer(), message);
  }
}
