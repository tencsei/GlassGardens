package glassgarden;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;

class TabletScreen extends Screen {
 Item seed,output;
 EditBox price;
 Button save,reset;
 int x,y;
 boolean choosingSeed=true;
 static Component label(String key){return Component.translatable("glassgarden."+key);}
 TabletScreen(){super(Component.translatable("item.glassgarden.tablet"));}
 protected void init(){
  x=width/2-110;y=height/2-107;
  String old=price==null?"":price.getValue();
  price=addRenderableWidget(new EditBox(font,x+137,y+40,70,16,label("rate")));
  price.setMaxLength(10);
  price.setFilter(v->v.matches("[0-9]*"));
  price.setValue(old);
  save=addRenderableWidget(Button.builder(label("save"),b->send(false)).bounds(x+10,y+66,98,20).build());
  reset=addRenderableWidget(Button.builder(label("restore"),b->send(true)).bounds(x+112,y+66,98,20).build());
  update();
 }
 int amount(){
  try{return Integer.parseInt(price.getValue());}catch(NumberFormatException e){return -1;}
 }
 void update(){
  save.active=seed!=null&&output!=null&&amount()>=0;
  reset.active=Tablet.client.rules.containsKey(seed);
 }
 void send(boolean remove){
  net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Tablet.Edit(Tablet.id(seed),Tablet.id(remove?Items.AIR:output),remove?-1:amount()));
  onClose();
 }
 boolean inside(double a,double b,int i,int j,int size){return a>=i&&a<i+size&&b>=j&&b<j+size;}
 ItemStack stack(int i){return minecraft.player.getInventory().getItem((i+9)%36);}
 int left(int i){return x+20+i%9*20;}
 int top(int i){return y+109+i/9*20+(i>=27?4:0);}
 boolean allowed(ItemStack s){return !s.isEmpty()&&!s.is(Garden.tablet.get())&&(!choosingSeed||Garden.valid(s));}
 public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean twice){double a=event.x(),b=event.y();
  if(inside(a,b,x+26,y+36,24)||inside(a,b,x+90,y+36,24)){
   choosingSeed=a<x+70;setFocused(null);return true;
  }
  for(int i=0;i<36;i++)if(inside(a,b,left(i),top(i),19)){
   var s=stack(i);
   if(!allowed(s))return true;
   if(choosingSeed){
    seed=s.getItem();
    var rule=Tablet.client.rules.get(seed);
    output=rule==null?Garden.exampleProduct(s):rule.product();
    if(output==Items.AIR)output=null;
    price.setValue(rule==null?"":Integer.toString(rule.fe()));
    choosingSeed=false;
   }else output=s.getItem();
   setFocused(price);price.setHighlightPos(0);update();return true;
  }
  return super.mouseClicked(event,twice);
 }
 public boolean isPauseScreen(){return false;}
 public void render(GuiGraphics g,int mx,int my,float dt){
  renderBackground(g,mx,my,dt);update();
  g.fill(x,y,x+220,y+214,0xff558e91);
  g.fill(x+1,y+1,x+219,y+213,0xff102131);
  g.drawCenteredString(font,title,x+110,y+8,0xff72f1c1);
  g.drawCenteredString(font,label("seed"),x+38,y+24,-1);
  g.drawCenteredString(font,label("crop"),x+102,y+24,-1);
  g.drawCenteredString(font,label("rate"),x+172,y+24,-1);
  g.drawCenteredString(font,">",x+70,y+44,0xff72f1c1);
  ItemStack hover=ItemStack.EMPTY;
  for(int i=0;i<2;i++){
   int u=x+26+64*i;
   g.fill(u,y+36,u+24,y+60,choosingSeed==(i==0)?0xff72f1c1:0xff506881);
   g.fill(u+1,y+37,u+23,y+59,0xff1a3345);
   Item item=i==0?seed:output;
   if(item!=null){
    var s=new ItemStack(item);g.renderItem(s,u+4,y+40);
    if(inside(mx,my,u,y+36,24))hover=s;
   }
  }
  g.drawCenteredString(font,label(choosingSeed?"pickseed":"pickout"),x+110,y+94,0xff72f1c1);
  for(int i=0;i<36;i++){
   int u=left(i),v=top(i);
   var s=stack(i);
   boolean over=inside(mx,my,u,v,19);
   g.fill(u,v,u+19,v+19,over&&allowed(s)?0xff337966:0xff263e52);
   g.renderItem(s,u+2,v+2);
   if(!allowed(s))g.fill(u,v,u+19,v+19,0x99102131);
   if(over)hover=s;
  }
  g.drawCenteredString(font,label("scope"),x+110,y+199,0xffaec6d6);
  super.render(g,mx,my,dt);
  if(!hover.isEmpty())g.setTooltipForNextFrame(font,hover,mx,my);
 }
}


