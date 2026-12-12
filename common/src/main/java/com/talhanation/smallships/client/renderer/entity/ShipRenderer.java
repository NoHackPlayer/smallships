package com.talhanation.smallships.client.renderer.entity;

import com.google.common.collect.ImmutableMap;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.datafixers.util.Pair;
import com.mojang.math.Axis;
import com.talhanation.smallships.SmallShipsMod;
import com.talhanation.smallships.client.model.CannonModel;
import com.talhanation.smallships.client.model.ShipModel;
import com.talhanation.smallships.client.model.sail.*;
import com.talhanation.smallships.client.renderer.entity.state.ShipRenderState;
import com.talhanation.smallships.world.entity.projectile.ShipCannon;
import com.talhanation.smallships.world.entity.ship.*;
import com.talhanation.smallships.world.entity.ship.abilities.*;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

public abstract class ShipRenderer<T extends Ship> extends EntityRenderer<T, ShipRenderState> {
    private static final Identifier BANNER_BASE_TEX = Identifier.withDefaultNamespace("textures/entity/banner_base.png");
    private static final Identifier SHIELD_BASE_TEX = Identifier.withDefaultNamespace("textures/entity/shield_base_nopattern.png");

    protected final Map<Ship.Type, Pair<Identifier, ShipModel<T>>> boatResources;
    private final ModelPart bannerModel;
    private final ModelPart shieldModelRoot;

    public ShipRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.8F;
        this.bannerModel = context.bakeLayer(ModelLayers.STANDING_BANNER_FLAG);
        this.shieldModelRoot = context.bakeLayer(ModelLayers.SHIELD);

