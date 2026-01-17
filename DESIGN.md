# Bluestone: Charge & Current Signalling System

## Design Document

### Document Status

Draft v1.0 — Baseline for implementation and iteration, integrating Charge & Current mechanics with ECS-based network simulation.

---

## 1. Purpose

This document specifies a block-game signalling system inspired by signal networks from that other popular block game, capacity-based infrastructure systems, and broader player practice in logic, timing, automation, and instrumentation. The design is grounded in three principles:

1. **Determinism**: Identical inputs produce identical results.
2. **Legibility**: The player can *see* what is happening and why.
3. **Emergence**: Simple rules yield rich contraptions.
4. **Turing Complete**: The rules can be used to create full computational devices.

The system is deliberately *analogous* to electricity whilst remaining unapologetically game-native: it must feel intuitive without promising real circuit theory.

**Architecture**: The system uses a separate ECS (Entity Component System) model for network state, with blocks serving as visual interfaces. This separation allows efficient simulation of large networks while keeping block visuals synchronized.

---

## 2. Goals

### 2.1 Primary Goals

* Provide a **signal network** that supports:
  * Digital logic, analogue control, timing, memory, and buses
  * Large builds without folklore-level "update order" dependency
* Introduce **infrastructure constraints** that reward engineering:
  * Long runs and heavy loads require better wiring, segmentation, or active conditioning
* Preserve the core appeal of a simplistic logic systems:
  * Cleverness, compactness, and the pleasure of systems that *click*
* **Performance**: Event-driven recomputation only for affected network regions
* **Persistence**: BlockState-based storage (like furnaces) for automatic save/load

### 2.2 Secondary Goals

* Provide hooks for mechanical automation systems, without coupling the two domains too tightly.
* Ensure excellent performance via event-driven recomputation and ECS optimization.
* Support mod API for extensibility.

---

## 3. Non-Goals

