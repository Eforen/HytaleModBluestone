package tv.eforen.bluestone.command;

import com.hypixel.hytale.protocol.GameMode;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;

import javax.annotation.Nonnull;

/**
 * Main command handler for Bluestone plugin. Supports subcommands like unittest.
 */
public class BluestoneCommand extends CommandBase {

    private final String pluginName;
    private final String pluginVersion;

    public BluestoneCommand(String pluginName, String pluginVersion) {
        super("bluestone", "Main command for the Bluestone plugin.");
        this.setPermissionGroup(GameMode.Adventure); // Allows the command to be used by anyone, not just OP
        this.pluginName = pluginName;
        this.pluginVersion = pluginVersion;
    }

    @Override
    protected void executeSync(@Nonnull CommandContext ctx) {
        ctx.sendMessage(Message.raw("Hello from Bluestone v" + pluginVersion + "! Plugin is working correctly."));
    }
}