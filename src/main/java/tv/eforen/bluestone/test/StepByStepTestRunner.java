package tv.eforen.bluestone.test;

import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.math.util.MathUtil;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3i;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.interaction.BlockHarvestUtils;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.chunk.WorldChunk;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.ArrayList;
import java.util.List;

/**
 * Step-by-step test runner that executes tests one step at a time.
 * Each step is triggered by the player right-clicking the Test_Tool_Wand.
 */
public class StepByStepTestRunner {
    
    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private final List<List<TestStep>> testSuites = new ArrayList<>();
    
    public StepByStepTestRunner() {
        initializeTestSuites();
    }
    
    private void initializeTestSuites() {
        // Test Suite 1: Ore Block Test
        List<TestStep> oreBlockTest = new ArrayList<>();
        oreBlockTest.add(new TestStep("Place Block", (player, state) -> {
            return executePlaceBlockStep(player, state);
        }));
        oreBlockTest.add(new TestStep("Verify Block", (player, state) -> {
            return executeVerifyBlockStep(player, state);
        }));
        oreBlockTest.add(new TestStep("Break Block", (player, state) -> {
            return executeBreakBlockStep(player, state);
        }));
        oreBlockTest.add(new TestStep("Check Drops", (player, state) -> {
            return executeCheckDropsStep(player, state);
        }));
        
        testSuites.add(oreBlockTest);
    }
    
    private TestStep.StepResult executePlaceBlockStep(Player player, TestStateTracker.TestState state) {
        try {
            LOGGER.atInfo().log("StepByStepTestRunner: Executing Place Block step");
            
            // Get player reference and component accessor
            Ref<EntityStore> playerRef = player.getReference();
            if (playerRef == null) {
                LOGGER.atWarning().log("StepByStepTestRunner: Could not get player reference");
                return TestStep.StepResult.fail("Could not get player reference");
            }
            
            Store<EntityStore> entityStore = playerRef.getStore();
            if (entityStore == null) {
                LOGGER.atWarning().log("StepByStepTestRunner: Could not get entity store");
                return TestStep.StepResult.fail("Could not get entity store");
            }
            
            ComponentAccessor<EntityStore> componentAccessor = entityStore;
            TransformComponent transform = componentAccessor.getComponent(playerRef, TransformComponent.getComponentType());
            if (transform == null) {
                LOGGER.atWarning().log("StepByStepTestRunner: Could not get player transform");
                return TestStep.StepResult.fail("Could not get player transform");
            }
            
            Vector3d playerPos = transform.getPosition();
            if (playerPos == null) {
                LOGGER.atWarning().log("StepByStepTestRunner: Could not get player position");
                return TestStep.StepResult.fail("Could not get player position");
            }
            
            // Calculate test block position (4 blocks north of player)
            int testX = MathUtil.floor(playerPos.getX());
            int testZ = MathUtil.floor(playerPos.getZ()) - 4; // North is -Z
            int startY = MathUtil.floor(playerPos.getY());
            
            LOGGER.atInfo().log("StepByStepTestRunner: Player position: (" + testX + ", " + startY + ", " + testZ + ")");
            
            // Get world
            World world = ((EntityStore) entityStore.getExternalData()).getWorld();
            if (world == null) {
                LOGGER.atWarning().log("StepByStepTestRunner: Could not get world");
                return TestStep.StepResult.fail("Could not get world");
            }
            
            // Get chunk
            WorldChunk chunk = world.getNonTickingChunk(ChunkUtil.indexChunkFromBlock(testX, testZ));
            if (chunk == null) {
                LOGGER.atWarning().log("StepByStepTestRunner: Could not get chunk at test position");
                return TestStep.StepResult.fail("Could not get chunk at test position");
            }
            
            // Find ground
            int testY = startY;
            for (int y = startY; y >= startY - 10 && y >= 0; y--) {
                BlockType blockAtY = chunk.getBlockType(new Vector3i(testX, y, testZ));
                if (blockAtY != null) {
                    testY = y + 1;
                    break;
                }
            }
            if (testY == startY) {
                testY = startY - 1;
            }
            
            if (testY < 0 || testY >= 320) {
                LOGGER.atWarning().log("StepByStepTestRunner: Test block position Y=" + testY + " is out of bounds");
                return TestStep.StepResult.fail("Test block position Y=" + testY + " is out of bounds");
            }
            
            // Get block type
            BlockType oreBlockType = BlockType.getAssetMap().getAsset("Ore_Bluestone_Stone");
            if (oreBlockType == null) {
                LOGGER.atWarning().log("StepByStepTestRunner: Could not find Ore_Bluestone_Stone block type");
                return TestStep.StepResult.fail("Could not find Ore_Bluestone_Stone block type");
            }
            
            // Store original block
            BlockType originalBlock = chunk.getBlockType(new Vector3i(testX, testY, testZ));
            
            // Place the block
            chunk.setBlock(testX, testY, testZ, oreBlockType);
            LOGGER.atInfo().log("StepByStepTestRunner: Placed Ore_Bluestone_Stone at (" + testX + ", " + testY + ", " + testZ + ")");
            
            // Store test data for next steps
            state.getTestData().put("testX", testX);
            state.getTestData().put("testY", testY);
            state.getTestData().put("testZ", testZ);
            state.getTestData().put("originalBlock", originalBlock);
            state.getTestData().put("world", world);
            state.getTestData().put("entityStore", entityStore);
            
            String successMsg = "Block placed at (" + testX + ", " + testY + ", " + testZ + ")";
            LOGGER.atInfo().log("StepByStepTestRunner: " + successMsg);
            return TestStep.StepResult.success(successMsg, true);
        } catch (Exception e) {
            LOGGER.atWarning().log("StepByStepTestRunner: Exception in Place Block step: " + e.getMessage());
            e.printStackTrace();
            return TestStep.StepResult.fail("Exception: " + e.getMessage());
        }
    }
    
