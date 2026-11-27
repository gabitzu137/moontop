package ro.mooncity.moonrp.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class ClientKeys {
    public static final String CATEGORY = "key.categories.moonrp";
    public static final KeyMapping SELL = new KeyMapping("key.moonrp.sell", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, CATEGORY);
    public static final KeyMapping ACCEPT = new KeyMapping("key.moonrp.accept", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Y, CATEGORY);
    public static final KeyMapping DENY = new KeyMapping("key.moonrp.deny", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, CATEGORY);
}
