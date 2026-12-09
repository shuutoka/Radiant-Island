package fr.lotaku.radiantisles.world;

import static fr.lotaku.radiantisles.world.IslandGeometry.*;
import net.minecraft.resources.Identifier;

/** One independent ticket per region, identified by island seed and region index. */
final class CaveRegions {
    static final int ORDINARY=80,LUSH=10,DRIP=8,DARK=2;
    static int count(Island i){return switch(i.size()){case MEDIUM,LARGE->1;case IMMENSE->2;case GIGANTIC->4;default->0;};}
    static int ticket(Island i,int region){
        int n=(int)Long.remainderUnsigned(coordinateHash(i.noiseSeed()^0x2a5457af71L,region,167),ORDINARY+LUSH+DRIP+DARK);
        return n<ORDINARY?0:n<ORDINARY+LUSH?1:n<ORDINARY+LUSH+DRIP?2:3;
    }
    static int region(Island i,int x,int y,int z){
        int count=count(i);if(count<=1)return 0;
        double u=(x-i.centerX())/(double)i.radiusX(),v=(z-i.centerZ())/(double)i.radiusZ();
        double warp=.18*valueNoise(i.noiseSeed(),x+y/4,z,48);
        int a=(i.noiseSeed()&1)==0?(u+v*.39+warp>0?1:0):(v-u*.39+warp>0?1:0);
        return count==2?a:a+2*(v+.29*u-warp+(y-i.referenceY())*.003>0?1:0);
    }
    static boolean sulfurTicket(Island i,int r){
        return Long.remainderUnsigned(coordinateHash(i.noiseSeed(),r,983),40)==0 && ticket(i,r)==0;
    }
    static Identifier biome(Island i,int x,int y,int z,int depth){
        if(depth<14 || count(i)==0)return null;
        return switch(ticket(i,region(i,x,y,z))){
            case 0->depth>=24 && y<32 && sulfurTicket(i,region(i,x,y,z)) ? Identifier.withDefaultNamespace("sulfur_caves"):null;
            case 1->LUSH_CAVES_ID; case 2->DRIPSTONE_CAVES_ID;
            case 3->i.size().ordinal()>=4 && y<-22 && depth>=37?DEEP_DARK_ID:null;
            default->null;
        };
    }
}