    private TestStep.StepResult executeVerifyBlockStep(Player player, TestStateTracker.TestState state) {
        try {
            LOGGER.atInfo().log("StepByStepTestRunner: Executing Verify Block step");
            
            Integer testX = (Integer) state.getTestData().get("testX");
            Integer testY = (Integer) state.getTestData().get("testY");
            Integer testZ = (Integer) state.getTestData().get("testZ");
            World world = (World) state.getTestData().get("world");
            
            if (testX == null || testY == null || testZ == null || world == null) {
                LOGGER.atWarning().log("StepByStepTestRunner: Missing test data from previous step");
                return TestStep.StepResult.fail("Missing test data from previous step");
            }
            
            WorldChunk chunk = world.getNonTickingChunk(ChunkUtil.indexChunkFromBlock(testX, testZ));
            if (chunk == null) {
                LOGGER.atWarning().log("StepByStepTestRunner: Could not get chunk");
                return TestStep.StepResult.fail("Could not get chunk");
            }
            
            BlockType placedBlock = chunk.getBlockType(new Vector3i(testX, testY, testZ));
            if (placedBlock == null || !placedBlock.getId().equals("Ore_Bluestone_Stone")) {
                LOGGER.atWarning().log("StepByStepTestRunner: Block was not placed correctly. Found: " + (placedBlock != null ? placedBlock.getId() : "null"));
                BlockType originalBlock = (BlockType) state.getTestData().get("originalBlock");
                if (originalBlock != null) {
                    chunk.setBlock(testX, testY, testZ, originalBlock);
                }
                return TestStep.StepResult.fail("Block was not placed correctly");
            }
            
            String successMsg = "Block verified at (" + testX + ", " + testY + ", " + testZ + ")";
            LOGGER.atInfo().log("StepByStepTestRunner: " + successMsg);
            return TestStep.StepResult.success(successMsg, true);
        } catch (Exception e) {
            LOGGER.atWarning().log("StepByStepTestRunner: Exception in Verify Block step: " + e.getMessage());
            e.printStackTrace();
            return TestStep.StepResult.fail("Exception: " + e.getMessage());
        }
    }
    
