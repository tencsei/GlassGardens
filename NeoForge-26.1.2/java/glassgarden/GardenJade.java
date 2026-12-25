package glassgarden;

import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

@WailaPlugin
public class GardenJade implements IWailaPlugin {
 public void register(IWailaCommonRegistration r){r.registerBlockDataProvider(new Data(),Garden.Farm.class);}
 public void registerClient(IWailaClientRegistration r){r.registerBlockComponent(new Display(),Garden.House.class);}
 static final Identifier KEY=Identifier.fromNamespaceAndPath("glassgarden","growth");
 static class Data implements IServerDataProvider<BlockAccessor>{
  public Identifier getUid(){return KEY;}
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
  public Identifier getUid(){return KEY;}
  public void appendTooltip(ITooltip tip,BlockAccessor a,IPluginConfig config){
   var root=a.getServerData();
   if(!root.contains("glassgarden"))return;
   var d=root.getCompoundOrEmpty("glassgarden");
   tip.add(Component.literal(d.getIntOr("fe",0)+" / "+d.getIntOr("cap",0)+" FE  •  "+d.getLongOr("rate",0)+" ").append(Component.translatable("glassgarden.rate")));
   if(d.getIntOr("plants",0)==0)tip.add(Component.translatable("glassgarden.empty"));
   else tip.add(Component.translatable("glassgarden.remaining",d.getIntOr("percent",0)+"%",(d.getIntOr("ticks",0)+19)/20));
   if(d.getIntOr("problem",0)!=0)tip.add(Component.translatable("glassgarden.problem"+d.getIntOr("problem",0)).withStyle(net.minecraft.ChatFormatting.RED));
  }
 }
}

