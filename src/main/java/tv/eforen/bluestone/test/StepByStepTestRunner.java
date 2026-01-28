package tv.eforen.bluestone.test;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.ResourceType;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.spatial.SpatialResource;
import com.hypixel.hytale.component.spatial.SpatialStructure;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.math.util.MathUtil;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3i;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.protocol.GameMode;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.interaction.BlockHarvestUtils;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.chunk.WorldChunk;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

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
            
            // Get or create a pickaxe item to use for breaking
            // Try to get pickaxe from player's inventory first
            com.hypixel.hytale.server.core.inventory.ItemStack pickaxeItem = null;
            try {
                com.hypixel.hytale.server.core.inventory.Inventory inventory = player.getInventory();
                if (inventory != null) {
                    com.hypixel.hytale.server.core.inventory.container.ItemContainer hotbar = inventory.getHotbar();
                    if (hotbar != null) {
                        // Check if player already has a pickaxe in hotbar
                        short hotbarCapacity = hotbar.getCapacity();
                        for (short slot = 0; slot < hotbarCapacity; slot++) {
                            com.hypixel.hytale.server.core.inventory.ItemStack item = hotbar.getItemStack(slot);
                            if (item != null && item.getItemId().startsWith("Tool_Pickaxe")) {
                                pickaxeItem = item;
                                LOGGER.atInfo().log("StepByStepTestRunner: Found pickaxe in player inventory");
                                break;
                            }
                        }
                    }
                }
            } catch (Exception e) {
                LOGGER.atWarning().log("StepByStepTestRunner: Could not check player inventory: " + e.getMessage());
            }
            
            // If no pickaxe found, create one
            if (pickaxeItem == null) {
                pickaxeItem = new com.hypixel.hytale.server.core.inventory.ItemStack("Tool_Pickaxe_Crude", 1);
                LOGGER.atInfo().log("StepByStepTestRunner: Created new pickaxe item for breaking");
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
            
            // Get the tool from the pickaxe item (can be done outside world thread)
            // Make final for use in lambda
            final com.hypixel.hytale.server.core.inventory.ItemStack finalPickaxeItem = pickaxeItem;
            com.hypixel.hytale.server.core.asset.type.item.config.Item pickaxeItemAsset = finalPickaxeItem.getItem();
            final com.hypixel.hytale.server.core.asset.type.item.config.ItemTool tool = (pickaxeItemAsset != null) ? pickaxeItemAsset.getTool() : null;
            
            // Check if we already have a result from a previous async operation
            TestStep.StepResult existingResult = (TestStep.StepResult) state.getTestData().get("breakBlockResult");
            if (existingResult != null) {
                // Clear the result so we can run again if needed
                state.getTestData().remove("breakBlockResult");
                LOGGER.atInfo().log("StepByStepTestRunner: Using existing async result: " + existingResult.getMessage());
                return existingResult;
            }
            
            // Check if operation is already in progress
            @SuppressWarnings("unchecked")
            CompletableFuture<TestStep.StepResult> existingFuture = (CompletableFuture<TestStep.StepResult>) state.getTestData().get("breakBlockFuture");
            if (existingFuture != null && !existingFuture.isDone()) {
                LOGGER.atInfo().log("StepByStepTestRunner: Block break operation already in progress");
                return TestStep.StepResult.success("Block break operation in progress...", false);
            }
            
            // Execute world-modifying operations on the world thread
            // Use world.execute() - this is critical as it ensures code runs on the correct thread
            // Use async callbacks (.thenApply) instead of blocking .get()
            LOGGER.atInfo().log("StepByStepTestRunner: Scheduling block break on world thread...");
            
            CompletableFuture<TestStep.StepResult> future = new CompletableFuture<>();
            state.getTestData().put("breakBlockFuture", future);
            
            world.execute(() -> {
                try {
                    LOGGER.atInfo().log("StepByStepTestRunner: World thread lambda started");
                    // Change player to Adventure mode before breaking (like survival mode for block breaking)
                    Ref<EntityStore> playerRef = player.getReference();
                    GameMode originalGameMode = player.getGameMode();
                    LOGGER.atInfo().log("StepByStepTestRunner: Original game mode: " + originalGameMode);
                    Player.setGameMode(playerRef, GameMode.Adventure, entityStoreAccessor);
                    LOGGER.atInfo().log("StepByStepTestRunner: Changed player game mode to Adventure (was " + originalGameMode + ")");
                    
                    // Store original game mode to restore later
                    state.getTestData().put("originalGameMode", originalGameMode);
                    
                    // Break the block using performBlockDamage (same flow as when player breaks block with tool)
                    // This goes through the proper damage/health system and extracts drop info correctly
                    Vector3i blockPos = new Vector3i(testX, testY, testZ);
                    LOGGER.atInfo().log("StepByStepTestRunner: Breaking block at (" + testX + ", " + testY + ", " + testZ + ") with pickaxe using performBlockDamage");
                    
                    // Use performBlockDamage - this is what actually happens when a player breaks a block
                    // It handles tool matching, damage calculation, block health, and drop extraction
                    boolean brokeBlock = BlockHarvestUtils.performBlockDamage(
                        player,  // LivingEntity
                        playerRef,  // Ref<EntityStore>
                        blockPos,  // targetBlockPos
                        finalPickaxeItem,  // itemStack
                        tool,  // tool
                        null,  // toolId (null = don't match specific tool)
                        false,  // matchTool (false = break regardless of tool match)
                        1.0f,  // damageScale (1.0 = full damage)
                        0,  // setBlockSettings
                        chunkReference,  // chunkReference
                        entityStoreAccessor,  // entityStore
                        chunkStoreAccessor  // chunkStore
                    );
                    
                    if (!brokeBlock) {
                        LOGGER.atWarning().log("StepByStepTestRunner: performBlockDamage returned false (block may not have been broken)");
                        // Continue anyway - maybe it still broke but returned false for some reason
                    }
                    
                    // Wait a bit for items to spawn
                    try {
                        Thread.sleep(500); // Wait 500ms for items to spawn
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    
                    // Verify the block was actually broken
                    WorldChunk chunk = world.getNonTickingChunk(ChunkUtil.indexChunkFromBlock(testX, testZ));
                    if (chunk != null) {
                        BlockType blockAfterBreak = chunk.getBlockType(new Vector3i(testX, testY, testZ));
                        if (blockAfterBreak != null && blockAfterBreak.getId().equals("Ore_Bluestone_Stone")) {
                            LOGGER.atWarning().log("StepByStepTestRunner: Block was not broken (still exists)");
                            // Restore game mode before returning
                            GameMode savedGameMode = (GameMode) state.getTestData().get("originalGameMode");
                            if (savedGameMode != null) {
                                Player.setGameMode(playerRef, savedGameMode, entityStoreAccessor);
                                LOGGER.atInfo().log("StepByStepTestRunner: Restored player game mode to " + savedGameMode);
                            }
                            future.complete(TestStep.StepResult.fail("Block was not broken"));
                            return;
                        }
                    }
                    
                    // Restore original game mode
                    GameMode savedGameMode = (GameMode) state.getTestData().get("originalGameMode");
                    if (savedGameMode != null) {
                        Player.setGameMode(playerRef, savedGameMode, entityStoreAccessor);
                        LOGGER.atInfo().log("StepByStepTestRunner: Restored player game mode to " + savedGameMode);
                    }
                    
                    LOGGER.atInfo().log("StepByStepTestRunner: Block broken successfully with pickaxe");
                    future.complete(TestStep.StepResult.success("Block broken with pickaxe", true));
                } catch (Exception e) {
                    LOGGER.atWarning().log("StepByStepTestRunner: Exception in Break Block step (world thread): " + e.getMessage());
                    e.printStackTrace();
                    future.complete(TestStep.StepResult.fail("Exception: " + e.getMessage()));
                }
            });
            
            // Use async callback to handle result when complete (non-blocking)
            future.thenApply(result -> {
                LOGGER.atInfo().log("StepByStepTestRunner: World thread completed asynchronously, result: " + result.getMessage());
                // Store result in state for retrieval on next call
                state.getTestData().put("breakBlockResult", result);
                // Clean up future reference
                state.getTestData().remove("breakBlockFuture");
                return result;
            }).exceptionally(throwable -> {
                LOGGER.atWarning().log("StepByStepTestRunner: Exception in async callback: " + throwable.getMessage());
                TestStep.StepResult errorResult = TestStep.StepResult.fail("Exception: " + throwable.getMessage());
                state.getTestData().put("breakBlockResult", errorResult);
                state.getTestData().remove("breakBlockFuture");
                return errorResult;
            });
            
            // Return immediately - result will be available in state when complete
            // Caller should check again on next interaction to get the result
            return TestStep.StepResult.success("Block break operation scheduled, right-click again to check result", false);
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
            World world = (World) state.getTestData().get("world");
            
            if (testX == null || testY == null || testZ == null || entityStore == null || world == null) {
                LOGGER.atWarning().log("StepByStepTestRunner: Missing test data from previous step");
                return TestStep.StepResult.fail("Missing test data from previous step");
            }
            
            // Check if we already have a result from a previous async operation
            TestStep.StepResult existingResult = (TestStep.StepResult) state.getTestData().get("checkDropsResult");
            if (existingResult != null) {
                // Clear the result so we can run again if needed
                state.getTestData().remove("checkDropsResult");
                LOGGER.atInfo().log("StepByStepTestRunner: Using existing async result: " + existingResult.getMessage());
                return existingResult;
            }
            
            // Check if operation is already in progress
            @SuppressWarnings("unchecked")
            CompletableFuture<TestStep.StepResult> existingFuture = (CompletableFuture<TestStep.StepResult>) state.getTestData().get("checkDropsFuture");
            if (existingFuture != null && !existingFuture.isDone()) {
                LOGGER.atInfo().log("StepByStepTestRunner: Check drops operation already in progress");
                return TestStep.StepResult.success("Check drops operation in progress...", false);
            }
            
            // Execute entity search on the world thread using async callbacks
            LOGGER.atInfo().log("StepByStepTestRunner: Scheduling entity search on world thread...");
            
            CompletableFuture<TestStep.StepResult> future = new CompletableFuture<>();
            state.getTestData().put("checkDropsFuture", future);
            
            // Make final for use in lambda
            final int finalTestX = testX;
            final int finalTestY = testY;
            final int finalTestZ = testZ;
            final Store<EntityStore> finalEntityStore = entityStore;
            
            world.execute(() -> {
                try {
                    LOGGER.atInfo().log("StepByStepTestRunner: World thread lambda started for entity search");
                    
                    // Wait a bit more for items to fully spawn and settle
                    try {
                        Thread.sleep(1000); // Wait 1 second for items to spawn
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    
                    // Use ECS query-based approach to find item entities
                    Vector3d searchCentre = new Vector3d(finalTestX + 0.5, finalTestY, finalTestZ + 0.5);
                    double searchRadius = 3.0;
                    List<Ref<EntityStore>> nearbyItemEntities = findDroppedItemEntities(finalEntityStore, searchCentre, searchRadius);
                    
                    LOGGER.atInfo().log("StepByStepTestRunner: Found " + nearbyItemEntities.size() + " item entities within " + searchRadius + " blocks");
                    
                    boolean foundOreBluestone = false;
                    boolean foundRockStoneCobble = false;
                    int itemEntityCount = 0;
                    List<String> foundItemIds = new ArrayList<>();
                    
                    ComponentAccessor<EntityStore> entityAccessor = finalEntityStore;
                    for (Ref<EntityStore> entityRef : nearbyItemEntities) {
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
                    
                    // Log all found entities for debugging
                    if (nearbyItemEntities.size() > 0 && itemEntityCount == 0) {
                        LOGGER.atWarning().log("StepByStepTestRunner: Found " + nearbyItemEntities.size() + " item entities but none matched expected items");
                    }
                    
                    // Restore original block
                    BlockType originalBlock = (BlockType) state.getTestData().get("originalBlock");
                    if (originalBlock != null) {
                        WorldChunk chunk = world.getNonTickingChunk(ChunkUtil.indexChunkFromBlock(finalTestX, finalTestZ));
                        if (chunk != null) {
                            chunk.setBlock(finalTestX, finalTestY, finalTestZ, originalBlock);
                            LOGGER.atInfo().log("StepByStepTestRunner: Restored original block");
                        }
                    }
                    
                    TestStep.StepResult result;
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
                        result = TestStep.StepResult.fail(failMsg);
                    } else {
                        String successMsg = "Drops verified (Ore_Bluestone and Rock_Stone_Cobble found)";
                        LOGGER.atInfo().log("StepByStepTestRunner: " + successMsg);
                        result = TestStep.StepResult.success(successMsg, true);
                    }
                    
                    future.complete(result);
                } catch (Exception e) {
                    LOGGER.atWarning().log("StepByStepTestRunner: Exception in Check Drops step (world thread): " + e.getMessage());
                    e.printStackTrace();
                    future.complete(TestStep.StepResult.fail("Exception: " + e.getMessage()));
                }
            });
            
            // Use async callback to handle result when complete (non-blocking)
            future.thenApply(result -> {
                LOGGER.atInfo().log("StepByStepTestRunner: Entity search completed asynchronously, result: " + result.getMessage());
                // Store result in state for retrieval on next call
                state.getTestData().put("checkDropsResult", result);
                // Clean up future reference
                state.getTestData().remove("checkDropsFuture");
                return result;
            }).exceptionally(throwable -> {
                LOGGER.atWarning().log("StepByStepTestRunner: Exception in async callback: " + throwable.getMessage());
                TestStep.StepResult errorResult = TestStep.StepResult.fail("Exception: " + throwable.getMessage());
                state.getTestData().put("checkDropsResult", errorResult);
                state.getTestData().remove("checkDropsFuture");
                return errorResult;
            });
            
            // Return immediately - result will be available in state when complete
            return TestStep.StepResult.success("Entity search scheduled, right-click again to check result", false);
        } catch (Exception e) {
            LOGGER.atWarning().log("StepByStepTestRunner: Exception in Check Drops step: " + e.getMessage());
            e.printStackTrace();
            return TestStep.StepResult.fail("Exception: " + e.getMessage());
        }
    }
    
    /**
     * Finds dropped-item entities within {@code radius} of {@code centre} using SpatialResource.
     * This uses the same approach as ItemMagnet reference mod.
     */
    private List<Ref<EntityStore>> findDroppedItemEntities(
            Store<EntityStore> store,
            Vector3d centre,
            double radius
    ) {
        List<Ref<EntityStore>> nearby = new ArrayList<>();
        
        // Use SpatialResource to find nearby item entities, same as ItemMagnet does
        // Get the spatial resource for item entities from EntityModule
        com.hypixel.hytale.server.core.modules.entity.EntityModule entityModule = 
            com.hypixel.hytale.server.core.modules.entity.EntityModule.get();
        ResourceType<EntityStore, SpatialResource<Ref<EntityStore>, EntityStore>> itemSpatialResourceType = 
            entityModule.getItemSpatialResourceType();
        
        if (itemSpatialResourceType == null) {
            LOGGER.atWarning().log("StepByStepTestRunner: Could not get item spatial resource type, falling back to getAllEntitiesInSphere");
            return findDroppedItemEntitiesFallback(store, centre, radius);
        }
        
        SpatialResource<Ref<EntityStore>, EntityStore> itemSpatialResource = 
            store.getResource(itemSpatialResourceType);
        
        if (itemSpatialResource == null) {
            LOGGER.atWarning().log("StepByStepTestRunner: Could not get item spatial resource, falling back to getAllEntitiesInSphere");
            return findDroppedItemEntitiesFallback(store, centre, radius);
        }
        
        // Use collect() method like ItemMagnet does - this directly populates the list
        itemSpatialResource.getSpatialStructure().collect(centre, radius, nearby);
        
        // Filter to ensure they have ItemComponent (should already be filtered by spatial structure, but double-check)
        ComponentAccessor<EntityStore> accessor = store;
        ComponentType<EntityStore, com.hypixel.hytale.server.core.modules.entity.item.ItemComponent> itemComponentType = 
            com.hypixel.hytale.server.core.modules.entity.item.ItemComponent.getComponentType();
        
        List<Ref<EntityStore>> out = new ArrayList<>();
        for (Ref<EntityStore> ref : nearby) {
            if (ref == null || !ref.isValid()) {
                continue;
            }
            
            // Verify it has ItemComponent
            com.hypixel.hytale.server.core.modules.entity.item.ItemComponent item = 
                accessor.getComponent(ref, itemComponentType);
            if (item == null) {
                continue;
            }
            
            out.add(ref);
        }
        
        return out;
    }
    
    /**
     * Fallback method using getAllEntitiesInSphere if SpatialResource is not available.
     */
    private List<Ref<EntityStore>> findDroppedItemEntitiesFallback(
            Store<EntityStore> store,
            Vector3d centre,
            double radius
    ) {
        ComponentType<EntityStore, TransformComponent> transformType = TransformComponent.getComponentType();
        ComponentType<EntityStore, com.hypixel.hytale.server.core.modules.entity.item.ItemComponent> itemComponentType = 
            com.hypixel.hytale.server.core.modules.entity.item.ItemComponent.getComponentType();
        
        double r2 = radius * radius;
        List<Ref<EntityStore>> out = new ArrayList<>();
        
        ComponentAccessor<EntityStore> accessor = store;
        List<Ref<EntityStore>> allNearby = com.hypixel.hytale.server.core.util.TargetUtil.getAllEntitiesInSphere(
            centre, radius * 2.0, accessor);
        
        for (Ref<EntityStore> ref : allNearby) {
            if (ref == null || !ref.isValid()) {
                continue;
            }
            
            com.hypixel.hytale.server.core.modules.entity.item.ItemComponent item = 
                accessor.getComponent(ref, itemComponentType);
            if (item == null) {
                continue;
            }
            
            TransformComponent tx = accessor.getComponent(ref, transformType);
            if (tx == null) {
                continue;
            }
            
            Vector3d pos = tx.getPosition();
            if (pos == null) {
                continue;
            }
            
            double dx = pos.getX() - centre.getX();
            double dy = pos.getY() - centre.getY();
            double dz = pos.getZ() - centre.getZ();
            double distanceSquared = dx * dx + dy * dy + dz * dz;
            
            if (distanceSquared <= r2) {
                out.add(ref);
            }
        }
        
        return out;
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

