package su.nightexpress.excellentcrates.opening.world.provider;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import su.nightexpress.excellentcrates.CratesPlugin;
import su.nightexpress.excellentcrates.crate.cost.Cost;
import su.nightexpress.excellentcrates.crate.impl.CrateSource;
import su.nightexpress.excellentcrates.opening.AbstractProvider;
import su.nightexpress.excellentcrates.opening.world.impl.ModelEngineOpening;
import su.nightexpress.nightcore.config.FileConfig;

public class ModelEngineProvider extends AbstractProvider {

    public static final String ID = "modelengine";

    public ModelEngineProvider(@NotNull CratesPlugin plugin) {
        super(plugin, ID);
    }

    @Override
    public void load(@NotNull FileConfig config) {

    }

    @Override
    @NotNull
    public ModelEngineOpening createOpening(@NotNull Player player, @NotNull CrateSource source, @Nullable Cost cost) {
        return new ModelEngineOpening(this.plugin, player, source, cost);
    }
}
