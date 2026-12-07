package com.turtmod.mixin.client;

import com.turtmod.TurtModClient;
import com.turtmod.config.TurtModConfig;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.class_2561;
import net.minecraft.class_3279;
import net.minecraft.class_3288;
import net.minecraft.class_5352;
import net.minecraft.class_8580;
import net.minecraft.class_9224;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Resource pack folders: packs inside sub-folders of resourcepacks/ (up to 6 deep) are found too. A folder that has
 * a pack.mcmeta is still a normal folder pack; any other folder is looked inside. Nested packs get ids like
 * "file/PvP/16x.zip", so options.txt keeps working. Only the resourcepacks folder is affected (not data packs).
 * class_3279 = folder pack provider: method_45271 lists one folder, method_56930 builds a pack's info (1.21.11).
 */
@Mixin(class_3279.class)
public abstract class PackFoldersMixin {
   @Shadow @Final private Path field_14218;
   @Shadow @Final private class_5352 field_25345;

   @Unique
   private static boolean turtmod$on(Path p) {
      TurtModConfig c = TurtModClient.getConfig();
      if (c == null || !c.misc.packFolders) return false;
      for (Path part : p.toAbsolutePath()) if (part.toString().equalsIgnoreCase("resourcepacks")) return true;
      return false;
   }

   @Inject(method = "method_45271", at = @At("TAIL"), require = 0)
   private static void turtmod$subfolders(Path dir, class_8580 checker, BiConsumer<Path, class_3288.class_7680> consumer, CallbackInfo ci) throws IOException {
      if (!turtmod$on(dir)) return;
      int depth = 0;
      for (Path part : dir.toAbsolutePath()) if (part.toString().equalsIgnoreCase("resourcepacks")) depth = 0; else depth++;
      if (depth >= 6) return;
      try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir)) {
         for (Path child : ds) {
            if (!Files.isDirectory(child, LinkOption.NOFOLLOW_LINKS)) continue;   // no symlink loops
            if (Files.exists(child.resolve("pack.mcmeta"))) continue;             // it's a pack itself
            class_3279.method_45271(child, checker, consumer);                    // look inside (recurses through this)
         }
      }
   }

   /** Ids keep the folder path ("file/PvP/16x.zip"), the shown name stays the file name. */
   @Inject(method = "method_56930", at = @At("HEAD"), cancellable = true, require = 0)
   private void turtmod$nestedId(Path path, CallbackInfoReturnable<class_9224> cir) {
      if (!turtmod$on(path)) return;
      Path rel;
      try {
         rel = this.field_14218.relativize(path);
      } catch (IllegalArgumentException e) {
         return;
      }
      if (rel.getNameCount() <= 1) return;   // top level: vanilla id
      String id = rel.toString().replace('\\', '/');
      String name = path.getFileName().toString();
      cir.setReturnValue(new class_9224("file/" + id, class_2561.method_43470(name), this.field_25345, Optional.empty()));
   }
}
