package su.nightexpress.excellentcrates.hooks.modelengine;

import com.ticxo.modelengine.api.ModelEngineAPI;
import com.ticxo.modelengine.api.animation.BlueprintAnimation;
import com.ticxo.modelengine.api.animation.BlueprintAnimation.LoopMode;
import com.ticxo.modelengine.api.animation.handler.AnimationHandler;
import com.ticxo.modelengine.api.animation.property.IAnimationProperty;
import com.ticxo.modelengine.api.entity.Dummy;
import com.ticxo.modelengine.api.entity.Hitbox;
import com.ticxo.modelengine.api.events.BaseEntityInteractEvent;
import com.ticxo.modelengine.api.generator.blueprint.ModelBlueprint;
import com.ticxo.modelengine.api.model.ActiveModel;
import com.ticxo.modelengine.api.model.ModeledEntity;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import su.nightexpress.excellentcrates.CratesPlugin;
import su.nightexpress.excellentcrates.api.crate.Reward;
import su.nightexpress.excellentcrates.crate.CrateManager;
import su.nightexpress.excellentcrates.crate.impl.Crate;
import su.nightexpress.excellentcrates.crate.impl.CrateSource;
import su.nightexpress.excellentcrates.util.InteractType;
import su.nightexpress.excellentcrates.util.pos.WorldPos;

import java.util.*;

public class ModelEngineHook implements ModelEngineBridge, Listener {

    private static final long DEFAULT_OPEN_TICKS = 20L;

    private final CratesPlugin plugin;
    private final Map<WorldPos, RenderedCrate> renderedByPos;
    private final Map<UUID, RenderedCrate>     renderedByBaseId;

