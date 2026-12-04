package dev.travelboy.createaquaeductus.registry;

import java.util.function.Supplier;

import dev.travelboy.createaquaeductus.CreateAquaeductus;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class AqCreativeTab {
	private AqCreativeTab() {}

	public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB,
		CreateAquaeductus.MOD_ID);

	public static final Supplier<CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
		.title(Component.translatable("itemGroup.createaquaeductus"))
		.icon(() -> new ItemStack(AqBlocks.ARCHIMEDES_SCREW.get()))
		.displayItems((params, out) -> {
			out.accept(dev.travelboy.createaquaeductus.book.AqBook.DE_AQUAEDUCTU.get());
			AqBlocks.ITEMS.getEntries().forEach(i -> out.accept(i.get()));
		})
		.build());
}
