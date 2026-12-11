package net.stargatenox;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class TooltipItem extends Item {
    private final String[] lines;

    public TooltipItem(Properties props, String... lines) {
        super(props);
        this.lines = lines;
    }

    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        for (String l : this.lines) {
            tooltip.add(Component.literal(l).withStyle(ChatFormatting.GRAY));
        }
    }
}
