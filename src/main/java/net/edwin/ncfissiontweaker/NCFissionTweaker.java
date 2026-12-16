package net.edwin.ncfissiontweaker;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(modid = Tags.MOD_ID, name = Tags.MOD_NAME, version = Tags.VERSION,
        // NCO runs nc_preinit during its preInit, after CraftTweaker registers the Zen classes.
        dependencies = "required-after:crafttweaker;required-after:mixinbooter;required-before:nuclearcraft@[2o.9.6,)")
public class NCFissionTweaker {

    public static final Logger LOGGER = LogManager.getLogger(Tags.MOD_NAME);

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        LOGGER.info("Initializing {}", Tags.MOD_NAME);
    }

}
