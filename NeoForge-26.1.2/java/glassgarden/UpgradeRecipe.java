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
 static final RecipeSerializer<ShapedRecipe> CODEC=new RecipeSerializer<>(
  com.mojang.serialization.codecs.RecordCodecBuilder.<ShapedRecipe>mapCodec(i->i.group(
  Recipe.CommonInfo.MAP_CODEC.forGetter(r->new Recipe.CommonInfo(r.showNotification())),
  CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(r->new CraftingRecipe.CraftingBookInfo(r.category(),r.group())),
  ShapedRecipePattern.MAP_CODEC.forGetter(r->r.pattern),
  ItemStackTemplate.CODEC.fieldOf("result").forGetter(r->((UpgradeRecipe)r).output)
 ).apply(i,UpgradeRecipe::new)),
  ShapedRecipe.STREAM_CODEC.map(UpgradeRecipe::new,r->r));
 final ItemStackTemplate output;
 UpgradeRecipe(Recipe.CommonInfo info,CraftingRecipe.CraftingBookInfo book,ShapedRecipePattern pattern,ItemStackTemplate output){
  super(info,book,pattern,output);this.output=output;
 }
 UpgradeRecipe(ShapedRecipe base){
  this(new Recipe.CommonInfo(base.showNotification()),new CraftingRecipe.CraftingBookInfo(base.category(),base.group()),base.pattern,ItemStackTemplate.fromNonEmptyStack(base.assemble(CraftingInput.EMPTY)));
 }
 public RecipeSerializer<ShapedRecipe> getSerializer(){return CODEC;}
 @Override public ItemStack assemble(CraftingInput grid){
  ItemStack result=super.assemble(grid);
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


