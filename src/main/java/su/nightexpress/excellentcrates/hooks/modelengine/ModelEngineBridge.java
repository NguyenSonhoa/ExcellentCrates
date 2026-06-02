package su.nightexpress.excellentcrates.hooks.modelengine;

import org.jetbrains.annotations.NotNull;
import su.nightexpress.excellentcrates.api.crate.Reward;
import su.nightexpress.excellentcrates.crate.impl.Crate;
import su.nightexpress.excellentcrates.crate.impl.CrateSource;
import su.nightexpress.excellentcrates.util.pos.WorldPos;

import java.util.Set;

public interface ModelEngineBridge {

    void renderCrate(@NotNull Crate crate);

    void removeCrate(@NotNull Crate crate);

    void recreateCrate(@NotNull Crate crate);

    void shutdown();

    long playOpenAnimation(@NotNull CrateSource source, @NotNull Reward reward);

    void playIdleAnimation(@NotNull CrateSource source);

    boolean hasModel(@NotNull Crate crate, @NotNull WorldPos blockPos);

    boolean isModelValid(@NotNull String modelId);

    boolean isAnimationValid(@NotNull String modelId, @NotNull String animationId);

    @NotNull Set<String> getModelIds();
}
