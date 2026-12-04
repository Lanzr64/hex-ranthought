package com.lanzr.hexranthought.recipe;

import at.petrak.hexcasting.common.recipe.BrainsweepRecipe;
import com.google.gson.JsonObject;
import io.netty.buffer.Unpooled;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class BrainsweepRecipesTest {
    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        if (Block.BLOCK_STATE_REGISTRY.size() == 0) {
            // Forge populates the packet state IDs when the game registries finish loading.
            BuiltInRegistries.BLOCK.forEach(block ->
                    block.getStateDefinition().getPossibleStates().forEach(Block.BLOCK_STATE_REGISTRY::add));
        }
    }

    @Test
    void loadsAllFiveRecipes() throws IOException {
        BrainsweepRecipe skull = load("wither_skeleton_skull");
        assertTrue(skull.blockIn().test(Blocks.SKELETON_SKULL.defaultBlockState()));
        assertTrue(skull.blockIn().test(Blocks.SKELETON_WALL_SKULL.defaultBlockState()));
        assertFalse(skull.blockIn().test(Blocks.WITHER_SKELETON_SKULL.defaultBlockState()));
        assertEquals("minecraft:wither_skeleton", skull.entityIn().serialize().get("entityType").getAsString());
        assertEquals(Blocks.WITHER_SKELETON_SKULL, skull.result().getBlock());

        BrainsweepRecipe ancientDebris = load("ancient_debris");
        assertTrue(ancientDebris.blockIn().test(Blocks.NETHER_WART_BLOCK.defaultBlockState()));
        assertEquals("minecraft:piglin", ancientDebris.entityIn().serialize().get("entityType").getAsString());
        assertEquals(Blocks.ANCIENT_DEBRIS, ancientDebris.result().getBlock());

        BrainsweepRecipe quenchedAllay = load("quenched_allay");
        assertTrue(quenchedAllay.blockIn().test(Blocks.BUDDING_AMETHYST.defaultBlockState()));
        assertInstanceOf(TamedWolfBrainsweepSerializer.TamedWolfIngredient.class, quenchedAllay.entityIn());
        assertEquals("hexcasting:quenched_allay", readRecipe("quenched_allay").getAsJsonObject("result")
                .get("name").getAsString());

        BrainsweepRecipe cryingObsidian = load("crying_obsidian");
        assertTrue(cryingObsidian.blockIn().test(Blocks.BLUE_ICE.defaultBlockState()));
        assertEquals("minecraft:blaze", cryingObsidian.entityIn().serialize().get("entityType").getAsString());
        assertEquals(Blocks.CRYING_OBSIDIAN, cryingObsidian.result().getBlock());

        BrainsweepRecipe bookshelf = load("bookshelf");
        assertEquals("minecraft:planks", bookshelf.blockIn().serialize().get("tag").getAsString());
        JsonObject librarian = bookshelf.entityIn().serialize();
        assertEquals("villager", librarian.get("type").getAsString());
        assertEquals(new ResourceLocation("minecraft:librarian"),
                new ResourceLocation(librarian.get("profession").getAsString()));
        assertEquals(1, librarian.get("minLevel").getAsInt());
        assertEquals(Blocks.BOOKSHELF, bookshelf.result().getBlock());
    }

    @Test
    void keepsTamedWolfIngredientAfterPacketRoundTrip() throws IOException {
        BrainsweepRecipe recipe = load("quenched_allay");
        TamedWolfBrainsweepSerializer serializer = new TamedWolfBrainsweepSerializer();
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            serializer.toNetwork(buffer, recipe);
            BrainsweepRecipe decoded = serializer.fromNetwork(recipe.id(), buffer);
            var ingredient = assertInstanceOf(TamedWolfBrainsweepSerializer.TamedWolfIngredient.class,
                    decoded.entityIn());
            assertEquals(EntityType.WOLF, ingredient.entityType);
            assertEquals(recipe.result(), decoded.result());
            assertEquals(recipe.mediaCost(), decoded.mediaCost());
            assertFalse(buffer.isReadable());
        } finally {
            buffer.release();
        }
    }

    private static BrainsweepRecipe load(String name) throws IOException {
        JsonObject json = readRecipe(name);
        ResourceLocation id = new ResourceLocation("hex_ranthought", "brainsweep/" + name);
        if ("hex_ranthought:tamed_wolf_brainsweep".equals(json.get("type").getAsString())) {
            // JUnit bootstraps vanilla registries; the mod's result block is checked in the JSON above.
            json.getAsJsonObject("result").addProperty("name", "minecraft:amethyst_block");
            return new TamedWolfBrainsweepSerializer().fromJson(id, json);
        }
        return new BrainsweepRecipe.Serializer().fromJson(id, json);
    }

    private static JsonObject readRecipe(String name) throws IOException {
        String path = "/data/hex_ranthought/recipes/brainsweep/" + name + ".json";
        try (InputStream input = BrainsweepRecipesTest.class.getResourceAsStream(path)) {
            if (input == null) {
                throw new IOException("Missing recipe resource " + path);
            }
            return GsonHelper.parse(new InputStreamReader(input, StandardCharsets.UTF_8));
        }
    }
}