        this.boatResources = Stream.of(Ship.Type.values()).collect(ImmutableMap.toImmutableMap(
                (type) -> type,
                (type) -> Pair.of(
                        this.getTextureLocation(type),
                        this.createBoatModel(context, type))));
    }

    @Override
    public @NotNull ShipRenderState createRenderState() {
        return new ShipRenderState();
    }

    @Override
    public void extractRenderState(T entity, ShipRenderState state, float f) {
        super.extractRenderState(entity, state, f);

        state.shipAttributes = entity.getAttributes();
        state.hurtTime = entity.getHurtTime() - f;
        state.hurtDir = entity.getHurtDir();
        state.damage = entity.getDamage() - f;
        state.level = entity.level();
        state.bubbleAngle = entity.getBubbleAngle(f);
        state.waveAngle = entity.getWaveAngle(f);
        state.variant = entity.getVariant();
        state.sunken = entity.isSunken();
        state.yRot = entity.getYRot(f);
        state.rotationSpeed = entity.getRotSpeed();
        state.partialTicks = f;

        state.hasContainer = entity instanceof ContainerShip;
        if (entity instanceof ContainerShip containerShip) {
            state.invFillState = containerShip.getInvFillState();
        }

        if (entity instanceof Cannonable cannonShip) {
            state.cannonable = cannonShip;
        }
        if (entity instanceof Bannerable bannerShip) {
            state.bannerable = bannerShip;
        }
        if (entity instanceof Paddleable) {
            state.isPaddleShip = true;
            state.rowingTimeLeft = entity.getRowingTime(0, f);
            state.rowingTimeRight = entity.getRowingTime(1, f);
        }
        if (entity instanceof Sailable sailShip) {
            state.sailable = sailShip;
        }
        if (entity instanceof Shieldable shieldShip) {
            state.shieldable = shieldShip;
        }
    }

    protected abstract ShipModel<T> createBoatModel(EntityRendererProvider.Context context, Ship.Type type);

    protected Identifier getTextureLocation(Ship.Type type) {
        return Identifier.fromNamespaceAndPath(SmallShipsMod.MOD_ID, "textures/entity/ship/" + ShipRenderer.getNameFromType(type) + ".png");
    }

    // Prevent ships from being culled too early by the frustum culler
    @Override
    public boolean shouldRender(T entity, Frustum frustum, double d, double e, double f, float partialTicks) {
        entity.setBoundingBox(entity.getBoundingBox().inflate(4D, 8D, 4D));
        var b = super.shouldRender(entity, frustum, d, e, f, partialTicks);
        entity.setBoundingBox(entity.getBoundingBox().inflate(-4D, -8D, -4D));
        return b;
    }

    @Override
    public void submit(ShipRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
        int packedLight = state.lightCoords;
        Attributes shipAttributes = state.shipAttributes;
        float h = state.hurtTime / ((shipAttributes.maxHealth * state.boundingBoxWidth) / 40.0F);
        float j = state.damage;
        if (j < 0.0F) {
            j = 0.0F;
        } else {
            if (j > shipAttributes.maxHealth * 0.5F) {
                state.level.addParticle(ParticleTypes.LARGE_SMOKE, state.getRandomPosFrom(state.x, 0.5D), state.y + 1.0D, state.getRandomPosFrom(state.z, 0.5D), 0.0D, 0.0D, 0.0D);
            }
        }

        if (h > 0.0F) {
            poseStack.rotate(Axis.XP.rotationDegrees(Mth.sin(h) * h * j / 10.0F * (float) state.hurtDir));
        }

        float k = state.bubbleAngle;
        if (!Mth.equal(k, 0.0F)) {
            poseStack.rotate(new Quaternionf().rotateX(k * Mth.DEG_TO_RAD).rotateZ(k * Mth.DEG_TO_RAD));
        }

        float l = state.waveAngle;
        if (!state.sunken && !Mth.equal(l, 0.0F)) {
            poseStack.rotate(getWaveAngleRotation().rotationDegrees(l));
        }

        Pair<Identifier, ShipModel<T>> pair = this.boatResources.get(state.variant);
        Identifier resourceLocation = pair.getFirst();
        ShipModel<T> shipModel = pair.getSecond();
        poseStack.scale(-1.3F, -1.3F, 1.3F);
        poseStack.rotate(Axis.YP.rotationDegrees(90.0F + 180.0F));
        shipModel.setupAnim(state);

        if (state.cannonable != null) {
            renderCannon(state, poseStack, collector, packedLight);
        }
        if (state.bannerable != null) {
            renderBanner(state, poseStack, collector, packedLight);
        }
        if (state.isPaddleShip) {
            renderPaddle(state, poseStack, collector, packedLight);
        }
        if (state.sailable != null) {
            renderSail(state, poseStack, collector, packedLight);
        }
        if (state.shieldable != null) {
            renderShields(state, poseStack, collector, packedLight);
        }

        collector.submitModelPart(shipModel.root(), poseStack, shipModel.renderType(resourceLocation), packedLight, OverlayTexture.NO_OVERLAY, null);
        poseStack.popPose();

        super.submit(state, poseStack, collector, cameraState);
    }

    private static final ModelPart cannonModel = CannonModel.createBodyLayer().bakeRoot();

    @SuppressWarnings({"unused"})
    private void renderCannon(ShipRenderState state, PoseStack poseStack, @NotNull SubmitNodeCollector collector, int packedLight) {
        for (byte i = 0; i < state.cannonable.getCannonCount(); i++) {
            ShipCannon cannon = new ShipCannon(state.cannonable.self(), state.cannonable.getCannonPosition(i));

            poseStack.pushPose();
            poseStack.rotate(Axis.YN.rotationDegrees(this.getCannonAngleOffset() + cannon.getAngle()));
            poseStack.translate(cannon.isRightSided() ? -cannon.getOffsetX() : cannon.getOffsetX(), -cannon.getOffsetY() + getCannonHeightOffset(), -cannon.getOffsetZ());

            poseStack.scale(0.6F, 0.6F, 0.6F);

            collector.submitModelPart(cannonModel, poseStack, RenderTypes.entitySolid(state.cannonable.getTextureLocation()), packedLight, OverlayTexture.NO_OVERLAY, null);

            poseStack.popPose();
        }
    }

    protected float getCannonAngleOffset() {
        return 0;
    }

    protected float getCannonHeightOffset() {
        return 0;
    }

    @SuppressWarnings("unused")
    private void renderBanner(ShipRenderState state, PoseStack poseStack, @NotNull SubmitNodeCollector collector, int packedLight) {
        ItemStack bannerItemStack = state.bannerable.self().getData(Ship.BANNER);
        if (bannerItemStack.getItem() instanceof BannerItem bannerItem) {
            poseStack.pushPose();
            Bannerable.BannerPosition pos = state.bannerable.getBannerPosition();
            poseStack.rotate(Axis.YP.rotationDegrees(pos.yp));
            poseStack.rotate(Axis.ZP.rotationDegrees(pos.zp));
            poseStack.translate(pos.x + 0.01D, pos.y - 0.1D, pos.z);
            poseStack.scale(0.5F, -0.5F, 0.5F);

            float bannerWaveAngle = state.bannerable.getBannerWaveAngle(state.partialTicks);

            if (!Mth.equal(bannerWaveAngle, 0F)) {
                poseStack.rotate(Axis.ZP.rotationDegrees(bannerWaveAngle * 0.5F));
                poseStack.rotate(Axis.XP.rotationDegrees(bannerWaveAngle));
            }

            collector.submitModelPart(bannerModel, poseStack, RenderTypes.entitySolid(BANNER_BASE_TEX), packedLight, OverlayTexture.NO_OVERLAY, null);
            poseStack.popPose();
        }
    }

    @SuppressWarnings("unused")
    private void renderShields(ShipRenderState state, PoseStack poseStack, @NotNull SubmitNodeCollector collector, int packedLight) {
        for (byte i = 0; i < state.shieldable.getShields().size(); i++) {
            ItemStack shieldItemStack = state.shieldable.getShields().get(i);
            if (shieldItemStack.is(Items.SHIELD)) {
                poseStack.pushPose();
                Shieldable.ShieldPosition pos = state.shieldable.getShieldPosition(i);
                poseStack.translate(pos.x, pos.y, pos.z);
                poseStack.scale(0.8F, -0.8F, -0.8F);
                if (pos.isRightSided) poseStack.rotate(Axis.YP.rotationDegrees(180.0F));
                poseStack.rotate(Axis.XP.rotationDegrees(20.0F));
                poseStack.rotate(Axis.ZP.rotationDegrees(180.0F));

                collector.submitModelPart(shieldModelRoot, poseStack, RenderTypes.entitySolid(SHIELD_BASE_TEX), packedLight, OverlayTexture.NO_OVERLAY, null);
                poseStack.popPose();
            }
        }
    }

    public Axis getWaveAngleRotation() {
        return Axis.ZN;
    }

    @SuppressWarnings({"unused", "EmptyMethod"})
    private void renderPaddle(ShipRenderState state, PoseStack poseStack, @NotNull SubmitNodeCollector collector, int packedLight) {
    }

    private static final Map<Class<? extends Ship>, SailModel> sailModels = new HashMap<>();
    static {
        sailModels.put(CogEntity.class, new CogSailModel());
        sailModels.put(BriggEntity.class, new BriggSailModel());
        sailModels.put(GalleyEntity.class, new GalleySailModel());
        sailModels.put(DrakkarEntity.class, new DrakkarSailModel());
    }

    @SuppressWarnings({"unused"})
    private void renderSail(ShipRenderState state, PoseStack poseStack, @NotNull SubmitNodeCollector collector, int packedLight) {
        SailModel sailModel = sailModels.get(state.sailable.self().getClass());
        sailModel.setupAnim(state);
        Identifier sailTex = SailModel.getSailColor(state.sailable.self().getData(Ship.SAIL_COLOR)).location;
        collector.submitModelPart(sailModel.root(), poseStack, sailModel.renderType(sailTex), packedLight, OverlayTexture.NO_OVERLAY, null);
    }

    public static String getNameFromType(Ship.Type type) {
        return type.getName().replace(":", "/");
    }
}
