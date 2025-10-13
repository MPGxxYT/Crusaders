package me.mortaldev.crusaders.commands;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandCompletion;
import co.aikar.commands.annotation.Default;
import co.aikar.commands.annotation.Syntax;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.entity.Player;

import java.util.Set;
import java.util.stream.Collectors;

@CommandAlias("tagcheck||tc")
public class TagCheckCommand extends BaseCommand {

  @Default
  public void onTagCheck() {
    System.out.println("Tag.BEE_GROWABLES.getValues() = " + Tag.BEE_GROWABLES.getValues());
  }
}
