package su.nightexpress.excellentcrates.opening.world.impl;

import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import su.nightexpress.excellentcrates.CratesPlugin;
import su.nightexpress.excellentcrates.api.crate.Reward;
import su.nightexpress.excellentcrates.crate.cost.Cost;
import su.nightexpress.excellentcrates.crate.impl.CrateSource;
import su.nightexpress.excellentcrates.hooks.modelengine.ModelEngineBridge;
import su.nightexpress.excellentcrates.opening.world.WorldOpening;
import su.nightexpress.excellentcrates.util.pos.WorldPos;

public class ModelEngineOpening extends WorldOpening {

    private final Reward reward;

    private boolean initialized;
    private boolean rewardAdded;
    private long completeAfter;

    public ModelEngineOpening(@NotNull CratesPlugin plugin, @NotNull Player player, @NotNull CrateSource source, @Nullable Cost cost) {
        super(plugin, player, source, cost);

        this.reward = source.getCrate().rollReward(player);
        this.completeAfter = 20L;
    }

    @Override
    public long getInterval() {
        return 1L;
    }

    @Override
    public void instaRoll() {
        this.setRefundable(false);
        this.initialized = true;
        this.completeAfter = 0L;
        this.addRewardOnce();
        this.stop();
    }

    @Override
    protected void onStart() {

    }

    @Override
    protected void onTick() {
        if (this.initialized) return;

        this.initialized = true;
        this.setRefundable(false);

        Block block = this.source.getBlock();
        if (block != null) {
            this.hideHologram(WorldPos.from(block));
        }

        this.completeAfter = this.plugin.getModelEngineBridge()
            .map(bridge -> Math.max(1L, bridge.playOpenAnimation(this.source, this.reward)))
            .orElse(1L);
    }

    @Override
    protected void onComplete() {

    }

    @Override
    protected void onStop() {
        this.addRewardOnce();

        Block block = this.source.getBlock();
        if (block != null) {
            this.showHologram(WorldPos.from(block));
        }

        this.plugin.getModelEngineBridge().ifPresent(bridge -> bridge.playIdleAnimation(this.source));

        super.onStop();
    }

    @Override
    public boolean isCompleted() {
        return this.initialized && this.tickCount >= this.completeAfter;
    }

    private void addRewardOnce() {
        if (this.rewardAdded) return;

        this.rewardAdded = true;
        this.addReward(this.reward);
    }
}
