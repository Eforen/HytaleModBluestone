package tv.eforen.bluestone.command;

import com.hypixel.hytale.protocol.GameMode;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;

import javax.annotation.Nonnull;
import java.lang.reflect.Method;
import java.util.List;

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
        
        // Try to configure command to accept optional arguments using reflection
        try {
            // Try various methods that might exist in CommandBase
            Class<?> baseClass = this.getClass().getSuperclass();
            
            // Try setOptionalArguments
            try {
                Method setOptionalArgs = baseClass.getMethod("setOptionalArguments", boolean.class);
                setOptionalArgs.invoke(this, true);
            } catch (NoSuchMethodException e1) {
                // Try setMinArguments/setMaxArguments
                try {
                    Method setMinArgs = baseClass.getMethod("setMinArguments", int.class);
                    Method setMaxArgs = baseClass.getMethod("setMaxArguments", int.class);
                    setMinArgs.invoke(this, 0);
                    setMaxArgs.invoke(this, 1);
                } catch (NoSuchMethodException e2) {
                    // Try addOptionalArgument
                    try {
                        Method addOptionalArg = baseClass.getMethod("addOptionalArgument", String.class);
                        addOptionalArg.invoke(this, "subcommand");
                    } catch (NoSuchMethodException e3) {
                        // If none work, we'll handle it differently
                    }
                }
            }
        } catch (Exception e) {
            // If reflection fails, the command will still work but might reject arguments
            // We'll handle this in executeSync by catching the error
        }
    }
    

    @Override
    protected void executeSync(@Nonnull CommandContext ctx) {
        // Try to get arguments from CommandContext
        String subcommand = getSubcommand(ctx);
        
        if (subcommand != null && ("unittest".equals(subcommand) || "test".equals(subcommand))) {
            // Redirect to integration test command
            ctx.sendMessage(Message.raw("For unit tests (pure logic), run: ./gradlew test"));
            ctx.sendMessage(Message.raw("For integration tests (world access), use: /bluestonetest"));
        } else {
            // Default: show help
            ctx.sendMessage(Message.raw("Bluestone v" + pluginVersion));
            ctx.sendMessage(Message.raw("Use /bluestonetest for integration tests"));
            ctx.sendMessage(Message.raw("Use ./gradlew test for unit tests"));
        }
    }
    
    private String getSubcommand(CommandContext ctx) {
        // Try multiple approaches to get command arguments
        try {
            // Approach 1: Try getArgs() method
            Method getArgs = ctx.getClass().getMethod("getArgs");
            Object args = getArgs.invoke(ctx);
            if (args instanceof List) {
                List<?> argList = (List<?>) args;
                if (!argList.isEmpty()) {
                    return argList.get(0).toString();
                }
            } else if (args instanceof String[]) {
                String[] argArray = (String[]) args;
                if (argArray.length > 0) {
                    return argArray[0];
                }
            }
        } catch (Exception e) {
            // Approach 2: Try getInput() or getRawInput()
            try {
                Method getInput = ctx.getClass().getMethod("getInput");
                String input = (String) getInput.invoke(ctx);
                if (input != null && input.contains(" ")) {
                    String[] parts = input.split(" ", 2);
                    if (parts.length > 1) {
                        return parts[1].split(" ")[0];
                    }
                }
            } catch (Exception e2) {
                try {
                    Method getRawInput = ctx.getClass().getMethod("getRawInput");
                    String input = (String) getRawInput.invoke(ctx);
                    if (input != null && input.contains(" ")) {
                        String[] parts = input.split(" ", 2);
                        if (parts.length > 1) {
                            return parts[1].split(" ")[0];
                        }
                    }
                } catch (Exception e3) {
                    // Approach 3: Try toString() and parse
                    String ctxStr = ctx.toString();
                    if (ctxStr.contains("unittest") || ctxStr.contains("test")) {
                        return "unittest";
                    }
                }
            }
        }
        return null;
        }
    
}