package tv.eforen.bluestone.command;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.GameMode;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import tv.eforen.bluestone.test.SimpleTestRunner;

import javax.annotation.Nonnull;
import java.lang.reflect.Method;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

/**
 * Command for running in-game integration tests.
 * These tests require world access (block placement, network building, etc.)
 * and cannot run in a vacuum like JUnit tests.
 * 
 * Can be called as /bluestonetest
 */
public class BluestoneUnittestCommand extends CommandBase {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    public BluestoneUnittestCommand() {
        super("bluestonetest", "Runs Bluestone integration tests (requires world access).");
        this.setPermissionGroup(GameMode.Adventure);
    }

    @Override
    protected void executeSync(@Nonnull CommandContext ctx) {
        // Check if player is OP
        Player player = getPlayer(ctx);
        if (player == null) {
            ctx.sendMessage(Message.raw("Error: Could not get player from command context"));
            return;
        }
        
        if (!isPlayerOp(player)) {
            ctx.sendMessage(Message.raw("This command can only be run by operators (OP)."));
            return;
        }
        
        // Get world - tests need to run on the world thread
        World world = player.getWorld();
        if (world == null) {
            ctx.sendMessage(Message.raw("Error: Player is not in a world"));
            return;
        }
        
        // Schedule test execution on the world thread
        // World implements Executor, so we can use CompletableFuture.runAsync with world as executor
        ctx.sendMessage(Message.raw("Scheduling tests on world thread..."));
        
        CompletableFuture.runAsync(() -> {
            runIntegrationTests(ctx, player);
        }, world).exceptionally(throwable -> {
            LOGGER.at(Level.SEVERE).log("Error running integration tests: " + throwable.getMessage());
            ctx.sendMessage(Message.raw("Error running tests: " + throwable.getMessage()));
            return null;
        });
    }
    
    private Player getPlayer(CommandContext ctx) {
        // Use CommandContext.senderAs() method to get Player
        try {
            if (ctx.isPlayer()) {
                return ctx.senderAs(Player.class);
            }
        } catch (Exception e) {
            // If that fails, try reflection
            try {
                Method senderAs = ctx.getClass().getMethod("senderAs", Class.class);
                return (Player) senderAs.invoke(ctx, Player.class);
            } catch (Exception e2) {
                // If we can't get player, return null
            }
        }
        return null;
    }
    
    private boolean isPlayerOp(Player player) {
        // Check if player has OP permission (typically "*" permission)
        try {
            return player.hasPermission("*");
        } catch (Exception e) {
            // If that fails, try reflection
            try {
                Method hasPermission = player.getClass().getMethod("hasPermission", String.class);
                return (Boolean) hasPermission.invoke(player, "*");
            } catch (Exception e2) {
                // If we can't check, assume not OP for safety
                return false;
            }
        }
    }
    
