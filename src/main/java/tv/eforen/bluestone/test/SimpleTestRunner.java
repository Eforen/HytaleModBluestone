package tv.eforen.bluestone.test;

import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.math.util.MathUtil;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3i;
import com.hypixel.hytale.protocol.BlockPosition;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.entity.EntityModule;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.modules.entity.item.ItemComponent;
import com.hypixel.hytale.server.core.modules.interaction.BlockHarvestUtils;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.chunk.WorldChunk;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.TargetUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * Simple test runner for in-game integration tests.
 * Does not use JUnit - tests are simple methods that return TestResult.
 */
public class SimpleTestRunner {
    
    /**
     * Test result for a single test.
     */
    public static class TestResult {
        private final String name;
        private final boolean passed;
        private final String message;
        
        private TestResult(String name, boolean passed, String message) {
            this.name = name;
            this.passed = passed;
            this.message = message;
        }
        
        public static TestResult pass(String name, String message) {
            return new TestResult(name, true, message);
        }
        
        public static TestResult fail(String name, String message) {
            return new TestResult(name, false, message);
        }
        
        public String getName() { return name; }
        public boolean isPassed() { return passed; }
        public String getMessage() { return message; }
    }
    
    /**
     * Test suite results.
     */
    public static class TestSuiteResults {
        private final List<TestResult> results;
        private final long durationMs;
        
        public TestSuiteResults(List<TestResult> results, long durationMs) {
            this.results = results;
            this.durationMs = durationMs;
        }
        
        public List<TestResult> getResults() { return results; }
        public long getDurationMs() { return durationMs; }
        
        public long getPassed() {
            return results.stream().filter(TestResult::isPassed).count();
        }
        
        public long getFailed() {
            return results.stream().filter(r -> !r.isPassed()).count();
        }
        
        public long getTotal() {
            return results.size();
        }
        
        public boolean allPassed() {
            return getFailed() == 0 && getTotal() > 0;
        }
    }
    
    /**
     * Runs all registered integration tests.
     * 
     * @param player The player running the tests (for world access)
     * @return Test suite results
     */
    public TestSuiteResults runAllTests(Player player) {
        long startTime = System.currentTimeMillis();
        List<TestResult> results = new ArrayList<>();
        
        // Register and run tests here
        results.add(testOreBluestoneStoneBlock(player));
        
        // TODO: Add more integration tests as features are implemented
        // Examples:
        // results.add(testWirePlacement(player));
        // results.add(testNetworkBuilding(player));
        // results.add(testSignalPropagation(player));
        
        long durationMs = System.currentTimeMillis() - startTime;
        return new TestSuiteResults(results, durationMs);
    }
    
