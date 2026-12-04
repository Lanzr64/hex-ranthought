package com.lanzr.hexranthought.recipe;

import at.petrak.hexcasting.common.recipe.BrainsweepRecipe;
import at.petrak.hexcasting.common.recipe.ingredient.brainsweep.EntityTypeIngredient;
import com.google.gson.JsonObject;
import com.lanzr.hexranthought.HexRanthought;
import net.minecraft.Util;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

public final class TamedWolfBrainsweepSerializer extends BrainsweepRecipe.Serializer {
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, HexRanthought.ID);
    public static final RegistryObject<TamedWolfBrainsweepSerializer> SERIALIZER =
            SERIALIZERS.register("tamed_wolf_brainsweep", TamedWolfBrainsweepSerializer::new);

    public static void register(IEventBus bus) {
        SERIALIZERS.register(bus);
    }

    @Override
    public BrainsweepRecipe fromJson(ResourceLocation id, JsonObject json) {
        JsonObject base = json.deepCopy();
        base.add("entityIn", new TamedWolfIngredient().serialize());
        return withTamedWolf(super.fromJson(id, base));
    }

    @Override
    public BrainsweepRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
        // The serializer ID carries the taming requirement. The recipe body uses Hex Casting's format.
        return withTamedWolf(super.fromNetwork(id, buffer));
    }

    private static BrainsweepRecipe withTamedWolf(BrainsweepRecipe recipe) {
        return new BrainsweepRecipe(recipe.id(), recipe.blockIn(), new TamedWolfIngredient(),
                recipe.mediaCost(), recipe.result());
    }

    public static final class TamedWolfIngredient extends EntityTypeIngredient {
        private TamedWolfIngredient() {
            super(EntityType.WOLF);
        }

        @Override
        public boolean test(Entity entity, ServerLevel level) {
            return super.test(entity, level) && entity instanceof Wolf wolf && wolf.isTame();
        }

        @Override
        public Component getName() {
            return Component.translatable("hex_ranthought.brainsweep.tamed_wolf");
        }

        @Override
        public List<Component> getTooltip(boolean advanced) {
            return List.of(getName(), getModNameComponent("minecraft"));
        }

        @Override
        public Entity exampleEntity(Level level) {
            Wolf wolf = EntityType.WOLF.create(level);
            if (wolf != null) {
                wolf.setOwnerUUID(Util.NIL_UUID);
                wolf.setTame(true);
            }
            return wolf;
        }

        @Override
        public String getSomeKindOfReasonableIDForEmi() {
            return "hex_ranthought//tamed_wolf";
        }
    }
}
