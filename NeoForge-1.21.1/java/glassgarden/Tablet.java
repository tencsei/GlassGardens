package glassgarden;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import java.nio.file.*;
import java.io.IOException;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

final class Tablet extends Item {
 Tablet(Properties p){super(p.stacksTo(1));}
 record Rule(Item product,int fe,int ticks,int tier,int min,int max,int chance,Item second,int low,int high,int odds){
  Rule(Item p,int fe){this(p,fe,0,1,1,1,100,Items.AIR,1,1,100);}
  String extra(){return equals(new Rule(product,fe))?"":ticks+","+tier+","+min+","+max+","+chance+","+id(second)+","+low+","+high+","+odds;}
  static Rule parse(Item p,int fe,String raw){
   if(raw.isEmpty())return new Rule(p,fe);
   try{
    String[] a=raw.split(",",-1);
    if(a.length!=9)return null;
    Item other=item(ResourceLocation.tryParse(a[5]));
    if(other==null||other==Garden.tablet.get()||!id(other).toString().equals(a[5]))return null;
    int[] n=new int[9];
    for(int k=0;k<9;k++)if(k!=5)n[k]=Integer.parseInt(a[k]);
    if(n[0]<0||n[0]>1200000||n[1]<1||n[1]>4)return null;
    for(int k:new int[]{2,6})if(n[k]<1||n[k]>n[k+1]||n[k+1]>64||n[k+2]<1||n[k+2]>100)return null;
    return new Rule(p,fe,n[0],n[1],n[2],n[3],n[4],other,n[6],n[7],n[8]);
   }catch(RuntimeException ex){return null;}
  }
  java.util.List<ItemStack> roll(net.minecraft.server.level.ServerLevel level){
   var drops=new java.util.ArrayList<ItemStack>();
   if(level.getRandom().nextInt(100)<chance)drops.add(new ItemStack(product,min+level.getRandom().nextInt(max-min+1)));
   if(second!=Items.AIR&&level.getRandom().nextInt(100)<odds)drops.add(new ItemStack(second,low+level.getRandom().nextInt(high-low+1)));
   return drops;
  }
 }
 static ResourceLocation id(Item i){return BuiltInRegistries.ITEM.getKey(i);}
 static Item item(ResourceLocation key){return key==null?null:BuiltInRegistries.ITEM.get(key);}
 static class Book {
  boolean locked;
  final Map<Item,Rule> rules=new HashMap<>();
  final CompoundTag missing=new CompoundTag();
  static Book read(CompoundTag tag){
   Book book=new Book();
   for(String key:tag.getAllKeys()){
    var row=tag.getCompound(key);
    Item seed=item(ResourceLocation.tryParse(key)),out=item(ResourceLocation.tryParse(row.getString("out")));
    String extra=row.getString("advanced");
    int fe=row.getInt("fe");
    if(seed!=null&&out!=null&&Rule.parse(out,fe,extra)!=null&&out!=Items.AIR&&out!=Garden.tablet.get()&&fe>=0&&Garden.valid(new ItemStack(seed)))
     book.rules.put(seed,Rule.parse(out,fe,extra));
    else book.missing.put(key,row.copy());
   }
   return book;
  }
  public CompoundTag save(CompoundTag tag){
   tag.merge(missing);
   rules.forEach((seed,r)->{
    var row=new CompoundTag();
    row.putString("out",id(r.product()).toString());
    row.putInt("fe",r.fe());row.putString("advanced",r.extra());
    tag.put(id(seed).toString(),row);
   });
   return tag;
  }
 }
 static final Path FILE=net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get().resolve("glassgarden_recipes.dat");
 static final Map<net.minecraft.server.MinecraftServer,Book> active=new WeakHashMap<>();
 static Book load(Path file,java.util.function.Supplier<Book> legacy) throws IOException {
  if(Files.notExists(file)){
   Book original=legacy.get();
   if(original==null)return new Book();
   write(file,original);
   return Book.read(original.save(new CompoundTag()));
  }
  return Book.read(NbtIo.readCompressed(file,net.minecraft.nbt.NbtAccounter.unlimitedHeap()));
 }
 static void write(Path file,Book book) throws IOException {
  Path tmp=Files.createTempFile(file.getParent(),"glassgarden-",".tmp");
  try{
   NbtIo.writeCompressed(book.save(new CompoundTag()),tmp);
   try{Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
   catch(AtomicMoveNotSupportedException e){Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);}
  }finally{Files.deleteIfExists(tmp);}
 }
 static Book book(ServerLevel level){
  return active.computeIfAbsent(level.getServer(),server->{
   try{
    return load(FILE,()->null);
   }catch(IOException|RuntimeException e){
    com.mojang.logging.LogUtils.getLogger().error("Cannot load global GlassGardens recipes",e);
    Book fallback=new Book();
    fallback.locked=true;
    return fallback;
   }
  });
 }
 record Edit(ResourceLocation seed,ResourceLocation out,int fe,String extra) implements CustomPacketPayload{
  static final Type<Edit> ID=new Type<>(ResourceLocation.fromNamespaceAndPath("glassgarden","edit"));
  public Type<Edit> type(){return ID;}
 }
 record Sync(CompoundTag data,boolean open) implements CustomPacketPayload{
  static final Type<Sync> ID=new Type<>(ResourceLocation.fromNamespaceAndPath("glassgarden","sync"));
  public Type<Sync> type(){return ID;}
 }
 static Book client=new Book();
 static Runnable recipesChanged=()->{};
 static void register(net.neoforged.bus.api.IEventBus bus){
  bus.addListener((net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent e)->{
   var r=e.registrar("2");
   r.playToServer(Edit.ID,StreamCodec.<RegistryFriendlyByteBuf,Edit>of((b,m)->{
    b.writeUtf(m.seed.toString());b.writeUtf(m.out.toString());b.writeInt(m.fe);b.writeUtf(m.extra,256);
   },b->new Edit(ResourceLocation.parse(b.readUtf()),ResourceLocation.parse(b.readUtf()),b.readInt(),b.readUtf(256))),
   (m,c)->apply((ServerPlayer)c.player(),m));
   r.playToClient(Sync.ID,StreamCodec.<RegistryFriendlyByteBuf,Sync>of((b,m)->{
    b.writeNbt(m.data);b.writeBoolean(m.open);
   },b->new Sync(b.readNbt(),b.readBoolean())),(m,c)->{
    var next=Book.read(m.data);
    boolean changed=!next.rules.equals(client.rules);
    client=next;
    if(changed)recipesChanged.run();
    if(m.open)GardenClient.openTablet();
   });
  });
  NeoForge.EVENT_BUS.addListener(Tablet::login);
 }
 static void login(PlayerEvent.PlayerLoggedInEvent event){
  if(event.getEntity() instanceof ServerPlayer p)sync(p,false);
 }
 static void sync(ServerPlayer p,boolean open){
  PacketDistributor.sendToPlayer(p,new Sync(book(p.serverLevel()).save(new CompoundTag()),open));
 }
 public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
  var held=player.getItemInHand(hand);
  if(!player.isCreative())return InteractionResultHolder.fail(held);
  if(player instanceof ServerPlayer p)sync(p,true);
  return InteractionResultHolder.sidedSuccess(held,level.isClientSide);
 }
 static void apply(ServerPlayer p,Edit edit){
  if(p==null||!p.isCreative()||!p.isHolding(Garden.tablet.get()))return;
  Item seed=item(edit.seed),out=item(edit.out);
  if(seed==null||!Garden.valid(new ItemStack(seed)))return;
  Book current=book(p.serverLevel());
  if(current.locked){p.displayClientMessage(Component.translatable("glassgarden.io"),true);return;}
  Book book=Book.read(current.save(new CompoundTag()));
  if(edit.fe==-1)book.rules.remove(seed);
  else {
   if(out==null||out==Items.AIR||out==Garden.tablet.get()||!out.isEnabled(p.level().enabledFeatures())
      ||edit.fe<0||edit.fe>Math.max(Garden.capacity(1),Math.max(Garden.capacity(2),Math.max(Garden.capacity(3),Garden.capacity(4))))){
    p.displayClientMessage(Component.translatable("glassgarden.invalid"),true);return;
   }
   var parsed=Rule.parse(out,edit.fe,edit.extra);
   if(parsed==null||!parsed.second().isEnabled(p.level().enabledFeatures()))return;
   book.rules.put(seed,parsed);
  }
  book.missing.remove(edit.seed.toString());
  try{write(FILE,book);}
  catch(IOException e){
   com.mojang.logging.LogUtils.getLogger().error("Cannot save GlassGardens recipes",e);
   p.displayClientMessage(Component.translatable("glassgarden.io"),true);return;
  }
  active.put(p.serverLevel().getServer(),book);
  PacketDistributor.sendToAllPlayers(new Sync(book.save(new CompoundTag()),false));
  p.displayClientMessage(Component.translatable(edit.fe==-1?"glassgarden.reset":"glassgarden.saved"),true);
 }
}





