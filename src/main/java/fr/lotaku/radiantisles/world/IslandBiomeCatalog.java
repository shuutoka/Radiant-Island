package fr.lotaku.radiantisles.world;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.biome.Biome;
import static fr.lotaku.radiantisles.world.IslandGeometry.*;

/** Immutable per-world table; geology comes from the matching island terrain family. */
final class IslandBiomeCatalog {
    static final IslandBiomeCatalog EMPTY=new IslandBiomeCatalog(List.of());
    private final Map<String,List<Identifier>> buckets=new HashMap<>();
    private final Map<Identifier,net.minecraft.world.level.block.state.BlockState> surfaces=new HashMap<>();
    net.minecraft.world.level.block.state.BlockState surface(Island i){
        return surfaces.isEmpty()?null:surfaces.get(select(i,i.biomeId(),false,0));
    }
    IslandBiomeCatalog(Iterable<Holder<Biome>> holders) {
        for(var h:holders){
            var id=h.unwrapKey().orElseThrow().identifier();
            if(id.getNamespace().equals("minecraft"))continue;
            var tags=new HashSet<String>();h.tags().forEach(t->tags.add(t.location().toString()));
            if(tags.contains("minecraft:is_end")||tags.contains("minecraft:is_nether")||tags.contains("radiant_isles:exclude"))continue;
            // Optional datapack contract: radiant_isles:surface/<block namespace>/<block path>.
            tags.stream().filter(t->t.startsWith("radiant_isles:surface/")).sorted().findFirst().ifPresent(t->{
                String[] parts=t.substring("radiant_isles:surface/".length()).split("/",2);
                if(parts.length==2)net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(
                    Identifier.fromNamespaceAndPath(parts[0],parts[1])).map(b->b.defaultBlockState())
                    .filter(st->st.isSolid()&&!st.hasBlockEntity()).ifPresent(st->surfaces.put(id,st));
            });
            String bucket=null;
            if(tags.contains("c:is_cave")||tags.contains("c:is_underground"))bucket="cave";
            else if(tags.contains("minecraft:is_ocean"))bucket="OCEAN";
            else if(tags.contains("minecraft:is_beach")||tags.contains("minecraft:is_river")||tags.contains("c:is_aquatic"))continue;
            else if(tags.contains("minecraft:is_badlands"))bucket="BADLANDS";
            else if(tags.contains("c:is_swamp"))bucket="SWAMP";
            else if(tags.contains("minecraft:is_mountain")||tags.contains("c:is_mountain"))bucket="PEAKS";
            else if(tags.contains("minecraft:is_taiga"))bucket="TAIGA";
            else if(tags.contains("minecraft:is_jungle"))bucket="JUNGLE";
            else if(tags.contains("minecraft:is_savanna"))bucket="SAVANNA";
            else if(tags.contains("c:is_desert"))bucket="DESERT";
            else if(tags.contains("c:is_snowy")||h.value().getBaseTemperature()<0.15f)bucket="SNOWY";
            else if(tags.contains("minecraft:is_forest"))bucket="FOREST";
            else if(tags.contains("c:is_plains")||tags.contains("radiant_isles:is_plains"))bucket="PLAINS";
            if(bucket!=null)buckets.computeIfAbsent(bucket,k->new ArrayList<>()).add(id);
        }
        buckets.values().forEach(v->v.sort(Comparator.comparing(Identifier::toString)));
    }
    Identifier select(Island island,Identifier original,boolean cave,int region){
        if(buckets.isEmpty()||island.starter())return original;
        var list=buckets.get(cave?"cave":TerrainProfile.forBiome(original).name());
        if(list==null)return original;
        long h=coordinateHash(island.noiseSeed(),region,0x1af37);
        if(Long.remainderUnsigned(h,5)!=0)return original;
        return list.get((int)Long.remainderUnsigned(h>>>8,list.size()));
    }
}
