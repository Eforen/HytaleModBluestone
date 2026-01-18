package tv.eforen.bluestone.test;

import com.hypixel.hytale.server.core.entity.entities.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Tracks the current test state for each player.
 * Stores which test step each player is on.
 */
public class TestStateTracker {
    private static final TestStateTracker INSTANCE = new TestStateTracker();
    
    private final Map<UUID, TestState> playerStates = new HashMap<>();
    
    private TestStateTracker() {}
    
    public static TestStateTracker getInstance() {
        return INSTANCE;
    }
    
    /**
     * Get or create test state for a player.
     */
    public TestState getOrCreateState(Player player) {
        UUID playerId = player.getUuid();
        return playerStates.computeIfAbsent(playerId, k -> new TestState(player));
    }
    
    /**
     * Remove test state for a player (when tests complete or player disconnects).
     */
    public void removeState(Player player) {
        playerStates.remove(player.getUuid());
    }
    
    /**
     * Check if a player has an active test session.
     */
    public boolean hasActiveTest(Player player) {
        TestState state = playerStates.get(player.getUuid());
        return state != null && !state.isComplete();
    }
    
    /**
     * Test state for a single player.
     */
    public static class TestState {
        private final Player player;
        private int currentTestIndex = 0;
        private int currentStepIndex = 0;
        private boolean complete = false;
        
        // Test data storage (for sharing data between steps)
        private java.util.Map<String, Object> testData = new java.util.HashMap<>();
        
        public TestState(Player player) {
            this.player = player;
        }
        
        public Player getPlayer() { return player; }
        public int getCurrentTestIndex() { return currentTestIndex; }
        public int getCurrentStepIndex() { return currentStepIndex; }
        public boolean isComplete() { return complete; }
        public java.util.Map<String, Object> getTestData() { return testData; }
        
        public void setCurrentTestIndex(int index) { this.currentTestIndex = index; }
        public void setCurrentStepIndex(int index) { this.currentStepIndex = index; }
        public void setComplete(boolean complete) { this.complete = complete; }
        
        public void advanceStep() {
            currentStepIndex++;
        }
        
        public void advanceTest() {
            currentTestIndex++;
            currentStepIndex = 0;
            testData.clear(); // Clear test data when moving to next test
        }
    }
}

