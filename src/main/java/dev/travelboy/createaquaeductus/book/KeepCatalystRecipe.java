package dev.travelboy.createaquaeductus.book;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.core.NonNullList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraft.world.item.crafting.ShapelessRecipe;

/**
 * A shapeless crafting recipe that gives back one of its ingredients, the catalyst, like the milk buckets in a cake:
 * the result is crafted and the catalyst stays in the crafting grid. Used for De Aquaeductu (a book plus any
 * item tagged {@code createaquaeductus:guide_catalysts} makes the Patchouli book).
 */
public class KeepCatalystRecipe extends ShapelessRecipe {
	final String group;
	final CraftingBookCategory category;
	final ItemStack result;
	final NonNullList<Ingredient> ingredients;
	final Ingredient catalyst;
	/** Optional Patchouli book id: when set, the result is {@code PatchouliAPI.get().getBookStack(book)}. */
	@org.jetbrains.annotations.Nullable
	final ResourceLocation book;

	public KeepCatalystRecipe(ResourceLocation id, String group, CraftingBookCategory category, ItemStack result, NonNullList<Ingredient> ingredients, Ingredient catalyst,
			@org.jetbrains.annotations.Nullable ResourceLocation book) {
		super(id, group, category, result, ingredients);
		this.book = book;
		this.group = group;
		this.category = category;
		this.result = result;
		this.ingredients = ingredients;
		this.catalyst = catalyst;
	}

	@Override
	public NonNullList<ItemStack> getRemainingItems(CraftingContainer input) {
		NonNullList<ItemStack> remaining = super.getRemainingItems(input);
		for (int i = 0; i < input.getContainerSize(); i++) {
			ItemStack stack = input.getItem(i);
			if (!stack.isEmpty() && catalyst.test(stack)) {
				remaining.set(i, stack.copyWithCount(1));
				break;
			}
		}
		return remaining;
	}

	@Override
	public ItemStack assemble(CraftingContainer input, net.minecraft.core.RegistryAccess registries) {
		return book != null ? vazkii.patchouli.api.PatchouliAPI.get().getBookStack(book) : super.assemble(input, registries);
	}

	@Override
	public ItemStack getResultItem(net.minecraft.core.RegistryAccess registries) {
		return book != null ? vazkii.patchouli.api.PatchouliAPI.get().getBookStack(book) : super.getResultItem(registries);
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return AqBook.KEEP_CATALYST_SERIALIZER.get();
	}

	public static class Serializer implements RecipeSerializer<KeepCatalystRecipe> {
		@Override
		public KeepCatalystRecipe fromJson(ResourceLocation id, JsonObject json) {
			String group = GsonHelper.getAsString(json, "group", "");
			CraftingBookCategory category = CraftingBookCategory.CODEC.byName(GsonHelper.getAsString(json, "category", null), CraftingBookCategory.MISC);
			JsonArray arr = GsonHelper.getAsJsonArray(json, "ingredients");
			NonNullList<Ingredient> ings = NonNullList.create();
			for (int i = 0; i < arr.size(); i++) {
				Ingredient ing = Ingredient.fromJson(arr.get(i), false);
				if (!ing.isEmpty()) ings.add(ing);
			}
			if (ings.isEmpty()) throw new JsonParseException("No ingredients");
			if (ings.size() > 9) throw new JsonParseException("Too many ingredients");
			ItemStack result = CraftingHelper.getItemStack(GsonHelper.getAsJsonObject(json, "result"), true, true);
			Ingredient catalyst = Ingredient.fromJson(json.get("catalyst"), false);
			ResourceLocation book = json.has("book") ? new ResourceLocation(GsonHelper.getAsString(json, "book")) : null;
			return new KeepCatalystRecipe(id, group, category, result, ings, catalyst, book);
		}

		@Override
		public KeepCatalystRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
			String group = buf.readUtf();
			CraftingBookCategory category = buf.readEnum(CraftingBookCategory.class);
			int n = buf.readVarInt();
			NonNullList<Ingredient> ings = NonNullList.withSize(n, Ingredient.EMPTY);
			for (int k = 0; k < n; k++) ings.set(k, Ingredient.fromNetwork(buf));
			ItemStack result = buf.readItem();
			Ingredient catalyst = Ingredient.fromNetwork(buf);
			ResourceLocation book = buf.readBoolean() ? buf.readResourceLocation() : null;
			return new KeepCatalystRecipe(id, group, category, result, ings, catalyst, book);
		}

		@Override
		public void toNetwork(FriendlyByteBuf buf, KeepCatalystRecipe r) {
			buf.writeUtf(r.group);
			buf.writeEnum(r.category);
			buf.writeVarInt(r.ingredients.size());
			for (Ingredient ing : r.ingredients) ing.toNetwork(buf);
			buf.writeItem(r.result);
			r.catalyst.toNetwork(buf);
			buf.writeBoolean(r.book != null);
			if (r.book != null)
				buf.writeResourceLocation(r.book);
		}
	}
}
