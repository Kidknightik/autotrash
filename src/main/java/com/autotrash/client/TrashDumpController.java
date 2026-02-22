package com.autotrash.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;

public final class TrashDumpController {
    private static final int OPEN_TIMEOUT_TICKS = 60;
    private static final int CLOSE_TIMEOUT_TICKS = 20;
    private static final int MAX_MOVES_PER_TICK = 8;
    private static final int MAX_STALLED_PASSES = 3;

    private final AutoTrashConfig config;

    private Phase phase = Phase.IDLE;
    private int openTicksLeft;
    private int closeTicksLeft;
    private int stalledPasses;
    private int movedStacks;

    public TrashDumpController(AutoTrashConfig config) {
        this.config = config;
    }

    public void start(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || phase != Phase.IDLE) {
            return;
        }

        if (config.size() == 0) {
            sendStatus(player, "message.autotrash.nofilters");
            return;
        }

        player.networkHandler.sendChatCommand("trash");

        phase = Phase.WAIT_FOR_TRASH;
        openTicksLeft = OPEN_TIMEOUT_TICKS;
        closeTicksLeft = 0;
        stalledPasses = 0;
        movedStacks = 0;

        sendStatus(player, "message.autotrash.started");
    }

    public void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || phase == Phase.IDLE) {
            return;
        }

        switch (phase) {
            case WAIT_FOR_TRASH -> tickWaitForTrash(player);
            case MOVE_ITEMS -> tickMoveItems(client, player);
            case WAIT_FOR_CLOSE -> tickWaitForClose(player);
            case IDLE -> {
                // no-op
            }
        }
    }

    private void tickWaitForTrash(ClientPlayerEntity player) {
        if (isTrashMenuOpen(player)) {
            phase = Phase.MOVE_ITEMS;
            stalledPasses = 0;
            return;
        }

        openTicksLeft--;
        if (openTicksLeft <= 0) {
            sendStatus(player, "message.autotrash.timeout");
            reset();
        }
    }

    private void tickMoveItems(MinecraftClient client, ClientPlayerEntity player) {
        if (!isTrashMenuOpen(player)) {
            finish(player);
            return;
        }

        ScreenHandler handler = player.currentScreenHandler;
        int before = countTrackedStacks(handler);

        if (before == 0) {
            player.closeHandledScreen();
            phase = Phase.WAIT_FOR_CLOSE;
            closeTicksLeft = CLOSE_TIMEOUT_TICKS;
            return;
        }

        quickMoveTrackedStacks(client, player, MAX_MOVES_PER_TICK);

        int after = countTrackedStacks(handler);
        if (after < before) {
            movedStacks += (before - after);
            stalledPasses = 0;
            return;
        }

        stalledPasses++;
        if (stalledPasses >= MAX_STALLED_PASSES) {
            player.closeHandledScreen();
            phase = Phase.WAIT_FOR_CLOSE;
            closeTicksLeft = CLOSE_TIMEOUT_TICKS;
        }
    }

    private void tickWaitForClose(ClientPlayerEntity player) {
        if (!isTrashMenuOpen(player)) {
            finish(player);
            return;
        }

        closeTicksLeft--;
        if (closeTicksLeft <= 0) {
            player.closeHandledScreen();
            finish(player);
        }
    }

    private void quickMoveTrackedStacks(MinecraftClient client, ClientPlayerEntity player, int limit) {
        if (client.interactionManager == null) {
            return;
        }

        int moved = 0;
        ScreenHandler handler = player.currentScreenHandler;

        for (Slot slot : handler.slots) {
            if (!(slot.inventory instanceof PlayerInventory) || !slot.hasStack()) {
                continue;
            }
            if (!config.isTracked(slot.getStack().getItem())) {
                continue;
            }

            client.interactionManager.clickSlot(
                    handler.syncId,
                    slot.id,
                    0,
                    SlotActionType.QUICK_MOVE,
                    player
            );

            moved++;
            if (moved >= limit) {
                return;
            }
        }
    }

    private int countTrackedStacks(ScreenHandler handler) {
        int count = 0;
        for (Slot slot : handler.slots) {
            if (!(slot.inventory instanceof PlayerInventory) || !slot.hasStack()) {
                continue;
            }
            if (config.isTracked(slot.getStack().getItem())) {
                count++;
            }
        }
        return count;
    }

    private boolean isTrashMenuOpen(ClientPlayerEntity player) {
        return player.currentScreenHandler != null && player.currentScreenHandler != player.playerScreenHandler;
    }

    private void finish(ClientPlayerEntity player) {
        sendStatus(player, "message.autotrash.done", movedStacks);
        reset();
    }

    private void reset() {
        phase = Phase.IDLE;
        openTicksLeft = 0;
        closeTicksLeft = 0;
        stalledPasses = 0;
        movedStacks = 0;
    }

    private void sendStatus(ClientPlayerEntity player, String key, Object... args) {
        player.sendMessage(Text.translatable(key, args), true);
    }

    private enum Phase {
        IDLE,
        WAIT_FOR_TRASH,
        MOVE_ITEMS,
        WAIT_FOR_CLOSE
    }
}
