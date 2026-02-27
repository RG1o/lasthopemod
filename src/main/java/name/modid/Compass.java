package name.modid;

import net.fabricmc.api.ModInitializer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Compass implements ModInitializer {
	public static final String MOD_ID = "compass";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		PlayerClickRegistry.register();
		InspectStick.register();
		LOGGER.info("піпіска");
	}
}