package fr.lotaku.radiantisles.world;

import static fr.lotaku.radiantisles.world.IslandGeometry.*;

/** Local shore, bed and water surface, applied only to the uppermost existing rock interval. */
final class IslandWaters {
    enum Kind { SEA, MARSH, LAKE, RIVER }
    final Island i;
    final Kind kind;
    final double cos,sin,phase,offset,depth;
    final int level;
    static IslandWaters plan(Island i) {
        if (i.size().ordinal()<IslandSize.SMALL.ordinal()) return null;
        var p=TerrainProfile.forBiome(i.biomeId());
        int roll=randomInRange(coordinateHash(i.noiseSeed(),313,733),0,99);
        Kind kind=p==TerrainProfile.OCEAN ? Kind.SEA : p.hasSurfaceWater() ? Kind.MARSH :
                roll<28 ? Kind.LAKE : roll<53 && i.size().ordinal()>=IslandSize.LARGE.ordinal() ? Kind.RIVER : null;
        return kind==null ? null : new IslandWaters(i,kind);
    }
    IslandWaters(Island island, Kind k) {
        i=island; kind=k;
        long seed=i.noiseSeed();
        double angle=unitDouble(coordinateHash(seed,32,71))*Math.PI*2;
        cos=Math.cos(angle); sin=Math.sin(angle); phase=unitDouble(coordinateHash(seed,38,77))*Math.PI*2;
        offset=unitDouble(coordinateHash(seed,42,81))*.32-.16;
        level=i.referenceY()-randomInRange(coordinateHash(seed,712,411),1,4);
        depth=switch(k) {case SEA -> randomInRange(seed,7,21); case RIVER -> 3; case MARSH -> 2;
            case LAKE -> randomInRange(seed,1,100)<75 ? randomInRange(seed>>>8,2,4) : randomInRange(seed>>>8,5,9);};
    }
    IslandColumn shape(int x,int z,IslandColumn c,IslandVolumeEnvelope.Section section) {
        double nx=(x-i.centerX())/(double)i.radiusX(), nz=(z-i.centerZ())/(double)i.radiusZ();
        double u=nx*cos+nz*sin, v=nz*cos-nx*sin;
        double noise=valueNoise(i.noiseSeed()^0x6528AF7L,x,z,Math.max(6,Math.min(i.radiusX(),i.radiusZ())/4));
        v+=.095*noise-offset;
        double d=switch(kind) {
            case RIVER -> Math.max((Math.abs(v-.20*Math.sin(4.4*u+phase)-.065*Math.sin(8*u-phase))-(.045+.018*Math.sin(6*u-phase)))*4,
                                  (Math.abs(u)-.73)*2);
            case LAKE -> {
                // Three unequal inlets join a crooked central pool; orientation varies by seed.
                double trunk=Math.hypot((u+.05)/.40,(v-.08*Math.sin(7*u+phase))/.14);
                double fork=Math.hypot((u-.07)/.15,(v-.08-.40*u)/.24);
                double arm=Math.hypot((u+.14)/.12,(v+.095+.63*u)/.21);
                double lake=Math.min(trunk,Math.min(fork,arm));
                if((i.noiseSeed()&3)==1) lake=Math.max(lake,1.82-Math.hypot((u-.04)/.28,(v-.13)/.13));
                if((i.noiseSeed()&3)==2) lake=Math.min(lake,Math.hypot((u-.24)/.28,(v+.13)/.12));
                yield (lake-1)*.25;
            }
            case SEA, MARSH -> {
                double channel=Math.hypot(u/.89,(v-.19*Math.sin(4*u+phase))/.40);
                double inlet=Math.hypot((u-.19-.4*v)/.23,(v+.10)/.68);
                double bay=Math.min(channel,inlet)-1+.35*noise;
                double islet=.15-Math.hypot((u+.14)/1.2,(v-.06)*1.3);
                yield Math.max(bay*.43,islet*1.7);
            }
        };
        // A shore inside the rock envelope, not a retaining wall on the outer cliff.
        d=Math.max(d,.16-section.edge());
        if (d>=.42 || c.bottomY()>level-4 || !section.containsY(level)) return c;
        // Deep valleys and high ridges carry through the shore instead of being cut into vertical trenches.
        double relief=c.groundY()-level;
        d+=Math.clamp(relief*(kind==Kind.RIVER?.002:.009),-.035,.52);
        if(d>=.42) return c;
        double inner=clamp01(-d/(kind==Kind.RIVER?.16:.26));
        double shore=level+1-depth*smoothstep(inner);
        double t=smoothstep(clamp01(d/.42));
        int bed=Math.clamp((int)Math.round(lerp(shore,c.groundY(),t)),c.bottomY()+1,MIN_Y+GEN_DEPTH-1);
        int water=d<0 && bed<level ? level : bed;
        return new IslandColumn(water,bed,c.bottomY(),i,water>bed && kind==Kind.RIVER);
    }
}
