package dev.travelboy.createaquaeductus.registry;

import dev.travelboy.createaquaeductus.CreateAquaeductus;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** The mod's creative tab. */
public final class AqCreativeTab {
	private AqCreativeTab() {}

	public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB,
		CreateAquaeductus.MOD_ID);

	public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
		.title(Component.translatable("itemGroup.createaquaeductus"))
		.icon(() -> new ItemStack(AqBlocks.ARCHIMEDES_SCREW.get()))
		.displayItems((params, out) -> AqBlocks.ITEMS.getEntries().forEach(i -> out.accept(i.get())))
		.build());
}
