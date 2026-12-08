package fr.lotaku.radiantisles.world;
import static fr.lotaku.radiantisles.world.IslandGeometry.*;
import java.util.Arrays;
import java.util.function.BiFunction;

/** A bounded raster of the actual topmost rock runs, built once per cached wet island. */
final class WetAtlas {
 final byte[] depth;
 final int shoreReach;
 final int x0,z0,width,level;
 WetAtlas(Island i,IslandWaters w,BiFunction<Integer,Integer,IslandColumn> sample){
    level=w.level; shoreReach=w.kind==IslandWaters.Kind.SEA?16:8;
    int rx=(int)Math.ceil(i.radiusX()*1.20)+2,rz=(int)Math.ceil(i.radiusZ()*1.20)+2;
    width=rx*2+1;int height=rz*2+1;
    x0=i.centerX()-rx;z0=i.centerZ()-rz;
    int n=width*height; depth=new byte[n]; Arrays.fill(depth,(byte)-128);
    short[] dist=new short[n];float[] score=new float[n];int[] queue=new int[n];int tail=0,area=0;
    for(int k=0;k<n;k++){
        var c=sample.apply(x0+k%width,z0+k/width);
        if(c!=null)area++;
        if(c==null || c.bottomY()>level-5 || c.groundY()<level-2 || c.groundY()>level+22){
            queue[tail++]=k;continue;
        }
        dist[k]=32000;
        depth[k]=(byte)Math.min(64,level-c.bottomY()-4);
        int x=x0+k%width,z=z0+k/width;
        int scale=Math.max(8,Math.min(rx,rz)/3);
        double field=valueNoise(i.noiseSeed(),x,z,scale)+.33*valueNoise(~i.noiseSeed(),x,z,Math.max(4,scale/3));
        score[k]=(float)(field+.035*(c.groundY()-level));
    }
    int[] dirs={-1,1,-width,width};
    for(int head=0;head<tail;head++){int k=queue[head];for(int d:dirs){
        int j=k+d;if(j<0||j>=n||dist[j]<=dist[k]+1)continue;
        dist[j]=(short)(dist[k]+1);queue[tail++]=j;
    }}
    float[] ranked=new float[n];int count=0;
    for(int k=0;k<n;k++)if(dist[k]>=3){score[k]+=1.4f/(dist[k]-1);ranked[count++]=score[k];}
    Arrays.sort(ranked,0,count);
    boolean sea=w.kind==IslandWaters.Kind.SEA,deep=i.biomeId().getPath().contains("deep");
    double target=(sea?(deep?.85:.78):i.biomeId().getPath().contains("mangrove")?.47:.53)
        +.08*(unitDouble(coordinateHash(i.noiseSeed(),74,3))-.5);
    float cutoff=count==0?0:ranked[Math.clamp((int)Math.round(area*target)-1,0,count-1)];
    for(int k=0;k<n;k++){
        if(dist[k]==0)continue;
        if(dist[k]==1){depth[k]=-128;continue;}
        if(dist[k]==2 || score[k]>cutoff){depth[k]=0;continue;}
        int cap=sea?(deep?28:i.biomeId().getPath().contains("warm")?9:17):4;
        depth[k]=(byte)Math.min(depth[k],1+(int)((cap-1)*Math.min(1,(dist[k]-2)*.24)*smoothstep(clamp01((cutoff-score[k])*.85))));
    }
    // Depth is constrained by the *actual* shoreline including internal islets, not only
    // distance to the outer island border. Deep faults cannot cut through a shallow shelf.
    Arrays.fill(dist,(short)32000);tail=0;
    for(int k=0;k<n;k++)if(depth[k]<=0){dist[k]=0;queue[tail++]=k;}
    for(int h=0;h<tail;h++){int k=queue[h];for(int d:dirs){
        int j=k+d;if(j<0||j>=n||(Math.abs(d)==1 && k/width!=j/width)||dist[j]<=dist[k]+1)continue;
        dist[j]=(short)(dist[k]+1);queue[tail++]=j;
    }}
    for(int k=0;k<n;k++)if(depth[k]>0)depth[k]=(byte)Math.min(depth[k],1+(dist[k]-1)*2/3);
    softenBanks(queue,dirs,shoreReach);
 }
 private void softenBanks(int[] queue,int[] dirs,int reach){
    int tail=0;boolean[] seen=new boolean[depth.length];
    for(int k=0;k<depth.length;k++)if(depth[k]>0){queue[tail++]=k;seen[k]=true;}
    int head=0;for(int r=1;r<=reach && head<tail;r++){int end=tail;while(head<end){int k=queue[head++];for(int d:dirs){int j=k+d;if(j<0||j>=depth.length||seen[j]||(Math.abs(d)==1 && k/width!=j/width))continue;seen[j]=true;queue[tail++]=j;depth[j]=(byte)-r;}}}
 }
 IslandColumn shape(int x,int z,IslandColumn c){
    int d=depth[(z-z0)*width+x-x0];
    if(d==-128 || d==0 || d>0 && c.bottomY()>level-5)return c;
    if(d<0){
        int r=-d;
        double t=smoothstep(clamp01((r-1)/(double)(shoreReach-1)));
        int shore=level;
        int target=(int)Math.round(lerp(shore,c.groundY(),t));
        target=Math.max(c.bottomY(),target);
        return new IslandColumn(target,target,c.bottomY(),c.island(),false,shoreReach==16 && r<=5 && target-c.bottomY()>=5);
    }
    int bed=d==0?c.groundY():Math.max(level-d,c.bottomY()+4);
    return new IslandColumn(Math.max(bed,level),bed,c.bottomY(),c.island(),false);
 }
}
