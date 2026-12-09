package fr.lotaku.radiantisles.world;

import static fr.lotaku.radiantisles.world.IslandGeometry.*;
import java.util.*;
import java.util.function.BiFunction;

/** One immutable excavation plan per island. Dry terrain is never raised. */
final class RiverReach {
    record Point(int x,int z) {
        Point move(int dx,int dz){return new Point(x+dx,z+dz);}
    }
    record Cut(int natural,int bottom,int bed,int top,boolean outlet) {}
    record Route(List<Point> path,int level,double score) {}
    static final int[][] SIDES={{1,0},{-1,0},{0,1},{0,-1}};
    final Map<Point,Cut> cells;
    final Point lip, landing;
    RiverReach(Map<Point,Cut> cuts,Point lip,Point landing){
        this.cells=Map.copyOf(cuts);this.lip=lip;this.landing=landing;
    }
    IslandColumn shape(int x,int z,IslandColumn c){
        Cut v=cells.get(new Point(x,z));
        if(v==null || v.natural!=c.groundY() || c.bottomY()>v.bed-6)return c;
        return new IslandColumn(v.top,v.bed,c.bottomY(),c.island(),v.outlet);
    }
    static RiverReach plan(Island i,BiFunction<Integer,Integer,IslandColumn> source, java.util.function.BiPredicate<Integer,Integer> clearSky){
        var memo=new HashMap<Point,IslandColumn>();
        java.util.function.Function<Point,IslandColumn> get=p->{
            if(!memo.containsKey(p))memo.put(p,source.apply(p.x,p.z));
            return memo.get(p);
        };
        var routes=new ArrayList<Route>();
        for(int k=0;k<8;k++){
            long h=coordinateHash(i.noiseSeed(),851,k);
            double a=unitDouble(h)*Math.PI*2,cs=Math.cos(a),sn=Math.sin(a);
            double offset=.68*(unitDouble(coordinateHash(h,23,9))-.5);
            var line=new ArrayList<Point>();var heights=new ArrayList<Integer>();
            int count=Math.max(9,Math.min(65,Math.min(i.radiusX(),i.radiusZ())/2));
            for(int j=0;j<count;j++){
                double t=1.44*j/(count-1)-.72,v=offset+.12*Math.sin(5*t+a)+.034*Math.sin(11*t-a);
                var p=new Point(i.centerX()+(int)Math.round(i.radiusX()*(cs*t-sn*v)),
                    i.centerZ()+(int)Math.round(i.radiusZ()*(sn*t+cs*v)));
                var c=get.apply(p);line.add(p);
                heights.add(c==null||c.groundY()-c.bottomY()<12?Integer.MIN_VALUE:c.groundY());
            }
            Route best=null;
            for(int l=0;l<count;l++){
                int lo=999,hi=-999;
                for(int r=l;r<count;r++){
                    int y=heights.get(r);if(y==Integer.MIN_VALUE)break;
                    lo=Math.min(lo,y);hi=Math.max(hi,y);if(hi-lo>3)break;
                    if(r-l<2)continue;
                    var p=line.get(l);var q=line.get(r);
                    double score=Math.hypot(p.x-q.x,p.z-q.z)-1.5*(hi-lo)-.75*(lo-i.referenceY());
                    if(best==null||score>best.score)best=new Route(List.copyOf(line.subList(l,r+1)),lo-1,score);
                }
            }
            if(best!=null)routes.add(best);
        }
        routes.sort(Comparator.comparingDouble(Route::score).reversed());
        for(var route:routes){
            int level=route.level; var mask=new LinkedHashMap<Point,Integer>();
            double width=Math.clamp(Math.min(i.radiusX(),i.radiusZ())*.065,2.4,8);
            for(int j=1;j<route.path.size();j++){
                var a=route.path.get(j-1);var b=route.path.get(j);
                int n=Math.max(Math.abs(a.x-b.x),Math.abs(a.z-b.z));
                for(int m=0;m<=n;m++){
                    double t=m/(double)Math.max(1,n),x=a.x+(b.x-a.x)*t,z=a.z+(b.z-a.z)*t;
                    double radius=width*(.85+.15*Math.sin((j+t)*.56));
                    for(int xx=(int)Math.floor(x-radius);xx<=x+radius;xx++)
                        for(int zz=(int)Math.floor(z-radius);zz<=z+radius;zz++){
                            double d=Math.hypot(xx-x,zz-z)/radius;
                            if(d<1)mask.merge(new Point(xx,zz),1+(int)((1-d)*2.5),Math::max);
                        }
                }
            }
            mask.entrySet().removeIf(e->{
                var p=e.getKey();var c=get.apply(p);
                if(c==null || c.groundY()<level || c.groundY()>level+3 || c.bottomY()>level-12)return true;
                for(var s:SIDES){var q=get.apply(p.move(s[0],s[1]));
                    if(q==null||q.groundY()<level||q.groundY()>level+6||q.bottomY()>level-8)return true;}
                return false;
            });
            var left=new LinkedHashSet<>(mask.keySet());List<Point> largest=List.of();
            while(!left.isEmpty()){
                var group=new ArrayList<Point>();var p=left.iterator().next();left.remove(p);group.add(p);
                for(int j=0;j<group.size();j++)for(var d:SIDES){
                    var q=group.get(j).move(d[0],d[1]);if(left.remove(q))group.add(q);
                }
                if(group.size()>largest.size())largest=group;
            }
            if(largest.size()<20)continue;
            var cuts=new LinkedHashMap<Point,Cut>();
            for(var p:largest){var c=get.apply(p);cuts.put(p,new Cut(c.groundY(),c.bottomY(),level-mask.get(p),level,false));}
            // Taper only by removing rock. At distance 3 the native surface is untouched.
            for(var p:largest)for(var d:SIDES)for(int r=1;r<=2;r++){
                var q=p.move(d[0]*r,d[1]*r);var c=get.apply(q);
                if(c==null)continue;int bed=Math.min(c.groundY(),level+r-1);
                if(c.groundY()-bed>3 || c.bottomY()>bed-8 || bed==c.groundY())continue;
                var prev=cuts.get(q);
                if(prev==null || prev.bed==prev.top && prev.bed>bed)
                    cuts.put(q,new Cut(c.groundY(),c.bottomY(),bed,bed,false));
            }
            if((coordinateHash(i.noiseSeed(),76,521)&3)==0){
                var fall=waterfall(cuts,largest,level,get);
                if(fall!=null)return fall;
            }
            // On a rare exposed ledge only: one rock sill, one unobstructed shaft.
            if((coordinateHash(i.noiseSeed(),37,125)&15)==0)for(var p:largest)for(var d:SIDES){
                var sill=p.move(d[0],d[1]);var air=sill.move(d[0],d[1]);
                if(!clearSky.test(air.x,air.z))continue;
                var rc=get.apply(sill);
                if(rc==null||rc.groundY()<level||rc.groundY()>level+1||rc.bottomY()>level-6)continue;
                boolean closed=true;
                for(int sign:new int[]{-1,1}){
                    var side=sill.move(sign*d[1],sign*d[0]);var rock=get.apply(side);var edit=cuts.get(side);
                    if(rock==null || rock.bottomY()>level-3 || (edit==null?rock.groundY():edit.bed)<level)closed=false;
                }
                if(!closed)continue;
                cuts.put(sill,new Cut(rc.groundY(),rc.bottomY(),level-1,level,true));
                return new RiverReach(cuts,sill,air);
            }
            return new RiverReach(cuts,null,null);
        }
        return new RiverReach(Map.of(),null,null);
    }

