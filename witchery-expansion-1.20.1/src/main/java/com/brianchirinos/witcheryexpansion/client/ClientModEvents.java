package com.brianchirinos.witcheryexpansion.client;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.coven.SupremeWitchSavedData;
import com.brianchirinos.witcheryexpansion.entity.*;
import com.brianchirinos.witcheryexpansion.item.MirrorArmorItem;
import com.brianchirinos.witcheryexpansion.item.ModItems;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.network.ToggleMorphPacket;
import com.brianchirinos.witcheryexpansion.path.ActiveMorph;
import com.brianchirinos.witcheryexpansion.path.MorphManager;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.WitchModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import java.util.EnumMap;
import java.util.Map;

/**
 * Client-side entity renderers, live 3rd-person Animagus/Vampire/Werewolf/Smoke player morph rendering,
 * Keybinds ('G' Grimoire, 'V' Quick Morph), armor tinting, and Supreme Witch aura.
 */
public final class ClientModEvents {
    public static final KeyMapping OPEN_GRIMOIRE_KEY = new KeyMapping(
            "key.witchery_expansion.open_grimoire",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            "key.categories.witchery_expansion"
    );

    public static final KeyMapping TOGGLE_MORPH_KEY = new KeyMapping(
            "key.witchery_expansion.toggle_morph",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            "key.categories.witchery_expansion"
    );

    public static final KeyMapping ACTIVATE_RELIC_KEY = new KeyMapping(
            "key.witchery_expansion.activate_curio_relic",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Z,
            "key.categories.witchery_expansion"
    );

    private static final Map<ActiveMorph, LivingEntity> PROXY_MORPH_ENTITIES = new EnumMap<>(ActiveMorph.class);

    private ClientModEvents() {
    }

    @Mod.EventBusSubscriber(modid = WitcheryExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBusEvents {
        private static final ResourceLocation VANILLA_WITCH_TEX = new ResourceLocation("minecraft", "textures/entity/witch.png");
        private static final ResourceLocation CLONE_TEX = new ResourceLocation("minecraft", "textures/entity/steve.png");

        @SubscribeEvent
        public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(FlyingMortarModel.LAYER_LOCATION, FlyingMortarModel::createBodyLayer);
        }

        @SubscribeEvent
        public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
            event.register(OPEN_GRIMOIRE_KEY);
            event.register(TOGGLE_MORPH_KEY);
            event.register(ACTIVATE_RELIC_KEY);
        }

        @SubscribeEvent
        public static void registerGuiOverlays(net.minecraftforge.client.event.RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("symbology_runic_hud", SymbologyClientHandler.RUNIC_HUD_OVERLAY);
        }

