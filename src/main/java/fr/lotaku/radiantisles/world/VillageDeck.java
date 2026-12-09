package fr.lotaku.radiantisles.world;

import java.io.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;

/** Geometry is planned without loading adjacent chunks. Only the current chunk is written. */
public final class VillageDeck {
    private VillageDeck() {}
    record Timber(Block deck,Block post,Block stairs){}
    static final Timber OAK=new Timber(Blocks.OAK_PLANKS,Blocks.OAK_FENCE,Blocks.OAK_STAIRS),
        SPRUCE=new Timber(Blocks.SPRUCE_PLANKS,Blocks.SPRUCE_FENCE,Blocks.SPRUCE_STAIRS),
        JUNGLE=new Timber(Blocks.JUNGLE_PLANKS,Blocks.JUNGLE_FENCE,Blocks.JUNGLE_STAIRS),
        ACACIA=new Timber(Blocks.ACACIA_PLANKS,Blocks.ACACIA_FENCE,Blocks.ACACIA_STAIRS);
    record Cell(BlockPos local,String facing){}
    record Mask(List<Cell> base,List<Cell> doors){}
    record Plan(boolean valid,Map<BlockPos,BlockState> planks){}
    static final Plan EMPTY=new Plan(true,Map.of()), BAD=new Plan(false,Map.of());
    static final Map<String,Mask> MASKS=load();
    static List<Cell> parse(String row){
        if(row.isEmpty())return List.of();
        return Arrays.stream(row.split(",")).map(s->{var n=s.split(":");return new Cell(new BlockPos(
            Integer.parseInt(n[0]),Integer.parseInt(n[1]),Integer.parseInt(n[2])),n.length>3?n[3]:"");}).toList();
    }
    static Map<String,Mask> load(){
        var masks=new HashMap<String,Mask>();
        try(var in=new BufferedReader(new InputStreamReader(Objects.requireNonNull(VillageDeck.class.getResourceAsStream("/village-footprints.txt")),java.nio.charset.StandardCharsets.UTF_8))){
            for(String line;(line=in.readLine())!=null;){var parts=line.split(" ",-1);masks.put(parts[0],new Mask(parse(parts[1]),parse(parts[2])));}
        }catch(IOException ex){throw new UncheckedIOException(ex);}
        return Map.copyOf(masks);
    }
    private static final com.google.common.cache.Cache<net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate, Mask> ACTIVE =
        com.google.common.cache.CacheBuilder.newBuilder().weakKeys().maximumSize(512).build();

    private static Mask extract(net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate template,
                                boolean street, String id) {
        var nbt=template.save(new net.minecraft.nbt.CompoundTag());
        var palette=nbt.getListOrEmpty("palette");
        if(palette.isEmpty())return MASKS.getOrDefault(id,new Mask(List.of(),List.of()));
        var low=new LinkedHashMap<Long,Cell>();var doors=new ArrayList<Cell>();
        for(var item:nbt.getListOrEmpty("blocks")){
            var atom=(net.minecraft.nbt.CompoundTag)item;var coords=atom.getListOrEmpty("pos");
            var p=new BlockPos(coords.getIntOr(0,0),coords.getIntOr(1,0),coords.getIntOr(2,0));
            if(p.getY()>2)continue;
            var state=palette.getCompoundOrEmpty(atom.getIntOr("state",-1));
            String block=state.getStringOr("id","");
            var props=state.getCompoundOrEmpty("properties");
            if(block.endsWith("_door") && props.getStringOr("half","").equals("lower"))
                doors.add(new Cell(p,props.getStringOr("facing","north")));
            if(street && !(block.contains("path")||block.endsWith(":grass_block")||block.endsWith(":gravel")
                ||block.endsWith(":cobblestone")||block.endsWith(":sandstone")||block.endsWith("_planks")))continue;
            if(block.isEmpty() || block.matches(".*(air|structure_void|jigsaw|water|lava)$") ||
               block.matches(".*(torch|door|fence|flower|sapling|short_grass|tall_grass|carpet|slab|pressure|stairs|leaves|bush|pane|button|sign).*"))continue;
            low.merge(key(p),new Cell(p,""),(a,b)->a.local.getY()<b.local.getY()?a:b);
        }
        // Floor entries come from the base layer and the layer just above it. A single
        // door without a recognized floor never authorizes a platform.
        return new Mask(List.copyOf(low.values()),List.copyOf(doors));
    }
    static boolean street(String path){return path.contains("/streets/")||path.contains("/street/")||path.contains("/roads/");}
    static boolean house(String path){return path.contains("/houses/")||path.contains("/house/");}

