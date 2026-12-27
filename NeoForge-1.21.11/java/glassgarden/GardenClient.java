package glassgarden;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.*;
import java.util.ArrayList;
import java.util.LinkedHashSet;

@net.neoforged.fml.common.EventBusSubscriber(modid="glassgarden",value=net.neoforged.api.distmarker.Dist.CLIENT)
public class GardenClient {
 @net.neoforged.bus.api.SubscribeEvent
 public static void setup(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e){
  Garden.menus.forEach(m->e.register(m.get(),Window::new));
 }
 static void openTablet(){net.minecraft.client.Minecraft.getInstance().setScreen(new TabletScreen());}
 static class Window extends AbstractContainerScreen<Garden.Panel>{
  private record Row(ItemStack seed,ItemStack product){}
  private final ArrayList<Row> rows=new ArrayList<>();
  private static final int PAGE=6;
  private int page;
  private boolean automation;
  private boolean browsing,consumeRelease;
  private final net.minecraft.resources.Identifier texture,module;
  private final int accent,extra;
  Window(Garden.Panel m,Inventory inv,Component name){
   super(m,inv,name);imageWidth=290;imageHeight=m.t==4?212:194;extra=m.t==4?18:0;
   module=net.minecraft.resources.Identifier.fromNamespaceAndPath("glassgarden","textures/gui/module_"+m.t+".png");
   texture=net.minecraft.resources.Identifier.fromNamespaceAndPath("glassgarden","textures/gui/garden_"+m.t+".png");
   accent=switch(m.t){case 1->0xff63f6aa;case 2->0xff93adff;case 4->0xffffbd44;default->0xff64eff8;};
  }
  public void renderBg(GuiGraphics g,float dt,int mx,int my){
   
   g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,texture,leftPos,topPos,0f,0f,212,imageHeight,212,imageHeight);
   g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,module,leftPos+212,topPos,0f,0f,78,174,78,174);
   int fill=(int)Math.min(92,menu.charge()*92L/menu.limit());
   if(fill>0){
    g.fill(leftPos+97,topPos+extra+88,leftPos+97+fill,topPos+extra+91,accent);
   }
   int width=menu.progress.get();
   if(width>0)g.fill(leftPos+23,topPos+extra+69,leftPos+23+width,topPos+extra+72,accent);
  }
  private void label(GuiGraphics g,Component text,int y,int color){
   int width=font.width(text);
   float scale=Math.min(1f,52f/Math.max(1,width));
   g.pose().pushMatrix();
   g.pose().translate(251,y);
   g.pose().scale(scale,scale);
   g.drawString(font,text,-width/2,0,color,false);
   g.pose().popMatrix();
  }
  protected void renderLabels(GuiGraphics g,int mx,int my){
   ItemStack installed=menu.bag.getItem(menu.total-1);
   int light=installed.getItem() instanceof Garden.Chip chip?
    switch(chip.tier){case 1->0xff4aef92;case 2->0xff48baff;default->0xffbf75ff;}:accent;
   for(int i=0;i<installed.getCount()&&i<8;i++){
    int x=228+i*6;
    g.fill(x,66,x+3,71,light);g.fill(x,66,x+3,67,0xffeeeeff);
   }
   label(g,Component.translatable("glassgarden.controls"),15,accent);
   int kind=installed.getItem() instanceof Garden.Chip ch?ch.kind:0;
   int level=installed.getItem() instanceof Garden.Chip ch?ch.tier*installed.getCount():0;
   int percent=switch(kind){case 1->-3*level;case 2->5*level;case 3->3*level;default->(int)menu.stat(6,1);};
   label(g,Component.translatable("glassgarden.kind"+kind),81,0xffaebac5);
   label(g,Component.literal((percent<0?"":"+")+percent+"%"),92,light);
   label(g,Component.translatable("glassgarden.cycle"),110,0xffaebac5);
   long ticks=menu.stat(4,2);
   String seconds=java.math.BigDecimal.valueOf(ticks*5,2).stripTrailingZeros().toPlainString();
   label(g,Component.translatable("glassgarden.seconds",seconds),121,-1);
   label(g,Component.translatable("glassgarden.power"),139,0xffaebac5);
   long fe=menu.stat(0,4);
   label(g,Component.literal(Long.toString(fe)),150,fe>menu.limit()?0xffff7368:accent);
   if(menu.problem.get()!=0){
    int y=176;
    g.fill(215,y,287,y+16,0xff682832);
    g.fill(216,y+1,286,y+15,0xff341822);
    label(g,Component.translatable("glassgarden.alert"+menu.problem.get()),y+4,0xffff9487);
    g.fill(22,68+extra,74,73+extra,0x88fa4545);
   }
   if(menu.t==4){
    float scale=Math.min(1f,81f/Math.max(1,font.width(title)));
    g.pose().pushMatrix();
    g.pose().translate(106,8-4*scale);
    g.pose().scale(scale,scale);
    g.drawString(font,title,-font.width(title)/2,0,0xfffff4d2,false);
    g.pose().popMatrix();
   }else g.drawString(font,title,(212-font.width(title))/2,4,0xffe6f5f8,false);
  }
  public void renderTooltip(GuiGraphics g,int mx,int my){
   super.renderTooltip(g,mx,my);
   int u=mx-leftPos,v=my-topPos;
   if(menu.problem.get()!=0&&((u>=215&&u<287&&v>=176&&v<192)||(u>=20&&u<76&&v>=66+extra&&v<=75+extra)))
    g.setTooltipForNextFrame(font,Component.translatable("glassgarden.problem"+menu.problem.get()),mx,my);
   if(u>=222&&u<280){
    if(v>=77&&v<162)g.setTooltipForNextFrame(font,Component.translatable("glassgarden.effect"+(menu.bag.getItem(menu.total-1).getItem() instanceof Garden.Chip ch?ch.kind:0),menu.stat(6,1),(short)menu.stat(7,1)),mx,my);
    else if(v>=12&&v<75&&(hoveredSlot==null||!hoveredSlot.hasItem()))
     g.setTooltipForNextFrame(font,Component.translatable("glassgarden.hint"),mx,my);
   }
   if(sprout(mx,my)){
    g.fill(leftPos+39,topPos+extra+77,leftPos+57,topPos+extra+95,0x33ffffff);
    g.setTooltipForNextFrame(font,Component.translatable("glassgarden.view"),mx,my);
   }
   if(mx>=leftPos+81&&mx<leftPos+193&&my>=topPos+extra+84&&my<topPos+extra+95){
    String value=String.format(java.util.Locale.US,"%,d / %,d FE",menu.charge(),menu.limit()).replace(',',' ');
    g.setTooltipForNextFrame(font,Component.literal(value).withStyle(style->style.withColor(accent&0xffffff)),mx,my);
   }
  }
  private boolean sprout(double x,double y){
   return x>=leftPos+38&&x<leftPos+58&&y>=topPos+extra+76&&y<topPos+extra+96;
  }
  private void openBook(){automation=false;
   var seeds=new LinkedHashSet<Item>();
   for(int i=0;i<Garden.inputs(menu.t);i++){
    var s=menu.bag.getItem(i);
    if(Garden.valid(s))seeds.add(s.getItem());
   }
   for(Item item:BuiltInRegistries.ITEM){
    if(item!=Items.AIR&&item.isEnabled(minecraft.level.enabledFeatures())&&
       (item instanceof BlockItem||BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("mysticalagriculture"))
       &&Garden.valid(new ItemStack(item)))seeds.add(item);
   }
   rows.clear();
   for(Item item:seeds){
    ItemStack seed=new ItemStack(item);
    var rule=Tablet.client.rules.get(item);
    Item product=rule==null?Garden.exampleProduct(seed):rule.product();
    rows.add(new Row(seed,product==Items.AIR?ItemStack.EMPTY:new ItemStack(product)));
    if(rule!=null&&rule.second()!=Items.AIR)rows.add(new Row(seed,new ItemStack(rule.second())));
   }
   page=0;
   browsing=true;
  }
  private int pages(){return Math.max(1,(rows.size()+PAGE-1)/PAGE);}
  private void turn(int by){page=Math.max(0,Math.min(page+by,pages()-1));}
  @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean twice){double ax=event.x(),ay=event.y();int btn=event.button();
   if(!browsing){
    if(btn==0&&ax>=leftPos+215&&ax<leftPos+287&&ay>=topPos+5&&ay<topPos+30&&menu.getCarried().isEmpty()){
     automation=browsing=consumeRelease=true;return true;
    }
    if(btn!=0||!sprout(ax,ay)||!menu.getCarried().isEmpty())return super.mouseClicked(event,twice);
    openBook();
   }else if(btn==0){
    double x=ax-leftPos-39,y=ay-topPos-extra/2;
    if(automation&&y>=26&&y<187&&x>=9&&x<203){
     int row=(int)(y-26)/23;
     if(minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,row);
     return true;
    }
    if(x>=184&&x<204&&y>=5&&y<23)browsing=false;
    else if(y>=168&&y<188){
     if(x>=10&&x<43)turn(-1);
     if(x>=169&&x<202)turn(1);
    }
   }
   consumeRelease=true;
   return true;
  }
  @Override public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event){
   if(consumeRelease||browsing){consumeRelease=false;return true;}
   return super.mouseReleased(event);
  }
  @Override public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event,double dx,double dy){
   return browsing||consumeRelease||super.mouseDragged(event,dx,dy);
  }
  @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
   if(!browsing)return super.mouseScrolled(x,y,dx,dy);
   if(dy!=0)turn(dy>0?-1:1);
   return true;
  }
  @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent event){int key=event.key();
   if(!browsing)return super.keyPressed(event);
   switch(key){
    case 256,259 -> browsing=false;
    case 263,266 -> turn(-1);
    case 262,267 -> turn(1);
   }
   return true;
  }
  private void button(GuiGraphics g,int x,int y,int w,int h,String label,int mx,int my,boolean enabled){
   boolean hot=enabled&&mx>=x&&mx<x+w&&my>=y&&my<y+h;
   g.fill(x,y,x+w,y+h,enabled?accent:0xff41494c);
   g.fill(x+1,y+1,x+w-1,y+h-1,hot?accent:0xff11151b);
   g.drawCenteredString(font,label,x+w/2,y+(h-8)/2,hot?0xff141820:enabled?0xffffffff:0xff777b7e);
  }
  private void cell(GuiGraphics g,ItemStack stack,int x,int y,int mx,int my){
   boolean hot=mx>=x&&mx<x+88&&my>=y&&my<y+20;
   g.fill(x,y,x+88,y+20,hot?0xff35424c:0xff101418);
   Component label=stack.isEmpty()?Component.translatable("glassgarden.variable"):stack.getHoverName();
   if(stack.isEmpty())g.drawString(font,"?",x+7,y+6,accent,false);
   else g.renderItem(stack,x+2,y+2);
   String name=label.getString();
   if(font.width(name)>66)name=font.plainSubstrByWidth(name,59)+"…";
   g.drawString(font,name,x+20,y+6,0xffe6f5f8,false);
   if(hot){
    if(stack.isEmpty())g.setTooltipForNextFrame(font,Component.translatable("glassgarden.loot"),mx,my);
    else g.setTooltipForNextFrame(font,stack,mx,my);
   }
  }
  @Override public void render(GuiGraphics g,int mx,int my,float dt){
   if(!browsing){super.render(g,mx,my,dt);renderTooltip(g,mx,my);return;}
   renderBackground(g,mx,my,dt);
   int x=leftPos+39,y=topPos+extra/2;
   g.fill(x,y,x+212,y+194,0xff070a0e);
   g.fill(x+1,y+1,x+211,y+193,accent);
   g.fill(x+2,y+2,x+210,y+192,0xff20252c);
   g.drawCenteredString(font,Component.translatable(automation?"glassgarden.automation":"glassgarden.recipes"),x+106,y+9,0xffffffff);
   button(g,x+184,y+5,20,18,"×",mx,my,true);
   if(automation){
    for(int j=0;j<7;j++){
     int mode=(menu.control.get()>>(2*j))&3;
     String side=Component.translatable("glassgarden.side"+j).getString();
     String action=Component.translatable("glassgarden."+(j==6?"signal":"mode")+mode).getString();
     button(g,x+9,y+26+j*23,194,20,side+"  /  "+action,mx,my,true);
    }
    return;
   }
   g.drawCenteredString(font,Component.translatable("glassgarden.seed"),x+54,y+25,accent);
   g.drawCenteredString(font,Component.translatable("glassgarden.crop"),x+158,y+25,accent);
   for(int i=0;i<PAGE&&page*PAGE+i<rows.size();i++){
    var row=rows.get(page*PAGE+i);
    int top=y+36+i*22;
    cell(g,row.seed(),x+10,top,mx,my);
    g.drawCenteredString(font,"→",x+106,top+6,accent);
    cell(g,row.product(),x+114,top,mx,my);
   }
   button(g,x+10,y+168,33,20,"<",mx,my,page>0);
   button(g,x+169,y+168,33,20,">",mx,my,page+1<pages());
   g.drawCenteredString(font,(page+1)+" / "+pages(),x+106,y+174,0xffe6f5f8);
  }
 }
}








