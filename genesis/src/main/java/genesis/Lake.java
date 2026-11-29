package genesis;
import java.io.Serializable;
import java.util.*;

public final class Lake implements Serializable {
 private static final long serialVersionUID=1L;
 public static final int SIDE=48, SENSORS=6, LIMIT=160, MAX_NEURONS=32;
 public final Random random;
 public final double[] nutrient=new double[SIDE*SIDE], stimulus=new double[SIDE*SIDE], canvas=new double[SIDE*SIDE];
 public final ArrayList<Organism> population=new ArrayList<>();
 public final ArrayDeque<Integer> tones=new ArrayDeque<>();
 public long tick,births,deaths,nextId=1;
 public static final class Organism implements Serializable {
  private static final long serialVersionUID=1L;
  public final long id,parent; public final int generation;
  public int age,exposures,n=2;
  public double x,y,energy=26,trace,hue,heading;
  public double[][] w,r; public double[] state;
  Organism(long id,long parent,int generation,Random rng){
   this.id=id;this.parent=parent;this.generation=generation;
   x=rng.nextDouble()*SIDE;y=rng.nextDouble()*SIDE;hue=rng.nextDouble();
   w=new double[n][SENSORS];r=new double[n][n];state=new double[n];
   for(int i=0;i<n;i++){for(int j=0;j<SENSORS;j++)w[i][j]=rng.nextGaussian()*.35;for(int j=0;j<n;j++)r[i][j]=rng.nextGaussian()*.12;}
  }
  void grow(Random rng){
   if(n>=MAX_NEURONS)return;int old=n++;
   double[][] nw=new double[n][SENSORS],nr=new double[n][n];
   for(int i=0;i<old;i++){nw[i]=w[i].clone();System.arraycopy(r[i],0,nr[i],0,old);}
   for(int j=0;j<SENSORS;j++)nw[old][j]=rng.nextGaussian()*.12;
   for(int j=0;j<n;j++){nr[old][j]=rng.nextGaussian()*.08;nr[j][old]=rng.nextGaussian()*.08;}
   w=nw;r=nr;state=Arrays.copyOf(state,n);
  }
 }
 public Lake(long seed){random=new Random(seed);for(int i=0;i<5;i++)population.add(new Organism(nextId++,0,0,random));}
 static double clamp(double x,double a,double b){return Math.max(a,Math.min(b,x));}
 static double wrap(double x){return (x%SIDE+SIDE)%SIDE;}
 int index(double x,double y){return (int)wrap(y)*SIDE+(int)wrap(x);}
 public synchronized void feed(double x,double y,double amount){if(Double.isFinite(x)&&Double.isFinite(y)&&Double.isFinite(amount)) {int k=index(x,y);nutrient[k]=clamp(nutrient[k]+amount,0,20);}}
 /** Supplies numerical samples, not names or semantic descriptions. */
 public synchronized void introduce(double[] samples,int origin){
  if(samples==null)return;for(int i=0;i<Math.min(samples.length,256);i++)stimulus[Math.floorMod(origin+i,stimulus.length)]=Double.isFinite(samples[i])?clamp(samples[i],0,1):0;
 }
 public synchronized void step(){
  tick++;for(int i=0;i<stimulus.length;i++)stimulus[i]*=.99;
  for(int i=0;i<28;i++){int k=random.nextInt(nutrient.length);nutrient[k]=Math.min(20,nutrient[k]+1);}
  ArrayList<Organism> children=new ArrayList<>();
  Iterator<Organism> it=population.iterator();
  while(it.hasNext()){
   Organism c=it.next();c.age++;
   int pos=index(c.x,c.y);double s=stimulus[pos];
   double[] in={nutrient[pos]/20,(nutrient[index(c.x+1,c.y)]-nutrient[index(c.x-1,c.y)])/20,(nutrient[index(c.x,c.y+1)]-nutrient[index(c.x,c.y-1)])/20,s,clamp(c.energy/60,0,1),c.trace};
   double[] old=c.state.clone();
   for(int i=0;i<c.n;i++){double sum=0;for(int j=0;j<SENSORS;j++)sum+=c.w[i][j]*in[j];for(int j=0;j<c.n;j++)sum+=c.r[i][j]*old[j];c.state[i]=Math.tanh(sum);}
   double dx=c.state[0]*.85+random.nextGaussian()*.18,dy=c.state[1]*.85+random.nextGaussian()*.18;
   c.heading=Math.atan2(dy,dx);c.x=wrap(c.x+dx);c.y=wrap(c.y+dy);pos=index(c.x,c.y);
   double uptake=Math.min(nutrient[pos],.85);nutrient[pos]-=uptake;
   double reward=uptake-.11;c.energy+=reward-.003*c.n-.025*(Math.abs(c.state[0])+Math.abs(c.state[1]));
   c.trace=.92*c.trace+.08*s;
   for(int i=0;i<c.n;i++){for(int j=0;j<SENSORS;j++)c.w[i][j]=clamp(c.w[i][j]+.006*reward*c.state[i]*in[j],-2,2);
    for(int j=0;j<c.n;j++)c.r[i][j]=clamp(c.r[i][j]+.001*reward*c.state[i]*old[j],-1,1);}
   if(s>.08){c.exposures++;if(c.exposures%50==0&&c.energy>12&&c.n<MAX_NEURONS){c.grow(random);c.energy-=2;}}
   if(c.state[0]+c.state[1]>.22&&c.energy>2){canvas[pos]=Math.max(canvas[pos],.2+.8*c.hue);c.energy-=.015;
    if(tick%8==0){tones.addLast(36+(int)(clamp((c.state[1]+1)*.5,0,1)*36));if(tones.size()>256)tones.removeFirst();}}
   if(c.energy<=0||c.age>18000){it.remove();deaths++;continue;}
   if(c.energy>46&&c.age>80&&population.size()+children.size()<LIMIT){
    Organism d=new Organism(nextId++,c.id,c.generation+1,random);d.n=c.n;d.hue=clamp(c.hue+random.nextGaussian()*.08,0,1);d.w=new double[d.n][SENSORS];d.r=new double[d.n][d.n];d.state=new double[d.n];
    for(int i=0;i<d.n;i++){for(int j=0;j<SENSORS;j++)d.w[i][j]=clamp(c.w[i][j]+random.nextGaussian()*.06,-2,2);for(int j=0;j<d.n;j++)d.r[i][j]=clamp(c.r[i][j]+random.nextGaussian()*.04,-1,1);}
    c.energy*=.5;d.energy=c.energy;d.x=wrap(c.x+1);d.y=wrap(c.y+1);
    if(random.nextDouble()<.12)d.grow(random);children.add(d);births++;
   }
  }population.addAll(children);
 }
 public synchronized String report(boolean english){
  int neurons=0,g=0;for(Organism c:population){neurons+=c.n;g=Math.max(g,c.generation);}
  return (english?"Population ":"Popolazione ")+population.size()+" | "+(english?"Neurons ":"Neuroni ")+neurons+" | "+(english?"Births ":"Nascite ")+births+" | "+(english?"Deaths ":"Morti ")+deaths+" | "+(english?"Generation ":"Generazione ")+g;
 }
}
