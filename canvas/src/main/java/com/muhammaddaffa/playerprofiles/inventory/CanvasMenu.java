package com.muhammaddaffa.playerprofiles.inventory;

import com.muhammaddaffa.playerprofiles.utils.Utils;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public class CanvasMenu implements InventoryHolder {

    private final Inventory inventory;
    private final Map<Integer, Consumer<InventoryClickEvent>> clickHandlers = new ConcurrentHashMap<>();
    private final List<ScheduledTask> scheduledTasks = new ArrayList<>();
    private final AtomicBoolean closed = new AtomicBoolean(false);
    private @Nullable Runnable closeHandler;

    public CanvasMenu(int size, Component title) {
        this.inventory = Bukkit.createInventory(this, size, title);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    public void setItem(int slot, @Nullable ItemStack itemStack) {
        setItem(slot, itemStack, null);
    }

    public void setItem(int slot, @Nullable ItemStack itemStack, @Nullable Consumer<InventoryClickEvent> handler) {
        if (slot < 0 || slot >= inventory.getSize()) {
            return;
        }
        inventory.setItem(slot, itemStack);
        if (handler != null) {
            clickHandlers.put(slot, handler);
        } else {
            clickHandlers.remove(slot);
        }
    }

    public void setItems(List<Integer> slots, @Nullable ItemStack itemStack, @Nullable Consumer<InventoryClickEvent> handler) {
        if (slots == null) {
            return;
        }
        for (Integer slot : slots) {
            if (slot != null) {
                setItem(slot, itemStack, handler);
            }
        }
    }

    public void clearItems() {
        inventory.clear();
        clickHandlers.clear();
    }

    public void trackTask(@Nullable ScheduledTask task) {
        if (task != null) {
            scheduledTasks.add(task);
        }
    }

    public void setCloseHandler(@Nullable Runnable closeHandler) {
        this.closeHandler = closeHandler;
    }

    public boolean isMenuClosed() {
        return closed.get();
    }

    public void cancelTasks()
    {
        closed.set(true);
        for (ScheduledTask task : scheduledTasks)
        {
            if (task != null)
            {
                task.cancel();
            }
        }
        scheduledTasks.clear();
    }

    public void open(Player viewer)
    {
        if (viewer == null || !viewer.isOnline())
        {
            return;
        }
        Utils.runOnEntityThread(viewer, () ->
        {
            if (viewer.isOnline())
            {
                viewer.openInventory(inventory);
            }
        });
    }

    void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(inventory)) {
            return;
        }
        Consumer<InventoryClickEvent> handler = clickHandlers.get(event.getSlot());
        if (handler != null) {
            handler.accept(event);
        }
    }

    void handleClose() {
        cancelTasks();
        if (closeHandler != null) {
            closeHandler.run();
        }
    }

    public static class MenuListener implements Listener {

        @EventHandler(ignoreCancelled = false)
        public void onInventoryClick(InventoryClickEvent event) {
            if (event.getView().getTopInventory().getHolder() instanceof CanvasMenu menu) {
                menu.handleClick(event);
            }
        }

        @EventHandler(ignoreCancelled = false)
        public void onInventoryDrag(InventoryDragEvent event) {
            if (event.getView().getTopInventory().getHolder() instanceof CanvasMenu) {
                int topSize = event.getView().getTopInventory().getSize();
                for (int rawSlot : event.getRawSlots()) {
                    if (rawSlot < topSize) {
                        event.setCancelled(true);
                        return;
                    }
                }
            }
        }

        @EventHandler
        public void onInventoryClose(InventoryCloseEvent event) {
            if (event.getView().getTopInventory().getHolder() instanceof CanvasMenu menu) {
                menu.handleClose();
            }
        }
    }
}
