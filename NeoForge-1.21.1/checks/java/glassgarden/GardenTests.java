package glassgarden;
import net.minecraft.resources.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.*;
import net.minecraft.world.item.*;
import net.minecraft.core.component.DataComponents;
@net.neoforged.neoforge.gametest.GameTestHolder("glassgarden")
@net.neoforged.neoforge.gametest.PrefixGameTestTemplate(false)
public class GardenTests {
 @GameTest(template="empty",timeoutTicks=400) public static void run(GameTestHelper h){
 var l=h.getLevel(); var p=h.absolutePos(new BlockPos(2,2,2));
 Tablet.book(l).rules.put(Items.WHEAT_SEEDS,new Tablet.Rule(Items.DIAMOND,3));
 for(int t=1;t<=4;t++){
 var block=BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("glassgarden","greenhouse_"+t));
 l.setBlockAndUpdate(p,block.defaultBlockState());
 var f=(Garden.Farm)l.getBlockEntity(p);
 f.bag.setItem(0,new ItemStack(Items.WHEAT_SEEDS));
 f.power.set(Garden.capacity(t));
 for(int i=0;i<Garden.duration(t);i++)f.tick(l);
 if(!f.bag.getItem(Garden.inputs(t)).is(Items.DIAMOND)||f.power.getEnergyStored()!=Garden.capacity(t)-3*Garden.duration(t))throw new AssertionError("cycle "+t);
 f.bag.setItem(Garden.size(t),new ItemStack(Garden.chips.get(2).get(),8));
 f.tick(l);
 var packed=new ItemStack(block);Garden.PackedItem.pack(f,packed);
 int n=Math.min(4,t+1);
 var next=BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("glassgarden","greenhouse_"+n));
 var result=new ItemStack(next);
 if(t<4)UpgradeRecipe.transfer(packed,result,t);else result=packed;
 var data=result.get(DataComponents.BLOCK_ENTITY_DATA);
 var copy=new Garden.Farm(p,next.defaultBlockState());
 copy.loadWithComponents(data.copyTag(),l.registryAccess());
 if(copy.bag.getItem(Garden.size(n)).getCount()!=8||!copy.bag.getItem(0).is(Items.WHEAT_SEEDS)||!copy.bag.getItem(Garden.inputs(n)).is(Items.DIAMOND)||copy.power.getEnergyStored()!=f.power.getEnergyStored()||copy.time!=f.time)throw new AssertionError("transfer "+t);
 l.removeBlock(p,false);
 }
 System.out.println("GLASSGARDENS PASS");h.succeed();
 }
}
