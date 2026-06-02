package su.nightexpress.excellentcrates.dialog.crate;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import su.nightexpress.excellentcrates.CratesPlugin;
import su.nightexpress.excellentcrates.crate.impl.Crate;
import su.nightexpress.excellentcrates.dialog.Dialog;
import su.nightexpress.excellentcrates.opening.world.provider.ModelEngineProvider;
import su.nightexpress.nightcore.bridge.dialog.wrap.WrappedDialog;
import su.nightexpress.nightcore.locale.LangEntry;
import su.nightexpress.nightcore.locale.entry.DialogElementLocale;
import su.nightexpress.nightcore.locale.entry.TextLocale;
import su.nightexpress.nightcore.ui.dialog.Dialogs;
import su.nightexpress.nightcore.ui.dialog.build.*;

import static su.nightexpress.nightcore.util.text.night.wrapper.TagWrappers.*;

public class CrateModelEngineDialog extends Dialog<Crate> {

    private static final TextLocale TITLE = LangEntry.builder("Dialog.Crate.ModelEngine.Title").text(title("Crate", "ModelEngine Model"));

    private static final DialogElementLocale BODY = LangEntry.builder("Dialog.Crate.ModelEngine.Body").dialogElement(400,
        "Here you can bind a " + SOFT_YELLOW.wrap("ModelEngine") + " model to linked crate blocks.",
        "",
        "Type the exact " + SOFT_YELLOW.wrap("model id") + " from ModelEngine in the " + SOFT_YELLOW.wrap("Model") + " field.",
        "",
        SOFT_YELLOW.wrap("Open Animation") + " is played by the " + SOFT_YELLOW.wrap(ModelEngineProvider.ID) + " opening provider.",
        "If the model has " + SOFT_YELLOW.wrap("opening_<rarity>") + ", that animation is used for matching rewards, e.g. " + SOFT_YELLOW.wrap("opening_rare") + ".",
        "",
        SOFT_YELLOW.wrap("-> ") + "To disable ModelEngine rendering, uncheck the " + SOFT_YELLOW.wrap("Enabled") + " box."
    );

    private static final TextLocale INPUT_ENABLED = LangEntry.builder("Dialog.Crate.ModelEngine.Input.Enabled").text("Enabled");
    private static final TextLocale INPUT_MODEL   = LangEntry.builder("Dialog.Crate.ModelEngine.Input.Model").text(SOFT_YELLOW.wrap("Model"));
    private static final TextLocale INPUT_IDLE    = LangEntry.builder("Dialog.Crate.ModelEngine.Input.Idle").text(SOFT_YELLOW.wrap("Idle Animation"));
    private static final TextLocale INPUT_OPEN    = LangEntry.builder("Dialog.Crate.ModelEngine.Input.Open").text(SOFT_YELLOW.wrap("Open Animation"));
    private static final TextLocale INPUT_OFFSET  = LangEntry.builder("Dialog.Crate.ModelEngine.Input.YOffset").text(SOFT_YELLOW.wrap("Y Offset"));
    private static final TextLocale INPUT_YAW     = LangEntry.builder("Dialog.Crate.ModelEngine.Input.Yaw").text(SOFT_YELLOW.wrap("Yaw"));
    private static final TextLocale INPUT_SCALE   = LangEntry.builder("Dialog.Crate.ModelEngine.Input.Scale").text(SOFT_YELLOW.wrap("Scale"));

    private static final String JSON_ENABLED = "enabled";
    private static final String JSON_MODEL   = "model";
    private static final String JSON_IDLE    = "idle";
    private static final String JSON_OPEN    = "open";
    private static final String JSON_OFFSET  = "offset";
    private static final String JSON_YAW     = "yaw";
    private static final String JSON_SCALE   = "scale";

    private final CratesPlugin plugin;

    public CrateModelEngineDialog(@NotNull CratesPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    @NotNull
    public WrappedDialog create(@NotNull Player player, @NotNull Crate crate) {
        return Dialogs.create(builder -> {
            builder.base(DialogBases.builder(TITLE)
                .body(DialogBodies.plainMessage(BODY))
                .inputs(
                    DialogInputs.bool(JSON_ENABLED, INPUT_ENABLED).initial(crate.isModelEngineEnabled()).build(),
                    DialogInputs.text(JSON_MODEL, INPUT_MODEL).initial(crate.getModelEngineModelId()).maxLength(64).build(),
                    DialogInputs.text(JSON_IDLE, INPUT_IDLE).initial(crate.getModelEngineIdleAnimation()).maxLength(48).build(),
                    DialogInputs.text(JSON_OPEN, INPUT_OPEN).initial(crate.getModelEngineOpenAnimation()).maxLength(48).build(),
                    DialogInputs.text(JSON_OFFSET, INPUT_OFFSET).initial(String.valueOf(crate.getModelEngineYOffset())).maxLength(8).build(),
                    DialogInputs.text(JSON_YAW, INPUT_YAW).initial(String.valueOf(crate.getModelEngineYaw())).maxLength(8).build(),
                    DialogInputs.text(JSON_SCALE, INPUT_SCALE).initial(String.valueOf(crate.getModelEngineScale())).maxLength(8).build()
                )
                .build()
            );

            builder.type(DialogTypes.multiAction(DialogButtons.ok()).exitAction(DialogButtons.back()).build());

            builder.handleResponse(DialogActions.OK, (viewer, identifier, nbtHolder) -> {
                if (nbtHolder == null) return;

                boolean enabled = nbtHolder.getBoolean(JSON_ENABLED, crate.isModelEngineEnabled());

                crate.setModelEngineEnabled(enabled);
                crate.setModelEngineModelId(nbtHolder.getText(JSON_MODEL, crate.getModelEngineModelId()));
                crate.setModelEngineIdleAnimation(nbtHolder.getText(JSON_IDLE, crate.getModelEngineIdleAnimation()));
                crate.setModelEngineOpenAnimation(nbtHolder.getText(JSON_OPEN, crate.getModelEngineOpenAnimation()));
                crate.setModelEngineYOffset(nbtHolder.getDouble(JSON_OFFSET, crate.getModelEngineYOffset()));
                crate.setModelEngineYaw(nbtHolder.getDouble(JSON_YAW, crate.getModelEngineYaw()));
                crate.setModelEngineScale(nbtHolder.getDouble(JSON_SCALE, crate.getModelEngineScale()));

                if (enabled) {
                    crate.setOpeningEnabled(true);
                    crate.setOpeningId(ModelEngineProvider.ID);
                    this.plugin.getCrateManager().applyModelEngineBarrier(crate);
                }

                this.plugin.getModelEngineBridge().ifPresent(bridge -> bridge.recreateCrate(crate));
                crate.markDirty();
                viewer.callback();
            });
        });
    }
}
