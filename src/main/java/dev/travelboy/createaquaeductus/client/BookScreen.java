package dev.travelboy.createaquaeductus.client;

import org.cyclops.cyclopscore.infobook.ScreenInfoBook;

import dev.travelboy.createaquaeductus.CreateAquaeductus;
import dev.travelboy.createaquaeductus.book.BookMenu;
import dev.travelboy.createaquaeductus.book.DeAquaeductu;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

/** The open De Aquaeductu: two pages side by side, drawn by Cyclops Core's infobook. */
public class BookScreen extends ScreenInfoBook<BookMenu> {
	public BookScreen(BookMenu menu, Inventory inv, Component title) {
		super(menu, inv, title, DeAquaeductu.get());
	}

	@Override protected int getGuiWidth() { return 283; }
	@Override protected int getGuiHeight() { return 180; }
	@Override protected int getPageWidth() { return 142; }
	@Override protected int getPageYOffset() { return 9; }
	@Override protected int getFootnoteOffsetX() { return -2; }
	@Override protected int getFootnoteOffsetY() { return -8; }
	@Override protected int getPrevNextOffsetY() { return 7; }
	@Override protected int getPrevNextOffsetX() { return 16; }
	@Override protected int getOffsetXForPageBase(int page) { return page == 0 ? 20 : 10; }

	@Override
	public int getTitleColor() {
		return 0x7A3418; // terracotta
	}

	@Override
	public void playPageFlipSound(SoundManager sounds) {
		sounds.play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
	}

	@Override
	public void playPagesFlipSound(SoundManager sounds) {
		sounds.play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 0.9F));
	}

	@Override
	protected ResourceLocation constructGuiTexture() {
		return CreateAquaeductus.id("textures/gui/de_aquaeductu.png");
	}
}
