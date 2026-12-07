package com.muhammaddaffa.playerprofiles.commands.subcommands;

import com.muhammaddaffa.playerprofiles.ConfigValue;
import com.muhammaddaffa.playerprofiles.PlayerProfiles;
import com.muhammaddaffa.playerprofiles.commands.abstraction.SubCommand;
import com.muhammaddaffa.playerprofiles.utils.Utils;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class ListGUICommand extends SubCommand {

    @Override
    public @Nullable String getPermission() {
        return "playerprofiles.listgui";
    }

    @Override
    public @NotNull List<String> parseTabCompletion(PlayerProfiles plugin, CommandSender sender, String[] args) {
        return new ArrayList<>();
    }

    @Override
    public void execute(PlayerProfiles plugin, CommandSender sender, String[] args) {
        String guiList = String.join(", ", plugin.getCustomGUIManager().getListName());
        sender.sendMessage(Utils.component(ConfigValue.LIST_GUI
                .replace("{prefix}", ConfigValue.PREFIX)
                .replace("{gui}", guiList)));
    }
}
