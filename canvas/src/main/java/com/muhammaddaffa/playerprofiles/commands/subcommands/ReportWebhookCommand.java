package com.muhammaddaffa.playerprofiles.commands.subcommands;

import com.muhammaddaffa.playerprofiles.ConfigValue;
import com.muhammaddaffa.playerprofiles.PlayerProfiles;
import com.muhammaddaffa.playerprofiles.commands.abstraction.SubCommand;
import com.muhammaddaffa.playerprofiles.utils.CanvasLogger;
import com.muhammaddaffa.playerprofiles.utils.Utils;
import com.muhammaddaffa.playerprofiles.webhook.DiscordWebhookService;
import com.muhammaddaffa.playerprofiles.webhook.WebhookConfig;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class ReportWebhookCommand extends SubCommand {

    @Override
    public @Nullable String getPermission() {
        return "playerprofiles.report";
    }

    @Override
    public @NotNull List<String> parseTabCompletion(PlayerProfiles plugin, CommandSender sender, String[] args) {
        if (args.length == 4) {
            return Arrays.asList("Hacking", "Claim_Griefing", "Scamming", "Use_of_Slurs", "TP_Trapping", "Glitch_Abuse", "Other");
        }
        return new ArrayList<>();
    }

    @Override
    public void execute(PlayerProfiles plugin, CommandSender sender, String[] args) {
        if (args.length < 5) {
            sender.sendMessage(Utils.component("&cUsage: /bmcplayerprofile reportwebhook <reporter> <target> <type> <reason...>"));
            return;
        }

        String reporterName = args[1];
        String targetName = args[2];
        String rawCategory = args[3];
        String formattedCategory = rawCategory.replace('_', ' ');

        String[] reasonTokens = Arrays.copyOfRange(args, 4, args.length);
        String reasonDescription = String.join(" ", reasonTokens).trim();

        if (ConfigValue.REPORT_NOTIFY_STAFF) {
            broadcastToStaff(reporterName, targetName, formattedCategory, reasonDescription);
        }

        WebhookConfig reportWebhook = plugin.getWebhookManager().getByName("reports");
        if (reportWebhook == null) {
            reportWebhook = createDefaultReportWebhook();
        }
        String effectiveUrl = (reportWebhook.url() != null && !reportWebhook.url().isBlank())
                ? reportWebhook.url().trim()
                : (ConfigValue.REPORT_WEBHOOK_URL != null ? ConfigValue.REPORT_WEBHOOK_URL.trim() : "");
        if (!reportWebhook.enabled() || effectiveUrl.isEmpty()) {
            CanvasLogger.info("[Reports] Report filed for " + targetName + " by " + reporterName + " (" + formattedCategory + "): " + reasonDescription);
            return;
        }

        Map<String, String> tokens = Map.of(
                "player", reporterName,
                "reporter", reporterName,
                "target", targetName,
                "category", formattedCategory,
                "type", formattedCategory,
                "reason", reasonDescription,
                "args", formattedCategory + ": " + reasonDescription
        );
        DiscordWebhookService.dispatch(reportWebhook, ConfigValue.REPORT_WEBHOOK_URL, tokens);
    }

    private WebhookConfig createDefaultReportWebhook() {
        return new WebhookConfig(
                "reports",
                true,
                "",
                "BMC Reports",
                "https://mc-heads.net/avatar/{target}/128.png",
                "",
                List.of(new WebhookConfig.EmbedConfig(
                        "\uD83D\uDEA8 New Player Report",
                        "",
                        0xFF1744,
                        "https://mc-heads.net/avatar/{target}/100.png",
                        "",
                        "BendersMC Moderation \u2022 PlayerProfilesBMC Canvas",
                        true,
                        List.of(
                                new WebhookConfig.FieldConfig("Reported player:", "`{target}`", true),
                                new WebhookConfig.FieldConfig("Reported by:", "`{player}`", true),
                                new WebhookConfig.FieldConfig("Type:", "**{category}**", false),
                                new WebhookConfig.FieldConfig("Reason:", "{reason}", false)
                        )
                ))
        );
    }

    private void broadcastToStaff(String reporter, String target, String category, String reason)
    {
        Component staffNotice = Utils.component("&8[&c&lBMC REPORT&8] &e" + reporter + " &7reported &c" + target +
                " &7for &e" + category + "&7: &f" + reason);
        Sound alertSound = Utils.resolveSound("block.note_block.pling");
        for (Player onlineStaff : Bukkit.getOnlinePlayers())
        {
            Utils.runOnEntityThread(onlineStaff, () ->
            {
                if (onlineStaff.isOnline() && (onlineStaff.hasPermission(ConfigValue.REPORT_STAFF_PERMISSION)
                        || onlineStaff.hasPermission("playerprofiles.admin")
                        || onlineStaff.isOp()))
                {
                    onlineStaff.sendMessage(staffNotice);
                    if (alertSound != null)
                    {
                        onlineStaff.playSound(onlineStaff.getLocation(), alertSound, 1.0f, 1.2f);
                    }
                }
            });
        }
    }
}
