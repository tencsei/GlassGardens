package glassgarden;

import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.*;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.*;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.BlockHitResult;

@Mod("glassgarden")
public class Garden {
 static final String ID="glassgarden";
 static final List<Supplier<MenuType<Panel>>> menus=new ArrayList<>();
 static Supplier<BlockEntityType<Farm>> type;
 static final net.minecraft.world.level.block.state.properties.IntegerProperty STAGE=
  net.minecraft.world.level.block.state.properties.IntegerProperty.create("growth",0,8);
 static RegistryObject<Tablet> tablet;
 static final net.minecraft.world.level.block.state.properties.IntegerProperty COUNT=
  net.minecraft.world.level.block.state.properties.IntegerProperty.create("plants",0,9);
 static final List<RegistryObject<Chip>> chips=new ArrayList<>();
 static class Chip extends Item {
  final int tier;
  final int kind;
  Chip(int kind,int tier){super(new Item.Properties().stacksTo(8));this.tier=tier;this.kind=kind;}
 }
 public Garden(){
  Tablet.register();
  var bus=net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus();
  net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.COMMON,Settings.SPEC,"glassgarden.toml");
  var serializers=DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS,ID);
  serializers.register("upgrade_house",()->UpgradeRecipe.CODEC);
  serializers.register(bus);
  var blocks=DeferredRegister.create(ForgeRegistries.BLOCKS,ID);
  var items=DeferredRegister.create(ForgeRegistries.ITEMS,ID);
  for(int k=0;k<4;k++)for(int i=1;i<=3;i++){
   int kind=k;String prefix=new String[]{"upgrade","eco","yield","fortune"}[k];
   int tier=i;
   chips.add(items.register(prefix+"_"+i,()->new Chip(kind,tier)));
  }
  tablet=items.register("tablet",Tablet::new);
  var entities=DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES,ID);
  var screens=DeferredRegister.create(ForgeRegistries.MENU_TYPES,ID);
  List<RegistryObject<House>> houses=new ArrayList<>();
  for(int i=1;i<=4;i++){
   int t=i;
   String name="greenhouse_"+i;
   var house=blocks.register(name,()->new House(BlockBehaviour.Properties.of().strength(2).noOcclusion(),t));
   houses.add(house);
   items.register(name,()->new PackedItem(house.get()));
   menus.add(screens.register(name,()->new MenuType<Panel>((id,inv)->new Panel(id,inv,t,new SimpleContainer(size(t)+1)),FeatureFlags.DEFAULT_FLAGS)));
  }
  type=entities.register("greenhouse",()->BlockEntityType.Builder.of(Farm::new,houses.stream().map(h->h.get()).toArray(Block[]::new)).build(null));
  blocks.register(bus); items.register(bus); entities.register(bus); screens.register(bus);
  var tabs=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,ID);
  tabs.register("gardens",()->CreativeModeTab.builder()
   .title(Component.literal("GlassGardens"))
   .icon(()->new ItemStack(houses.get(3).get()))
   .displayItems((params,output)->{houses.forEach(h->output.accept(h.get()));chips.forEach(c->output.accept(c.get()));output.accept(tablet.get());}).build());
  tabs.register(bus);
 }
 static int capacity(int tier){return Settings.SPEC.isLoaded()?Settings.tiers[tier].buffer().get():10000*tier;}
 static int cost(int tier){return Settings.SPEC.isLoaded()?Settings.tiers[tier].usage().get():2<<tier;}
 static int duration(int tier){return Settings.SPEC.isLoaded()?Settings.tiers[tier].ticks().get():600;}
 static int inputs(int t){return t==4?9:t*(t+1)/2;}
 static int size(int t){return inputs(t)+6*t;}
 static class PackedItem extends BlockItem {
  PackedItem(Block b){super(b,new Item.Properties());}
  @Override public int getMaxStackSize(ItemStack stack){return getBlockEntityData(stack)==null?64:1;}
  @Override public void appendHoverText(ItemStack s,Level level,List<Component> lines,TooltipFlag flag){
   var tag=getBlockEntityData(s);
   if(tag!=null)lines.add(Component.translatable("glassgarden.packed",tag.getList("Items",10).size(),tag.getInt("Energy")));
  }
 }
 static class House extends Block implements EntityBlock {
  final int tier;
  House(Properties p,int t){super(p);tier=t;registerDefaultState(defaultBlockState().setValue(STAGE,0).setValue(COUNT,0));}
  protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(STAGE,COUNT);}
  public BlockEntity newBlockEntity(BlockPos pos,BlockState s){return new Farm(pos,s);}
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> k){
   return l instanceof ServerLevel server && k==type.get() ? (w,p,b,f)->((Farm)f).tick(server):null;
  }
  @Override public List<ItemStack> getDrops(BlockState state,net.minecraft.world.level.storage.loot.LootParams.Builder loot){
   var drops=super.getDrops(state,loot);
   if(loot.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY) instanceof Farm farm && farm.hasData()){
    for(var stack:drops)if(stack.is(asItem())){farm.saveToItem(stack);break;}
   }
   return drops;
  }
  @Override public void playerWillDestroy(Level level,BlockPos pos,BlockState state,Player player){
   if(!level.isClientSide&&player.isCreative()&&level.getBlockEntity(pos) instanceof Farm farm&&farm.hasData()
      &&level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS)){
    var item=new ItemStack(this);
    farm.saveToItem(item);
    popResource(level,pos,item);
   }
   super.playerWillDestroy(level,pos,state,player);
  }
  public InteractionResult use(BlockState s,Level l,BlockPos pos,Player p,InteractionHand hand,BlockHitResult hit){
   if(l instanceof ServerLevel && l.getBlockEntity(pos) instanceof Farm farm)p.openMenu(farm);
   return InteractionResult.SUCCESS;
  }
 }
 static Item essence(ItemStack seed){
  var id=BuiltInRegistries.ITEM.getKey(seed.getItem());
  if(!id.getNamespace().equals("mysticalagriculture")||!id.getPath().endsWith("_seeds"))return Items.AIR;
  return BuiltInRegistries.ITEM.getOptional(new ResourceLocation(id.getNamespace(),id.getPath().replaceFirst("_seeds$","_essence"))).orElse(Items.AIR);
 }
 static boolean valid(ItemStack s){
  return !s.isEmpty() && (essence(s)!=Items.AIR || s.is(Items.MELON_SEEDS)||s.is(Items.PUMPKIN_SEEDS)||
   s.getItem() instanceof BlockItem b && (b.getBlock() instanceof CropBlock || b.getBlock() instanceof NetherWartBlock));
 }
 static Item fixedProduct(ItemStack s){
  Item item=essence(s);
  if(item!=Items.AIR)return item;
  if(s.is(Items.MELON_SEEDS))return Items.MELON;
  if(s.is(Items.PUMPKIN_SEEDS))return Items.PUMPKIN;
  if(s.getItem() instanceof BlockItem b && b.getBlock() instanceof NetherWartBlock)return Items.NETHER_WART;
  return Items.AIR;
 }
 static Item exampleProduct(ItemStack s){
  Item fixed=fixedProduct(s);
  if(fixed!=Items.AIR)return fixed;
  if(s.is(Items.WHEAT_SEEDS))return Items.WHEAT;
  if(s.is(Items.BEETROOT_SEEDS))return Items.BEETROOT;
  if(s.is(Items.CARROT)||s.is(Items.POTATO))return s.getItem();
  if(s.is(Items.TORCHFLOWER_SEEDS))return Items.TORCHFLOWER;
  return Items.AIR;
 }
 static List<ItemStack> harvest(ItemStack s,ServerLevel l,BlockPos p){
  var rule=Tablet.book(l).rules.get(s.getItem());
  if(rule!=null)return rule.roll(l);
  Item product=fixedProduct(s);
  if(product!=Items.AIR)return List.of(new ItemStack(product,product==Items.NETHER_WART?2:1));
  if(s.getItem() instanceof BlockItem b){
   Block block=b.getBlock();
   if(block instanceof CropBlock c){
    var drops=Block.getDrops(c.getStateForAge(c.getMaxAge()),l,p,null);
    boolean distinct=drops.stream().anyMatch(d->!d.isEmpty()&&!d.is(s.getItem()));
    return distinct?drops.stream().filter(d->!d.is(s.getItem())).toList():drops;
   }
  }
  return List.of();
 }
 static class Farm extends BlockEntity implements MenuProvider {
  final int t,n;
  int ports,signal,cycleLength;
  int period(){return cycleLength>0?cycleLength:duration(t);}
  int mode(Direction d){return d==null?0:(ports>>(2*d.ordinal()))&3;}
  boolean accept(Direction d){return (mode(d)&2)==0;}
  void configure(int id){
   if(id==6)signal=(signal+1)%3;
   else{
    int shift=id*2;
    ports=(ports&~(3<<shift))|((((ports>>shift)+1)&3)<<shift);
    energyCap.invalidate();energyCap=LazyOptional.of(()->power);
   }
   setChanged();
  }
  int strength(int kind){
   var s=bag.getItem(size(t));
   return s.getItem() instanceof Chip c&&c.kind==kind?Math.min(s.getCount(),8)*c.tier:0;
  }
  void collect(ItemStack seed,ServerLevel l){
   var drops=harvest(seed,l,worldPosition);
   int boost=strength(2)*5;
   boolean lucky=strength(3)>0&&l.getRandom().nextInt(100)<strength(3)*3;
   for(var drop:drops){
    if(drop.isEmpty())continue;
    int count=drop.getCount();
    int total=count+(lucky?count:0)+count*boost/100;
    if(count*boost%100>0&&l.getRandom().nextInt(100)<count*boost%100)total++;
    while(total>0){int part=Math.min(total,drop.getMaxStackSize());waiting.add(drop.copyWithCount(part));total-=part;}
   }
  }
  final SimpleContainer bag;
  int time,side,exportClock,fraction;
  long required;
  int problem;
  boolean delivering;
  List<ItemStack> waiting;
  void deliver(){
   var rest=new ArrayList<ItemStack>();
   for(var drop:waiting){store(drop);if(!drop.isEmpty())rest.add(drop);}
   delivering=!rest.isEmpty();
   waiting=delivering?rest:null;
   setChanged();
  }
  boolean hasData(){return delivering||ports!=0||signal!=0||!bag.isEmpty()||power.getEnergyStored()>0||time>0;}
  int remaining(){return (int)Math.ceil(Math.max(0,period()*100-time*100-fraction)/(100.0+bonus(false)));}
  boolean fits(List<ItemStack> drops){
   var slots=new ItemStack[size(t)-n];
   for(int i=0;i<slots.length;i++)slots[i]=bag.getItem(i+n).copy();
   for(var drop:drops){
    int left=drop.getCount();
    for(int i=0;i<slots.length&&left>0;i++){
     var slot=slots[i];
     if(slot.isEmpty()){
      int count=Math.min(left,drop.getMaxStackSize());
      slots[i]=drop.copyWithCount(count);left-=count;
     }else if(ItemStack.isSameItemSameTags(slot,drop)){
      int count=Math.min(left,slot.getMaxStackSize()-slot.getCount());
      slot.grow(count);left-=count;
     }
    }
    if(left>0)return false;
   }
   return true;
  }
  int bonus(boolean energy){
   ItemStack stack=bag.getItem(size(t));
   if(stack.isEmpty()||!(stack.getItem() instanceof Chip chip))return 0;
   if(chip.kind!=0)return energy?(-3*strength(1)+4*strength(2)+2*strength(3)):0;
   return Math.min(stack.getCount(),8)*(energy?Settings.drain:Settings.speed)[chip.tier].get();
  }
  int cycleTicks(){
   int rate=100+bonus(false);
   return (period()*100+rate-1)/rate;
  }
  String planting="";
  final Item[] previousSeeds=new Item[inputs(4)];
  final Tablet.Rule[] previousRules=new Tablet.Rule[inputs(4)];
  String signature(ServerLevel level){
   var rules=Tablet.book(level).rules;
   var key=new StringBuilder();
   for(int i=0;i<n;i++){
    Item seed=bag.getItem(i).getItem();
    key.append(Tablet.id(seed)).append("/");
    var r=rules.get(seed);
    if(r!=null)key.append(Tablet.id(r.product())).append("@").append(r.fe()).append(r.extra());
    key.append("|");
   }
   return key.toString();
  }
  final Buffer power;
  private LazyOptional<IEnergyStorage> energyCap;
  @Override public <T> LazyOptional<T> getCapability(Capability<T> cap,Direction face){
   if(cap==ForgeCapabilities.ENERGY && accept(face) && !isRemoved() && energyCap!=null)return energyCap.cast();
   return super.getCapability(cap,face);
  }
  @Override public void invalidateCaps(){
   super.invalidateCaps();
   if(energyCap!=null)energyCap.invalidate();
  }
  @Override public void reviveCaps(){
   super.reviveCaps();
   energyCap=LazyOptional.of(()->power);
  }
  class Buffer extends EnergyStorage {
   Buffer(int size){super(size,size,0);}
   @Override public int receiveEnergy(int amount,boolean simulate){
    int received=super.receiveEnergy(Math.max(0,amount),simulate);
    if(!simulate && received>0)Farm.this.setChanged();
    return received;
   }
   void set(int value){energy=Math.max(0,Math.min(capacity,value));Farm.this.setChanged();}
   void resize(int size){
    if(capacity!=size){capacity=maxReceive=size;set(energy);}
   }
  }
  Farm(BlockPos p,BlockState s){
   super(type.get(),p,s);
   t=((House)s.getBlock()).tier;n=inputs(t);
   power=new Buffer(capacity(t));
   energyCap=LazyOptional.of(()->power);
   bag=new SimpleContainer(size(t)+1){
    public void setChanged(){super.setChanged();Farm.this.setChanged();} public boolean stillValid(Player player){return Container.stillValidBlockEntity(Farm.this,player);}
   };

  }
  public Component getDisplayName(){return getBlockState().getBlock().getName();}
  public AbstractContainerMenu createMenu(int id,Inventory inv,Player player){return new Panel(id,inv,t,bag,this);}
  @Override protected void saveAdditional(CompoundTag out){
   super.saveAdditional(out);
   var contents=NonNullList.withSize(size(t)+1,ItemStack.EMPTY);
   for(int i=0;i<contents.size();i++)contents.set(i,bag.getItem(i));
   ContainerHelper.saveAllItems(out,contents);
   if(waiting!=null){
    var pending=new net.minecraft.nbt.ListTag();
    for(var drop:waiting)pending.add(drop.save(new CompoundTag()));
    out.put("Pending",pending);
   }
   out.putString("Planting",planting);out.putInt("Ports",ports);out.putInt("Signal",signal);out.putInt("Delivering",delivering?1:0);
   out.putInt("Fraction",fraction);
   out.putInt("Time",time);
   out.putInt("Energy",power.getEnergyStored());
  }
  @Override public void load(CompoundTag in){
   super.load(in);
   var contents=NonNullList.withSize(size(t)+1,ItemStack.EMPTY);
   ContainerHelper.loadAllItems(in,contents);
   for(int i=0;i<contents.size();i++)bag.setItem(i,contents.get(i));
   Arrays.fill(previousSeeds,null);
   waiting=null;
   if(in.contains("Pending")){
    waiting=new ArrayList<>();
    for(var tag:in.getList("Pending",10))waiting.add(ItemStack.of((CompoundTag)tag));
   }
   delivering=in.getInt("Delivering")==1&&waiting!=null;
   ports=in.getInt("Ports")&4095;signal=Math.min(2,Math.max(0,in.getInt("Signal")));
   planting=in.getString("Planting");
   fraction=Math.max(0,Math.min(99,in.getInt("Fraction")));
   time=Math.max(0,in.getInt("Time"));
   power.set(in.getInt("Energy"));
  }
  void stage(ServerLevel l,int value){
   BlockState state=getBlockState();
   int count=0;
   for(int i=0;i<n;i++)if(!bag.getItem(i).isEmpty())count++;
   if(state.getValue(STAGE)!=value||state.getValue(COUNT)!=count)
    l.setBlock(worldPosition,state.setValue(STAGE,value).setValue(COUNT,count),Block.UPDATE_CLIENTS);
  }
  void tick(ServerLevel l){
   power.resize(capacity(t));
   if(++exportClock>=20){exportClock=0;export(l);}
   if(delivering){
    problem=1;required=0;
    for(int j=n;j<size(t);j++)if(bag.getItem(j).isEmpty()){deliver();break;}
    if(delivering)return;
   }
   boolean planted=false,space=false;
   int emptySlots=0;
   for(int i=0;i<n;i++)if(!bag.getItem(i).isEmpty())planted=true;
   problem=0;
   if(!planted){required=0;waiting=null;if(time!=0||fraction!=0){time=0;fraction=0;setChanged();}stage(l,0);return;}
   int cycle=1;boolean locked=false;
   for(int i=n;i<size(t);i++){
    ItemStack slot=bag.getItem(i);
    if(slot.isEmpty())emptySlots++;
    if(slot.isEmpty()||slot.getCount()<slot.getMaxStackSize())space=true;
   }
   int available=power.getEnergyStored();
   var rules=Tablet.book(l).rules;
   long price=0;
   boolean defaults=false,changed=false;
   for(int i=0;i<n;i++){
    var stack=bag.getItem(i);
    Item seed=stack.getItem();
    var rule=rules.get(seed);
    if(previousSeeds[i]!=seed||previousRules[i]!=rule){
     previousSeeds[i]=seed;previousRules[i]=rule;changed=true;
    }
    if(stack.isEmpty())continue;
    if(rule==null)defaults=true;
    else {price+=rule.fe();if(t<rule.tier())locked=true;}
    cycle=Math.max(cycle,rule==null||rule.ticks()==0?duration(t):rule.ticks());
   }
   cycleLength=cycle;time=Math.min(time,cycle-1);
   if(defaults)price+=cost(t);
   required=price=(price*(100L+bonus(true))+99)/100;
   String current=changed?signature(l):planting;
   if(!current.equals(planting)){planting=current;waiting=null;time=0;fraction=0;setChanged();}
   boolean finishing=time*100+fraction+100+bonus(false)>=cycle*100;
   if(space&&emptySlots<n&&!finishing){
    List<ItemStack> expected=new ArrayList<>();
    for(int i=0;i<n;i++){
     ItemStack seed=bag.getItem(i);
     if(seed.isEmpty())continue;
     var rule=rules.get(seed.getItem());
     Item item=rule==null?exampleProduct(seed):rule.product();
     if(rule==null&&item!=Items.AIR)expected.add(new ItemStack(item,rule==null&&item==Items.NETHER_WART?2:1));
    }
    space=fits(expected);
   }
   if(locked)problem=5;
   else if(signal!=0&&l.hasNeighborSignal(worldPosition)!=(signal==1))problem=4;
   else if(!space)problem=1;
   else if(price>power.getMaxEnergyStored())problem=3;
   else if(available<price)problem=2;
   if(problem==0&&finishing){
    if(waiting==null){
     waiting=new ArrayList<>();
     for(int i=0;i<n;i++){
      var seed=bag.getItem(i);
      if(!seed.isEmpty())collect(seed,l);
     }
     setChanged();
    }
    if(emptySlots<size(t)-n&&!fits(waiting))problem=1;
   }
   if(problem!=0){stage(l,1+time*8/cycle);return;}
   power.set(available-(int)price);
   fraction+=100+bonus(false);
   time+=fraction/100;
   fraction%=100;
   if(finishing){
    time=0;fraction=0;setChanged();
    deliver();
   }
   stage(l,1+time*8/cycle);
   if(time==0)export(l);
  }
  void store(ItemStack drop){
   for(int i=n;i<size(t)&&!drop.isEmpty();i++){
    var slot=bag.getItem(i);
    if(slot.isEmpty())bag.setItem(i,drop.split(drop.getMaxStackSize()));
    else if(ItemStack.isSameItemSameTags(slot,drop)){
     int count=Math.min(drop.getCount(),slot.getMaxStackSize()-slot.getCount());
     if(count>0){slot.grow(count);drop.shrink(count);bag.setChanged();}
    }
   }
  }
  void export(ServerLevel l){
   side=(side+1)%6;
   for(int j=0;j<6;j++){
    int i=n;
    while(i<size(t)&&bag.getItem(i).isEmpty())i++;
    if(i==size(t))return;
    Direction dir=Direction.values()[(side+j)%6];if((mode(dir)&1)!=0)continue;
    BlockPos pos=worldPosition.relative(dir);
    if(!l.hasChunkAt(pos))continue;
    var neighbor=l.getBlockEntity(pos);
    if(neighbor==null)continue;
    var handler=neighbor.getCapability(ForgeCapabilities.ITEM_HANDLER,dir.getOpposite()).resolve().orElse(null);
    if(handler==null)continue;
    for(;i<size(t);i++){
     var stack=bag.getItem(i);
     if(stack.isEmpty())continue;
     var remainder=ItemHandlerHelper.insertItemStacked(handler,stack.copy(),false);
     if(remainder.getCount()!=stack.getCount())bag.setItem(i,remainder);
    }
   }
  }
 }
 static class Panel extends AbstractContainerMenu {
  final int t,total;
  final Farm target;
  final DataSlot control;
  public boolean clickMenuButton(Player player,int id){
   if(target==null||id<0||id>6||!stillValid(player)||target.isRemoved())return false;
   target.configure(id);broadcastChanges();return true;
  }
  final Container bag;
  final DataSlot progress,problem;
  final DataSlot[] stats=new DataSlot[8];
  long stat(int start,int count){
   long value=0;
   for(int i=count-1;i>=0;i--)value=(value<<16)|(stats[start+i].get()&65535L);
   return value;
  }
  final DataSlot[] energyParts=new DataSlot[4];
  int charge(){return (energyParts[0].get()&65535)|(energyParts[1].get()<<16);}
  int limit(){return Math.max(1,(energyParts[2].get()&65535)|(energyParts[3].get()<<16));}
  Panel(int id,Inventory inv,int tier,Container container){
   this(id,inv,tier,container,null);
  }
  Panel(int id,Inventory inv,int tier,Container container,Farm farm){
   super(menus.get(tier-1).get(),id);t=tier;total=size(t)+1;bag=container;target=farm;
   control=addDataSlot(farm==null?DataSlot.standalone():new DataSlot(){
    public int get(){return farm.ports|(farm.signal<<12);}
    public void set(int v){}
   });
   for(int i=0;i<4;i++){
    int part=i;
    energyParts[i]=addDataSlot(farm==null?DataSlot.standalone():new DataSlot(){
     public int get(){
      int value=part<2?farm.power.getEnergyStored():farm.power.getMaxEnergyStored();
      return (value>>>((part%2)*16))&65535;
     }
     public void set(int value){}
    });
   }
   problem=addDataSlot(farm==null?DataSlot.standalone():new DataSlot(){
    public int get(){return farm.problem;}
    public void set(int value){}
   });
   progress=addDataSlot(farm==null?DataSlot.standalone():new DataSlot(){
    public int get(){
     for(int i=0;i<farm.n;i++)if(!bag.getItem(i).isEmpty())return Math.min(50,1+farm.time*50/farm.period());
     return 0;
    }
    public void set(int value){}
   });
   for(int i=0;i<inputs(t);i++)addSlot(new Slot(bag,i,t==1?40:22+i%3*18,t>=3?28+i/3*18:37){
    public boolean mayPlace(ItemStack s){return valid(s);}
    public int getMaxStackSize(){return 1;}
    public int getMaxStackSize(ItemStack s){return 1;}
   });
   for(int i=0;i<t*6;i++)addSlot(new Slot(bag,inputs(t)+i,84+i%6*18,(t==4?26:46-(t-1)*9)+i/6*18){
    public boolean mayPlace(ItemStack s){return false;}
   });
   for(int i=0;i<8;i++){
    int part=i;
    stats[i]=addDataSlot(farm==null?DataSlot.standalone():new DataSlot(){
     public int get(){
      long value=part<4?farm.required:part<6?farm.cycleTicks():part==6?farm.bonus(false):farm.bonus(true);
      int shift=part<4?part:part<6?part-4:0;
      return (int)(value>>>(16*shift))&65535;
     }
     public void set(int value){}
    });
   }
   addSlot(new Slot(bag,size(t),243,38){
    public boolean mayPlace(ItemStack s){return s.getItem() instanceof Chip;}
    public int getMaxStackSize(){return 8;}
   });
   for(int i=0;i<27;i++)addSlot(new Slot(inv,9+i,26+i%9*18,110+(t==4?18:0)+i/9*18));
   for(int i=0;i<9;i++)addSlot(new Slot(inv,i,26+i*18,t==4?186:168));
  }
  public boolean stillValid(Player player){return bag.stillValid(player);}
  public ItemStack quickMoveStack(Player player,int index){
   Slot slot=slots.get(index);
   ItemStack s=slot.getItem(),copy=s.copy();
   if(s.isEmpty())return ItemStack.EMPTY;
   boolean chip=s.getItem() instanceof Chip;
   if(index<total?!moveItemStackTo(s,total,slots.size(),true):
     !moveItemStackTo(s,chip?total-1:0,chip?total:inputs(t),false))return ItemStack.EMPTY;
   if(s.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();
   slot.onTake(player,s);return copy;
  }
 }
}








