package glassgarden;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;

final class Settings {
 record Tier(IntValue buffer,IntValue ticks,IntValue usage){}
 static final Tier[] tiers=new Tier[5];
 static final IntValue[] speed=new IntValue[4],drain=new IntValue[4];
 static final ForgeConfigSpec SPEC;
 static {
  var b=new ForgeConfigSpec.Builder();
  for(int t=1;t<=4;t++){
   b.comment(new String[]{"","Earthly Garden","Celestial Garden","Paradise Garden","Imperial Garden"}[t]).push("tier"+t);
   tiers[t]=new Tier(
    b.comment("Energy storage capacity in FE. Set this to at least the value of fePerTick.")
     .defineInRange("bufferFE",10000*t,1,1000000000),
    b.comment("Ticks between harvests (20 ticks per second). Lower values make crops grow faster.")
     .defineInRange("growthTicks",600,1,1728000),
    b.comment("FE consumed per tick by the entire greenhouse. Set to 0 to disable energy consumption.")
     .defineInRange("fePerTick",2<<t,0,1000000));
   b.pop();
  }
  b.push("upgrades");
  for(int i=1;i<=3;i++){
   b.push("tier"+i);
   speed[i]=b.comment("Additional growth speed per chip in percent").defineInRange("speedPercent",new int[]{0,10,25,50}[i],0,1000);
   drain[i]=b.comment("Additional FE/t per chip in percent of the original total, rounded up").defineInRange("energyPercent",new int[]{0,10,25,50}[i],0,1000);
   b.pop();
  }
  b.pop();
  SPEC=b.build();
 }
}