    static BlockPos world(PoolElementStructurePiece p,Cell cell){return cell.local.rotate(p.getRotation()).offset(p.getPosition());}
    static Plan plan(IslandField.Index field,PoolElementStructurePiece piece){
        if(!(piece.getElement() instanceof SinglePoolElement e)||e.getTemplateLocation()==null)return EMPTY;
        String id=e.getTemplateLocation().getPath();
        if(!id.contains("village/") || !(house(id)||street(id)))return EMPTY;
        boolean street=street(id);
        var manager=((fr.lotaku.radiantisles.mixin.VillagePieceAccess)piece).radiant$templateManager();
        var template=manager.get(e.getTemplateLocation()).orElse(null);
        if(template==null)return EMPTY;
        var mask=IslandField.memo(ACTIVE,template,()->extract(template,street,id));
        if(mask.base.isEmpty())return EMPTY;
        var wood=id.contains("/desert/")?JUNGLE:id.contains("/savanna/")?ACACIA:id.contains("/taiga/")||id.contains("/snowy/")?SPRUCE:OAK;
        var center=piece.getBoundingBox().getCenter();int ref=piece.getPosition().getY();
        var host=field.columns(center.getX(),center.getZ()).stream().min(Comparator.comparingInt(c->Math.abs(c.groundY()-ref))).orElse(null);
        if(host==null||Math.abs(host.groundY()-ref)>16)return BAD;
        var cells=new HashMap<Long,BlockPos>();var ground=new HashMap<Long,Integer>();var out=new LinkedHashMap<BlockPos,BlockState>();
        for(var f:mask.base){var p=world(piece,f);long k=key(p);cells.put(k,p);var c=field.columnOn(host.island(),p.getX(),p.getZ());
            if(c!=null)ground.put(k,c.groundY());}
        var anchors=new HashSet<Long>();var distance=new HashMap<Long,Integer>();var queue=new ArrayDeque<Long>();
        for(var en:cells.entrySet()){
            int g=ground.getOrDefault(en.getKey(),-10000);int y=en.getValue().getY();
            if(g>=y-(street?2:1)){anchors.add(en.getKey());distance.put(en.getKey(),0);queue.add(en.getKey());}
        }
        // Hits on this exact rotated floor propagate only over neighbouring floor cells.
        while(!queue.isEmpty()){long k=queue.remove();int d=distance.get(k);if(d>=6)continue;
            for(var side:Direction.Plane.HORIZONTAL){long j=key(cells.get(k).relative(side));if(cells.containsKey(j)&&distance.putIfAbsent(j,d+1)==null)queue.add(j);}}
        if(!street && anchors.isEmpty())return BAD;
        for(var en:cells.entrySet()){
            var p=en.getValue();int g=ground.getOrDefault(en.getKey(),-10000),y=p.getY();
            if(g>=y-1)continue;
            if(street){
                // Bridge only a short gap with two opposing landing points on this same street.
                boolean span=false;
                for(var axis:List.of(Direction.EAST,Direction.SOUTH)){
                    int a=bank(p,axis,cells,ground),b=bank(p,axis.getOpposite(),cells,ground);
                    if(a!=0&&b!=0&&a+b<=9){int ga=ground.get(key(p.relative(axis,a))),gb=ground.get(key(p.relative(axis.getOpposite(),b)));
                        if(Math.abs(ga-gb)>Math.min(3,a+b-1))continue;
                        p=new BlockPos(p.getX(),Math.round((ga*b+gb*a)/(float)(a+b)),p.getZ());span=true;break;}
                }
                if(!span){if(g< -9000)return BAD;continue;}
            }else{
                p=p.below();if(!distance.containsKey(en.getKey()) && p.getY()-g>10)return BAD;
            }
            if(p.getY()<=g)continue;
            out.put(p,wood.deck.defaultBlockState());
            boolean edge=false;for(var dir:Direction.Plane.HORIZONTAL)if(!cells.containsKey(key(p.relative(dir))))edge=true;
            if(g>=p.getY()-10 && (edge && Math.floorMod(p.getX()+p.getZ(),3)==0 || Math.floorMod(p.getX(),3)==0&&Math.floorMod(p.getZ(),3)==0))
                for(int yy=g+1;yy<p.getY();yy++)out.put(new BlockPos(p.getX(),yy,p.getZ()),wood.post.defaultBlockState());
            if(street&&edge&&p.getY()-g>4&&widthAcross(p,cells)>=3)out.put(p.above(),wood.post.defaultBlockState());
        }
        for(var door:mask.doors){var p=world(piece,door);var d=piece.getRotation().rotate(Direction.valueOf(door.facing.toUpperCase(Locale.ROOT)));
            for(var dir:List.of(d,d.getOpposite()))for(int i=1;i<=3;i++){var q=p.relative(dir,i);if(!piece.getBoundingBox().isInside(q)||cells.containsKey(key(q)))break;
                var c=field.columnOn(host.island(),q.getX(),q.getZ());if(c==null||c.groundY()<p.getY()-5||c.groundY()>=p.getY()-i)break;
                out.put(q.below(i),wood.stairs.defaultBlockState().setValue(StairBlock.FACING,dir.getOpposite()));}}
        return new Plan(true,Map.copyOf(out));
    }
    private static int widthAcross(BlockPos p,Map<Long,BlockPos> cells){
        int n=0;for(var d:Direction.Plane.HORIZONTAL)if(cells.containsKey(key(p.relative(d))))n++;return n;
    }
    private static int bank(BlockPos p,Direction d,Map<Long,BlockPos> cells,Map<Long,Integer> ground){
        for(int i=1;i<=7;i++){long k=key(p.relative(d,i));if(!cells.containsKey(k))break;
            if(ground.getOrDefault(k,-10000)>=p.getY()-1)return i;}return 0;
    }
    private static long key(BlockPos p){return ((long)p.getX()<<32)|(p.getZ()&0xffffffffL);}
    public static void place(IslandChunkGenerator gen,PoolElementStructurePiece piece,WorldGenLevel world,BoundingBox clip){
        var plan=plan(gen.terrainIndex(),piece);if(!plan.valid)return;
        plan.planks.forEach((p,state)->{if(clip.isInside(p)&&world.getBlockState(p).isAir())world.setBlock(p,state,2);});
    }
}