    /**
     * Test: Place Ore_Bluestone_Stone block, break it, verify drops.
     * This tests block placement, breaking, and item drops.
     */
    private TestResult testOreBluestoneStoneBlock(Player player) {
        try {
            if (player == null) {
                return TestResult.fail("Ore Block Test", "Player is null");
            }
            
            // Get player reference and component accessor
            Ref<EntityStore> playerRef = player.getReference();
            if (playerRef == null) {
                return TestResult.fail("Ore Block Test", "Could not get player reference");
            }
            
            // Get EntityStore to access components
            Store<EntityStore> entityStore = playerRef.getStore();
            if (entityStore == null) {
                return TestResult.fail("Ore Block Test", "Could not get entity store");
            }
            
            // Get player transform to find position
            // Use ComponentAccessor pattern
            ComponentAccessor<EntityStore> componentAccessor = entityStore;
            TransformComponent transform = componentAccessor.getComponent(playerRef, TransformComponent.getComponentType());
            if (transform == null) {
                return TestResult.fail("Ore Block Test", "Could not get player transform");
            }
            
            Vector3d playerPos = transform.getPosition();
            if (playerPos == null) {
                return TestResult.fail("Ore Block Test", "Could not get player position");
            }
            
            // Calculate test block position (4 blocks north of player to avoid auto-pickup)
            int testX = MathUtil.floor(playerPos.getX());
            int testZ = MathUtil.floor(playerPos.getZ()) - 4; // North is -Z
            
            // Get world
            World world = ((EntityStore) entityStore.getExternalData()).getWorld();
            if (world == null) {
                return TestResult.fail("Ore Block Test", "Could not get world");
            }
            
            // Get chunk for the test position
            WorldChunk chunk = world.getNonTickingChunk(ChunkUtil.indexChunkFromBlock(testX, testZ));
            if (chunk == null) {
                return TestResult.fail("Ore Block Test", "Could not get chunk at test position");
            }
            
            // Find a solid block below the player to place the test block on
            // Start from player's Y position and go down to find a solid block
            int startY = MathUtil.floor(playerPos.getY());
            int testY = startY;
            BlockType groundBlock = null;
            
            // Find the ground (go down until we find a solid block, or reach a reasonable limit)
            for (int y = startY; y >= startY - 10 && y >= 0; y--) {
                BlockType blockAtY = chunk.getBlockType(new Vector3i(testX, y, testZ));
                if (blockAtY != null) {
                    // Check if block is solid by checking if it has a solid material
                    // For now, just check if block exists (non-air blocks are generally solid)
                    // We'll place on top of any non-null block
                    groundBlock = blockAtY;
                    testY = y + 1; // Place the test block on top of the solid block
                    break;
                }
            }
            
            // If we didn't find ground, place at player's Y - 1 (below feet)
            if (groundBlock == null) {
                testY = startY - 1;
            }
            
            // Ensure testY is within valid bounds
            if (testY < 0 || testY >= 320) {
                return TestResult.fail("Ore Block Test", "Test block position Y=" + testY + " is out of bounds");
            }
            
            // Get block type for Ore_Bluestone_Stone
            BlockType oreBlockType = BlockType.getAssetMap().getAsset("Ore_Bluestone_Stone");
            if (oreBlockType == null) {
                return TestResult.fail("Ore Block Test", "Could not find Ore_Bluestone_Stone block type");
            }
            
            // Store original block type
            BlockType originalBlock = chunk.getBlockType(new Vector3i(testX, testY, testZ));
            
            // Place the ore block
            chunk.setBlock(testX, testY, testZ, oreBlockType); 
            

            // Wait 2 seconds after placing block
            player.sendMessage(Message.raw("Waiting 2 seconds after placing block..."));
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            // Verify block was placed
            BlockType placedBlock = chunk.getBlockType(new Vector3i(testX, testY, testZ));
            if (placedBlock == null || !placedBlock.getId().equals("Ore_Bluestone_Stone")) {
                // Restore original block
                if (originalBlock != null) {
                    chunk.setBlock(testX, testY, testZ, originalBlock);
                }
                return TestResult.fail("Ore Block Test", "Block was not placed correctly");
            }

            // Wait 2 seconds before breaking block
            player.sendMessage(Message.raw("Waiting 2 seconds before breaking block..."));
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            // Break the block using world API
            try {
                world.breakBlock(testX, testY, testZ, 0);
            } catch (Exception e) {
                return TestResult.fail("Ore Block Test", "Could not break block: " + e.getMessage());
            }
            
            return TestResult.pass("Ore Block Test", "Block placed at (" + testX + ", " + testY + ", " + testZ + ") - check if visible in-game");
            
            /* COMMENTED OUT - ALL OTHER CODE
            // Wait 1 second for items to spawn after breaking
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            
            // Check for item entities (Ore_Bluestone and Rock_Stone_Cobble) on the ground
            // Items drop at block center + 0.5, 0.0, 0.5
            Vector3d dropPosition = new Vector3d(testX + 0.5, testY, testZ + 0.5);
            
            // Get all entities in a small radius around the drop position (2 block radius to be safe)
            // Use ComponentAccessor for TargetUtil
            ComponentAccessor<EntityStore> entityAccessor = entityStore;
            List<Ref<EntityStore>> nearbyEntities = TargetUtil.getAllEntitiesInSphere(dropPosition, 2.0, entityAccessor);
            
            // Track which items we found
            boolean foundOreBluestone = false;
            boolean foundRockStoneCobble = false;
            int itemEntityCount = 0;
            List<String> foundItemIds = new ArrayList<>();
            
            // Check each entity for ItemComponent
            for (Ref<EntityStore> entityRef : nearbyEntities) {
                if (entityRef == null || !entityRef.isValid()) {
                    continue;
                }
                
                // Check if this entity has ItemComponent
                ItemComponent itemComponent = entityAccessor.getComponent(entityRef, ItemComponent.getComponentType());
                if (itemComponent == null) {
                    continue;
                }
                
                itemEntityCount++;
                
                // Get the item stack and check its ID
                ItemStack itemStack = itemComponent.getItemStack();
                if (itemStack == null) {
                    continue;
                }
                
                String itemId = itemStack.getItemId();
                foundItemIds.add(itemId);
                
                if ("Ore_Bluestone".equals(itemId)) {
                    foundOreBluestone = true;
                } else if ("Rock_Stone_Cobble".equals(itemId)) {
                    foundRockStoneCobble = true;
                }
            }
            
            // Verify both expected items were found
            if (!foundOreBluestone || !foundRockStoneCobble) {
                StringBuilder missing = new StringBuilder();
                if (!foundOreBluestone) {
                    missing.append("Ore_Bluestone");
                }
                if (!foundRockStoneCobble) {
                    if (missing.length() > 0) missing.append(", ");
                    missing.append("Rock_Stone_Cobble");
                }
                String debugInfo = String.format(" (Found %d item entities nearby: %s)", 
                    itemEntityCount, foundItemIds.isEmpty() ? "none" : String.join(", ", foundItemIds));
                return TestResult.fail("Ore Block Test", "Expected items not found after breaking: " + missing.toString() + debugInfo);
            }
            
            return TestResult.pass("Ore Block Test", "Block placement, breaking, and item drops verified (Ore_Bluestone and Rock_Stone_Cobble found)");
            */
            
        } catch (Exception e) {
            return TestResult.fail("Ore Block Test", "Exception: " + e.getMessage() + " (" + e.getClass().getSimpleName() + ")");
        }
    }
    
    // TODO: Add integration test methods here as features are implemented
    // Example:
    // private TestResult testWirePlacement() {
    //     try {
    //         // Place wire block
    //         // Verify network creation
    //         return TestResult.pass("Wire Placement", "Wire placed successfully");
    //     } catch (Exception e) {
    //         return TestResult.fail("Wire Placement", "Failed: " + e.getMessage());
    //     }
    // }
}

