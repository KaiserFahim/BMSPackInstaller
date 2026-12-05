import org.bukkit.plugin.java.JavaPlugin;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import java.io.*;
import java.security.*;
public final class BMSPackInstaller extends JavaPlugin {
 private boolean installed;
 private String hex(byte[] b)throws Exception {return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));}
 @Override public void onLoad(){
  try{
   Path root=getServer().getWorldContainer().toPath().toAbsolutePath().normalize();
   Path archive=root.resolve("bms_six_packs_20261101.zip");
   if(!hex(Files.readAllBytes(archive)).equals("ea0f2f7d80d371a84f173879a1ccf06dd7d8d940b68e227e03553b4f094225c4"))throw new IOException("Archive checksum differs");
   LinkedHashMap<String,String> expected=new LinkedHashMap<>();
   try(BufferedReader r=new BufferedReader(new InputStreamReader(getResource("install-manifest.txt"),java.nio.charset.StandardCharsets.UTF_8))){
    String l;while((l=r.readLine())!=null){expected.put(l.substring(65),l.substring(0,64));}
   }
   try(ZipFile zip=new ZipFile(archive.toFile())){
    if(zip.size()!=expected.size())throw new IOException("Entry count mismatch");
    // Validate every path, checksum and existing destination before writing any remaining files.
    for(var entry:expected.entrySet()){
     String name=entry.getKey();Path target=root.resolve(name).normalize();
     if(!target.startsWith(root.resolve("plugins"))||!target.startsWith(root)||name.contains(".."))throw new IOException("Invalid destination "+name);
     ZipEntry ze=zip.getEntry(name);if(ze==null)throw new IOException("Missing "+name);
     try(InputStream in=zip.getInputStream(ze)){if(!hex(in.readAllBytes()).equals(entry.getValue()))throw new IOException("Checksum "+name);}
     if(Files.exists(target)&&!hex(Files.readAllBytes(target)).equals(entry.getValue()))throw new IOException("Preserving changed existing file "+name);
    }
    int written=0,unchanged=0;
    for(var entry:expected.entrySet()){
     Path target=root.resolve(entry.getKey()).normalize();
     if(Files.exists(target)){unchanged++;continue;}
     Files.createDirectories(target.getParent());
     Path temp=target.resolveSibling(target.getFileName()+".bms-install-tmp");
     try(InputStream in=zip.getInputStream(zip.getEntry(entry.getKey()))){Files.copy(in,temp,StandardCopyOption.REPLACE_EXISTING);}
     Files.move(temp,target,StandardCopyOption.ATOMIC_MOVE);written++;
    }
    getLogger().info("BMS_SIX_PACKS_INSTALL_OK files="+expected.size()+" added="+written+" already_identical="+unchanged);
    Files.writeString(root.resolve("plugins/BMS-six-packs-install-complete.txt"),"Installed "+expected.size()+" verified files. Existing configurations preserved.\n");
   }
   Files.delete(archive);installed=true;
  }catch(Exception e){getLogger().log(java.util.logging.Level.SEVERE,"BMS_SIX_PACKS_INSTALL_FAILED",e);}
 }
 @Override public void onEnable(){
  if(installed){try{Files.deleteIfExists(getFile().toPath());getLogger().info("One-time installer JAR removed after successful installation.");}catch(Exception e){getLogger().warning("Cannot remove installer JAR: "+e.getMessage());}}
  getServer().getPluginManager().disablePlugin(this);
 }
}
