package glassgarden;

import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.nbt.CompoundTag;

import net.minecraft.core.component.DataComponents;
final class UpgradeRecipe extends ShapedRecipe {
 static final RecipeSerializer<ShapedRecipe> CODEC=new RecipeSerializer<>(){
  public com.mojang.serialization.MapCodec<ShapedRecipe> codec(){
   return ShapedRecipe.Serializer.CODEC.xmap(UpgradeRecipe::new,r->r);
  }
  public net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf,ShapedRecipe> streamCodec(){
   return ShapedRecipe.Serializer.STREAM_CODEC.map(UpgradeRecipe::new,r->r);
  }
 };
 UpgradeRecipe(ShapedRecipe base){
  super(base.group(),base.category(),base.pattern,base.assemble(CraftingInput.EMPTY,RegistryAccess.EMPTY),base.showNotification());
 }
 public RecipeSerializer<ShapedRecipe> getSerializer(){return CODEC;}
 @Override public ItemStack assemble(CraftingInput grid,net.minecraft.core.HolderLookup.Provider access){
  ItemStack result=super.assemble(grid,access);
  for(int i=0;i<grid.size();i++){
   ItemStack stack=grid.getItem(i);
   if(stack.getItem() instanceof Garden.PackedItem item){
    transfer(stack,result,((Garden.House)item.getBlock()).tier);
    break;
   }
  }
  return result;
 }
 static void transfer(ItemStack stack,ItemStack result,int tier){
  var old=stack.get(DataComponents.BLOCK_ENTITY_DATA);
  if(old==null)return;
  var tag=old.copyTagWithoutId();
  for(var entry:tag.getListOrEmpty("Items")){
   var row=(CompoundTag)entry;
   int slot=row.getByteOr("Slot",(byte)0)&255;
   if(slot==Garden.size(tier))slot=Garden.size(tier+1);
   else if(slot>=Garden.inputs(tier))slot+=Garden.inputs(tier+1)-Garden.inputs(tier);
   row.putByte("Slot",(byte)slot);
  }
  tag.putString("Planting",tag.getStringOr("Planting","")+"minecraft:air/|".repeat(Garden.inputs(tier+1)-Garden.inputs(tier)));
  result.set(DataComponents.MAX_STACK_SIZE,1);
  result.set(DataComponents.BLOCK_ENTITY_DATA,net.minecraft.world.item.component.TypedEntityData.of(Garden.type.get(),tag));
 }
}

