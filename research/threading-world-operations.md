# Threading and World Operations in Hytale

## Overview

Hytale uses a multi-threaded architecture where world-modifying operations must be executed on specific threads. Attempting to modify the world or entity stores from the wrong thread will result in errors like "Store is currently processing!".

## The Problem

When calling world-modifying operations (block breaking, block placement, entity manipulation, etc.) from code that's not already on the world thread, you'll encounter threading errors. Common scenarios include:

- Calling from interaction handlers
- Calling from command handlers
- Calling from event listeners
- Calling from async operations

## Solution: Using world.execute()

The **critical** way to execute world-modifying operations on the correct thread is to use `world.execute()`. This ensures the code runs on the world thread, which is essential for all world and entity store operations.

### Method

```java
import com.hypixel.hytale.server.core.universe.world.World;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

// Create a CompletableFuture to wait for the result
CompletableFuture<YourResultType> future = new CompletableFuture<>();

// Execute on the world thread - this is critical for correct thread execution
world.execute(() -> {
    try {
        // Your world-modifying operations here
        // e.g., BlockHarvestUtils.performBlockDamage(...)
        // e.g., Player.setGameMode(...)
        // e.g., world.placeBlock(...)
        
        // Complete the future with the result
        future.complete(yourResult);
    } catch (Exception e) {
        // Handle errors
        future.completeExceptionally(e);
    }
});

// ⚠️ IMPORTANT: Never block on futures using .get() or .join()
// Instead, use async callbacks (.thenApply, .thenAccept, etc.)

// Use async callback to handle result when complete (non-blocking)
future.thenApply(result -> {
    // Handle the result asynchronously
    // Store in state, send message to player, etc.
    return result;
}).exceptionally(throwable -> {
    // Handle errors
    return null;
});

// Return immediately - result will be handled asynchronously
// Store future in state if you need to check completion later
```

### Why world.execute()?

Using `world.execute()` is **critical** because:

1. It ensures the code runs on the **world thread** - the correct thread for all world operations
2. It properly queues the task for execution
3. It maintains thread safety for world and entity store operations
4. It's the recommended method for executing world-modifying code from other threads

### Example: Breaking a Block

```java
CompletableFuture<TestStep.StepResult> future = new CompletableFuture<>();

world.execute(() -> {
    try {
        // Change game mode
        Player.setGameMode(playerRef, GameMode.Adventure, entityStoreAccessor);
        
        // Break the block
        boolean brokeBlock = BlockHarvestUtils.performBlockDamage(
            player, playerRef, blockPos, pickaxeItem, tool,
            null, false, 1.0f, 0,
            chunkReference, entityStoreAccessor, chunkStoreAccessor
        );
        
        // Restore game mode
        Player.setGameMode(playerRef, originalGameMode, entityStoreAccessor);
        
        // Complete the future
        future.complete(TestStep.StepResult.success("Block broken", true));
    } catch (Exception e) {
        future.complete(TestStep.StepResult.fail("Exception: " + e.getMessage()));
    }
});

// Use async callback instead of blocking
future.thenApply(result -> {
    // Store result in state for retrieval
    state.getTestData().put("operationResult", result);
    return result;
}).exceptionally(throwable -> {
    TestStep.StepResult errorResult = TestStep.StepResult.fail("Exception: " + throwable.getMessage());
    state.getTestData().put("operationResult", errorResult);
    return errorResult;
});

// Return immediately - check state on next call for result
return TestStep.StepResult.success("Operation scheduled", false);
```

## Alternative Methods (Not Recommended)

### ❌ HytaleServer.SCHEDULED_EXECUTOR.schedule()

```java
HytaleServer.SCHEDULED_EXECUTOR.schedule(() -> {
    // This doesn't ensure world thread execution
}, 1, TimeUnit.NANOSECONDS);
```

**Problems:**
- Doesn't guarantee execution on the world thread
- May execute on a different thread
- Not the correct method for world operations

### ❌ CompletableFuture.supplyAsync(..., world)

```java
CompletableFuture.supplyAsync(() -> {
    // ...
}, world);
```

**Problems:**
- Can cause timeouts if the world thread is busy
- Less reliable scheduling
- May not execute in a timely manner

## Key Points

1. **Always use `world.execute()`** for world-modifying operations when not already on the world thread
2. **This is critical** - it ensures execution on the correct thread
3. **Use CompletableFuture** to handle results asynchronously
4. **⚠️ NEVER block on futures** - Use `.thenApply()`, `.thenAccept()`, or `.exceptionally()` instead of `.get()` or `.join()`
   - Blocking on futures can cause deadlocks and threading issues
   - Always use async callbacks to handle completion
5. **Store results in state** if you need to retrieve them later
6. **Handle exceptions** properly in both the execute lambda and async callbacks
7. **Return immediately** from methods that schedule async operations - check state on next call for results

## When You're Already on the World Thread

If you're already executing on the world thread (e.g., from a system tick, world update, etc.), you can call world-modifying operations directly without using `world.execute()`. However, when in doubt, use `world.execute()` to be safe.

## References

- `com.hypixel.hytale.server.core.universe.world.World.execute()`
- Example implementation: `StepByStepTestRunner.executeBreakBlockStep()`

