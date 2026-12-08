package com.lanzr.hexranthought.recipe;

import at.petrak.hexcasting.common.recipe.BrainsweepRecipe;
import com.google.gson.JsonObject;
import net.minecraft.SharedConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class BrainsweepRecipesTest {
    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void loadsEnabledRecipes() throws IOException {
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
    void excludesArchivedWolfRecipeFromGameResources() {
        assertNull(BrainsweepRecipesTest.class.getResource(
                "/data/hex_ranthought/recipes/brainsweep/quenched_allay.json"));
    }

    private static BrainsweepRecipe load(String name) throws IOException {
        JsonObject json = readRecipe(name);
        ResourceLocation id = new ResourceLocation("hex_ranthought", "brainsweep/" + name);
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
