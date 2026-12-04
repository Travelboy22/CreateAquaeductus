package dev.travelboy.createaquaeductus.ponder;

import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;

import dev.travelboy.createaquaeductus.CreateAquaeductus;
import dev.travelboy.createaquaeductus.registry.AqBlocks;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Create's Ponder scenes for every machine and aqueduct piece: hold the Ponder key over an item to watch how it works. */
public class AqPonderPlugin implements PonderPlugin {
	public static final ResourceLocation TAG = ResourceLocation.fromNamespaceAndPath(CreateAquaeductus.MOD_ID, "aqueductus");

	@Override
	public String getModId() {
		return CreateAquaeductus.MOD_ID;
	}

	@Override
	public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
		PonderSceneRegistrationHelper<DeferredHolder<?, ?>> h = helper.withKeyFunction(DeferredHolder::getId);
		h.forComponents(AqBlocks.ARCHIMEDES_SCREW, AqBlocks.ARCHIMEDES_SCREW_SEGMENT)
			.addStoryBoard("archimedes_screw", AqPonderScenes::archimedesScrew, TAG, AllCreatePonderTags.KINETIC_APPLIANCES, AllCreatePonderTags.FLUIDS)
			.addStoryBoard("cistern", AqPonderScenes::cistern, TAG);
		h.forComponents(AqBlocks.CHAIN_PUMP, AqBlocks.CHAIN_PUMP_SEGMENT)
			.addStoryBoard("chain_pump", AqPonderScenes::chainPump, TAG, AllCreatePonderTags.KINETIC_APPLIANCES, AllCreatePonderTags.FLUIDS);
		h.forComponents(AqBlocks.BUCKET_CHAIN, AqBlocks.BUCKET_CHAIN_SEGMENT)
			.addStoryBoard("bucket_chain", AqPonderScenes::bucketChain, TAG, AllCreatePonderTags.KINETIC_APPLIANCES, AllCreatePonderTags.FLUIDS);
		h.forComponents(AqBlocks.NORIA)
			.addStoryBoard("noria", AqPonderScenes::noria, TAG, AllCreatePonderTags.FLUIDS);
		h.forComponents(AqBlocks.AQUEDUCT_CHANNEL)
			.addStoryBoard("aqueduct_channel", AqPonderScenes::channel, TAG, AllCreatePonderTags.FLUIDS);
		h.forComponents(AqBlocks.AQUEDUCT_OUTLET)
			.addStoryBoard("aqueduct_outlet", AqPonderScenes::outlet, TAG, AllCreatePonderTags.FLUIDS);
		h.forComponents(AqBlocks.CISTERN)
			.addStoryBoard("cistern", AqPonderScenes::cistern, TAG, AllCreatePonderTags.FLUIDS)
			.addStoryBoard("aqueduct_channel", AqPonderScenes::channel, TAG);
		h.forComponents(AqBlocks.AQUEDUCT_ARCH)
			.addStoryBoard("aqueduct_arch", AqPonderScenes::arch, TAG, AllCreatePonderTags.DECORATION);
	}

	@Override
	public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
		helper.registerTag(TAG)
			.addToIndex()
			.item(AqBlocks.ARCHIMEDES_SCREW.get(), true, false)
			.title("Aquaeductus")
			.description("Ancient ways to lift water and carry it in aqueducts")
			.register();
		var tag = helper.addToTag(TAG);
		for (DeferredHolder<?, ?> b : new DeferredHolder<?, ?>[] { AqBlocks.ARCHIMEDES_SCREW, AqBlocks.CHAIN_PUMP, AqBlocks.BUCKET_CHAIN,
				AqBlocks.NORIA, AqBlocks.AQUEDUCT_CHANNEL, AqBlocks.AQUEDUCT_OUTLET, AqBlocks.CISTERN, AqBlocks.AQUEDUCT_ARCH })
			tag.add(b.getId());
	}
}
