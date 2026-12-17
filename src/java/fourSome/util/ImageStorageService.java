package fourSome.util;
import java.io.IOException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Stores image binaries in upload/<category>/ in the private GearZone data repository.
 * JSON tables keep the returned public URL, not the image bytes themselves.
 * The /gearzone prefix is kept for compatibility with existing JSON records;
 * GearZoneImageServlet also exposes this URL when Railway deploys at context root.
 */
public final class ImageStorageService {
 private static final GitHubJsonStore STORE=new GitHubJsonStore(GitHubConfig.load());
 private static final Map<String,String> UPLOADED=new ConcurrentHashMap<>();
 private static final String PUBLIC_IMAGE_PREFIX="/gearzone/media/";
 private ImageStorageService(){}
 public static String upload(String category,byte[] bytes,String contentType)throws IOException{
  if(bytes==null||bytes.length==0)throw new IOException("Empty image file.");
  String group=category==null?"":category.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]","");
  if(!java.util.Set.of("avatar","brand","product","review","assembly","promotion").contains(group))throw new IOException("Unsupported image category.");
  String mime=contentType==null?"":contentType.toLowerCase(Locale.ROOT).split(";")[0].trim();
  String ext=switch(mime){case "image/jpeg"->"jpg";case "image/png"->"png";case "image/webp"->"webp";case "image/gif"->"gif";default->throw new IOException("Unsupported image MIME type.");};
  String hash;try{byte[] digest=MessageDigest.getInstance("SHA-256").digest(bytes);StringBuilder hex=new StringBuilder();for(byte b:digest)hex.append(String.format("%02x",b));hash=hex.toString();}catch(Exception ex){throw new IOException("Cannot hash image.",ex);}
  String path="upload/"+group+"/"+hash+"."+ext;
  if(!UPLOADED.containsKey(path)){try{STORE.uploadBinary(path,bytes,"Store "+group+" image "+hash);}catch(InterruptedException ex){Thread.currentThread().interrupt();throw new IOException("Image upload interrupted.",ex);}UPLOADED.put(path,path);}
  return PUBLIC_IMAGE_PREFIX+path;
 }
 public static byte[] read(String relativePath)throws IOException{try{return STORE.readBinary(relativePath);}catch(InterruptedException ex){Thread.currentThread().interrupt();throw new IOException("Image read interrupted.",ex);}}
 public static boolean isLegacyImage(String value){return value!=null&&value.regionMatches(true,0,"data:image/",0,11)&&value.contains(";base64,");}
 public static String migrateDataUri(String dataUri,String category)throws IOException{if(!isLegacyImage(dataUri))return dataUri;int comma=dataUri.indexOf(",");if(comma<0)throw new IOException("Malformed image data URI.");String mime=dataUri.substring(5,dataUri.indexOf(";"));byte[] bytes;try{bytes=Base64.getDecoder().decode(dataUri.substring(comma+1));}catch(IllegalArgumentException ex){throw new IOException("Malformed image Base64 payload.",ex);}return upload(category,bytes,mime);}
 public static int migrateLegacyImages()throws Exception{int[] changed={0};try(JsonUnitOfWork uow=JsonUnitOfWork.begin()){Map<String,String> tables=Map.of("brands","brand","users","avatar","parts","product","part_media","product","part_review_images","review","part_reviews","review","assembly_photos","assembly");for(Map.Entry<String,String> table:tables.entrySet()){JsonArray rows=uow.table(table.getKey());for(JsonElement row:rows)rewriteImages(row,table.getValue(),changed);}if(changed[0]>0)uow.commit("Migrate legacy Base64 images to GitHub upload folders");}if(changed[0]>0&&!GitHubJsonWriteBehind.awaitFlush(180000L))throw new IOException("GitHub JSON migration commit is still pending in the durable outbox.");
        return changed[0];}
 private static void rewriteImages(JsonElement element,String category,int[] changed)throws IOException{if(element==null||element.isJsonNull())return;if(element.isJsonObject()){JsonObject object=element.getAsJsonObject();for(String key:new java.util.ArrayList<>(object.keySet())){JsonElement value=object.get(key);if(value!=null&&value.isJsonPrimitive()&&value.getAsJsonPrimitive().isString()){String text=value.getAsString();if(isLegacyImage(text)){object.addProperty(key,migrateDataUri(text,category));changed[0]++;}}else rewriteImages(value,category,changed);}}else if(element.isJsonArray()){for(JsonElement child:element.getAsJsonArray())rewriteImages(child,category,changed);}}
}