    private TestStep.StepResult executeBreakBlockStep(Player player, TestStateTracker.TestState state) {
        try {
            LOGGER.atInfo().log("StepByStepTestRunner: Executing Break Block step");
            
            Integer testX = (Integer) state.getTestData().get("testX");
            Integer testY = (Integer) state.getTestData().get("testY");
            Integer testZ = (Integer) state.getTestData().get("testZ");
            World world = (World) state.getTestData().get("world");
            Store<EntityStore> entityStore = (Store<EntityStore>) state.getTestData().get("entityStore");
            
            if (testX == null || testY == null || testZ == null || world == null || entityStore == null) {
                LOGGER.atWarning().log("StepByStepTestRunner: Missing test data from previous step");
                return TestStep.StepResult.fail("Missing test data from previous step");
            }
            
            // Get ChunkStore reference and ComponentAccessors
            long chunkIndex = ChunkUtil.indexChunkFromBlock(testX, testZ);
            ChunkStore chunkStoreObj = world.getChunkStore();
            Store<ChunkStore> chunkStoreStore = chunkStoreObj.getStore();
            Ref<ChunkStore> chunkReference = chunkStoreObj.getChunkReference(chunkIndex);
            
            if (chunkReference == null || !chunkReference.isValid()) {
                LOGGER.atWarning().log("StepByStepTestRunner: Could not get chunk reference for breaking");
                return TestStep.StepResult.fail("Could not get chunk reference for breaking");
            }
            
            ComponentAccessor<EntityStore> entityStoreAccessor = entityStore;
            ComponentAccessor<ChunkStore> chunkStoreAccessor = chunkStoreStore;
            
            // Break the block
            Vector3i blockPos = new Vector3i(testX, testY, testZ);
            Ref<EntityStore> playerRef = player.getReference();
            LOGGER.atInfo().log("StepByStepTestRunner: Breaking block at (" + testX + ", " + testY + ", " + testZ + ")");
            BlockHarvestUtils.performBlockBreak(
                playerRef,
                null,
                blockPos,
                0,
                chunkReference,
                entityStoreAccessor,
                chunkStoreAccessor
            );
            
            LOGGER.atInfo().log("StepByStepTestRunner: Block broken successfully");
            return TestStep.StepResult.success("Block broken", true);
        } catch (Exception e) {
            LOGGER.atWarning().log("StepByStepTestRunner: Exception in Break Block step: " + e.getMessage());
            e.printStackTrace();
            return TestStep.StepResult.fail("Exception: " + e.getMessage());
        }
    }
    
    private TestStep.StepResult executeCheckDropsStep(Player player, TestStateTracker.TestState state) {
        try {
            LOGGER.atInfo().log("StepByStepTestRunner: Executing Check Drops step");
            
            Integer testX = (Integer) state.getTestData().get("testX");
            Integer testY = (Integer) state.getTestData().get("testY");
            Integer testZ = (Integer) state.getTestData().get("testZ");
            Store<EntityStore> entityStore = (Store<EntityStore>) state.getTestData().get("entityStore");
            
            if (testX == null || testY == null || testZ == null || entityStore == null) {
                LOGGER.atWarning().log("StepByStepTestRunner: Missing test data from previous step");
                return TestStep.StepResult.fail("Missing test data from previous step");
            }
            
            // Check for item entities
            Vector3d dropPosition = new Vector3d(testX + 0.5, testY, testZ + 0.5);
            ComponentAccessor<EntityStore> entityAccessor = entityStore;
            List<Ref<EntityStore>> nearbyEntities = com.hypixel.hytale.server.core.util.TargetUtil.getAllEntitiesInSphere(dropPosition, 2.0, entityAccessor);
            
            LOGGER.atInfo().log("StepByStepTestRunner: Checking for drops at (" + dropPosition.getX() + ", " + dropPosition.getY() + ", " + dropPosition.getZ() + "), found " + nearbyEntities.size() + " entities");
            
            boolean foundOreBluestone = false;
            boolean foundRockStoneCobble = false;
            int itemEntityCount = 0;
            List<String> foundItemIds = new ArrayList<>();
            
            for (Ref<EntityStore> entityRef : nearbyEntities) {
                if (entityRef == null || !entityRef.isValid()) {
                    continue;
                }
                
                com.hypixel.hytale.server.core.modules.entity.item.ItemComponent itemComponent = 
                    entityAccessor.getComponent(entityRef, com.hypixel.hytale.server.core.modules.entity.item.ItemComponent.getComponentType());
                if (itemComponent == null) {
                    continue;
                }
                
                itemEntityCount++;
                com.hypixel.hytale.server.core.inventory.ItemStack itemStack = itemComponent.getItemStack();
                if (itemStack == null) {
                    continue;
                }
                
                String itemId = itemStack.getItemId();
                foundItemIds.add(itemId);
                LOGGER.atInfo().log("StepByStepTestRunner: Found item entity: " + itemId);
                
                if ("Ore_Bluestone".equals(itemId)) {
                    foundOreBluestone = true;
                } else if ("Rock_Stone_Cobble".equals(itemId)) {
                    foundRockStoneCobble = true;
                }
            }
            
            // Restore original block
            BlockType originalBlock = (BlockType) state.getTestData().get("originalBlock");
            World world = (World) state.getTestData().get("world");
            if (originalBlock != null && world != null) {
                WorldChunk chunk = world.getNonTickingChunk(ChunkUtil.indexChunkFromBlock(testX, testZ));
                if (chunk != null) {
                    chunk.setBlock(testX, testY, testZ, originalBlock);
                    LOGGER.atInfo().log("StepByStepTestRunner: Restored original block");
                }
            }
            
            if (!foundOreBluestone || !foundRockStoneCobble) {
                StringBuilder missing = new StringBuilder();
                if (!foundOreBluestone) missing.append("Ore_Bluestone");
                if (!foundRockStoneCobble) {
                    if (missing.length() > 0) missing.append(", ");
                    missing.append("Rock_Stone_Cobble");
                }
                String debugInfo = String.format(" (Found %d item entities: %s)", 
                    itemEntityCount, foundItemIds.isEmpty() ? "none" : String.join(", ", foundItemIds));
                String failMsg = "Expected items not found: " + missing.toString() + debugInfo;
                LOGGER.atWarning().log("StepByStepTestRunner: " + failMsg);
                return TestStep.StepResult.fail(failMsg);
            }
            
            String successMsg = "Drops verified (Ore_Bluestone and Rock_Stone_Cobble found)";
            LOGGER.atInfo().log("StepByStepTestRunner: " + successMsg);
            return TestStep.StepResult.success(successMsg, true);
        } catch (Exception e) {
            LOGGER.atWarning().log("StepByStepTestRunner: Exception in Check Drops step: " + e.getMessage());
            e.printStackTrace();
            return TestStep.StepResult.fail("Exception: " + e.getMessage());
        }
    }
    
