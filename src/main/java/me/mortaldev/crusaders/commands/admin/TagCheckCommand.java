package me.mortaldev.crusaders.commands.admin;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Default;
import org.bukkit.Tag;

@CommandAlias("tagcheck||tc")
@CommandPermission("crusaders.admin")
public class TagCheckCommand extends BaseCommand {

  @Default
  public void onTagCheck() {
    System.out.println("Tag.BEE_GROWABLES.getValues() = " + Tag.BEE_GROWABLES.getValues());
  }
}
