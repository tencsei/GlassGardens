package glassgarden;
import net.minecraft.resources.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.*;
import net.minecraft.world.item.*;
import net.minecraft.core.component.DataComponents;
@net.neoforged.fml.common.EventBusSubscriber(modid="glassgarden")
public class GardenTests {
 static void automation(Garden.Farm f,net.minecraft.server.level.ServerLevel l){
  var rules=Tablet.book(l).rules;
  var old=rules.get(Items.WHEAT_SEEDS);
  var recipe=Tablet.Rule.parse(Items.DIAMOND,100,"3,2,2,2,100,minecraft:emerald,1,1,100");
  if(recipe==null||!recipe.equals(Tablet.Rule.parse(Items.DIAMOND,100,recipe.extra())))throw new AssertionError("recipe");
  if(Tablet.Rule.parse(Items.DIAMOND,100,"1,1,3,2,100,minecraft:air,1,1,100")!=null)throw new AssertionError("range");
  rules.put(Items.WHEAT_SEEDS,recipe);
  f.bag.setItem(0,new ItemStack(Items.WHEAT_SEEDS));
  f.power.set(5000);
  f.configure(0);f.configure(0);
  if(f.accept(net.minecraft.core.Direction.DOWN)||!f.accept(net.minecraft.core.Direction.UP))throw new AssertionError("sides");
  f.configure(0);f.configure(0);
  f.configure(6);f.tick(l);
  if(f.problem!=(f.t==1?5:4)||f.power.getEnergyStored()!=5000)throw new AssertionError("pause");
  f.configure(6);f.configure(6);
  if(f.t>1){
   f.bag.setItem(Garden.size(f.t),new ItemStack(Garden.chips.get(5).get(),8));
   for(int k=0;k<3;k++)f.tick(l);
   if(f.power.getEnergyStored()!=4916||f.bag.countItem(Items.DIAMOND)!=2||f.bag.countItem(Items.EMERALD)!=1)throw new AssertionError("eco");
   f.bag.setItem(Garden.size(f.t),new ItemStack(Garden.chips.get(7).get(),5));
   for(int k=0;k<3;k++)f.tick(l);
   if(f.bag.countItem(Items.DIAMOND)!=5)throw new AssertionError("yield");
   f.bag.setItem(Garden.size(f.t),new ItemStack(Garden.chips.get(11).get(),8));
   if(f.bonus(true)!=48||f.strength(3)!=24)throw new AssertionError("fortune");
  }
  if(f.t==2){
   f.bag.clearContent();
   f.bag.setItem(0,new ItemStack(Items.WHEAT_SEEDS));
   rules.put(Items.WHEAT_SEEDS,new Tablet.Rule(Items.IRON_SWORD,1,1,1,14,14,100,Items.AIR,1,1,100));
   f.tick(l);
   if(!f.delivering||f.bag.countItem(Items.IRON_SWORD)!=12)throw new AssertionError("overflow");
   int charged=f.power.getEnergyStored();
   f.bag.clearContent();f.tick(l);
   if(f.delivering||f.bag.countItem(Items.IRON_SWORD)!=2||charged!=f.power.getEnergyStored())throw new AssertionError("remainder");
  }
  f.bag.clearContent();f.tick(l);f.power.set(0);
  if(old==null)rules.remove(Items.WHEAT_SEEDS);else rules.put(Items.WHEAT_SEEDS,old);
  System.out.println("AUTOMATION PASS "+f.t);
 }
 static final Identifier NAME=Identifier.fromNamespaceAndPath("glassgarden","cycles");
 @net.neoforged.bus.api.SubscribeEvent public static void register(net.neoforged.neoforge.registries.RegisterEvent e){
 e.register(Registries.TEST_FUNCTION,NAME,()->GardenTests::run);}
 @net.neoforged.bus.api.SubscribeEvent public static void tests(net.neoforged.neoforge.event.RegisterGameTestsEvent e){
 var env=e.registerEnvironment(NAME);
 e.registerTest(NAME,new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION,NAME),new TestData<>(env,Identifier.fromNamespaceAndPath("glassgarden","empty"),400,0,true)));}
 public static void run(GameTestHelper h){
 var l=h.getLevel(); var p=h.absolutePos(new BlockPos(2,2,2));
 Tablet.book(l).rules.put(Items.WHEAT_SEEDS,new Tablet.Rule(Items.DIAMOND,3));
 for(int t=1;t<=4;t++){
 var block=BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("glassgarden","greenhouse_"+t));
 l.setBlockAndUpdate(p,block.defaultBlockState());
 var f=(Garden.Farm)l.getBlockEntity(p);automation(f,l);
 f.bag.setItem(0,new ItemStack(Items.WHEAT_SEEDS));
 f.power.set(Garden.capacity(t));
 for(int i=0;i<Garden.duration(t);i++)f.tick(l);
 if(!f.bag.getItem(Garden.inputs(t)).is(Items.DIAMOND)||f.power.getEnergyStored()!=Garden.capacity(t)-3*Garden.duration(t))throw new AssertionError("cycle "+t);
 f.bag.setItem(Garden.size(t),new ItemStack(Garden.chips.get(2).get(),8));
 f.tick(l);
 var packed=new ItemStack(block);Garden.PackedItem.pack(f,packed);
 int n=Math.min(4,t+1);
 var next=BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("glassgarden","greenhouse_"+n));
 var result=new ItemStack(next);
 if(t<4)UpgradeRecipe.transfer(packed,result,t);else result=packed;
 var data=result.get(DataComponents.BLOCK_ENTITY_DATA);
 var copy=new Garden.Farm(p,next.defaultBlockState());
 data.loadInto(copy,l.registryAccess());
 if(copy.bag.getItem(Garden.size(n)).getCount()!=8||!copy.bag.getItem(0).is(Items.WHEAT_SEEDS)||!copy.bag.getItem(Garden.inputs(n)).is(Items.DIAMOND)||copy.power.getEnergyStored()!=f.power.getEnergyStored()||copy.time!=f.time)throw new AssertionError("transfer "+t);
 l.removeBlock(p,false);
 }
 System.out.println("GLASSGARDENS PASS");h.succeed();
 }
}