        @SubscribeEvent
        public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
            event.register((stack, tintIndex) -> tintIndex > 0 ? -1 : ((MirrorArmorItem) stack.getItem()).getColor(stack),
                    ModItems.INQUISITOR_CLOAK.get(),
                    ModItems.MIRROR_HELMET.get(),
                    ModItems.MIRROR_CHESTPLATE.get());
        }

        @SubscribeEvent
        public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(
                    com.brianchirinos.witcheryexpansion.block.ModBlocks.APOTHECARY_BE.get(),
                    ApothecaryBlockEntityRenderer::new);
            event.registerEntityRenderer(ModEntities.CUSTOM_BREW.get(), ThrownItemRenderer::new);
            event.registerEntityRenderer(ModEntities.SEAT.get(), NoopRenderer::new);
            event.registerEntityRenderer(ModEntities.FLYING_MORTAR.get(), MortarRenderer::new);

            event.registerEntityRenderer(ModEntities.RIVAL_WITCH.get(), ctx ->
                    new MobRenderer<RivalWitchEntity, WitchModel<RivalWitchEntity>>(
                            ctx, new WitchModel<>(ctx.bakeLayer(ModelLayers.WITCH)), 0.5f) {
                        @Override
                        protected void scale(RivalWitchEntity entity, PoseStack poseStack, float partialTickTime) {
                            float s = entity.isMatriarch() ? 1.08f : 0.9375f;
                            poseStack.scale(s, s, s);
                        }

                        @Override
                        public ResourceLocation getTextureLocation(RivalWitchEntity entity) {
                            return VANILLA_WITCH_TEX;
                        }
                    });

            event.registerEntityRenderer(ModEntities.WHITE_AUROR.get(), WhiteAurorProxyRenderer::new);

            event.registerEntityRenderer(ModEntities.OCCULT_MERCHANT.get(), ctx ->
                    new MobRenderer<OccultMerchantEntity, WitchModel<OccultMerchantEntity>>(
                            ctx, new WitchModel<>(ctx.bakeLayer(ModelLayers.WITCH)), 0.5f) {
                        @Override
                        public ResourceLocation getTextureLocation(OccultMerchantEntity entity) {
                            return VANILLA_WITCH_TEX;
                        }
                    });

            event.registerEntityRenderer(ModEntities.COVEN_SISTER.get(), ctx ->
                    new MobRenderer<CovenSisterEntity, WitchModel<CovenSisterEntity>>(
                            ctx, new WitchModel<>(ctx.bakeLayer(ModelLayers.WITCH)), 0.5f) {
                        @Override
                        public ResourceLocation getTextureLocation(CovenSisterEntity entity) {
                            return VANILLA_WITCH_TEX;
                        }
                    });

            event.registerEntityRenderer(ModEntities.MIRROR_CLONE.get(), ctx ->
                    new HumanoidMobRenderer<MirrorCloneEntity, HumanoidModel<MirrorCloneEntity>>(
                            ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER)), 0.5f) {
                        @Override
                        public ResourceLocation getTextureLocation(MirrorCloneEntity entity) {
                            if (entity.hasCustomName() && entity.level() != null) {
                                String cname = entity.getCustomName().getString();
                                if (cname.startsWith("Reflejo de ")) {
                                    String targetName = cname.substring("Reflejo de ".length());
                                    for (Player p : entity.level().players()) {
                                        if (p instanceof AbstractClientPlayer acp
                                                && p.getScoreboardName().equalsIgnoreCase(targetName)) {
                                            return acp.getSkinTextureLocation();
                                        }
                                    }
                                }
                            }
                            return CLONE_TEX;
                        }
                    });

            event.registerEntityRenderer(ModEntities.RIVAL_FAMILIAR.get(), RivalFamiliarProxyRenderer::new);
        }
    }

    @Mod.EventBusSubscriber(modid = WitcheryExpansion.MOD_ID, value = Dist.CLIENT)
    public static final class ForgeBusEvents {

        @SubscribeEvent
        public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
            Player player = event.getEntity();
            ActiveMorph morph = MorphManager.getMorph(player);
            if (morph == ActiveMorph.HUMAN) return;

            // Hide default human body mesh!
            event.setCanceled(true);

            // Mist & Smoke Flight forms render purely as particle clouds (no solid body!)
            if (morph == ActiveMorph.VAMPIRE_MIST
                    || morph == ActiveMorph.SPIRIT_SMOKE_AUROR
                    || morph == ActiveMorph.SPIRIT_SMOKE_DEMENTOR) {
                return;
            }

            LivingEntity proxy = getOrCreateProxy(morph, player);
            if (proxy == null) return;

            proxy.tickCount = player.tickCount;
            proxy.yBodyRot = player.yBodyRot;
            proxy.yBodyRotO = player.yBodyRotO;
            proxy.yHeadRot = player.yHeadRot;
            proxy.yHeadRotO = player.yHeadRotO;
            proxy.setYRot(player.getYRot());
            proxy.setXRot(player.getXRot());
            proxy.walkAnimation.setSpeed(player.walkAnimation.speed());

            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            if (morph == ActiveMorph.WEREWOLF_BEAST) {
                pose.scale(1.35f, 1.45f, 1.35f);
            }
            float yaw = Mth.lerp(event.getPartialTick(), player.yRotO, player.getYRot());
            Minecraft.getInstance().getEntityRenderDispatcher().render(
                    proxy, 0.0, 0.0, 0.0, yaw, event.getPartialTick(),
                    pose, event.getMultiBufferSource(), event.getPackedLight());
            pose.popPose();
        }

        private static LivingEntity getOrCreateProxy(ActiveMorph morph, Player player) {
            LivingEntity existing = PROXY_MORPH_ENTITIES.get(morph);
            if (existing != null && existing.level() == player.level()) {
                return existing;
            }
            PROXY_MORPH_ENTITIES.clear();
            LivingEntity created = switch (morph) {
                case ANIMAGUS_OWL -> EntityType.PARROT.create(player.level());
                case ANIMAGUS_CAT -> EntityType.CAT.create(player.level());
                case ANIMAGUS_STAG -> EntityType.HORSE.create(player.level());
                case ANIMAGUS_GRIM, WEREWOLF_WOLF, WEREWOLF_BEAST -> EntityType.WOLF.create(player.level());
                case ANIMAGUS_SALAMANDER -> EntityType.AXOLOTL.create(player.level());
                case VAMPIRE_BAT -> EntityType.BAT.create(player.level());
                default -> null;
            };
            if (created != null) {
                PROXY_MORPH_ENTITIES.put(morph, created);
            }
            return created;
        }

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();

            SymbologyClientHandler.onClientTick();

            while (OPEN_GRIMOIRE_KEY.consumeClick()) {
                if (mc.player != null && mc.screen == null) {
                    mc.setScreen(new GrimoireScreen());
                }
            }

            while (TOGGLE_MORPH_KEY.consumeClick()) {
                if (mc.player != null && mc.screen == null) {
                    ModNetwork.CHANNEL.sendToServer(new ToggleMorphPacket());
                }
            }

            while (ACTIVATE_RELIC_KEY.consumeClick()) {
                if (mc.player != null && mc.screen == null) {
                    ModNetwork.CHANNEL.sendToServer(new com.brianchirinos.witcheryexpansion.network.ActivateCurioRelicPacket());
                }
            }

            if (mc.level == null || mc.isPaused()) return;

            for (Player p : mc.level.players()) {
                if (p.tickCount % 3 != 0) continue;
                com.brianchirinos.witcheryexpansion.capability.MagicDataProvider.get(p).ifPresent(d -> {
                    if (!d.isGrandMasterSpecialist() || !d.isAuraEnabled()) return;
                    int c = d.getEffectiveAuraColor();
                    Vector3f rgb = new Vector3f(((c >> 16) & 0xFF) / 255f, ((c >> 8) & 0xFF) / 255f, (c & 0xFF) / 255f);
                    DustParticleOptions dust = new DustParticleOptions(rgb, 1.1f);
                    int count = Math.max(1, d.getAuraDensity());
                    for (int i = 0; i < count; i++) {
                        double angle = (p.tickCount * 0.12) + (i * Math.PI * 2.0 / count);
                        double ox = Math.cos(angle) * 0.65;
                        double oz = Math.sin(angle) * 0.65;
                        double oy = 0.2 + mc.level.random.nextDouble() * 1.5;
                        mc.level.addParticle(dust, p.getX() + ox, p.getY() + oy, p.getZ() + oz, 0, 0.02, 0);
                    }
                });
            }
        }
    }

    private static class NoopRenderer<T extends SeatEntity> extends EntityRenderer<T> {
        protected NoopRenderer(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return new ResourceLocation("minecraft", "textures/misc/white.png");
        }
    }

    private static class WhiteAurorProxyRenderer extends EntityRenderer<WhiteAurorEntity> {
        private static final ResourceLocation FALLBACK_TEX = new ResourceLocation("minecraft", "textures/entity/illager/evoker.png");
        private LivingEntity proxy;

        protected WhiteAurorProxyRenderer(EntityRendererProvider.Context ctx) {
            super(ctx);
            this.shadowRadius = 0.5f;
        }

        @Override
        public void render(WhiteAurorEntity entity, float yaw, float partialTicks, PoseStack poseStack,
                           MultiBufferSource buffer, int packedLight) {
            if (proxy == null || proxy.level() != entity.level()) {
                proxy = EntityType.EVOKER.create(entity.level());
            }
            if (proxy != null) {
                proxy.tickCount = entity.tickCount;
                proxy.yBodyRot = entity.yBodyRot;
                proxy.yBodyRotO = entity.yBodyRotO;
                proxy.yHeadRot = entity.yHeadRot;
                proxy.yHeadRotO = entity.yHeadRotO;
                proxy.setYRot(entity.getYRot());
                proxy.setXRot(entity.getXRot());
                proxy.walkAnimation.setSpeed(entity.walkAnimation.speed());
                poseStack.pushPose();
                Minecraft.getInstance().getEntityRenderDispatcher().render(
                        proxy, 0.0, 0.0, 0.0, yaw, partialTicks, poseStack, buffer, packedLight);
                poseStack.popPose();
            }
            super.render(entity, yaw, partialTicks, poseStack, buffer, packedLight);
        }

        @Override
        public ResourceLocation getTextureLocation(WhiteAurorEntity entity) {
            return FALLBACK_TEX;
        }
    }

    private static class RivalFamiliarProxyRenderer extends EntityRenderer<RivalFamiliarEntity> {
        private static final ResourceLocation FALLBACK_TEX = new ResourceLocation("minecraft", "textures/entity/frog/temperate_frog.png");
        private final Map<Integer, LivingEntity> proxies = new java.util.HashMap<>();

        protected RivalFamiliarProxyRenderer(EntityRendererProvider.Context ctx) {
            super(ctx);
            this.shadowRadius = 0.35f;
        }

        @Override
        public void render(RivalFamiliarEntity entity, float yaw, float partialTicks, PoseStack poseStack,
                           MultiBufferSource buffer, int packedLight) {
            int type = entity.getFamiliarType();
            LivingEntity proxy = proxies.get(type);
            if (proxy == null || proxy.level() != entity.level()) {
                proxy = switch (type) {
                    case RivalFamiliarEntity.TYPE_OWL -> EntityType.PARROT.create(entity.level());
                    case RivalFamiliarEntity.TYPE_CAT -> EntityType.CAT.create(entity.level());
                    default -> EntityType.FROG.create(entity.level());
                };
                if (proxy != null) proxies.put(type, proxy);
            }
            if (proxy != null) {
                proxy.tickCount = entity.tickCount;
                proxy.yBodyRot = entity.yBodyRot;
                proxy.yBodyRotO = entity.yBodyRotO;
                proxy.yHeadRot = entity.yHeadRot;
                proxy.yHeadRotO = entity.yHeadRotO;
                proxy.setYRot(entity.getYRot());
                proxy.setXRot(entity.getXRot());
                proxy.walkAnimation.setSpeed(entity.walkAnimation.speed());
                poseStack.pushPose();
                float s = type == RivalFamiliarEntity.TYPE_OWL ? 1.15f : 1.05f;
                poseStack.scale(s, s, s);
                Minecraft.getInstance().getEntityRenderDispatcher().render(
                        proxy, 0.0, 0.0, 0.0, yaw, partialTicks, poseStack, buffer, packedLight);
                poseStack.popPose();
            }
            super.render(entity, yaw, partialTicks, poseStack, buffer, packedLight);
        }

        @Override
        public ResourceLocation getTextureLocation(RivalFamiliarEntity entity) {
            return FALLBACK_TEX;
        }
    }

    private static class MortarRenderer extends EntityRenderer<FlyingMortarEntity> {
        private static final ResourceLocation TEX =
                new ResourceLocation(WitcheryExpansion.MOD_ID, "textures/entity/flyingmortar.png");
        private final FlyingMortarModel model;

        protected MortarRenderer(EntityRendererProvider.Context ctx) {
            super(ctx);
            this.model = new FlyingMortarModel(ctx.bakeLayer(FlyingMortarModel.LAYER_LOCATION));
            this.shadowRadius = 0.55f;
        }

        @Override
        public void render(FlyingMortarEntity entity, float yaw, float partialTicks, PoseStack poseStack,
                           MultiBufferSource buffer, int packedLight) {
            poseStack.pushPose();
            poseStack.translate(0.0, 1.5, 0.0);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
            poseStack.scale(-1.0F, -1.0F, 1.0F);
            VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEX));
            this.model.renderToBuffer(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
            poseStack.popPose();
            super.render(entity, yaw, partialTicks, poseStack, buffer, packedLight);
        }

        @Override
        public ResourceLocation getTextureLocation(FlyingMortarEntity entity) {
            return TEX;
        }
    }
}