    public ModelEngineHook(@NotNull CratesPlugin plugin) {
        this.plugin = plugin;
        this.renderedByPos = new HashMap<>();
        this.renderedByBaseId = new HashMap<>();

        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @Override
    public void renderCrate(@NotNull Crate crate) {
        if (!crate.isModelEngineEnabled() || !this.isModelValid(crate.getModelEngineModelId())) return;

        crate.getBlockPositions().forEach(blockPos -> this.renderCrate(crate, blockPos));
    }

    @Override
    public void removeCrate(@NotNull Crate crate) {
        new HashSet<>(this.renderedByPos.entrySet()).forEach(entry -> {
            if (entry.getValue().crate == crate) {
                this.removeRendered(entry.getKey());
            }
        });
    }

    @Override
    public void recreateCrate(@NotNull Crate crate) {
        this.removeCrate(crate);
        this.renderCrate(crate);
    }

    @Override
    public void shutdown() {
        HandlerList.unregisterAll(this);
        new HashSet<>(this.renderedByPos.keySet()).forEach(this::removeRendered);
    }

    @Override
    public long playOpenAnimation(@NotNull CrateSource source, @NotNull Reward reward) {
        Crate crate = source.getCrate();
        WorldPos blockPos = source.getBlockPos();
        if (blockPos == null) return 1L;

        RenderedCrate rendered = this.getOrCreateRendered(crate, blockPos);
        if (rendered == null) return 1L;

        String animationId = this.getOpeningAnimation(crate, reward);
        if (!this.isAnimationValid(crate.getModelEngineModelId(), animationId)) return 1L;

        IAnimationProperty property = this.playAnimation(rendered.activeModel, animationId, false);
        return property == null ? 1L : this.getAnimationTicks(rendered.crate, animationId);
    }

    @Override
    public void playIdleAnimation(@NotNull CrateSource source) {
        Crate crate = source.getCrate();
        WorldPos blockPos = source.getBlockPos();
        if (blockPos == null) return;

        RenderedCrate rendered = this.getOrCreateRendered(crate, blockPos);
        if (rendered == null) return;

        this.playIdleAnimation(rendered);
    }

    @Override
    public boolean hasModel(@NotNull Crate crate, @NotNull WorldPos blockPos) {
        RenderedCrate rendered = this.renderedByPos.get(blockPos);
        return rendered != null && rendered.crate == crate;
    }

    @Override
    public boolean isModelValid(@NotNull String modelId) {
        return !modelId.isBlank() && ModelEngineAPI.getBlueprint(modelId) != null;
    }

    @Override
    public boolean isAnimationValid(@NotNull String modelId, @NotNull String animationId) {
        if (animationId.isBlank()) return true;

        ModelBlueprint blueprint = ModelEngineAPI.getBlueprint(modelId);
        return blueprint != null && blueprint.getAnimationOrRef(animationId) != null;
    }

    @Override
    @NotNull
    public Set<String> getModelIds() {
        return new TreeSet<>(ModelEngineAPI.getAPI().getModelRegistry().getOrderedId());
    }

    @EventHandler
    public void onModelInteract(@NotNull BaseEntityInteractEvent event) {
        if (event.getSlot() != EquipmentSlot.HAND) return;

        RenderedCrate rendered = this.renderedByBaseId.get(event.getBaseEntity().getUUID());
        if (rendered == null) return;

        InteractType action = switch (event.getAction()) {
            case ATTACK -> InteractType.CRATE_PREVIEW;
            case INTERACT, INTERACT_ON -> InteractType.CRATE_OPEN;
        };

        if (su.nightexpress.excellentcrates.config.Config.CRATE_REVERSE_CLICK_ACTIONS.get()) {
            action = action.reversed();
        }

        this.plugin.getCrateManager().interactCrate(event.getPlayer(), new CrateSource(rendered.crate, null, rendered.blockPos), action);
    }

    @EventHandler
    public void onChunkLoad(@NotNull ChunkLoadEvent event) {
        CrateManager crateManager = this.plugin.getCrateManager();
        if (crateManager == null) return;

        Chunk chunk = event.getChunk();
        crateManager.getCrates().forEach(crate -> {
            if (!crate.isModelEngineEnabled()) return;

            crate.getBlockPositions().stream().filter(pos -> this.isSameChunk(pos, chunk)).forEach(pos -> this.renderCrate(crate, pos));
        });
    }

    @EventHandler
    public void onChunkUnload(@NotNull ChunkUnloadEvent event) {
        Chunk chunk = event.getChunk();
        new HashSet<>(this.renderedByPos.keySet()).stream().filter(pos -> this.isSameChunk(pos, chunk)).forEach(this::removeRendered);
    }

    private void renderCrate(@NotNull Crate crate, @NotNull WorldPos blockPos) {
        if (!blockPos.isChunkLoaded()) return;

        Location location = blockPos.toLocation();
        if (location == null) return;

        this.removeRendered(blockPos);

        location.add(0.5D, crate.getModelEngineYOffset(), 0.5D);
        float yaw = (float) crate.getModelEngineYaw();
        location.setYaw(yaw);

        try {
            Dummy<WorldPos> dummy = new Dummy<>(blockPos);
            dummy.setHitbox(new Hitbox(1D, 1D, 1D, 1D));
            dummy.syncLocation(location);

            ModeledEntity modeledEntity = ModelEngineAPI.createModeledEntity(dummy);
            modeledEntity.setYBodyRotImmediately(yaw);
            modeledEntity.setYHeadRotImmediately(yaw);
            modeledEntity.setXHeadRotImmediately(location.getPitch());
            modeledEntity.setRotationTick(0);
            modeledEntity.setBaseEntityVisible(false);
            modeledEntity.setModelRotationLocked(true);
            modeledEntity.setSaved(false);

            ActiveModel activeModel = ModelEngineAPI.createActiveModel(crate.getModelEngineModelId());
            activeModel.setLockYaw(true);
            activeModel.setScale(crate.getModelEngineScale());

            modeledEntity.addModel(activeModel, true).ifPresent(ActiveModel::initializeRenderer);

            RenderedCrate rendered = new RenderedCrate(crate, blockPos, modeledEntity, activeModel);
            this.renderedByPos.put(blockPos, rendered);
            this.renderedByBaseId.put(dummy.getUUID(), rendered);

            this.playIdleAnimation(rendered);
        }
        catch (RuntimeException exception) {
            this.plugin.error("Could not render ModelEngine crate '" + crate.getId() + "' with model '" + crate.getModelEngineModelId() + "'.");
            exception.printStackTrace();
        }
    }

    private void removeRendered(@NotNull WorldPos blockPos) {
        RenderedCrate rendered = this.renderedByPos.remove(blockPos);
        if (rendered == null) return;

        this.renderedByBaseId.remove(rendered.modeledEntity.getBase().getUUID());
        ModelEngineAPI.getAPI().getModelUpdaters().forceRemoveModeledEntity(rendered.modeledEntity);
    }

    @Nullable
    private RenderedCrate getOrCreateRendered(@NotNull Crate crate, @NotNull WorldPos blockPos) {
        RenderedCrate rendered = this.renderedByPos.get(blockPos);
        if (rendered != null && rendered.crate == crate) return rendered;

        this.renderCrate(crate, blockPos);
        return this.renderedByPos.get(blockPos);
    }

    private boolean isSameChunk(@NotNull WorldPos blockPos, @NotNull Chunk chunk) {
        return blockPos.getWorldName().equals(chunk.getWorld().getName()) && (blockPos.getX() >> 4) == chunk.getX() && (blockPos.getZ() >> 4) == chunk.getZ();
    }

    @NotNull
    private String getOpeningAnimation(@NotNull Crate crate, @NotNull Reward reward) {
        String rarityAnimation = "opening_" + reward.getRarity().getId();
        if (this.isAnimationValid(crate.getModelEngineModelId(), rarityAnimation)) {
            return rarityAnimation;
        }

        return crate.getModelEngineOpenAnimation();
    }

    @Nullable
    private IAnimationProperty playAnimation(@NotNull ActiveModel activeModel, @NotNull String animationId, boolean idle) {
        if (animationId.isBlank()) return null;

        AnimationHandler handler = activeModel.getAnimationHandler();
        handler.forceStopAllAnimations();

        IAnimationProperty property = handler.playAnimation(animationId, 0D, 0D, 1D, true);
        if (property != null) {
            property.setForceLoopMode(idle ? LoopMode.LOOP : LoopMode.ONCE);
        }
        return property;
    }

    private void playIdleAnimation(@NotNull RenderedCrate rendered) {
        if (!this.isAnimationValid(rendered.crate.getModelEngineModelId(), rendered.crate.getModelEngineIdleAnimation())) return;

        this.playAnimation(rendered.activeModel, rendered.crate.getModelEngineIdleAnimation(), true);
    }

    private long getAnimationTicks(@NotNull Crate crate, @NotNull String animationId) {
        ModelBlueprint blueprint = ModelEngineAPI.getBlueprint(crate.getModelEngineModelId());
        if (blueprint == null) return DEFAULT_OPEN_TICKS;

        BlueprintAnimation animation = blueprint.getAnimationOrRef(animationId);
        if (animation == null || animation.getLength() <= 0D) return DEFAULT_OPEN_TICKS;

        return Math.max(1L, Math.round(animation.getLength() * 20D) + 5L);
    }

    private static class RenderedCrate {

        private final Crate         crate;
        private final WorldPos      blockPos;
        private final ModeledEntity modeledEntity;
        private final ActiveModel   activeModel;

        private RenderedCrate(@NotNull Crate crate,
                              @NotNull WorldPos blockPos,
                              @NotNull ModeledEntity modeledEntity,
                              @NotNull ActiveModel activeModel) {
            this.crate = crate;
            this.blockPos = blockPos;
            this.modeledEntity = modeledEntity;
            this.activeModel = activeModel;
        }
    }
}
