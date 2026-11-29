package genesis;
import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public final class GenesisActivity extends Activity {
 Lake lake=new Lake(42); final Handler handler=new Handler(Looper.getMainLooper());
 Scene top,eye; TextView status; boolean running=true,manual=false,english=false; int selection=0,mode=0;
 float angle=0,light=1,sensitivity=1,field=75; int water=0xff0a3545; double moveX=0,moveY=0;
 Lake.Organism selected(){return lake.population.isEmpty()?null:lake.population.get(Math.floorMod(selection,lake.population.size()));}
 final Runnable loop=new Runnable(){public void run(){
  if(running){Lake.Organism c=selected();double x=c==null?0:c.x,y=c==null?0:c.y;
   lake.step();if(manual&&c!=null&&lake.population.contains(c)){c.x=Lake.wrap(x+moveX);c.y=Lake.wrap(y+moveY);if(moveX!=0||moveY!=0)c.heading=Math.atan2(moveY,moveX);}}
  status.setText(lake.report(english)+(selected()==null?"":" | #"+selected().id+" E "+(int)selected().energy));top.invalidate();eye.invalidate();handler.postDelayed(this,85);
 }};
 @Override public void onCreate(Bundle b){super.onCreate(b);
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(0xff081a25);
  status=new TextView(this);status.setTextColor(-1);root.addView(status);
  top=new Scene(false);eye=new Scene(true);root.addView(top,new LinearLayout.LayoutParams(-1,0,1));root.addView(eye,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout row=new LinearLayout(this);root.addView(row);button(row,"Fråg →",()->selection++);button(row,"Pausa",()->running=!running);button(row,"Manuale",()->manual=!manual);button(row,"Cibo",()->{Lake.Organism c=selected();if(c!=null)for(int i=0;i<8;i++)lake.feed(c.x+i%3,c.y+i/3,15);});
  LinearLayout ctrl=new LinearLayout(this);root.addView(ctrl);direction(ctrl,"↑",0,-.8);direction(ctrl,"↓",0,.8);direction(ctrl,"←",-.8,0);direction(ctrl,"→",.8,0);button(ctrl,"Occhio",()->mode=(mode+1)%4);
  seek(root,"Luminosità",100,200,v->light=v/100f);seek(root,"Sensibilità",100,200,v->sensitivity=v/100f);seek(root,"Campo visivo",75,140,v->field=Math.max(15,v));
  setContentView(root);handler.post(loop);
 }
 interface Change{void set(int n);}
 void seek(LinearLayout root,String label,int value,int max,Change change){LinearLayout r=new LinearLayout(this);TextView t=new TextView(this);t.setTextColor(-1);t.setText(label);r.addView(t);SeekBar s=new SeekBar(this);s.setMax(max);s.setProgress(value);r.addView(s,new LinearLayout.LayoutParams(0,-2,1));s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar a,int p,boolean u){change.set(p);}public void onStartTrackingTouch(SeekBar a){}public void onStopTrackingTouch(SeekBar a){}});root.addView(r);}
 void button(LinearLayout r,String text,Runnable f){Button b=new Button(this);b.setText(text);b.setTextSize(11);r.addView(b,new LinearLayout.LayoutParams(0,-2,1));b.setOnClickListener(v->f.run());}
 void direction(LinearLayout r,String text,double x,double y){Button b=new Button(this);b.setText(text);r.addView(b,new LinearLayout.LayoutParams(0,-2,1));b.setOnTouchListener((v,e)->{if(e.getAction()==MotionEvent.ACTION_DOWN){manual=true;moveX=x;moveY=y;}if(e.getAction()==MotionEvent.ACTION_UP||e.getAction()==MotionEvent.ACTION_CANCEL){moveX=moveY=0;v.performClick();}return true;});}
 @Override protected void onDestroy(){handler.removeCallbacks(loop);super.onDestroy();}
 class Scene extends View{
  final boolean first;Paint p=new Paint(3);float touch;
  Scene(boolean first){super(GenesisActivity.this);this.first=first;}
  @Override public boolean onTouchEvent(MotionEvent e){if(first)return false;if(e.getAction()==MotionEvent.ACTION_DOWN){touch=e.getX();return true;}if(e.getAction()==MotionEvent.ACTION_MOVE){angle+=(e.getX()-touch)*.008f;touch=e.getX();invalidate();return true;}return true;}
  int filter(int color){if(!first)return color;float r=Color.red(color),g=Color.green(color),b=Color.blue(color);
   if(mode==1){r=g=b=(r+g+b)/3;}else if(mode==2){g=r=0;}else if(mode==3){b=g=0;}
   float gain=light*sensitivity;return Color.rgb((int)Math.min(255,r*gain),(int)Math.min(255,g*gain),(int)Math.min(255,b*gain));}
  float[] project(double x,double y,double z){double a=first?selected().heading-Math.PI/2:angle,dx=x-(first?selected().x:24),dy=y-(first?selected().y:24);
   double xx=dx*Math.cos(a)-dy*Math.sin(a),yy=dx*Math.sin(a)+dy*Math.cos(a);
   double depth=first?yy:yy*.55+48; if(depth<.4)return null;
   double focal=first?getWidth()/(2*Math.tan(Math.toRadians(field/2))):getWidth()*1.05;
   return new float[]{(float)(getWidth()/2+xx*focal/depth),(float)(getHeight()*.51+(first?(2-z):yy*.50-z)*focal/depth),(float)(focal/depth)};
  }
  void dot(Canvas c,double x,double y,double z,int color,float size){float[] q=project(x,y,z);if(q==null)return;p.setColor(filter(color));c.drawCircle(q[0],q[1],Math.max(1,Math.min(50,q[2]*size)),p);}
  @Override protected void onDraw(Canvas c){super.onDraw(c);c.drawColor(filter(water));p.setTextSize(30);p.setColor(-1);c.drawText(first?"OCCHIO / "+(manual?"MANUALE":"AUTONOMO"):"LAGO / trascina per ruotare",12,33,p);
   if(selected()==null)return;
   for(int i=0;i<Lake.SIDE;i+=2)for(int j=0;j<Lake.SIDE;j+=2){double food=lake.nutrient[j*Lake.SIDE+i];dot(c,i,j,0,food>2?0xffab8655:0xff246070,food>2?.24f:.06f);}
   for(Lake.Organism o:lake.population){if(first&&o==selected())continue;float[] q=project(o.x,o.y,1);if(q==null)continue;float r=Math.max(3,Math.min(40,q[2]*.55f));
    p.setColor(filter(Color.HSVToColor(new float[]{(float)(o.hue*360),.65f,.92f})));c.drawOval(q[0]-r,q[1]-r*.65f,q[0]+r,q[1]+r*.65f,p);float[] tail=project(o.x-Math.cos(o.heading)*1.5,o.y-Math.sin(o.heading)*1.5,1);
    if(tail!=null){p.setStrokeWidth(Math.max(2,r*.22f));c.drawLine(q[0],q[1],tail[0],tail[1],p);}p.setColor(filter(0xff10152a));c.drawCircle(q[0]+r*.35f,q[1]-r*.1f,r*.25f,p);}
  }
 }
}
