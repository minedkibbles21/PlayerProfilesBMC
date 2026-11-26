package com.muhammaddaffa.playerprofiles.inventory;

import com.muhammaddaffa.mdlib.fastinv.FastInv;
import com.muhammaddaffa.mdlib.task.handleTask.HandleTask;
import com.muhammaddaffa.mdlib.utils.Executor;
import com.muhammaddaffa.playerprofiles.ConfigValue;
import com.muhammaddaffa.playerprofiles.PlayerProfiles;
import com.muhammaddaffa.playerprofiles.inventory.items.GUIItem;
import com.muhammaddaffa.playerprofiles.utils.ClickManager;
import com.muhammaddaffa.playerprofiles.utils.ItemManager;
import com.muhammaddaffa.playerprofiles.utils.Utils;
import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class ProfileInventory extends FastInv {
    private final FileConfiguration config;
    private final boolean forced;
    private final String targetName;
    private final List<HandleTask> tasks = new ArrayList<>();
    private final AtomicBoolean menuClosed = new AtomicBoolean(false);
    private final AtomicBoolean refreshPending = new AtomicBoolean(false);
    private ProfileTarget activeTarget;

    public ProfileInventory(List<GUIItem> items, Player player, Player target, int size, String title) {
        this(items, player, ProfileTarget.of(target), size, title, PlayerProfiles.GUI_DEFAULT.getConfig(), false);
    }

    public ProfileInventory(List<GUIItem> items, Player player, Player target, int size, String title,
                            FileConfiguration config, boolean forced) {
        this(items, player, ProfileTarget.of(target), size, title, config, forced);
    }

    public ProfileInventory(List<GUIItem> items, Player player, ProfileTarget target, int size, String title) {
        this(items, player, target, size, title, PlayerProfiles.GUI_DEFAULT.getConfig(), false);
    }

    public ProfileInventory(List<GUIItem> items, Player player, ProfileTarget target, int size, String title,
                            FileConfiguration config, boolean forced) {
        super(fastInv -> {
            String parsed = Utils.color(Utils.tryParsePAPI(title, player, target));
            try {
                return org.bukkit.Bukkit.createInventory(fastInv, size, com.muhammaddaffa.mdlib.utils.Common.component(parsed));
            } catch (NoSuchMethodError | Exception e) {
                return org.bukkit.Bukkit.createInventory(fastInv, size, parsed);
            }
        });
        this.config = config;
        this.forced = forced;
        this.targetName = target.getName();
        this.activeTarget = target;
        setAllItems(items, player, activeTarget);
        if (target.isOnline() && ConfigValue.AUTO_REFRESH_ENABLED)
        {
            long refreshPeriod = Math.max(1, ConfigValue.AUTO_REFRESH_TICK);
            tasks.add(Executor.entityTimer(player, refreshPeriod, refreshPeriod, () -> runAutoRefresh(items, player)));
        }
        if (target.isOnline() && ConfigValue.DISTANCE_CHECK_ENABLED)
        {
            tasks.add(Executor.entityTimer(player, 20L, 20L, () -> checkDistance(player)));
        }
        addCloseHandler(event -> cancelTasks());
    }

    private void runAutoRefresh(List<GUIItem> items, Player player)
    {
        if (menuClosed.get() || !player.isOnline())
        {
            close(player);
            return;
        }
        if (!activeTarget.isOnline())
        {
            close(player);
            return;
        }
        Player onlineTarget = activeTarget.getPlayer();
        if (onlineTarget == null || !onlineTarget.isOnline())
        {
            close(player);
            return;
        }
        if (Utils.isOwnedByCurrentRegion(onlineTarget))
        {
            activeTarget = ProfileTarget.of(onlineTarget);
            setAllItems(items, player, activeTarget);
            return;
        }
        if (!refreshPending.compareAndSet(false, true))
        {
            return;
        }
        Utils.runOnEntityThread(onlineTarget, () ->
        {
            if (!onlineTarget.isOnline())
            {
                refreshPending.set(false);
                Utils.runOnEntityThread(player, () -> close(player));
                return;
            }
            ProfileTarget.CapturedTargetState freshTargetState = ProfileTarget.captureSnapshot(onlineTarget);
            Utils.runOnEntityThread(player, () ->
            {
                try
                {
                    if (!menuClosed.get() && player.isOnline())
                    {
                        activeTarget = freshTargetState;
                        setAllItems(items, player, activeTarget);
                    }
                }
                finally
                {
                    refreshPending.set(false);
                }
            }, () -> refreshPending.set(false));
        }, () ->
        {
            refreshPending.set(false);
            Utils.runOnEntityThread(player, () -> close(player));
        });
    }

    private void cancelTasks()
    {
        menuClosed.set(true);
        tasks.forEach(HandleTask::cancel);
        tasks.clear();
    }

    private void close(Player player)
    {
        cancelTasks();
        if (player != null && player.isOnline())
        {
            Utils.runOnEntityThread(player, () ->
            {
                if (player.isOnline())
                {
                    player.closeInventory();
                }
            });
        }
    }

    private boolean visible(GUIItem guiEntry, Player player, ProfileTarget target) {
        boolean isOwner = player.getUniqueId().equals(target.getUniqueId());
        return (!guiEntry.usePermission() || player.hasPermission(guiEntry.permission())) &&
                (!guiEntry.onlyVisitor() || !isOwner) &&
                (!guiEntry.onlyOwner() || isOwner);
    }

    private void setAllItems(List<GUIItem> items, Player player, ProfileTarget target) {
        // Clear both contents and handlers so hidden items cannot keep old actions.
        clearItems();
        List<GUIItem> sorted = new ArrayList<>(items);
        sorted.sort(Comparator.comparingInt(GUIItem::priority));
        for (GUIItem guiEntry : sorted) {
            if (!visible(guiEntry, player, target)) continue;
            ItemStack stack = ItemManager.createGUIItem(guiEntry, player, target);
            List<Integer> slots = new ArrayList<>();
            for (Integer slotIndex : guiEntry.slots()) {
                if (slotIndex != null && slotIndex >= 0 && slotIndex < getInventory().getSize()) {
                    slots.add(slotIndex);
                }
            }
            setItems(slots, stack, event -> {
                event.setCancelled(true);
                ProfileTarget clickTarget = activeTarget;
                if (!player.isOnline() || (clickTarget.isOnline() && (clickTarget.getPlayer() == null || !clickTarget.getPlayer().isOnline())) ||
                        (!forced && !PlayerProfiles.getInstance().getInventoryManager().canView(player, clickTarget)))
                {
                    close(player);
                    return;
                }
                // Recheck immediately; permission revocation need not wait for refresh.
                if (!visible(guiEntry, player, clickTarget))
                {
                    setAllItems(items, player, clickTarget);
                    return;
                }
                ClickManager.handleInventoryClick(guiEntry, player, clickTarget, event, forced);
            });
        }
        ItemManager.fillItem(this, config);
    }

    private void checkDistance(Player player)
    {
        if (menuClosed.get() || player == null || !player.isOnline())
        {
            cancelTasks();
            return;
        }
        Player onlineTarget = activeTarget.getPlayer();
        if (onlineTarget == null || !onlineTarget.isOnline())
        {
            close(player);
            return;
        }
        if (Utils.isOwnedByCurrentRegion(onlineTarget))
        {
            Location viewerLocation = player.getLocation();
            Location targetLocation = onlineTarget.getLocation();
            if (isTooFar(viewerLocation, targetLocation))
            {
                close(player);
                player.sendMessage(Utils.color(ConfigValue.DISTANCE_TOO_FAR
                        .replace("{prefix}", ConfigValue.PREFIX).replace("{player}", targetName)));
            }
            return;
        }
        Utils.runOnEntityThread(onlineTarget, () ->
        {
            if (!onlineTarget.isOnline())
            {
                Utils.runOnEntityThread(player, () -> close(player));
                return;
            }
            Location targetLocation = onlineTarget.getLocation().clone();
            Utils.runOnEntityThread(player, () ->
            {
                if (menuClosed.get() || !player.isOnline())
                {
                    return;
                }
                Location viewerLocation = player.getLocation();
                if (isTooFar(viewerLocation, targetLocation))
                {
                    close(player);
                    player.sendMessage(Utils.color(ConfigValue.DISTANCE_TOO_FAR
                            .replace("{prefix}", ConfigValue.PREFIX).replace("{player}", targetName)));
                }
            });
        }, () -> Utils.runOnEntityThread(player, () -> close(player)));
    }

    private boolean isTooFar(Location viewerLocation, Location targetLocation)
    {
        if (viewerLocation == null || targetLocation == null || viewerLocation.getWorld() == null || targetLocation.getWorld() == null)
        {
            return true;
        }
        return !viewerLocation.getWorld().equals(targetLocation.getWorld())
                || viewerLocation.distance(targetLocation) > ConfigValue.MAXIMUM_DISTANCE;
    }
}
