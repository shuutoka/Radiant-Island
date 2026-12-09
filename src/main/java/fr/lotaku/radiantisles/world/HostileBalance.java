package fr.lotaku.radiantisles.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.phys.AABB;

/** Local cap on attempted natural spawns only. Never generates a chunk or deletes an entity. */
public final class HostileBalance {
    public static final boolean ENABLED=!"vanilla".equalsIgnoreCase(System.getProperty("radiant_isles.hostileMode","balanced"));
    static final int RADIUS=Math.clamp(Integer.getInteger("radiant_isles.hostileRadius",20),8,32);
    static final int MAX=Math.clamp(Integer.getInteger("radiant_isles.hostileLocalMax",8),1,32);
    static final int DENSITY=Math.clamp(Integer.getInteger("radiant_isles.hostileDensity",100),10,400);
    private HostileBalance(){}

    static int limit(int tier,int area,boolean cave,int biomePercent) {
        // area is the number of usable patches among 25 local samples.
        int broad=tier<0?5: tier<2?2:tier==2?4:tier==3?6:8;
        int local=2+(area*(cave?5:7))/25;
        return Math.clamp(Math.round(Math.min(broad,local)*DENSITY*biomePercent/10000f),1,MAX);
    }

    public static boolean allow(IslandChunkGenerator generator,ServerLevel world,BlockPos pos){
        var box=new AABB(pos).inflate(RADIUS,6,RADIUS);
        // Vanilla's entity index only visits loaded sections. Nearby packs that have just
        // spawned are counted immediately (no stale per-tick count).
        var mobs=world.getEntitiesOfClass(Mob.class,box,m->m.getType().getCategory()==MobCategory.MONSTER &&
                !m.isPersistenceRequired() && !m.requiresCustomPersistence() && m.isAlive());
        if(mobs.isEmpty())return true;
        int x=pos.getX(), y=pos.getY(), z=pos.getZ();
        IslandGeometry.IslandColumn surface=null;
        int best=Integer.MAX_VALUE;
        for(var col:generator.terrainIndex().columns(x,z)){
            if(y<col.bottomY() || y>col.topY()+8)continue;
            int distance=Math.abs(y-col.groundY()-1);
            if(distance<best){best=distance;surface=col;}
        }
        int tier=surface==null?-1:surface.island().size().ordinal();
        boolean cave=surface!=null && y<surface.groundY()-3;
        // Count floor/headroom, not volume of air. 25 sparse samples in loaded chunks.
        int available=0;var sample=new BlockPos.MutableBlockPos();
        for(int dx=-8;dx<=8;dx+=4)for(int dz=-8;dz<=8;dz+=4){
            var chunk=world.getChunkSource().getChunkNow((x+dx)>>4,(z+dz)>>4);
            if(chunk==null)continue;
            for(int dy=-2;dy<=2;dy++){
                var foot=sample.set(x+dx,y+dy,z+dz);
                var state=chunk.getBlockState(foot);
                if(state.isAir() && chunk.getBlockState(foot.above()).isAir()){
                    var floor=foot.below();
                    if(chunk.getBlockState(floor).isFaceSturdy(chunk,floor,Direction.UP)){available++;break;}
                }
            }
        }
        String biome=world.getBiome(pos).unwrapKey().map(k->k.identifier().getPath()).orElse("");
        int cap=limit(tier,available,cave,biome.equals("lush_caves")||biome.equals("deep_dark")?80:100);
        int total=0;
        var host=surface==null?null:surface.island();
        for(var mob:mobs){
            // Except when two terraces are actually close in Y, stacked islands/caverns
            // have separate local caps. For two very close surfaces compare their host.
            if(surface!=null && tier<=3 && generator.terrainIndex().columns(mob.getBlockX(),mob.getBlockZ()).stream()
                    .noneMatch(c->c.island().equals(host) && mob.getBlockY()>=c.bottomY()
                        && mob.getBlockY()<=c.topY()+8))continue;
            if(++total>=cap)return false;
        }
        return true;
    }

}
