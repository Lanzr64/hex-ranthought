package com.lanzr.hexranthought.client;

import at.petrak.hexcasting.common.items.storage.ItemFocus;
import com.lanzr.hexranthought.HexRanthought;
import com.lanzr.hexranthought.items.KatanaItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.model.PlayerModel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = HexRanthought.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class HexRanthoughtClient {
    private HexRanthoughtClient() {}

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            var artifact = HexRanthought.ECHO_ARTIFACT.get();
            ItemProperties.register(artifact, ItemFocus.VARIANT_PRED,
                    (stack, level, holder, seed) -> artifact.getVariant(stack));
            ItemProperties.register(HexRanthought.KATANA.get(), new ResourceLocation(HexRanthought.ID, "drawn"),
                    (stack, level, holder, seed) -> KatanaItem.isDrawn(stack) ? 1.0F : 0.0F);
        });
    }

    @SubscribeEvent public static void colors(RegisterColorHandlersEvent.Item event) {
        var artifact = HexRanthought.ECHO_ARTIFACT.get();
        event.register((stack, layer) -> artifact.hasHex(stack) ? 0xFFFFFF : 0x9BAAB0, artifact);
    }

    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(HexRanthought.LIGHTNING_ROD_ARROW.get(), LightningRodArrowRenderer::new);
    }

    @SubscribeEvent public static void katanaKey(RegisterKeyMappingsEvent event) {
        event.register(KatanaClient.TOGGLE);
    }

    @SubscribeEvent public static void katanaModels(ModelEvent.RegisterAdditional event) {
        event.register(KatanaClient.BLADE);
        event.register(KatanaClient.SCABBARD);
    }

    @SubscribeEvent public static void layers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            addRodLayer(renderer, event.getContext());
            if (renderer != null) renderer.addLayer(new KatanaLayer(renderer));
        }
        for (Object renderer : event.getContext().getEntityRenderDispatcher().renderers.values()) {
            if (renderer instanceof LivingEntityRenderer<?, ?> living)
                addRodLayer(living, event.getContext());
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void addRodLayer(LivingEntityRenderer<?, ?> renderer, net.minecraft.client.renderer.entity.EntityRendererProvider.Context context) {
        if (renderer != null && renderer.getModel() instanceof PlayerModel)
            ((LivingEntityRenderer) renderer).addLayer(new LightningRodStuckLayer(context, (LivingEntityRenderer) renderer));
        else if (renderer != null)
            ((LivingEntityRenderer) renderer).addLayer(new GenericLightningRodStuckLayer(context, (LivingEntityRenderer) renderer));
    }

}