    private void runIntegrationTests(CommandContext ctx, Player player) {
        // Check if player already has the wand
        try {
            com.hypixel.hytale.server.core.inventory.Inventory inventory = player.getInventory();
            if (inventory != null) {
                com.hypixel.hytale.server.core.inventory.container.ItemContainer hotbar = inventory.getHotbar();
                if (hotbar != null) {
                    // Check all hotbar slots for the wand
                    boolean hasWand = false;
                    short hotbarCapacity = hotbar.getCapacity();
                    for (short slot = 0; slot < hotbarCapacity; slot++) {
                        com.hypixel.hytale.server.core.inventory.ItemStack item = hotbar.getItemStack(slot);
                        if (item != null && "Test_Tool_Wand".equals(item.getItemId())) {
                            hasWand = true;
                            break;
                        }
                    }
                    
                    // Also check main inventory if available
                    if (!hasWand) {
                        try {
                            // Try to get main inventory using reflection or direct access
                            java.lang.reflect.Method getMainInventory = inventory.getClass().getMethod("getMainInventory");
                            com.hypixel.hytale.server.core.inventory.container.ItemContainer mainInventory = 
                                (com.hypixel.hytale.server.core.inventory.container.ItemContainer) getMainInventory.invoke(inventory);
                            if (mainInventory != null) {
                                short mainCapacity = mainInventory.getCapacity();
                                for (short slot = 0; slot < mainCapacity; slot++) {
                                    com.hypixel.hytale.server.core.inventory.ItemStack item = mainInventory.getItemStack(slot);
                                    if (item != null && "Test_Tool_Wand".equals(item.getItemId())) {
                                        hasWand = true;
                                        break;
                                    }
                                }
                            }
                        } catch (Exception e) {
                            // If we can't check main inventory, just check hotbar
                        }
                    }
                    
                    if (hasWand) {
                        ctx.sendMessage(Message.raw("You already have a Test Tool Wand!"));
                        ctx.sendMessage(Message.raw("Right-click the wand to advance through test steps."));
                        
                        // Re-initialize test state if not active
                        tv.eforen.bluestone.test.TestStateTracker tracker = tv.eforen.bluestone.test.TestStateTracker.getInstance();
                        if (!tracker.hasActiveTest(player)) {
                            // Initialize test state
                            tv.eforen.bluestone.test.TestStateTracker.TestState state = tracker.getOrCreateState(player);
                            state.setCurrentTestIndex(0);
                            state.setCurrentStepIndex(0);
                            state.setComplete(false);
                            state.getTestData().clear();
                            LOGGER.atInfo().log("Re-initialized test state for player " + player.getUuid());
                            ctx.sendMessage(Message.raw("Test session re-initialized. Right-click the wand to start."));
                        }
                        
                        // Show current step
                        tv.eforen.bluestone.test.TestStateTracker.TestState state = tracker.getOrCreateState(player);
                        tv.eforen.bluestone.test.StepByStepTestRunner runner = new tv.eforen.bluestone.test.StepByStepTestRunner();
                        String stepDesc = runner.getCurrentStepDescription(state);
                        ctx.sendMessage(Message.raw("Current: " + stepDesc));
                        LOGGER.atInfo().log("Player " + player.getUuid() + " has wand, current step: " + stepDesc);
                        return;
                    }
                    
                    // Create the wand item
                    com.hypixel.hytale.server.core.inventory.ItemStack wandItem = 
                        new com.hypixel.hytale.server.core.inventory.ItemStack("Test_Tool_Wand", 1);
                    
                    // Add to player inventory
                    com.hypixel.hytale.server.core.inventory.transaction.ItemStackTransaction transaction = hotbar.addItemStack(wandItem);
                    com.hypixel.hytale.server.core.inventory.ItemStack remainder = transaction.getRemainder();
                    if (remainder == null || remainder.isEmpty()) {
                        ctx.sendMessage(Message.raw("✓ Test Tool Wand added to your inventory!"));
                        ctx.sendMessage(Message.raw("Right-click the wand to advance through test steps."));
                        
                        // Initialize test state
                        tv.eforen.bluestone.test.TestStateTracker tracker = tv.eforen.bluestone.test.TestStateTracker.getInstance();
                        tv.eforen.bluestone.test.TestStateTracker.TestState state = tracker.getOrCreateState(player);
                        state.setCurrentTestIndex(0);
                        state.setCurrentStepIndex(0);
                        state.setComplete(false);
                        
                        // Show current step
                        tv.eforen.bluestone.test.StepByStepTestRunner runner = new tv.eforen.bluestone.test.StepByStepTestRunner();
                        String stepDesc = runner.getCurrentStepDescription(state);
                        ctx.sendMessage(Message.raw("Current: " + stepDesc));
                        
                        LOGGER.atInfo().log("Player " + player.getUuid() + " started step-by-step integration tests");
                    } else {
                        ctx.sendMessage(Message.raw("Error: Could not add wand to inventory (inventory full?)"));
                    }
                } else {
                    ctx.sendMessage(Message.raw("Error: Could not access player hotbar"));
                }
            } else {
                ctx.sendMessage(Message.raw("Error: Could not access player inventory"));
            }
        } catch (Exception e) {
            LOGGER.at(Level.SEVERE).log("Error giving test wand to player: " + e.getMessage());
            ctx.sendMessage(Message.raw("Error: " + e.getMessage()));
        }
    }
}

