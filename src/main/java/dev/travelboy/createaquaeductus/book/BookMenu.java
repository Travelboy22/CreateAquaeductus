package dev.travelboy.createaquaeductus.book;

import org.cyclops.cyclopscore.inventory.container.InventoryContainer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;

/** The (empty) menu behind the open book. */
public class BookMenu extends InventoryContainer {
	public BookMenu(int id, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
		this(id, playerInventory);
	}

	public BookMenu(int id, Inventory playerInventory) {
		super(AqBook.MENU.get(), id, playerInventory, new SimpleContainer(0));
	}

	@Override
	protected int getSizeInventory() {
		return 0;
	}
}
