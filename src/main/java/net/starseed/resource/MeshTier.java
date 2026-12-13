package net.starseed.resource;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.starseed.StarseedSkies;

/** The meshes a sieve can hold, and how much likelier each makes every find than a string mesh does. */
public enum MeshTier implements StringRepresentable {
    STRING("string", 1.0), FLINT("flint", 1.25), IRON("iron", 1.5), DIAMOND("diamond", 2.0);

    private final String name;
    public final double strength;

    MeshTier(String name, double strength) {
        this.name = name;
        this.strength = strength;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public Item item() {
        return BuiltInRegistries.ITEM.getValue(StarseedSkies.id(name + "_mesh"));
    }

    /** The mesh a stack is, or null if it is none. */
    public static MeshTier of(ItemStack stack) {
        for (MeshTier tier : values()) {
            if (stack.is(tier.item())) return tier;
        }
        return null;
    }
}
