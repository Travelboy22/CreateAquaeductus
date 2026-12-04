package dev.travelboy.createaquaeductus.book;

import dev.travelboy.createaquaeductus.CreateAquaeductus;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.cyclops.cyclopscore.infobook.IInfoBookRegistry;
import org.cyclops.cyclopscore.infobook.InfoBookRegistry;
import org.cyclops.cyclopscore.init.ModBase;
import org.cyclops.cyclopscore.proxy.ClientProxyComponent;
import org.cyclops.cyclopscore.proxy.CommonProxyComponent;
import org.cyclops.cyclopscore.proxy.IClientProxy;
import org.cyclops.cyclopscore.proxy.ICommonProxy;

/**
 * The Cyclops Core side of Create: Aquaeductus, used only for De Aquaeductu: Cyclops Core's infobook belongs to
 * a "mod" object and loads the book's XML through that object's class, so the book needs one from this jar.
 */
public class BookMod extends ModBase<BookMod> {
    public static final String BOOK_PATH = "/data/" + CreateAquaeductus.MOD_ID + "/info/de_aquaeductu.xml";
    private static BookMod instance;

    public BookMod(IEventBus modBus) {
        super(CreateAquaeductus.MOD_ID, i -> instance = i, modBus);
        getRegistryManager().addRegistry(IInfoBookRegistry.class, new InfoBookRegistry());
    }

    public static BookMod get() {
        return instance;
    }

    @Override
    protected void setup(FMLCommonSetupEvent event) {
        super.setup(event);
        getRegistryManager().getRegistry(IInfoBookRegistry.class).registerInfoBook(DeAquaeductu.get(), BOOK_PATH);
    }

    @Override
    protected void onRegisterCommands(RegisterCommandsEvent event) {
        // no commands
    }

    @Override
    protected IClientProxy constructClientProxy() {
        return new ClientProxyComponent(new CommonProxyComponent() {
            @Override
            public ModBase getMod() {
                return instance;
            }
        }) {
            @Override
            public ModBase getMod() {
                return instance;
            }
        };
    }

    @Override
    protected ICommonProxy constructCommonProxy() {
        return new CommonProxyComponent() {
            @Override
            public ModBase getMod() {
                return instance;
            }
        };
    }
}
