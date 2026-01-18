package tv.eforen.bluestone.interaction;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.protocol.InteractionState;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.protocol.WaitForDataFrom;
import com.hypixel.hytale.server.core.entity.InteractionContext;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.interaction.interaction.CooldownHandler;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.SimpleInstantInteraction;
import tv.eforen.bluestone.test.TestToolInteractionHandler;

import javax.annotation.Nonnull;

/**
 * Custom interaction handler for the Test_Tool_Wand.
 * Advances test steps when the wand is right-clicked.
 */
public class TestToolAdvanceInteraction extends SimpleInstantInteraction {
    
    @Nonnull
    public static final BuilderCodec<TestToolAdvanceInteraction> CODEC;
    
    static {
        CODEC = BuilderCodec.builder(TestToolAdvanceInteraction.class, TestToolAdvanceInteraction::new, SimpleInstantInteraction.CODEC)
            .build();
    }
    
    public TestToolAdvanceInteraction() {
        super();
    }
    
    public TestToolAdvanceInteraction(String id) {
        super(id);
    }
    
    @Nonnull
    @Override
    public WaitForDataFrom getWaitForDataFrom() {
        return WaitForDataFrom.None; // Client-side only, no server wait needed
    }
    
    @Override
    protected void firstRun(@Nonnull InteractionType type, @Nonnull InteractionContext context, @Nonnull CooldownHandler cooldownHandler) {
        // Get the player from the context
        try {
            Player player = context.getEntity().getStore().getComponent(context.getEntity(), com.hypixel.hytale.server.core.entity.entities.Player.getComponentType());
            if (player != null) {
                // Get the held item
                ItemStack heldItem = context.getHeldItem();
                
                // Handle the interaction
                boolean handled = TestToolInteractionHandler.handleInteraction(player, heldItem);
                
                if (handled) {
                    // Mark interaction as finished
                    context.getState().state = InteractionState.Finished;
                } else {
                    // If not handled, mark as failed
                    context.getState().state = InteractionState.Failed;
                }
            } else {
                context.getState().state = InteractionState.Failed;
            }
        } catch (Exception e) {
            // On error, mark as failed
            context.getState().state = InteractionState.Failed;
        }
    }
}

