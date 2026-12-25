package glassgarden;

import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

@WailaPlugin
public class GardenJade implements IWailaPlugin {
 public void register(IWailaCommonRegistration r){r.registerBlockDataProvider(new Data(),Garden.Farm.class);}
 public void registerClient(IWailaClientRegistration r){r.registerBlockComponent(new Display(),Garden.House.class);}
 static final ResourceLocation KEY=ResourceLocation.fromNamespaceAndPath("glassgarden","growth");
 static class Data implements IServerDataProvider<BlockAccessor>{
  public ResourceLocation getUid(){return KEY;}
  public void appendServerData(CompoundTag root,BlockAccessor accessor){
   if(accessor.getBlockEntity() instanceof Garden.Farm f){
    var d=new CompoundTag();
    d.putInt("fe",f.power.getEnergyStored());
    d.putInt("cap",f.power.getMaxEnergyStored());
    d.putLong("rate",f.required);
    d.putInt("problem",f.problem);
    d.putInt("plants",f.getBlockState().getValue(Garden.COUNT));
    d.putInt("percent",(100*f.time+f.fraction)/Garden.duration(f.t));
    d.putInt("ticks",f.remaining());
    root.put("glassgarden",d);
   }
  }
 }
 static class Display implements IBlockComponentProvider{
  public ResourceLocation getUid(){return KEY;}
  public void appendTooltip(ITooltip tip,BlockAccessor a,IPluginConfig config){
   var root=a.getServerData();
   if(!root.contains("glassgarden"))return;
   var d=root.getCompound("glassgarden");
   tip.add(Component.literal(d.getInt("fe")+" / "+d.getInt("cap")+" FE  •  "+d.getLong("rate")+" ").append(Component.translatable("glassgarden.rate")));
   if(d.getInt("plants")==0)tip.add(Component.translatable("glassgarden.empty"));
   else tip.add(Component.translatable("glassgarden.remaining",d.getInt("percent")+"%",(d.getInt("ticks")+19)/20));
   if(d.getInt("problem")!=0)tip.add(Component.translatable("glassgarden.problem"+d.getInt("problem")).withStyle(net.minecraft.ChatFormatting.RED));
  }
 }
}

