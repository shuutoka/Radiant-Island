package fr.lotaku.radiantisles.world;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pools.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;

/** One oriented rigid piece, checked before the start is exposed to placement or locate. */
public final class SitePlanner {
    public static boolean owns(Holder<StructureTemplatePool> p){return p.unwrapKey().map(k->
        k.identifier().getNamespace().equals("radiant_isles")&&k.identifier().getPath().startsWith("sites/")).orElse(false);}
    public static Optional<Structure.GenerationStub> plan(Structure.GenerationContext c,Holder<StructureTemplatePool> pool,
                                                          HeightProvider datum,boolean buried){
        if(!(c.chunkGenerator() instanceof IslandChunkGenerator gen))return Optional.empty();
        var idx=gen.terrainIndex();var rng=c.random();var manager=c.structureTemplateManager();
        var element=pool.value().getRandomTemplate(rng);if(!(element instanceof SinglePoolElement))return Optional.empty();
        var rot=Rotation.getRandom(rng);var bounds=element.getBoundingBox(manager,BlockPos.ZERO,rot);
        int delta=datum.sample(rng,new WorldGenerationContext(gen,c.heightAccessor()));
        if(pool.unwrapKey().orElseThrow().identifier().getPath().equals("sites/secret")){
            int underground=Math.clamp(Integer.getInteger("radiant_isles.secretUnderground",50),0,100);
            int semi=Math.clamp(Integer.getInteger("radiant_isles.secretSemi",30),0,100-underground);
            int roll=rng.nextInt(100);buried=roll<underground;
            delta=buried?-4:roll<underground+semi?-bounds.getYSpan()/2:0;
        }
        int cx=c.chunkPos().getMiddleBlockX(),cz=c.chunkPos().getMiddleBlockZ();
        // Keep the anchor within the chosen candidate chunk. Never query populated chunks.
        for(int[] probe:new int[][]{{0,0},{-5,4},{5,-4},{-4,-5},{4,5}}){
            int x=cx+probe[0],z=cz+probe[1];var surface=idx.columns(x,z).stream().max(Comparator.comparingInt(IslandGeometry.IslandColumn::topY)).orElse(null);
            if(surface==null||surface.island().size().ordinal()<IslandGeometry.IslandSize.SMALL.ordinal()||surface.topY()!=surface.groundY())continue;
            var host=surface.island();int min=Integer.MAX_VALUE,max=Integer.MIN_VALUE;
            var shift=new BlockPos(x-bounds.getCenter().getX(),0,z-bounds.getCenter().getZ());
            var box=bounds.moved(shift.getX(),0,shift.getZ());boolean ok=true;
            var columns=new ArrayList<IslandGeometry.IslandColumn>();
            scan:for(int bx=box.minX()-1;bx<=box.maxX()+1;bx++)for(int bz=box.minZ()-1;bz<=box.maxZ()+1;bz++){
                var col=idx.columnOn(host,bx,bz);if(col==null||col.topY()!=col.groundY()){ok=false;break scan;}
                min=Math.min(min,col.groundY());max=Math.max(max,col.groundY());columns.add(col);
            }
            if(!ok||max-min>(buried?12:delta==0?2:3))continue;
            // Sit surface templates on the lowest bank; the corrected air mask opens their interiors.
            int y=min+delta-(buried?box.getYSpan():0);if(y<c.heightAccessor().getMinY()+2)continue;
            if(columns.stream().anyMatch(col->col.bottomY()>y-3))continue;
            // Cave-aware support, including the perimeter below ponds. Sample actual base columns
            // only after the cheap island/biome/slope checks succeeded.
            scan:for(int bx=box.minX()-1;bx<=box.maxX()+1;bx++)for(int bz=box.minZ()-1;bz<=box.maxZ()+1;bz++){
                var col=gen.getBaseColumn(bx,bz,c.heightAccessor(),c.randomState());
                int hi=buried?y+box.getYSpan()+1:y-1;
                for(int yy=y-2;yy<=hi;yy++)if(!col.getBlock(yy).isSolid()){ok=false;break scan;}
            }
            if(!ok)continue;
            var origin=new BlockPos(shift.getX(),y,shift.getZ());var actual=element.getBoundingBox(manager,origin,rot);
            var piece=new PoolElementStructurePiece(manager,element,origin,element.getGroundLevelDelta(),rot,actual,LiquidSettings.IGNORE_WATERLOGGING);
            var stub=new Structure.GenerationStub(new BlockPos(x,surface.groundY(),z),b->b.addPiece(piece));
            if(c.isValidBiome(stub))return Optional.of(stub);
        }
        return Optional.empty();
    }
    private SitePlanner(){}
}
