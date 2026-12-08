package fr.lotaku.radiantisles;

import fr.lotaku.radiantisles.world.IslandChunkGenerator;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class RadiantIslesMod implements ModInitializer {
    public static final String MOD_ID = "radiant_isles";
    public static final String VERSION = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(MOD_ID).orElseThrow().getMetadata().getVersion().getFriendlyString();
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Radiant Isles {} initialized", VERSION);
        if (!Boolean.getBoolean("radiant_isles.debug")) return;
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> {
            var debug = Commands.literal("debug");
            for (String action : new String[]{"island", "region", "biome", "structures", "structure_types", "performance"}) {
                debug.then(Commands.literal(action).executes(context -> {
                    var source = context.getSource();
                    var level = source.getLevel();
                    if (!(level.getChunkSource().getGenerator() instanceof IslandChunkGenerator islands)) {
                        source.sendFailure(Component.literal("This dimension does not use Radiant Isles."));
                        return 0;
                    }
                    var pos = BlockPos.containing(source.getPosition());
                    String message = islands.diagnostics(action, pos);
                    if (action.equals("biome")) {
                        message += "; Minecraft biome: " + level.getBiome(pos).unwrapKey().map(k -> k.identifier().toString()).orElse("unregistered");
                    }
                    String result = message;
                    if (action.equals("structure_types")) {
                        LOGGER.info("{}", result);
                        source.sendSuccess(() -> Component.literal("Structure counts written to latest.log"), false);
                    } else {
                        source.sendSuccess(() -> Component.literal(result), false);
                    }
                    return 1;
                }));
            }
            dispatcher.register(Commands.literal("radiantisles").requires(
                    Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).then(debug));
        });
    }
}
