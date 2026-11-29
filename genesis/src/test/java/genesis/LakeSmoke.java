package genesis;
import java.io.*;
public final class LakeSmoke {
 static void check(boolean yes,String message){if(!yes)throw new AssertionError(message);}
 public static void main(String[] args)throws Exception{
  Lake l=new Lake(17);check(l.population.size()==5,"five founders");
  for(Lake.Organism o:l.population)check(o.n==2&&o.generation==0&&o.parent==0,"primordial founders");
  Lake.Organism o=l.population.get(0);double original=o.w[0][4];l.feed(o.x,o.y,20);l.step();
  check(l.tick==1,"clock");check(o.w[0][4]!=original,"plasticity");
  int old=o.n;o.grow(l.random);check(o.n==old+1&&o.w[0][4]!=original,"growth");
  for(int i=0;i<1000;i++)l.step();
  check(l.population.size()==5+l.births-l.deaths,"population accounting");check(l.population.size()<=Lake.LIMIT,"population limit");
  ByteArrayOutputStream b=new ByteArrayOutputStream();try(ObjectOutputStream out=new ObjectOutputStream(b)){out.writeObject(l);}
  Lake restored;try(ObjectInputStream in=new ObjectInputStream(new ByteArrayInputStream(b.toByteArray()))){restored=(Lake)in.readObject();}
  check(restored.tick==l.tick&&restored.population.size()==l.population.size(),"persistence");
  l.step();restored.step();check(l.report(false).equals(restored.report(false)),"resume");
  System.out.println("GENESIS checks passed: "+l.report(true));
 }
}
