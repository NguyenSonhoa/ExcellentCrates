package su.nightexpress.excellentcrates.hooks.turtlebroadcast;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import su.nightexpress.excellentcrates.CratesPlugin;
import su.nightexpress.nightcore.locale.entry.MessageLocale;
import su.nightexpress.nightcore.locale.message.LangMessage;
import su.nightexpress.nightcore.util.placeholder.Replacer;
import su.nightexpress.nightcore.util.text.NightMessage;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public class TurtleBroadcastHook {

    private final CratesPlugin plugin;
    private final Plugin       turtleBroadcast;
    private final Method       sendPrivate;

    public TurtleBroadcastHook(@NotNull CratesPlugin plugin, @NotNull Plugin turtleBroadcast) throws NoSuchMethodException {
        this.plugin = plugin;
        this.turtleBroadcast = turtleBroadcast;
        this.sendPrivate = turtleBroadcast.getClass().getMethod("sendPrivate", Player.class, List.class);
    }

    public boolean send(@NotNull Player player, @NotNull MessageLocale locale, @Nullable Consumer<Replacer> consumer) {
        LangMessage message = locale.message();
        if (message.isSilent()) return true;

        Replacer replacer = Replacer.create();
        if (consumer != null) {
            consumer.accept(replacer);
        }
        replacer.replacePlaceholderAPI(player);

        String rawText = replacer.apply(message.getText());
        List<String> lines = NightMessage.splitLineTag(Collections.singletonList(rawText)).stream()
            .map(NightMessage::asLegacy)
            .filter(line -> !line.isBlank())
            .toList();

        return this.send(player, lines);
    }

    public boolean send(@NotNull Player player, @NotNull List<String> lines) {
        if (!this.turtleBroadcast.isEnabled()) return false;
        if (lines.isEmpty()) return true;

        try {
            this.sendPrivate.invoke(this.turtleBroadcast, player, lines);
            return true;
        }
        catch (IllegalAccessException | InvocationTargetException exception) {
            this.plugin.error("Could not send TurtleBroadcast private notification: " + exception.getMessage());
            return false;
        }
    }
}
