package glassgarden;

import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.*;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder("glassgarden")
@PrefixGameTestTemplate(false)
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
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 @GameTest(template="empty",timeoutTicks=200)
 public static void cycles(GameTestHelper helper) throws java.io.IOException {
  var level=helper.getLevel();
  var pos=helper.absolutePos(new BlockPos(2,2,2));
  for(int tier=1;tier<=4;tier++){
   var id=new ResourceLocation("glassgarden","greenhouse_"+tier);
   var block=ForgeRegistries.BLOCKS.getValue(id);
   check(level.getRecipeManager().byKey(id).isPresent(),"missing recipe "+id);
   level.setBlockAndUpdate(pos,block.defaultBlockState());
   var farm=(Garden.Farm)level.getBlockEntity(pos);automation(farm,level);
   check(farm.n==new int[]{0,1,3,6,9}[tier]&&farm.bag.getContainerSize()==farm.n+tier*6+1,"slots");
   var player=net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(level);
   var panel=(Garden.Panel)farm.createMenu(1,player.getInventory(),player);
   check(panel.slots.size()==farm.n+6*tier+37,"player inventory");
   check(panel.getSlot(0).mayPlace(new ItemStack(Items.WHEAT_SEEDS)),"seed slot");
   check(!panel.getSlot(0).mayPlace(new ItemStack(Items.STONE)),"reject stone");
   check(!panel.getSlot(farm.n).mayPlace(new ItemStack(Items.WHEAT)),"output only");
   if(tier==4){
    for(int i=0;i<69;i++){
     var slot=panel.getSlot(i<33?i:i+1);
     int j=i<9?i:i<33?i-9:i-33;
     int x=i<9?22+j%3*18:i<33?84+j%6*18:26+j%9*18;
     int y=i<9?28+j/3*18:i<33?26+j/6*18:i<60?128+j/9*18:186;
     check(slot.x==x&&slot.y==y,"imperial slot "+i);
    }
   }
   check(panel.limit()==Garden.capacity(tier),"FE sync");
   for(int i=0;i<farm.n;i++)farm.bag.setItem(i,new ItemStack(Items.WHEAT_SEEDS));
   for(var side:Direction.values()){
    var fe=farm.getCapability(ForgeCapabilities.ENERGY,side).resolve().orElseThrow();
    int ticks=Garden.duration(tier),amount=Garden.cost(tier)*ticks;
    farm.tick(level);
    check(farm.time==0,"unpowered progress");
    check(fe.receiveEnergy(amount,true)==amount&&fe.getEnergyStored()==0,"simulation");
    check(fe.receiveEnergy(amount,false)==amount,"FE input");
    int stages=0;
    for(int tick=0;tick<ticks;tick++){
     farm.tick(level);
     stages|=1<<level.getBlockState(pos).getValue(Garden.STAGE);
     if(tick==ticks/2){
      var copy=new Garden.Farm(pos,farm.getBlockState());
      copy.load(farm.saveWithoutMetadata());
      check(copy.time==farm.time&&copy.power.getEnergyStored()==fe.getEnergyStored()&&copy.bag.countItem(Items.WHEAT_SEEDS)==farm.n,"NBT");
     }
    }
    check(stages==510&&level.getBlockEntity(pos)==farm,"growth");
    check(fe.getEnergyStored()==0&&farm.bag.countItem(Items.WHEAT)==farm.n,"harvest");
    var q=pos.relative(side);
    level.setBlockAndUpdate(q,(side.getAxis()==Direction.Axis.Y?Blocks.CHEST:Blocks.BARREL).defaultBlockState());
    farm.export(level);
    check(((Container)level.getBlockEntity(q)).countItem(Items.WHEAT)==farm.n&&farm.bag.countItem(Items.WHEAT)==0,"export "+side);
    check(farm.bag.countItem(Items.WHEAT_SEEDS)==farm.n,"seed retention");
    level.removeBlock(q,false);
   }
   for(int k=farm.n;k>=0;k--){
    farm.tick(level);
    check(level.getBlockState(pos).getValue(Garden.COUNT)==k,"visible crop count");
    if(k>0)farm.bag.removeItemNoUpdate(k-1);
   }
   int chipSlot=panel.total-1;
   var socket=panel.getSlot(chipSlot);
   check(socket.getMaxStackSize()==8&&!socket.mayPlace(new ItemStack(Items.WHEAT_SEEDS)),"socket");
   farm.bag.setItem(0,new ItemStack(Items.WHEAT_SEEDS));
   for(int j=0;j<3;j++){
    Item chip=Garden.chips.get(j).get();
    socket.set(new ItemStack(chip,8));
    int speed=new int[]{180,300,500}[j];
    int ticks=(60000+speed-1)/speed;
    int drain=(Garden.cost(tier)*speed+99)/100;
    check(farm.cycleTicks()==ticks,"upgrade duration");
    farm.power.set(ticks*drain);
    for(int k=0;k<ticks;k++)farm.tick(level);
    check(farm.bag.countItem(Items.WHEAT)==1&&farm.power.getEnergyStored()==0,"upgrade harvest");
    check(panel.stat(0,4)==drain&&panel.stat(4,2)==ticks,"upgrade metrics");
    var restored=new Garden.Farm(pos,farm.getBlockState());
    restored.load(farm.saveWithoutMetadata());
    check(restored.bag.countItem(chip)==8,"chip NBT");
    farm.bag.clearContent();
    farm.bag.setItem(0,new ItemStack(Items.WHEAT_SEEDS));
   }
   socket.set(new ItemStack(Garden.chips.get(0).get(),4));
   panel.getSlot(panel.total).set(new ItemStack(Garden.chips.get(1).get(),5));
   check(panel.quickMoveStack(player,panel.total).isEmpty()&&socket.getItem().getCount()==4,"mixed chips");
   panel.getSlot(panel.total).set(new ItemStack(Garden.chips.get(0).get(),6));
   panel.quickMoveStack(player,panel.total);
   check(socket.getItem().getCount()==8&&panel.getSlot(panel.total).getItem().getCount()==2,"stack cap");
   panel.getSlot(panel.total).set(ItemStack.EMPTY);
   farm.bag.clearContent();
   if(tier<4){
    var nextId=new ResourceLocation("glassgarden","greenhouse_"+(tier+1));
    check(level.getRecipeManager().byKey(nextId).orElseThrow() instanceof UpgradeRecipe,"upgrade recipe");
    farm.bag.setItem(0,new ItemStack(Items.WHEAT_SEEDS));
    farm.bag.setItem(farm.n,new ItemStack(Items.GOLD_INGOT,7));
    farm.bag.setItem(Garden.size(tier),new ItemStack(Garden.chips.get(0).get(),3));
    var old=new ItemStack(block);
    farm.saveToItem(old);
    var next=new ItemStack(ForgeRegistries.ITEMS.getValue(nextId));
    UpgradeRecipe.transfer(old,next,tier);
    var upgraded=new Garden.Farm(pos,ForgeRegistries.BLOCKS.getValue(nextId).defaultBlockState());
    upgraded.load(BlockItem.getBlockEntityData(next));
    check(upgraded.bag.getItem(0).is(Items.WHEAT_SEEDS)&&upgraded.bag.getItem(upgraded.n).getCount()==7&&
     upgraded.bag.getItem(Garden.size(tier+1)).getCount()==3,"upgrade slots");
    farm.bag.clearContent();
   }
   System.out.println("GlassGardens PASS upgrades "+tier);
   System.out.println("GlassGardens PASS tier "+tier);
  }
  var book=Tablet.book(level);
  var farm=(Garden.Farm)level.getBlockEntity(pos);automation(farm,level);
  farm.bag.clearContent();
  farm.bag.setItem(0,new ItemStack(Items.WHEAT_SEEDS));
  farm.bag.setItem(1,new ItemStack(Items.WHEAT_SEEDS));
  try{
   var rule=new Tablet.Rule(Items.DIAMOND,3);
   book.rules.put(Items.WHEAT_SEEDS,rule);
   check(Tablet.Book.read(book.save(new net.minecraft.nbt.CompoundTag())).rules.get(Items.WHEAT_SEEDS).equals(rule),"recipe persistence");
   var path=java.nio.file.Files.createTempDirectory("garden-test").resolve("recipes.dat");
   var first=Tablet.load(path,()->book);
   var other=Tablet.load(path,()->{throw new AssertionError("legacy override");});
   check(rule.equals(other.rules.get(Items.WHEAT_SEEDS)),"global migration");
   first.rules.clear();
   Tablet.write(path,first);
   check(Tablet.load(path,()->book).rules.isEmpty(),"global reset across worlds");
   first.rules.put(Items.WHEAT_SEEDS,rule);
   Tablet.write(path,first);
   check(rule.equals(Tablet.load(path,()->null).rules.get(Items.WHEAT_SEEDS)),"new world");
   java.nio.file.Files.delete(path);
   java.nio.file.Files.delete(path.getParent());
   System.out.println("GlassGardens PASS global recipes");
   farm.power.set(5);farm.tick(level);
   check(farm.time==0&&farm.power.getEnergyStored()==5,"low FE");
   farm.power.set(6*Garden.duration(4));
   for(int i=0;i<Garden.duration(4);i++)farm.tick(level);
   check(farm.bag.countItem(Items.DIAMOND)==2&&farm.power.getEnergyStored()==0,"custom harvest");
   book.rules.put(Items.WHEAT_SEEDS,new Tablet.Rule(Items.EMERALD,0));
   farm.tick(level);
   check(farm.time==1,"free recipe");
   book.rules.remove(Items.WHEAT_SEEDS);
   farm.tick(level);
   check(farm.time==0,"reset");
   System.out.println("GlassGardens PASS tablet");
  }finally{book.rules.remove(Items.WHEAT_SEEDS);}
  book.rules.put(Items.WHEAT_SEEDS,new Tablet.Rule(Items.DIAMOND,4));
  try{
   farm.bag.clearContent();
   farm.bag.setItem(0,new ItemStack(Items.WHEAT_SEEDS));
   farm.bag.setItem(Garden.size(4),new ItemStack(Garden.chips.get(2).get(),8));
   farm.power.set(0);farm.tick(level);
   check(farm.problem==2,"energy warning");
   farm.power.set(8000);
   for(int i=farm.n;i<Garden.size(4);i++)farm.bag.setItem(i,new ItemStack(Items.STONE,64));
   farm.tick(level);
   check(farm.problem==1&&farm.power.getEnergyStored()==8000,"full output");
   farm.bag.setItem(farm.n,new ItemStack(Items.STONE,12));
   farm.time=595;farm.tick(level);
   check(farm.problem==1&&farm.time==595&&farm.waiting!=null,"incompatible output");
   var loot=net.minecraft.world.level.block.Block.getDrops(farm.getBlockState(),level,pos,farm);
   check(loot.size()==1&&loot.get(0).getMaxStackSize()==1,"single packed drop");
   ItemStack packed=loot.get(0);
   var state=farm.getBlockState().getBlock().defaultBlockState();
   level.removeBlock(pos,false);
   level.setBlockAndUpdate(pos,state);
   check(BlockItem.updateCustomBlockEntityTag(level,null,pos,packed),"place packed block");
   var restored=(Garden.Farm)level.getBlockEntity(pos);
   check(restored.time==595&&restored.power.getEnergyStored()==8000&&restored.bag.countItem(Items.STONE)==1484&&
    restored.bag.countItem(Garden.chips.get(2).get())==8&&restored.bag.countItem(Items.WHEAT_SEEDS)==1,"packed inventory");
   restored.bag.removeItemNoUpdate(restored.n);restored.tick(level);
   check(restored.problem==0&&restored.bag.countItem(Items.DIAMOND)==1&&restored.power.getEnergyStored()==7980,"resume harvest");
   book.rules.put(Items.WHEAT_SEEDS,new Tablet.Rule(Items.DIAMOND,40000));
   restored.tick(level);
   check(restored.problem==3,"buffer warning");
   System.out.println("GlassGardens PASS packed drop and warnings");
  }finally{book.rules.remove(Items.WHEAT_SEEDS);}
  helper.succeed();
 }
}









