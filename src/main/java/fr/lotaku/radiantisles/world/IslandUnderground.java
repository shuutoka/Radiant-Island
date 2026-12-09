package fr.lotaku.radiantisles.world;

import static fr.lotaku.radiantisles.world.IslandGeometry.*;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.synth.Noise;

/** Subtract only from an accepted interval. Stored geometry/structure support always denotes the host rock envelope. */
final class IslandUnderground {
    static final int AIR=1,WATER=2,LAVA=3;
    static final int SULFUR=4,CINNABAR=5;
    private final Noise sulfurGradient;
    private final Noise cheese,sa,sb,na,nb;
    private final Cache<Long,Line> lattice=CacheBuilder.newBuilder().maximumSize(2048).build();
    private final Cache<Island,Optional<Pool>> pools=CacheBuilder.newBuilder().maximumSize(1024).build();
    private final Cache<Island,CaveNetwork> networks=CacheBuilder.newBuilder().maximumSize(1024).build();
    private final net.minecraft.world.level.levelgen.densityfunction.DensitySampler noodle;
    IslandUnderground(RandomState r){this(r,null);}
    IslandUnderground(RandomState r,net.minecraft.world.level.levelgen.densityfunction.DensitySampler noodle){
        this.noodle=noodle;
        sulfurGradient=r.getOrCreateNoise(Noises.SULFUR_CAVE_GRADIENT);
        cheese=r.getOrCreateNoise(Noises.CAVE_CHEESE);
        sa=r.getOrCreateNoise(Noises.SPAGHETTI_3D_1); sb=r.getOrCreateNoise(Noises.SPAGHETTI_3D_2);
        na=r.getOrCreateNoise(Noises.NOODLE_RIDGE_A); nb=r.getOrCreateNoise(Noises.NOODLE_RIDGE_B);
    }
    record Node(double chamber,double a,double b,double n,double m,double vanilla){
        Node mix(Node q,double t){return new Node(lerp(chamber,q.chamber,t),lerp(a,q.a,t),lerp(b,q.b,t),lerp(n,q.n,t),lerp(m,q.m,t),lerp(vanilla,q.vanilla,t));}
    }
    private final class Line {
        final double x,z;
        final java.util.concurrent.atomic.AtomicReferenceArray<Node> entries=
            new java.util.concurrent.atomic.AtomicReferenceArray<>((GEN_DEPTH>>2)+2);
        Line(int a,int c){x=a*4.;z=c*4.;}
        Node at(int b){
            int slot=b-(MIN_Y>>2);Node node=entries.get(slot);
            if(node!=null)return node;
            double y=b*4.;
            node=new Node(cheese.get(x*.82,y*1.35,z*.82),
                    sa.get(x*2.7,y*4,z*2.7),sb.get(x*2.7,y*4,z*2.7),
                    na.get(x*4.8,y*5.8,z*4.8),nb.get(x*4.8,y*5.8,z*4.8),noodle==null?1:noodle.sampleValue(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED,(int)x,(int)y,(int)z));
            entries.set(slot,node);return node;
        }
    }
    private Line line(int a,int c){
        long key=((long)a<<32)|(c&0xffffffffL);
        return IslandField.memo(lattice,key,()->new Line(a,c));
    }
    private record Corners(Line aa,Line ba,Line ab,Line bb,double u,double v){
        Node at(int b){return aa.at(b).mix(ba.at(b),u).mix(ab.at(b).mix(bb.at(b),u),v);}
    }
    static boolean surfaceFault(IslandColumn c,int x,int z){
        var i=c.island();
        return i.size().ordinal()>=4 && (i.noiseSeed()&7)==3 && !i.starter() && c.topY()==c.groundY()
            && c.groundY()-c.bottomY()>25 && i.surfaceRadialDistance(x,z)>.80 && IslandWaters.plan(i)==null
            && faultDistance(i,x,z)<1.9;
    }
    private static double faultDistance(Island i,int x,int z){
        double angle=unitDouble(coordinateHash(i.noiseSeed(),43,75))*Math.PI;
        double dx=x-i.centerX(),dz=z-i.centerZ(),cross=dx*Math.cos(angle)+dz*Math.sin(angle),along=-dx*Math.sin(angle)+dz*Math.cos(angle);
        return Math.abs(along)<i.radiusZ()*.85?Math.abs(cross-i.radiusX()*.32-8*Math.sin(along/21+angle)-4*Math.sin(along/9)):100;
    }
    record Pool(int x,int y,int z,int rx,int rz,int depth,boolean lava){}
    private Optional<Pool> pool(IslandField.Index field,Island i){
        if(i.size().ordinal()<IslandSize.IMMENSE.ordinal() || (i.noiseSeed()&3)!=0)return Optional.empty();
        return IslandField.memo(pools,i,()->{
            long h=i.noiseSeed();
            int x=i.centerX()+randomInRange(h,-i.radiusX()/3,i.radiusX()/3);
            int z=i.centerZ()+randomInRange(h>>>12,-i.radiusZ()/3,i.radiusZ()/3);
            var col=field.columnOn(i,x,z);
            if(col==null || col.groundY()-col.bottomY()<40)return Optional.empty();
            int y=col.bottomY()+(col.groundY()-col.bottomY())/3;
            var p=new Pool(x,y,z,randomInRange(h>>>20,5,12),randomInRange(h>>>25,4,9),randomInRange(h>>>30,2,4),y<0 && (h&12)==0);
            for(int dx=-p.rx-3;dx<=p.rx+3;dx++)for(int dz=-p.rz-3;dz<=p.rz+3;dz++){
                var cover=field.columnOn(i,x+dx,z+dz);
                if(cover==null||cover.bottomY()>y-p.depth-3||cover.groundY()<y+12)return Optional.empty();
            }
            return Optional.of(p);
        });
    }
    byte[] slice(IslandField.Index field,IslandColumn c,int x,int z){
        var i=c.island();int tier=i.size().ordinal(),bottom=c.bottomY(),top=c.groundY(),thick=top-bottom;
        if(tier<IslandSize.SMALL.ordinal() || thick<14 || (tier==2 && (i.noiseSeed()&3)!=0))return null;
        int roof=c.topY()>top?10:6;
        int a=x>>2,k=z>>2;
        double u=(x&3)*.25,v=(z&3)*.25;
        boolean large=tier>=4;
        double fault=100;
        if(large && (i.noiseSeed()&7)==3 && !i.starter() && IslandWaters.plan(i)==null){
            fault=faultDistance(i,x,z);
        }
        var p=pool(field,i).orElse(null);
        double pd=p==null?100:Math.pow((x-p.x)/(double)p.rx,2)+Math.pow((z-p.z)/(double)p.rz,2);
        var route=tier>=3 && thick>=20?IslandField.memo(networks,i,()->CaveNetwork.plan(field,i)).at(i,x,z):null;
        byte[] out=new byte[thick+1];
        boolean surface=fault<1.9 && surfaceFault(c,x,z);
        int ceiling=surface?top:top-roof; // keep buildable ground and perched surface water intact
        // A connected part of the seeded main gallery, never a freestanding round hole.
        // On the rim suppress unconnected perforations in a two-block rock skin.
        boolean rim=i.surfaceRadialDistance(x,z)>.76;
        boolean dry=c.topY()==top && IslandWaters.plan(i)==null;
        long entryRoll=i.noiseSeed()>>>11;
        boolean portal=dry && route!=null && route.mainWidth()>1.05
                && (entryRoll&3)==0 && Math.abs(route.along())>.48
                && ((entryRoll&8)==0)==(route.along()>0);
        IslandColumn[] neighbors=null;
        if(rim && !surface){
            neighbors=new IslandColumn[]{field.columnOn(i,x-2,z),field.columnOn(i,x+2,z),
                field.columnOn(i,x,z-2),field.columnOn(i,x,z+2)};
        }
        var corners=new Corners(line(a,k),line(a+1,k),line(a,k+1),line(a+1,k+1),u,v);
        Node below=corners.at(bottom>>2);
        for(int by=bottom>>2;by<=(ceiling>>2);by++){
            Node above=corners.at(by+1);
            for(int y=Math.max(bottom,by*4);y<=Math.min(ceiling,by*4+3);y++){
                int t=y-bottom,cover=top-y;
                if(pd<1.6 && y>=p.y-p.depth-3 && y<=p.y+5){
                    double sy=(y-p.y)/(double)(y<=p.y?p.depth:5);
                    if(pd+sy*sy<1)out[t]=(byte)(y<=p.y?(p.lava?LAVA:WATER):AIR);
                    if(y<=p.y+1 || out[t]!=0)continue; // impermeable floor and rim, open above
                }
                double f=(y&3)*.25;
                double n=Math.max(Math.abs(lerp(below.n,above.n,f)),Math.abs(lerp(below.m,above.m,f)));
                // Only the planned main gallery may pierce the three-block underside.
                boolean mouth=portal && Math.abs(y-route.y())<route.mainWidth()*(.83+.18*Math.cos(y*.57+x*.13-z*.19));
                if(t<3 && !mouth)continue;
                if(neighbors!=null && !mouth){
                    boolean wall=false;
                    for(var neighbor:neighbors)if(neighbor==null||y<neighbor.bottomY()||y>neighbor.groundY()){wall=true;break;}
                    if(wall)continue;
                }
                double strength=Math.min(1,Math.min(thick/44.,Math.min((cover-roof+1)/6.,(t+1)/6.)));
                if(surface && cover<9 || (noodle==null || tier==2 ? n<.048*strength : lerp(below.vanilla,above.vanilla,f)<0 && strength>.55) || mouth ||
                    route!=null && strength>.35 && route.open(y,lerp(below.chamber,above.chamber,f),lerp(below.a,above.a,f)) ||
                    tier>=3 && Math.max(Math.abs(lerp(below.a,above.a,f)),Math.abs(lerp(below.b,above.b,f))) < (large?.16:.105)*strength ||
                    large && thick>=34 && lerp(below.chamber,above.chamber,f) > .53+(1-strength)*.5+(tier==4?.1:0) ||
                    fault<1.1+1.9*Math.sin(Math.PI*t/thick) && t>7 && cover<Math.min(44,thick*.7))
                    out[t]=AIR;
            }
            below=above;
        }
        // The vanilla 26.3 sulfur gradient, applied only to the skin of a real cavity.
        boolean sulfur=false;
        for(int r=0;r<CaveRegions.count(i);r++)if(CaveRegions.sulfurTicket(i,r)){sulfur=true;break;}
        if(sulfur)for(int t=2;t+2<out.length;t++){
            if(out[t]!=0 || !(out[t-1]==AIR || out[t+1]==AIR || out[t-1]==WATER || out[t+1]==WATER))continue;
            int y=bottom+t;
            if(y>=32||top-y<24 || !CaveRegions.sulfurTicket(i,CaveRegions.region(i,x,y,z)))continue;
            double n=sulfurGradient.get(x,y,z);
            if(n>=0 && n<=.4)out[t]=SULFUR;
            else if(n>.4 || n>=-.4 && n<=-.1)out[t]=CINNABAR;
        }
        return out;
    }
}
