# Keep Compose and core engine classes intact; no reflection-based serialisation
# is used (recipes are encoded by EditRecipeCodec), but preserving source names
# on our own model classes keeps crash traces readable.
-keep class com.luma.studio.core.** { *; }
-keep class com.luma.studio.model.** { *; }
-keepattributes SourceFile,LineNumberTable
