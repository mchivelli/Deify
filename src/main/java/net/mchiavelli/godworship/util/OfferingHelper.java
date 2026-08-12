package net.mchiavelli.godworship.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

public final class OfferingHelper {

    private OfferingHelper() {
    }

    public static boolean isValidOffering(ItemStack offering, List<ResourceLocation> requiredItems) {
        if (offering.isEmpty()) {
            return false;
        }
        if (requiredItems.isEmpty()) {
            return true;
        }

        ResourceLocation offeringId = ForgeRegistries.ITEMS.getKey(offering.getItem());
        if (offeringId == null) {
            return false;
        }

        for (ResourceLocation required : requiredItems) {
            if (required.equals(offeringId)) {
                return true;
            }
            if (isPillagerBannerRequirement(required) && isPillagerBanner(offering)) {
                return true;
            }
        }

        return false;
    }

    private static boolean isPillagerBannerRequirement(ResourceLocation required) {
        if (!"minecraft".equals(required.getNamespace())) {
            return false;
        }
        String path = required.getPath();
        return "pillager_banner".equals(path) || "ominous_banner".equals(path);
    }

    private static boolean isPillagerBanner(ItemStack stack) {
        if (!stack.is(Items.WHITE_BANNER)) {
            return false;
        }

        CompoundTag display = stack.getTagElement("display");
        if (display != null && display.contains("Name", Tag.TAG_STRING)
                && display.getString("Name").contains("block.minecraft.ominous_banner")) {
            return true;
        }

        CompoundTag blockEntityTag = BlockItem.getBlockEntityData(stack);
        if (blockEntityTag == null || !blockEntityTag.contains("Patterns", Tag.TAG_LIST)) {
            return false;
        }

        ListTag patterns = blockEntityTag.getList("Patterns", Tag.TAG_COMPOUND);
        return patterns.size() >= 8;
    }
}
