package glassgarden;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;

class TabletScreen extends Screen {
 Item seed,output;
 EditBox price;
 Item second=Items.AIR;
 boolean advanced,pickSecond;
 EditBox[] options=new EditBox[8];
 String[] defaults={"0","1","1","1","100","1","1","100"};
 String extra(){
  String[] a=new String[8];for(int j=0;j<8;j++)a[j]=options[j].getValue();
  return String.join(",",a[0],a[1],a[2],a[3],a[4],Tablet.id(second).toString(),a[5],a[6],a[7]);
 }
 void loadRule(Tablet.Rule r){
  if(r==null)r=new Tablet.Rule(Items.AIR,0);
  second=r.second();pickSecond=false;
  int[] n={r.ticks(),r.tier(),r.min(),r.max(),r.chance(),r.low(),r.high(),r.odds()};
  for(int j=0;j<8;j++)options[j].setValue(""+n[j]);
 }
 Button save,reset,secondButton,clearButton;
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
  for(int j=0;j<8;j++){
   String val=options[j]==null?defaults[j]:options[j].getValue();
   int u=j<2?x+12+j*102:x+72+(j-2)%3*47;
   int v=j<2?y+42:y+84+(j-2)/3*24;
   var e=options[j]=addRenderableWidget(new EditBox(font,u,v,j<2?90:39,15,label("opt"+j)));
   e.setMaxLength(j==0?7:3);e.setFilter(a->a.matches("[0-9]*"));e.setValue(val);
  }
  addRenderableWidget(Button.builder(Component.literal("..."),b->{advanced=!advanced;pickSecond=false;setFocused(null);update();}).bounds(x+192,y+4,21,15).build());
  secondButton=addRenderableWidget(Button.builder(label("second"),b->{advanced=false;choosingSeed=false;pickSecond=true;update();}).bounds(x+10,y+133,130,18).build());
  clearButton=addRenderableWidget(Button.builder(Component.literal("X"),b->second=Items.AIR).bounds(x+150,y+133,57,18).build());
  save=addRenderableWidget(Button.builder(label("save"),b->send(false)).bounds(x+10,y+66,98,20).build());
  reset=addRenderableWidget(Button.builder(label("restore"),b->send(true)).bounds(x+112,y+66,98,20).build());
  update();
 }
 int amount(){
  try{return Integer.parseInt(price.getValue());}catch(NumberFormatException e){return -1;}
 }
 void update(){
  price.visible=save.visible=reset.visible=!advanced;
  secondButton.visible=clearButton.visible=advanced;
  for(var e:options)e.visible=advanced;
  save.active=seed!=null&&output!=null&&amount()>=0&&Tablet.Rule.parse(output,amount(),extra())!=null;
  reset.active=Tablet.client.rules.containsKey(seed);
 }
 void send(boolean remove){
  net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Tablet.Edit(Tablet.id(seed),Tablet.id(remove?Items.AIR:output),remove?-1:amount(),remove?"":extra()));
  onClose();
 }
 boolean inside(double a,double b,int i,int j,int size){return a>=i&&a<i+size&&b>=j&&b<j+size;}
 ItemStack stack(int i){return minecraft.player.getInventory().getItem((i+9)%36);}
 int left(int i){return x+20+i%9*20;}
 int top(int i){return y+109+i/9*20+(i>=27?4:0);}
 boolean allowed(ItemStack s){return !s.isEmpty()&&!s.is(Garden.tablet.get())&&(!choosingSeed||Garden.valid(s));}
 public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean twice){double a=event.x(),b=event.y();
  if(advanced)return super.mouseClicked(event,twice);
  if(inside(a,b,x+26,y+36,24)||inside(a,b,x+90,y+36,24)){
   pickSecond=false;choosingSeed=a<x+70;setFocused(null);return true;
  }
  for(int i=0;i<36;i++)if(inside(a,b,left(i),top(i),19)){
   var s=stack(i);
   if(!allowed(s))return true;
   if(choosingSeed){
    seed=s.getItem();
    var rule=Tablet.client.rules.get(seed);
    loadRule(rule);output=rule==null?Garden.exampleProduct(s):rule.product();
    if(output==Items.AIR)output=null;
    price.setValue(rule==null?"":Integer.toString(rule.fe()));
    choosingSeed=false;
   }else if(pickSecond){second=s.getItem();pickSecond=false;advanced=true;}else output=s.getItem();
   setFocused(advanced?null:price);price.setHighlightPos(0);update();return true;
  }
  return super.mouseClicked(event,twice);
 }
 public boolean isPauseScreen(){return false;}
 public void render(GuiGraphics g,int mx,int my,float dt){
  renderBackground(g,mx,my,dt);update();
  g.fill(x,y,x+220,y+214,0xff558e91);
  g.fill(x+1,y+1,x+219,y+213,0xff102131);
  if(advanced){
   String[] names={"ticks","tier","min","max","chance"};
   for(int j=0;j<5;j++)g.drawCenteredString(font,label(names[j]),j<2?x+57+j*102:x+91+(j-2)*47,j<2?y+28:y+66,0xff72f1c1);
   g.drawCenteredString(font,label("options"),x+110,y+8,-1);
   g.drawCenteredString(font,"#1",x+22,y+87,-1);g.drawCenteredString(font,"#2",x+22,y+111,-1);
   if(output!=null)g.renderItem(new ItemStack(output),x+39,y+83);
   if(second!=Items.AIR)g.renderItem(new ItemStack(second),x+39,y+107);
   g.drawCenteredString(font,label("ranges"),x+110,y+162,0xffaec6d6);
   g.drawCenteredString(font,label("ranges2"),x+110,y+175,0xffaec6d6);
   boolean ok=Tablet.Rule.parse(Items.AIR,0,extra())!=null;
   g.drawCenteredString(font,label(ok?"back":"invalid"),x+110,y+195,ok?0xff72f1c1:0xffff7777);
   super.render(g,mx,my,dt);return;
  }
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
  g.drawCenteredString(font,label(pickSecond?"second":choosingSeed?"pickseed":"pickout"),x+110,y+94,0xff72f1c1);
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


