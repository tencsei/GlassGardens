package glassgarden;

import java.util.*;
import mezz.jei.api.*;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.core.registries.BuiltInRegistries;

@JeiPlugin
public class GardenJei implements IModPlugin {
 public record Crop(Item seed,Item result,int count,Tablet.Rule parameters){}
 static final RecipeType<Crop> TYPE=RecipeType.create("glassgarden","growing",Crop.class);
 public ResourceLocation getPluginUid(){return ResourceLocation.fromNamespaceAndPath("glassgarden","jei");}
 static ItemStack house(int t){return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("glassgarden","greenhouse_"+t)));}
 public void registerCategories(IRecipeCategoryRegistration r){r.addRecipeCategories(new Category(r.getJeiHelpers().getGuiHelper()));}
 public void registerRecipeCatalysts(IRecipeCatalystRegistration r){
  for(int t=1;t<=4;t++)r.addRecipeCatalyst(house(t),TYPE);
 }
 final Map<Crop,Crop> known=new HashMap<>();
 Set<Crop> shown=new LinkedHashSet<>();
 Set<Crop> collect(){
  Set<Crop> list=new LinkedHashSet<>();
  for(Item seed:BuiltInRegistries.ITEM){
   if(seed==Items.AIR)continue;
   var stack=new ItemStack(seed);
   if(!Garden.valid(stack))continue;
   var rule=Tablet.client.rules.get(seed);
   var result=rule==null?Garden.exampleProduct(stack):rule.product();
   list.add(new Crop(seed,result,rule!=null?rule.min():result==Items.NETHER_WART?2:1,rule));
  }
  return list;
 }
 public void registerRecipes(IRecipeRegistration r){
  known.clear();shown=collect();shown.forEach(c->known.put(c,c));
  r.addRecipes(TYPE,List.copyOf(shown));
 }
 public void onRuntimeAvailable(IJeiRuntime runtime){
  Tablet.recipesChanged=()->refresh(runtime.getRecipeManager());
  Tablet.recipesChanged.run();
 }
 public void onRuntimeUnavailable(){Tablet.recipesChanged=()->{};known.clear();shown.clear();}
 void refresh(IRecipeManager manager){
  var next=collect();
  var removed=shown.stream().filter(c->!next.contains(c)).map(known::get).toList();
  if(!removed.isEmpty())manager.hideRecipes(TYPE,removed);
  for(var c:next)if(!shown.contains(c)){
   var prior=known.putIfAbsent(c,c);
   if(prior==null)manager.addRecipes(TYPE,List.of(c));
   else manager.unhideRecipes(TYPE,List.of(prior));
  }
  shown=next;
 }
 static class Category implements IRecipeCategory<Crop>{
  final IDrawable bg,icon,arrow,slot;
  Category(IGuiHelper h){
   bg=h.createBlankDrawable(146,72);icon=h.createDrawableItemStack(house(4));
   arrow=h.getRecipeArrow();slot=h.getSlotDrawable();
  }
  public RecipeType<Crop> getRecipeType(){return TYPE;}
  public Component getTitle(){return Component.translatable("glassgarden.recipes");}
  public IDrawable getIcon(){return icon;}
  public IDrawable getBackground(){return bg;}
  public int getWidth(){return 146;}
  public int getHeight(){return 72;}
  public void setRecipe(IRecipeLayoutBuilder b,Crop c,IFocusGroup focus){
   b.addSlot(RecipeIngredientRole.INPUT,27,5).addItemStack(new ItemStack(c.seed()));
   if(c.result()!=Items.AIR)b.addSlot(RecipeIngredientRole.OUTPUT,103,5).addItemStack(new ItemStack(c.result(),Math.min(c.count(),new ItemStack(c.result()).getMaxStackSize())));
   var second=Tablet.client.rules.get(c.seed());
   if(second!=null&&second.second()!=Items.AIR)b.addSlot(RecipeIngredientRole.OUTPUT,124,5).addItemStack(new ItemStack(second.second()));
  }
  public void draw(Crop c,IRecipeSlotsView slots,GuiGraphics g,double mx,double my){
   var font=Minecraft.getInstance().font;
   slot.draw(g,26,4);slot.draw(g,102,4);arrow.draw(g,61,5);
   if(c.result()==Items.AIR)g.drawCenteredString(font,"?",111,9,0xffffffff);
   var rule=Tablet.client.rules.get(c.seed());
   if(rule!=null){
    g.drawCenteredString(font,rule.fe()+" FE/t  T"+rule.tier()+(rule.ticks()==0?"":"  "+rule.ticks()+"t"),73,28,0xff333333);
    g.drawCenteredString(font,"#1   "+rule.min()+"-"+rule.max()+"   "+rule.chance()+"%",73,42,0xff333333);
    if(rule.second()!=Items.AIR)g.drawCenteredString(font,"#2   "+rule.low()+"-"+rule.high()+"   "+rule.odds()+"%",73,55,0xff333333);
    return;
   }
   Component info=rule!=null?Component.literal(rule.fe()+" ").append(Component.translatable("glassgarden.rate")):
    Component.translatable(c.result()==Items.AIR?"glassgarden.variable": "glassgarden.tiercost");
   g.drawString(font,info,(146-font.width(info))/2,31,0xff333333,false);
  }
 }
}


