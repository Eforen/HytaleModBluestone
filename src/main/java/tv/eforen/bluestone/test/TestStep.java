package tv.eforen.bluestone.test;

import com.hypixel.hytale.server.core.entity.entities.Player;

/**
 * Represents a single step in a test.
 * Each step can be executed independently.
 */
public class TestStep {
    private final String name;
    private final StepExecutor executor;
    
    public TestStep(String name, StepExecutor executor) {
        this.name = name;
        this.executor = executor;
    }
    
    public String getName() {
        return name;
    }
    
    public StepResult execute(Player player, TestStateTracker.TestState state) {
        return executor.execute(player, state);
    }
    
    @FunctionalInterface
    public interface StepExecutor {
        StepResult execute(Player player, TestStateTracker.TestState state);
    }
    
    public static class StepResult {
        private final boolean success;
        private final String message;
        private final boolean shouldAdvance;
        
        public StepResult(boolean success, String message, boolean shouldAdvance) {
            this.success = success;
            this.message = message;
            this.shouldAdvance = shouldAdvance;
        }
        
        public static StepResult success(String message) {
            return new StepResult(true, message, true);
        }
        
        public static StepResult success(String message, boolean shouldAdvance) {
            return new StepResult(true, message, shouldAdvance);
        }
        
        public static StepResult fail(String message) {
            return new StepResult(false, message, false);
        }
        
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public boolean shouldAdvance() { return shouldAdvance; }
    }
}


