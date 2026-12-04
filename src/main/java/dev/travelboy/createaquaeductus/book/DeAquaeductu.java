package dev.travelboy.createaquaeductus.book;

import org.cyclops.cyclopscore.infobook.InfoBook;

/** De Aquaeductu, named after Frontinus' book on the aqueducts of Rome. Shown with Cyclops Core's infobook. */
public class DeAquaeductu extends InfoBook {
	private static DeAquaeductu instance;

	private DeAquaeductu() {
		super(BookMod.get(), 2, "https://github.com/Travelboy22");
	}

	public static synchronized DeAquaeductu get() {
		if (instance == null)
			instance = new DeAquaeductu();
		return instance;
	}
}
