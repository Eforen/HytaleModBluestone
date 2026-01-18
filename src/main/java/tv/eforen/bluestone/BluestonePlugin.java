package tv.eforen.bluestone;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;

import javax.annotation.Nonnull;

/**
 * This class serves as the entrypoint for the Bluestone plugin. Use the setup method to register into game registries or add
 * event listeners.
 */
public class BluestonePlugin extends JavaPlugin {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    public BluestonePlugin(@Nonnull JavaPluginInit init) {
        super(init);
        LOGGER.atInfo().log("Hello from " + this.getName() + " version " + this.getManifest().getVersion().toString());
    }

    @Override
    protected void setup() {
        LOGGER.atInfo().log("Setting up plugin " + this.getName());
        // Register commands
        try {
            tv.eforen.bluestone.command.BluestoneCommand command = new tv.eforen.bluestone.command.BluestoneCommand(this.getName(), this.getManifest().getVersion().toString());
            this.getCommandRegistry().registerCommand(command);
            LOGGER.atInfo().log("Successfully registered /bluestone command");
            
            // Also register a separate command for unittest as a fallback
            tv.eforen.bluestone.command.BluestoneUnittestCommand unittestCmd = new tv.eforen.bluestone.command.BluestoneUnittestCommand();
            this.getCommandRegistry().registerCommand(unittestCmd);
            LOGGER.atInfo().log("Successfully registered /bluestonetest command (fallback)");
        } catch (Exception e) {
            LOGGER.atInfo().log("Failed to register command: " + e.getMessage());
            e.printStackTrace();
        }
        
        // Register custom interaction for Test_Tool_Wand
        try {
            com.hypixel.hytale.server.core.modules.interaction.interaction.config.Interaction.CODEC.register(
                "TestToolAdvance",
                tv.eforen.bluestone.interaction.TestToolAdvanceInteraction.class,
                tv.eforen.bluestone.interaction.TestToolAdvanceInteraction.CODEC
            );
            LOGGER.atInfo().log("Successfully registered TestToolAdvance interaction");
        } catch (Exception e) {
            LOGGER.atInfo().log("Failed to register TestToolAdvance interaction: " + e.getMessage());
            e.printStackTrace();
        }
        
        // TODO: Register systems and event listeners here
    }
}

