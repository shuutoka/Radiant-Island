package fr.lotaku.radiantisles.world;

import static fr.lotaku.radiantisles.world.IslandGeometry.*;
import net.minecraft.resources.Identifier;

/** Immutable local frame for walkable passages. It knows nothing about biome rolls. */
record CaveNetwork(double cs,double sn,double phase,double radius,double datum,int tier,int depth) {
    static CaveNetwork plan(IslandField.Index field,Island i){
        var c=field.columnOn(i,i.centerX(),i.centerZ());
        double angle=unitDouble(coordinateHash(i.noiseSeed(),712,123))*Math.PI;
        int depth=c==null?i.maximumDepth()/2:c.groundY()-c.bottomY();
        double y=c==null?i.referenceY()-depth*.42:c.groundY()-depth*.42;
        return new CaveNetwork(Math.cos(angle),Math.sin(angle),unitDouble(coordinateHash(i.noiseSeed(),97,321))*6.28,
                Math.min(i.radiusX(),i.radiusZ()),y,i.size().ordinal(),depth);
    }
    private double bend(double u){return 6*Math.sin(u/20+phase)+.10*u*Math.sin(u/47-phase);}
    record Section(double y,double tunnel,double chamber,double secondY,double second,double pillar,double mainWidth,double along) {
        boolean open(int height,double cheese,double noise){
            double dy=height-y;
            boolean rockPillar=pillar+.8*noise>0 && dy<chamber-2;
            return Math.abs(dy)<tunnel || (Math.abs(dy)<chamber*(1+.18*cheese) && !rockPillar)
                    || Math.abs(height-secondY)<second;
        }
    }
    Section at(Island i,int x,int z){
        double dx=x-i.centerX(),dz=z-i.centerZ(),u=dx*cs+dz*sn,v=dz*cs-dx*sn;
        double along=u/radius;
        double height=datum+4*Math.sin(u/29+phase)+2*Math.sin(v/23-phase);
        double lateral=v-bend(u);
        double width=3.0+1.1*Math.sin(u/18+phase)+(tier>=5?.9:0);
        // Tributary and main share a junction, but diverge as they travel.
        double branch=.40*u+8*Math.sin(u/29+phase)-8*Math.sin(phase);
        double d=Math.min(Math.abs(lateral),Math.abs(u)<radius*.82?Math.abs(lateral-branch)*1.24:100);
        double tunnel=width*Math.sqrt(Math.max(0,1-d*d/(width*width)));
        double r=tier==3?8:tier==4?16:tier==5?23:29;
        double half=Math.min(depth*.17,tier==3?4:tier==4?8:tier==5?12:15);
        double q=Math.pow((u+.13*radius)/(r*1.52),2)+Math.pow((lateral-2*Math.sin(u/10))/r,2);
        double q2=Math.pow((u-.55*radius)/(r*1.1),2)+Math.pow((lateral-branch*.7)/(r*.8),2);
        double chamber=half*Math.sqrt(Math.max(0,1-Math.min(q,q2)));
        double pillar=Math.min(r*.16,3.8)-Math.hypot(u+.13*radius-r*.30,lateral-r*.29);
        double second=0,sy=height;
        if(tier>=5 && depth>=50){
            sy=height-Math.clamp((along+.65)*radius*.22,0,Math.min(depth*.21,24));
            double dist=Math.abs(lateral+7*Math.sin(u/27-phase));
            second=Math.max(0,3.7-dist*.45);
            second=Math.max(second,half*.74*Math.sqrt(Math.max(0,1-Math.pow((u-.24*radius)/(r*1.25),2)-Math.pow((v+6)/r,2))));
        }
        double mainWidth=width*Math.sqrt(Math.max(0,1-lateral*lateral/(width*width)));
        return new Section(height,tunnel,chamber,sy,second,pillar,mainWidth,along);
    }
}