    /** Test one receiving pool at a time; the single tangent cell is the spillway. */
    private static RiverReach waterfall(Map<Point,Cut> cuts,List<Point> wet,int high,
            java.util.function.Function<Point,IslandColumn> get){
        for(var p:wet)for(var d:SIDES){
            var landing=p.move(d[0],d[1]);var center=p.move(3*d[0],3*d[1]);
            var c=get.apply(center);if(c==null || c.groundY()>high-1 || c.groundY()<high-6)continue;
            int low=Math.min(high-2,c.groundY()-1);
            var pool=new LinkedHashMap<Point,Cut>();boolean ok=true;
            for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){
                if(x*x+z*z>4)continue;var q=center.move(x,z);var rock=get.apply(q);
                if(rock==null || rock.groundY()<low || rock.groundY()>low+4 || rock.bottomY()>low-12){ok=false;continue;}
                var prev=cuts.get(q);if(prev!=null&&prev.top>prev.bed){ok=false;continue;}
                pool.put(q,new Cut(rock.groundY(),rock.bottomY(),low-(x*x+z*z<2?2:1),low,false));
            }
            if(!ok)continue;
            for(var q:pool.keySet())for(var side:SIDES){
                var n=q.move(side[0],side[1]);if(pool.containsKey(n))continue;
                var rock=get.apply(n);var cut=cuts.get(n);
                if(rock==null || rock.bottomY()>low-8 || (cut==null?rock.groundY():cut.bed)<low ||
                    cut!=null&&cut.top>cut.bed && !(q.equals(landing)&&n.equals(p)))ok=false;
            }
            if(!ok)continue;
            cuts.putAll(pool);var old=cuts.get(p);cuts.put(p,new Cut(old.natural,old.bottom,old.bed,high,true));
            return new RiverReach(cuts,p,landing);
        }
        return null;
    }
}
