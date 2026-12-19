package rearth.oritech.fabric;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

import java.util.List;

public final class OritechFabricContent {
    private OritechFabricContent() {}

    // Initial Fabric-native migration: 73 plain material/component items declared with
    // DeferredRegister.registerSimpleItem in the upstream 26.1 source.
    // They do not depend on NeoForge behaviour and are the first content
    // group migrated to Fabric's native registry API.
    private static final List<String> MATERIAL_ITEMS = List.of(
            "nickel_ingot",
            "raw_nickel",
            "nickel_clump",
            "small_nickel_clump",
            "nickel_dust",
            "small_nickel_dust",
            "nickel_gem",
            "nickel_nugget",
            "platinum_ingot",
            "raw_platinum",
            "platinum_clump",
            "small_platinum_clump",
            "platinum_dust",
            "small_platinum_dust",
            "platinum_gem",
            "platinum_nugget",
            "iron_clump",
            "small_iron_clump",
            "iron_dust",
            "small_iron_dust",
            "iron_gem",
            "copper_clump",
            "small_copper_clump",
            "copper_dust",
            "small_copper_dust",
            "copper_gem",
            "gold_clump",
            "small_gold_clump",
            "gold_dust",
            "small_gold_dust",
            "gold_gem",
            "adamant_ingot",
            "adamant_dust",
            "biosteel_ingot",
            "biosteel_dust",
            "duratium_ingot",
            "duratium_dust",
            "electrum_ingot",
            "electrum_dust",
            "energite_ingot",
            "energite_dust",
            "steel_ingot",
            "steel_dust",
            "coal_dust",
            "carbon_fibre_strands",
            "enderic_compound",
            "magnetic_coil",
            "clay_catalyst_beads",
            "motor",
            "basic_battery",
            "raw_silicon",
            "silicon",
            "raw_biopolymer",
            "polymer_resin",
            "plastic_sheet",
            "processing_unit",
            "reinforced_carbon_sheet",
            "ion_thruster",
            "advanced_computing_engine",
            "silicon_wafer",
            "enderic_lens",
            "flux_gate",
            "advanced_battery",
            "heisenberg_compensator",
            "packed_wheat",
            "quartz_dust",
            "solid_biofuel",
            "raw_uranium",
            "uranium_gem",
            "small_uranium_dust",
            "uranium_dust",
            "small_plutonium_dust",
            "plutonium_dust"
    );

    public static void registerItems() {
        for (String path : MATERIAL_ITEMS) {
            Registry.register(BuiltInRegistries.ITEM, OritechFabric.id(path), new Item(new Item.Properties()));
        }
    }

    public static int materialItemCount() {
        return MATERIAL_ITEMS.size();
    }
}