* A physically accurate electrical simulation (no promise of Ohm's law correctness, nodal analysis, RC differential equations, etc.).
* Reliance on ambiguous adjacency or quasi-connectivity.
* "Bug-as-feature" behaviours dependent on undefined update order.
* Per-block state storage in ECS (wires share network nodes for efficiency).

---

## 4. Terminology

### 4.1 Quantities

* **Charge (C)**
  The *signal level* present at a point in the network.
  Range: **0–255** (configurable; 0–15 is possible but discouraged for this system).

* **Current (I)**
  The *capacity* demanded and supplied by active devices per tick.
  Not a literal ampere; it is an accounting unit for network loading.

* **Resistance (R)**
  A property of wire segments that causes **sag** (loss of Charge under load).
  Resistance depends on wire **material**, **thickness**, and **run length**.

* **Sag**
  The reduction of delivered Charge caused by Current flowing through Resistance.

### 4.2 Network Elements

* **Driver**: A block that injects Charge and supplies Current capacity into a network.
* **Load**: A block that consumes Current when active, and may require minimum Charge to function.
* **Booster**: An active signal conditioner (repeaters, buffers) that regenerates Charge, drawing Current to do so.
* **Wire**: Passive conductor carrying Charge distribution; it never "creates" signal by itself.

### 4.3 ECS Terminology

* **Network Node**: An entity in `BluestoneNetworkStore` representing a point in the network (driver, load, booster, or wire network).
* **Wire Network**: A connected group of wire blocks sharing the same node ID.
* **Segment**: A maximal run of contiguous wire between junctions/terminals/active components.
* **Terminal**: A block face designed to accept wire connections (explicit connectivity only).

---

## 5. Architecture Overview

### 5.1 ECS-Based Network Model

The Bluestone system separates network state (stored in ECS) from block visuals (stored in world):

```
┌─────────────────────────────────────────────────────────┐
│                    World Blocks                          │
│  (Visual representation, BlockState persistence)        │
│  - Switch blocks, gates, buffers, wire blocks           │
│  - Store: nodeId, powerOffset, switchState, etc.        │
└────────────────────┬────────────────────────────────────┘
                     │
                     │ Maps via BluestoneBlockMappingComponent
                     │
┌────────────────────▼────────────────────────────────────┐
│              BluestoneNetworkStore (ECS)                │
│  (Network simulation, Charge/Current/Resistance)        │
│  - BluestoneNodeComponent (Charge, Current capacity)    │
│  - BluestoneWireComponent (connections)                 │
│  - Network graph for signal propagation                 │
└─────────────────────────────────────────────────────────┘
```

**Key Benefits:**
- Efficient: One network node per wire network (not per wire block)
- Deterministic: Fixed tick order, no update-order dependencies
- Scalable: Event-driven recomputation only for changed regions
- Persistent: BlockState automatically saves/loads with chunks

### 5.2 Wire Network Sharing Model

**Wire blocks share node IDs:**
- All connected wires in a network reference the same `nodeId`
- A single `BluestoneNodeComponent` represents the entire wire network
- Each wire block stores `nodeId` + optional `powerOffset` in BlockState
- Display power = `networkNode.charge + powerOffset`

**Example:**
```
Wire Block 1: nodeId=ABC, powerOffset=0
Wire Block 2: nodeId=ABC, powerOffset=0  (same network)
Wire Block 3: nodeId=ABC, powerOffset=-2  (power loss segment)
→ All reference Network Node ABC in ECS
→ Block 3 displays: networkCharge - 2
```

---

## 6. Design Overview

The signalling system is a graph-based network solved deterministically each tick (or sub-tick phase). Unlike classic per-block signal propagation systems, *signal does not magically attenuate per block*. Instead:

* Initialally available wires are really bad so they will cause extream attenuation creating an extreamly short range of around 10 blocks but as the player advances they can make better quality wires and alloys that have better properties.
* When the player advances charge can remains strong over distance **when lightly loaded**,
* and sags meaningfully **when Current demand is substantial**,
* with **wire thickness** acting as a first-class lever to reduce resistance and raise safe current.

This yields the desired player intuition:

> "It works until I add more devices / run it too far; then I need thicker cable, segmentation, boosters, or a nearer driver."

---

## 7. Player Mental Model

Players should be able to reason in three sentences:

1. Drivers provide **Charge** and **Current capacity**.
2. Devices and boosters **draw Current**, causing **Charge sag** along resistive lines.
3. To fix weak signals: shorten runs, thicken wires, add boosters, split branches, or add local drivers.

No numeric calculations are required; numbers exist chiefly for those who enjoy optimisation and debugging.

---

## 8. Deterministic Tick Model

### 8.1 Tick Phases (Fixed Order)

1. **Sample Inputs**
   Levers, buttons, sensors, inventory readers, mechanical sensors, etc.
   - Updates driver nodes in ECS
   - Marks affected networks for recomputation

2. **Recompute Affected Networks (Event-Driven)**
   Only components in changed connected regions are re-solved.
   - Identifies networks affected by input changes
   - Triggers signal distribution for those networks only

3. **Resolve Signal Distribution (Charge & Current)**
   Drivers, loads, resistance, sag, boosters.
   - Allocates current from drivers to loads
   - Computes segment resistance and sag
   - Updates charge at all network nodes

4. **Update Timed State**
   Delays, edge detectors, counters, latches, etc. (if modelled as scheduled updates).
   - Processes delay queues in buffer nodes
   - Updates scheduled state changes

5. **Apply Outputs**
   Pistons, doors, clutches, emitters, etc.
   - Reads charge from output nodes
   - Applies deterministic contention resolution

6. **Sync Block Visuals**
   Writes updated state back to BlockState for display.
   - For wire blocks: writes `nodeId` + `powerOffset`
   - For other blocks: writes `nodeId` + `charge`
   - BlockState automatically triggers visual updates

The order is documented and never implicitly altered by block placement or chunk boundaries.

---

## 9. Connectivity Rules

### 9.1 Explicit Connections Only

* Wires connect via **terminals** (block faces designed to accept wire).
* No diagonal adjacency, no quasi-connectivity, no "powering the block next to it" as a hidden rule.
* Wire placement: Right-click block face with wire item to place wire on that face.

### 9.2 Wire Families

* **Simple Wire**
  Cheap, flexible; intended for typical control lines.
  Supports single-net distribution; merges are allowed and visible.
  - All connected simple wires share the same node ID

* **Shielded Wire**
  Only connects when explicitly joined; prevents accidental merges.
  Intended for compact builds and tidy routing.
  - Separate node IDs per segment until explicitly connected

* **Bus Wire** (optional, mid/late game)
  Supports channels (colour/frequency) and tri-state semantics.
  Intended for data-like signalling.
  - Extension: multiple channels per wire network

This document focuses primarily on Simple/Shielded; Bus is an extension.

---

## 10. Electrical (Game-Native) Mechanics

### 10.1 Drivers

A Driver declares each tick (via `BluestoneNodeComponent`):

* `C_source` (nominal charge output; typically 255)
* `I_supply` (current capacity it can supply this tick)
* Optional `R_internal` (source sag under load)

**ECS Representation:**
```java
BluestoneNodeComponent {
    nodeType: DRIVER,
    charge: 255,           // C_source
    currentSupply: 100,     // I_supply
    internalResistance: 0   // R_internal (optional)
}
```

Examples:
* Lever Driver: high Charge (255), low current (10).
* Generator: Charge and/or current scale with mechanical input.
* Battery: finite storage; provides stable current until depleted.

### 10.2 Loads

A Load declares when active (via `BluestoneNodeComponent`):

* `I_demand` (current demanded per tick)
* `C_min` (minimum charge required to function, optional)
* Behaviour when underpowered (fail-open, fail-closed, partial output, etc.)

**ECS Representation:**
```java
BluestoneNodeComponent {
    nodeType: LOAD,
    currentDemand: 20,      // I_demand
    minCharge: 128,         // C_min (optional)
    underpoweredBehaviour: FAIL_CLOSED
}
```

### 10.3 Resistance Model & Segment Simplification

Rather than linear drop per block, resistance is computed per **segment** using a multi-pass simplification system.

#### Segment Definition

A **segment** is a maximal run of contiguous wire blocks that can be simplified into a single line. Segments are automatically identified through simplification passes, not through explicit tracking.

#### Simplification Process

**Initial State:**
- All wire blocks are added to the network as individual nodes
- Each wire block has its own resistance: `R_block = MaterialFactor / ThicknessFactor`

**Simplification Passes:**
1. **Pass 1**: Find adjacent wire blocks with no components between them
   - Merge them into a "line segment" node
   - Combined resistance: `R_line = R_block1 + R_block2 + ...` (series resistance)
   - Store: `length`, `totalResistance`, `materialFactor`, `thicknessFactor`

2. **Pass N**: Continue merging adjacent line segments until no more merges are possible
   - A merge is possible when two line segments are connected with no components between them
   - Result: Segments automatically form between junctions/components

**Breaking on Change:**
- When a block is added/removed/connected to any block in a simplified line:
  - Break up the line back into individual wire blocks
  - Re-run the simplification process from scratch
  - New topology is automatically calculated

**Benefits:**
- **Automatic segmentation**: Segments emerge naturally from topology
- **Efficient computation**: One segment node instead of many individual nodes
- **Distance-based calculations**: Can compute charge at any distance along a line using: `R_at_distance = (distance / totalLength) × totalResistance`
- **Rendering support**: Can calculate charge/current at any point for visual display

**Example:**
```
Initial: [Wire1] [Wire2] [Wire3] [Wire4] [Gate] [Wire5] [Wire6]
Pass 1:  [Line1-2] [Line3-4] [Gate] [Line5-6]
Pass 2:  [Line1-4] [Gate] [Line5-6]  (no more merges possible)
Result:  Two segments (Line1-4 and Line5-6) separated by Gate
```

**Simplification Algorithm:**
```java
// Pseudo-code for multi-pass simplification
void simplifyNetwork() {
    boolean changed = true;
    while (changed) {
        changed = false;
        for (each wire node in network) {
            if (node is adjacent to another wire node with no component between) {
                mergeNodes(node, adjacentNode);
                changed = true;
            }
        }
    }
}

void mergeNodes(node1, node2) {
    // Create new segment node
    segmentNode.length = node1.length + node2.length;
    segmentNode.totalResistance = node1.resistance + node2.resistance;
    segmentNode.constituentBlocks = node1.blocks + node2.blocks;
    
    // Replace both nodes with segment node
    replaceInNetwork(node1, segmentNode);
    replaceInNetwork(node2, segmentNode);
}
```

**Breaking on Change:**
```java
void onTopologyChange(blockPosition) {
    // Find all segments containing this block or adjacent to it
    affectedSegments = findAffectedSegments(blockPosition);
    
    // Break up segments back into individual wire blocks
    for (segment in affectedSegments) {
        breakUpSegment(segment);  // Restore individual wire nodes
    }
    
    // Re-run simplification
    simplifyNetwork();
}
```

**Storage:**
- Simplified segment nodes stored in `BluestoneNodeComponent` with `nodeType: WIRE_SEGMENT`
- Segment properties: `length`, `totalResistance`, `materialFactor`, `thicknessFactor`
- `constituentBlocks`: List of block positions in the segment (for breaking up on change)
- Individual wire blocks still exist in BlockState but reference the segment node
- When topology changes, segments break up and re-simplify

### 10.4 Sag Model (Non-Linear, Load-Sensitive)

Sag is computed as a function of segment resistance and current carried by that segment.

**Option A (Strongly Recommended): Quadratic Sag**

* `Loss = ceil( (I_segment^2 × R_segment) / K )`

**Option B (Gentler): Square-Root Sag**

* `Loss = ceil( (I_segment × sqrt(R_segment)) / K )`

`K` is a tuning constant. The quadratic version yields the most pleasing "it's fine until it isn't" behaviour.

**Delivered Charge at Segment End**

* `C_out = max(0, C_in − Loss)`

**Distance-Based Calculation:**

For rendering or intermediate calculations, charge at any distance along a segment:

* `R_at_distance = (distance / segmentLength) × R_segment`
* `Loss_at_distance = ceil( (I_segment^2 × R_at_distance) / K )`
* `C_at_distance = max(0, C_in − Loss_at_distance)`

This allows:
- **Logic computation**: Use simplified segment nodes (one node per segment)
- **Rendering**: Calculate charge at any point along the wire for visual display
- **Probe tool**: Show charge at any distance along a wire run

**Implementation:**
- Computed during signal distribution phase
- Applied to segment nodes based on current flow
- For rendering: calculate charge at each wire block position using distance formula
- Wire blocks display: `networkCharge + powerOffset - localLoss` (where localLoss is computed from distance)

### 10.5 Current Flow Approximation (Fast, Deterministic)

We do not solve real current distribution. Instead:

1. Determine which loads are active and which drivers can reach them.
2. Allocate driver current to loads via deterministic routing.
3. Compute segment currents based on allocated flows.
4. Apply sag along routes.

#### Allocation Rule (Deterministic)

* Sort loads by:
  1. Priority class (e.g., "control-critical" > "utility" > "cosmetic"), then
  2. Stable coordinate order (x,y,z) as tie-breaker.
* For each load, choose a supplying driver via shortest-path by resistance (or by hops if desired).
* Allocate up to `I_demand` from the driver's remaining capacity.
* If insufficient, the load is underpowered; behaviour is defined per block.

This yields stable, predictable outcomes without heavy computation.

---

## 11. Boosters (Repeaters Redefined)

### 11.1 Principle

A Booster is a powered device that:
* Reads input charge `C_in`,
* Outputs a regenerated charge `C_out` (typically restored to 255 or to a clamped value),
* And **draws current** to do so.

### 11.2 Semantics

* If `C_in` ≥ threshold: Booster becomes active, draws `I_demand_boost`, and emits `C_out`.
* If the Booster itself is underpowered (insufficient delivered charge/current at its supply terminal):
  * it may emit a reduced `C_out` or fail off (configurable).

### 11.3 Timing

A Booster may incorporate:
* Directionality (one-way propagation)
* Configurable delay (N ticks), implemented via scheduled state updates
* Delay state stored in BlockState for persistence

**ECS Representation:**
```java
BluestoneNodeComponent {
    nodeType: BOOSTER,
    inputCharge: 128,
    outputCharge: 255,      // Regenerated
    currentDemand: 5,       // I_demand_boost
    threshold: 64,
    delayTicks: 2,           // Optional delay
    delayRemaining: 0
}
```

This replaces folklore-level repeater mechanics with a clear, legible primitive.

---

## 12. Logic, Timing, and Memory Components

The system should ship a deliberately complete toolkit, so that core behaviour is not dependent on glitches.

### 12.1 Logic

* NOT, AND, OR, XOR, NAND, NOR
* Threshold gate (analogue to digital)
* Comparator (analogue compare / subtract / max modes)

**ECS Representation:**
```java
BluestoneNodeComponent {
    nodeType: GATE,
    operator: AND,
    inputNodes: [nodeId1, nodeId2],
    outputCharge: computed(AND(input1.charge, input2.charge))
}
```

### 12.2 Timing

* Delay line (N ticks)
* Edge detector (rising/falling)
* Monostable (one-shot pulse width)
* Clock source (optional, or craftable from primitives)

### 12.3 Memory

* SR latch
* D flip-flop
* Counter (up/down, modulus configurable)
* Register cell (if Bus Wire is enabled)

All of the above are deterministic, inspectable, and powered (with explicit current draw where appropriate).

---

## 13. Output Devices and Conflicts

### 13.1 Output Gating

Outputs (pistons, clutches, emitters) are evaluated in the **Apply outputs** phase using the resolved charge at their input.

### 13.2 Contention Resolution

If outputs contend (e.g., multiple pistons affecting the same block):
* Resolve by deterministic tie-breakers, e.g.:
  1. Higher charge wins, then
  2. Stable coordinate order

The rule is documented and never relies on update order.

---

## 14. Persistence Strategy

### 14.1 BlockState-Based Persistence

**Storage in BlockState (BluestoneBlockState):**

For **Wire Blocks:**
* `nodeId` (UUID, shared across wire network)
* `powerOffset` (int, optional, default 0)
  - Display power = network node charge + powerOffset
  - Allows power loss or display variations per wire segment

For **Non-Wire Blocks** (switches, gates, buffers, drivers, loads, boosters):
* `nodeId` (UUID, unique per block)
* `charge` (0-255, current signal strength)
* `switchState` (boolean, for switch blocks - on/off)
* `bufferDelayRemaining` (int, remaining ticks for delayed buffers)
* `operatorType` (enum, for gate blocks - AND, OR, NOT, etc.)
* `delayAmount` (int, configured delay for buffer blocks)
* `wireFace` (enum, which face connections are on)

### 14.2 Chunk Load Process

1. Listen for chunk load events via `BluestoneChunkLoadSystem`
2. Scan all blocks in the chunk
3. For each Bluestone block:
   - Read `BluestoneBlockState` from `chunk.getState(x, y, z)`
   - Extract node ID, charge, and configuration
   - Create `BluestoneNodeComponent` in `BluestoneNetworkStore`
   - Create `BluestoneBlockMappingComponent` (maps block position → node ID)
4. Rebuild wire networks:
   - Group wire blocks by node ID (all wires with same nodeId are in same network)
   - For each wire network, create a single `BluestoneNodeComponent` with the shared node ID
   - Read `powerOffset` from each wire block's BlockState
   - Wire blocks reference the shared network node
5. Rebuild connections between networks and other blocks:
   - Check adjacent blocks for switches/gates/buffers
   - Create `BluestoneWireComponent` connecting network nodes to other block nodes
6. Network is ready for simulation

### 14.3 Runtime Process

1. **BluestoneNetworkSystem** (each tick):
   - Reads node states from ECS
   - Propagates signals through wires (Charge & Current)
   - Applies logic operators
   - Computes resistance and sag
   - Updates node charge levels in ECS

2. **BluestoneBlockSyncSystem** (each tick):
   - Queries all nodes that changed
   - For each changed node, finds associated blocks via `BluestoneBlockMappingComponent`
   - For wire blocks:
     - Reads `powerOffset` from BlockState
     - Calculates display charge = node.charge + powerOffset
     - Writes `nodeId` and `powerOffset` to BlockState (network charge is in ECS)
   - For non-wire blocks (switches, gates, buffers):
     - Writes `nodeId` and `charge` directly to BlockState
   - BlockState automatically triggers visual updates

3. **On chunk unload:**
   - Hytale automatically saves BlockState to disk
   - No additional save logic needed

**Benefits:**
- Always in sync with blocks (blocks are source of truth)
- Automatic persistence via Hytale's BlockState system
- Works naturally with chunk loading/unloading
- Similar to how furnaces store cooking state
- No risk of desync between network and blocks
- Efficient: only changed blocks are written back

---

## 15. Instrumentation and UX

### 15.1 Overlay Mode (Non-Negotiable)

An overlay that, when enabled, shows:
* Connected network highlight
* Charge at the probed node
* Estimated drop along highlighted run
* Current on the run (or utilisation)
* Directionality (arrows for boosters/diodes)

### 15.2 Probe Tool

A probe click on any relevant block returns:
* `C_here` (charge here)
* `I_supply/I_demand` (if driver/load/booster)
* "underpowered" reason (insufficient charge vs insufficient current capacity)
* Per-run loss estimate ("line loss high")
* Scheduled tick for delayed components

Error messages must be plain:
* "Charge 96 < required 128"
* "Current supply exhausted (demand 42, supply 32)"
* "Cable overcurrent (rating 16)"

No volts, no amps, no ohms, whilst preserving conceptual correspondence.

---

## 16. Balancing and Progression (Outline)

### 16.1 Early Game

* Simple drivers (levers, basic generators)
* Simple wire (thin)
* Basic boosters (low efficiency)

### 16.2 Mid Game

* Better drivers (regulated outputs)
* Thicker wires / better materials
* Shielded wire
* More sophisticated logic blocks (comparators, counters)

### 16.3 Late Game

* Bus wire with channels / tri-state
* High-capacity drivers
* Transformers/converters (trade charge for current capacity)
* Protection devices (breakers, fuses), if desired

The progression should feel like moving from "cottage wiring" to "proper infrastructure".

---

## 17. Performance Considerations

### 17.1 Event-Driven Recomputation

* Networks are maintained as graphs per region.
* Only regions affected by a block state change are recomputed.
* Delayed components use scheduled updates; they do not trigger full rescans.

### 17.2 Segment Caching

* Wire segments (length/material/thickness) are cached and invalidated on edits.
* Shortest-path computations are bounded and cached per tick for changed components only.

### 17.3 Chunk Boundaries

* Graph IDs and caches are resilient across chunk loads.
* When a chunk unloads, network state is frozen deterministically; on reload, it re-solves from BlockState.

### 17.4 ECS Optimization

* Wire networks share nodes (one node per logical portion of the network, not per block)
* Batch processing of network updates
* Efficient queries for changed nodes only

---

## 18. Extensibility (Mod API Outline)

Provide a capability interface for blocks:

* `asDriver(): { C_source, I_supply, R_internal?, terminals… }`
* `asLoad(): { I_demand, C_min?, behaviourOnUnderpower… }`
* `asBooster(): { I_demand, threshold, C_out_fn, delay… }`
* `wireProperties(): { materialFactor, thicknessFactor, currentRating? }`
* `connectivity(): explicit terminals with allowed wire families`

Mods must not need to replicate a parallel signalling system to achieve sane behaviour.

---

## 19. Implementation Architecture

### 19.1 ECS Components

**BluestoneNodeComponent:**
```java
- nodeId: UUID
- nodeType: DRIVER | LOAD | BOOSTER | WIRE_SEGMENT | GATE | BUFFER
- charge: int (0-255)
- currentSupply: int (for drivers)
- currentDemand: int (for loads/boosters)
- minCharge: int (for loads, optional)
- operator: LogicOperator (for gates)
- delayTicks: int (for buffers/boosters)
- delayRemaining: int
// For WIRE_SEGMENT nodes (simplified lines):
- segmentLength: int (number of wire blocks in segment)
- totalResistance: float (sum of all block resistances in segment)
- materialFactor: float (average or representative)
- thicknessFactor: float (average or representative)
- constituentBlocks: List<Vector3i> (for breaking up on change)
```

**BluestoneWireComponent:**
```java
- sourceNodeId: UUID
- targetNodeId: UUID
- segmentLength: int
- segmentResistance: float
- currentFlow: int (computed during signal distribution)
```

**BluestoneBlockMappingComponent:**
```java
- blockPosition: Vector3i
- blockFace: BlockFace
- nodeId: UUID
- blockType: WIRE | SWITCH | GATE | BUFFER | DRIVER | LOAD | BOOSTER
```

### 19.2 Systems

**BluestoneNetworkSystem:**
- Signal propagation (Charge & Current)
- Segment simplification (multi-pass merging of wire blocks)
- Resistance and sag computation
- Current allocation from drivers to loads
- Logic operator processing
- Segment breaking and re-simplification on topology changes

**BluestoneBlockSyncSystem:**
- Writes updated state to BlockState
- Handles wire power offset calculation
- Triggers visual updates

**BluestoneChunkLoadSystem:**
- Rebuilds network from BlockState on chunk load
- Groups wire blocks into networks
- Reconnects components

### 19.3 BlockState

**BluestoneBlockState:**
- Extends Hytale's BlockState
- Stores nodeId, charge/powerOffset, configuration
- Automatically persisted by Hytale

---

## 20. Open Questions (Deliberate)

These are choices to be made early, but can be deferred until prototyping reveals the pleasant defaults:

1. **Charge range**: 0–255 vs 0–127 vs 0–15. (Recommendation: 0–255 for better granularity)
2. **Underpower behaviour**: Do loads fail hard, or degrade gracefully?
3. **Booster powering**: Must boosters draw from the same line they condition, or may they accept a separate supply terminal?
4. **Protection mechanics**: Do we include overcurrent failure/tripping, or keep it purely advisory?
5. **Bus channels**: How many, and how visible in the UI?
6. **Sag formula**: Quadratic (Option A) vs square-root (Option B)?

---

## 21. Summary

This system retains the joy of logic systems—logic, timing, cleverness—whilst introducing infrastructure constraints through **Current** capacity and **Resistance**. It avoids simplistic per-block attenuation by making **Charge sag depend on load** in a non-linear, segment-based manner. Finally, it insists upon excellent tooling, so that the system is learned by observation rather than superstition.

The ECS architecture provides:
- **Efficiency**: Shared network nodes for wire networks
- **Determinism**: Fixed tick order, no update-order dependencies
- **Scalability**: Event-driven recomputation
- **Persistence**: BlockState-based automatic save/load

The system is designed to be extensible, performant, and intuitive, providing a solid foundation for complex automation and logic builds.

