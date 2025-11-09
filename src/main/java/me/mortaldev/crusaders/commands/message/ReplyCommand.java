package me.mortaldev.crusaders.commands.message;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandCompletion;
import co.aikar.commands.annotation.Default;
import me.mortaldev.crusaders.modules.messenger.MessageManager;
import org.bukkit.entity.Player;

@CommandAlias("reply||r")
public class ReplyCommand extends BaseCommand {

  @Default
  @CommandCompletion("@nothing")
  public void onReply(Player sender, String message) {
    MessageManager.getInstance().replyMessage(sender, message);
  }
}
