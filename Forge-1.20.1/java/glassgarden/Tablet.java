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
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;

final class Tablet extends Item {
 Tablet(){super(new Properties().stacksTo(1));}
 record Rule(Item product,int fe){}
 static ResourceLocation id(Item i){return ForgeRegistries.ITEMS.getKey(i);}
 static Item item(ResourceLocation key){return key==null?null:ForgeRegistries.ITEMS.getValue(key);}
 static class Book extends SavedData {
  boolean locked;
  final Map<Item,Rule> rules=new HashMap<>();
  final CompoundTag missing=new CompoundTag();
  static Book read(CompoundTag tag){
   Book book=new Book();
   for(String key:tag.getAllKeys()){
    var row=tag.getCompound(key);
    Item seed=item(ResourceLocation.tryParse(key)),out=item(ResourceLocation.tryParse(row.getString("out")));
    int fe=row.getInt("fe");
    if(seed!=null&&out!=null&&out!=Items.AIR&&out!=Garden.tablet.get()&&fe>=0&&Garden.valid(new ItemStack(seed)))
     book.rules.put(seed,new Rule(out,fe));
    else book.missing.put(key,row.copy());
   }
   return book;
  }
  public CompoundTag save(CompoundTag tag){
   tag.merge(missing);
   rules.forEach((seed,r)->{
    var row=new CompoundTag();
    row.putString("out",id(r.product()).toString());
    row.putInt("fe",r.fe());
    tag.put(id(seed).toString(),row);
   });
   return tag;
  }
 }
 static final Path FILE=net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get().resolve("glassgarden_recipes.dat");
 static final Map<net.minecraft.server.MinecraftServer,Book> active=new WeakHashMap<>();
 static Book load(Path file,java.util.function.Supplier<Book> legacy) throws IOException {
  if(Files.notExists(file)){
   Book original=legacy.get();
   if(original==null)return new Book();
   write(file,original);
   return Book.read(original.save(new CompoundTag()));
  }
  return Book.read(NbtIo.readCompressed(file.toFile()));
 }
 static void write(Path file,Book book) throws IOException {
  Path tmp=Files.createTempFile(file.getParent(),"glassgarden-",".tmp");
  try{
   NbtIo.writeCompressed(book.save(new CompoundTag()),tmp.toFile());
   try{Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
   catch(AtomicMoveNotSupportedException e){Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);}
  }finally{Files.deleteIfExists(tmp);}
 }
 static Book book(ServerLevel level){
  return active.computeIfAbsent(level.getServer(),server->{
   try{
    return load(FILE,()->server.overworld().getDataStorage().get(Book::read,"glassgarden_recipes"));
   }catch(IOException|RuntimeException e){
    com.mojang.logging.LogUtils.getLogger().error("Cannot load global GlassGardens recipes",e);
    Book fallback=new Book();
    fallback.locked=true;
    return fallback;
   }
  });
 }
 static final SimpleChannel NET=NetworkRegistry.newSimpleChannel(new ResourceLocation("glassgarden","tablet"),()->"1","1"::equals,"1"::equals);
 record Edit(ResourceLocation seed,ResourceLocation out,int fe){}
 record Sync(CompoundTag data,boolean open){}
 static Book client=new Book();
 static Runnable recipesChanged=()->{};
 static void register(){
  NET.messageBuilder(Edit.class,0,NetworkDirection.PLAY_TO_SERVER)
   .encoder((m,b)->{b.writeResourceLocation(m.seed);b.writeResourceLocation(m.out);b.writeInt(m.fe);})
   .decoder(b->new Edit(b.readResourceLocation(),b.readResourceLocation(),b.readInt()))
   .consumerMainThread((m,c)->apply(c.get().getSender(),m)).add();
  NET.messageBuilder(Sync.class,1,NetworkDirection.PLAY_TO_CLIENT)
   .encoder((m,b)->{b.writeNbt(m.data);b.writeBoolean(m.open);})
   .decoder(b->new Sync(b.readNbt(),b.readBoolean()))
   .consumerMainThread((m,c)->{
    var next=Book.read(m.data);
    boolean changed=!next.rules.equals(client.rules);
    client=next;
    if(changed)recipesChanged.run();
    if(m.open)GardenClient.openTablet();
   }).add();
  MinecraftForge.EVENT_BUS.addListener(Tablet::login);
 }
 static void login(PlayerEvent.PlayerLoggedInEvent event){
  if(event.getEntity() instanceof ServerPlayer p)sync(p,false);
 }
 static void sync(ServerPlayer p,boolean open){
  NET.send(PacketDistributor.PLAYER.with(()->p),new Sync(book(p.serverLevel()).save(new CompoundTag()),open));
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
   book.rules.put(seed,new Rule(out,edit.fe));
  }
  book.missing.remove(edit.seed.toString());
  try{write(FILE,book);}
  catch(IOException e){
   com.mojang.logging.LogUtils.getLogger().error("Cannot save GlassGardens recipes",e);
   p.displayClientMessage(Component.translatable("glassgarden.io"),true);return;
  }
  active.put(p.serverLevel().getServer(),book);
  NET.send(PacketDistributor.ALL.noArg(),new Sync(book.save(new CompoundTag()),false));
  p.displayClientMessage(Component.translatable(edit.fe==-1?"glassgarden.reset":"glassgarden.saved"),true);
 }
}



