package name.modid;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

@SuppressWarnings("unused")
public class LastHopeIcons {

    public static final ResourceLocation FONT_ID = ResourceLocation.fromNamespaceAndPath("lasthope", "default");

    public static final String LOGO    = "Â";
    public static final String ICON_1  = "Σ";
    public static final String ICON_2  = "ο";
    public static final String ICON_3  = "©";
    public static final String ICON_11 = "☻";
    public static final String ICON_22 = "۞";
    public static final String ICON_33 = "۩";
    public static final String ICON_44 = "ε";
    public static final String ICON_55 = "\u0321";
    public static final String ICON_66 = "\u0328";
    public static final String ICON_77 = "\u0304";
    public static final String ICON_88 = "☎";
    public static final String ICON_10  = "⏳";
    public static final String ICON_111 = "⌛";
    public static final String ICON_1_2 = "ⓨ";
    public static final String ICON_1_3 = "ⓣ";

    public static MutableComponent get(String iconChar) {
        return Component.literal(iconChar).withStyle(Style.EMPTY.withFont(new FontDescription.Resource(FONT_ID)));
    }
}