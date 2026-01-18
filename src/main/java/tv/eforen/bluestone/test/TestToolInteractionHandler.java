package tv.eforen.bluestone.test;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.inventory.ItemStack;

import java.util.logging.Level;

/**
 * Handles interactions with the Test_Tool_Wand.
 * When the player right-clicks the wand, it advances to the next test step.
 */
public class TestToolInteractionHandler {
    
    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final String TEST_WAND_ID = "Test_Tool_Wand";
    
    /**
     * Handle item interaction (right-click).
     * Returns true if the interaction was handled.
     */
    public static boolean handleInteraction(Player player, ItemStack itemStack) {
        if (itemStack == null) {
            LOGGER.atInfo().log("TestToolInteractionHandler: itemStack is null");
            return false;
        }
        
        String itemId = itemStack.getItemId();
        if (!TEST_WAND_ID.equals(itemId)) {
            LOGGER.atInfo().log("TestToolInteractionHandler: item is not Test_Tool_Wand, got: " + itemId);
            return false;
        }
        
        LOGGER.atInfo().log("TestToolInteractionHandler: Player " + player.getUuid() + " right-clicked Test_Tool_Wand");
        
        // Check if player has an active test
        TestStateTracker tracker = TestStateTracker.getInstance();
        if (!tracker.hasActiveTest(player)) {
            String message = "No active test session. Run /bluestonetest to start.";
            player.sendMessage(Message.raw(message));
            LOGGER.atInfo().log("TestToolInteractionHandler: " + message);
            return true; // Consume the interaction
        }
        
        // Get test state and execute next step
        TestStateTracker.TestState state = tracker.getOrCreateState(player);
        StepByStepTestRunner runner = new StepByStepTestRunner();
        
        LOGGER.atInfo().log("TestToolInteractionHandler: Executing step " + (state.getCurrentStepIndex() + 1) + " of test " + (state.getCurrentTestIndex() + 1));
        StepByStepTestRunner.StepExecutionResult result = runner.executeNextStep(player, state);
        
        // Send feedback to player and log
        if (result.hasMoreSteps()) {
            String stepMessage = "✓ " + result.getStepName() + ": " + result.getMessage();
            player.sendMessage(Message.raw(stepMessage));
            LOGGER.atInfo().log("TestToolInteractionHandler: " + stepMessage);
            
            String nextStep = runner.getCurrentStepDescription(state);
            String nextMessage = "Next: " + nextStep;
            player.sendMessage(Message.raw(nextMessage));
            LOGGER.atInfo().log("TestToolInteractionHandler: " + nextMessage);
        } else {
            String completeMessage = "✓ " + result.getMessage();
            player.sendMessage(Message.raw(completeMessage));
            LOGGER.atInfo().log("TestToolInteractionHandler: " + completeMessage);
            
            String allCompleteMessage = "All integration tests complete!";
            player.sendMessage(Message.raw(allCompleteMessage));
            LOGGER.atInfo().log("TestToolInteractionHandler: " + allCompleteMessage);
            tracker.removeState(player);
        }
        
        return true; // Consume the interaction
    }
}

