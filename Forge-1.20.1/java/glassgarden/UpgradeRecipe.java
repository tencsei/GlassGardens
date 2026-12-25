package glassgarden;

import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.nbt.CompoundTag;

final class UpgradeRecipe extends ShapedRecipe {
 static final Serializer CODEC=new Serializer();
 UpgradeRecipe(ShapedRecipe base){
  super(base.getId(),base.getGroup(),base.category(),base.getWidth(),base.getHeight(),
   base.getIngredients(),base.getResultItem(RegistryAccess.EMPTY),base.showNotification());
 }
 public RecipeSerializer<?> getSerializer(){return CODEC;}
 @Override public ItemStack assemble(CraftingContainer grid,RegistryAccess access){
  ItemStack result=super.assemble(grid,access);
  for(int i=0;i<grid.getContainerSize();i++){
   ItemStack stack=grid.getItem(i);
   if(stack.getItem() instanceof Garden.PackedItem item){
    transfer(stack,result,((Garden.House)item.getBlock()).tier);
    break;
   }
  }
  return result;
 }
 static void transfer(ItemStack stack,ItemStack result,int tier){
  CompoundTag old=BlockItem.getBlockEntityData(stack);
  if(old==null)return;
  var tag=old.copy();
  for(var entry:tag.getList("Items",10)){
   var row=(CompoundTag)entry;
   int slot=row.getByte("Slot")&255;
   if(slot==Garden.size(tier))slot=Garden.size(tier+1);
   else if(slot>=Garden.inputs(tier))slot+=Garden.inputs(tier+1)-Garden.inputs(tier);
   row.putByte("Slot",(byte)slot);
  }
  tag.putString("Planting",tag.getString("Planting")+"minecraft:air/|".repeat(Garden.inputs(tier+1)-Garden.inputs(tier)));
  BlockItem.setBlockEntityData(result,Garden.type.get(),tag);
 }
 static class Serializer extends ShapedRecipe.Serializer {
  public ShapedRecipe fromJson(ResourceLocation id,JsonObject json){return new UpgradeRecipe(super.fromJson(id,json));}
  public ShapedRecipe fromNetwork(ResourceLocation id,FriendlyByteBuf buf){return new UpgradeRecipe(super.fromNetwork(id,buf));}
 }
}