    /**
     * Execute the next step for a player's test.
     * Returns the result and whether the test is complete.
     */
    public StepExecutionResult executeNextStep(Player player, TestStateTracker.TestState state) {
        if (state.isComplete()) {
            return new StepExecutionResult(false, "All tests complete!", null);
        }
        
        if (state.getCurrentTestIndex() >= testSuites.size()) {
            state.setComplete(true);
            return new StepExecutionResult(false, "All tests complete!", null);
        }
        
        List<TestStep> currentTest = testSuites.get(state.getCurrentTestIndex());
        
        if (state.getCurrentStepIndex() >= currentTest.size()) {
            // Move to next test
            state.advanceTest();
            if (state.getCurrentTestIndex() >= testSuites.size()) {
                state.setComplete(true);
                return new StepExecutionResult(false, "All tests complete!", null);
            }
            // Start first step of next test
            currentTest = testSuites.get(state.getCurrentTestIndex());
            state.setCurrentStepIndex(0);
        }
        
        TestStep currentStep = currentTest.get(state.getCurrentStepIndex());
        TestStep.StepResult result = currentStep.execute(player, state);
        
        if (result.isSuccess() && result.shouldAdvance()) {
            state.advanceStep();
        }
        
        return new StepExecutionResult(true, result.getMessage(), currentStep.getName());
    }
    
    /**
     * Get the current step description for a player.
     */
    public String getCurrentStepDescription(TestStateTracker.TestState state) {
        if (state.isComplete() || state.getCurrentTestIndex() >= testSuites.size()) {
            return "All tests complete!";
        }
        
        List<TestStep> currentTest = testSuites.get(state.getCurrentTestIndex());
        if (state.getCurrentStepIndex() >= currentTest.size()) {
            return "Test complete, moving to next test...";
        }
        
        TestStep currentStep = currentTest.get(state.getCurrentStepIndex());
        return "Test " + (state.getCurrentTestIndex() + 1) + ", Step " + (state.getCurrentStepIndex() + 1) + ": " + currentStep.getName();
    }
    
    public static class StepExecutionResult {
        private final boolean hasMoreSteps;
        private final String message;
        private final String stepName;
        
        public StepExecutionResult(boolean hasMoreSteps, String message, String stepName) {
            this.hasMoreSteps = hasMoreSteps;
            this.message = message;
            this.stepName = stepName;
        }
        
        public boolean hasMoreSteps() { return hasMoreSteps; }
        public String getMessage() { return message; }
        public String getStepName() { return stepName; }
    }
}

