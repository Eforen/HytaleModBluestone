# Bluestone Testing Strategy

## Overview

Bluestone uses a two-tier testing approach:

1. **Unit Tests (JUnit)** - Run externally in a vacuum, testing pure logic
2. **Integration Tests (In-Game)** - Run via `/bluestonetest` command, testing world interactions

## Unit Tests (JUnit - External)

### Location
- Tests: `src/test/java/tv/eforen/bluestone/`
- Run with: `./gradlew test`

### What to Test
These tests run **outside** the Hytale server environment and test pure Java logic:

- ✅ **Logic Operators** (`LogicOperatorTest.java`)
  - AND, OR, NOT, NAND, XOR, NOR truth tables
  - Pure function testing, no game dependencies

- ✅ **Data Structures**
  - Component classes (when created)
  - Network state models
  - Signal propagation algorithms
  - Resistance/sag calculations

- ✅ **Utility Functions**
  - String parsing
  - Math calculations
  - Data transformations

### Running Unit Tests

```bash
# Run all unit tests
./gradlew test

# Run specific test class
./gradlew test --tests LogicOperatorTest

# Run with verbose output
./gradlew test --info
```

### Example Unit Test

```java
@Test
void testAND() {
    assertEquals(0, LogicOperator.AND.apply(0, 0), "0 AND 0 = 0");
    assertEquals(1, LogicOperator.AND.apply(1, 1), "1 AND 1 = 1");
}
```

## Integration Tests (In-Game)

### Location
- Tests: `src/main/java/tv/eforen/bluestone/test/`
- Run with: `/bluestonetest` command in-game

### What to Test
These tests run **inside** the Hytale server and require world access:

- ✅ **Block Placement**
  - Wire placement on block faces
  - Switch/gate/buffer placement
  - Block state persistence

- ✅ **Network Building**
  - ECS network creation from blocks
  - Node connection detection
  - Segment simplification

- ✅ **Signal Propagation**
  - Signal flow through networks
  - Power level distribution
  - Logic gate processing

- ✅ **Chunk Loading**
  - Network rebuild from BlockState
  - State persistence across chunk unloads

- ✅ **Player Interactions**
  - Right-click wire placement
  - Switch toggling
  - Command execution

### Running Integration Tests

1. Start the Hytale server
2. Join the world
3. Type: `/bluestonetest`
4. Check chat for test results

### Test Structure

Integration tests are simple methods that:
1. Set up test conditions (place blocks, create networks)
2. Perform actions (toggle switches, wait for propagation)
3. Verify results (check power levels, network state)
4. Report pass/fail

Example:
```java
public TestResult testWirePlacement() {
    // Place a wire block
    // Verify it appears in the network
    // Check BlockState persistence
    return TestResult.pass("Wire placement works");
}
```

## Test Categories

### Pure Logic Tests (JUnit Only)
- Logic operators
- Math calculations
- Data structure operations
- Algorithm correctness

### World Interaction Tests (In-Game Only)
- Block placement/removal
- BlockState read/write
- Network building from blocks
- Signal propagation in world
- Chunk load/unload
- Player interactions

### Hybrid Tests
Some features may need both:
1. **JUnit test** for the algorithm/logic
2. **In-game test** for the world integration

Example: Signal propagation
- JUnit: Test the propagation algorithm with mock data
- In-game: Test actual block placement and signal flow

## Writing New Tests

### Adding a JUnit Test

1. Create test class in `src/test/java/tv/eforen/bluestone/`
2. Use `@Test` annotation
3. Use JUnit assertions
4. Run with `./gradlew test`

```java
package tv.eforen.bluestone.logic;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MyLogicTest {
    @Test
    void testMyFeature() {
        // Test pure logic
        assertEquals(expected, actual);
    }
}
```

### Adding an In-Game Test

1. Add test method to `BluestoneTestRunner` or create new test class
2. Register in the test suite
3. Return `TestResult` with pass/fail status
4. Run with `/bluestonetest` command

```java
public TestResult testMyFeature() {
    try {
        // Set up test
        // Perform action
        // Verify result
        return TestResult.pass("Feature works");
    } catch (Exception e) {
        return TestResult.fail("Feature failed: " + e.getMessage());
    }
}
```

## Test Coverage Goals

### Unit Tests (JUnit)
- ✅ All logic operators (100%)
- ⏳ All data structures (target: 80%+)
- ⏳ All utility functions (target: 80%+)
- ⏳ All algorithms (target: 90%+)

### Integration Tests (In-Game)
- ⏳ Block placement (target: all block types)
- ⏳ Network building (target: all topologies)
- ⏳ Signal propagation (target: all scenarios)
- ⏳ Persistence (target: all state types)

## Continuous Integration

Unit tests run automatically in CI:
- GitHub Actions runs `./gradlew test` on every push
- Failing tests block merges
- Test coverage reports generated

Integration tests are manual:
- Run `/bluestonetest` before releases
- Document results in release notes
- Fix failures before tagging

## Best Practices

1. **Test-Driven Development (TDD)**
   - Write tests first
   - Implement to pass tests
   - Refactor while keeping tests green

2. **Isolation**
   - Unit tests: No external dependencies
   - Integration tests: Clean up after each test

3. **Clarity**
   - Test names describe what they test
   - One assertion per test when possible
   - Clear failure messages

4. **Performance**
   - Unit tests: Fast (< 1s total)
   - Integration tests: Reasonable (< 30s total)

5. **Maintenance**
   - Update tests when features change
   - Remove obsolete tests
   - Keep test code clean

## Troubleshooting

### JUnit Tests Not Running
- Check `build.gradle` has JUnit dependency
- Verify test classes are in `src/test/java/`
- Run `./gradlew clean test`

### In-Game Tests Not Working
- Check server logs for errors
- Verify plugin is loaded
- Check command registration

### Tests Pass Locally But Fail in CI
- Check Java version compatibility
- Verify all dependencies are declared
- Check for environment-specific issues

