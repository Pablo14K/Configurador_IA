# kotlinx.serialization: conservar los serializadores generados
-keepattributes *Annotation*, InnerClasses
-keepclassmembers class **$$serializer { *; }
-keepclasseswithmembers class * { kotlinx.serialization.KSerializer serializer(...); }

# Todo lo que se guarda o se lee como JSON (perfiles, catálogos, skills, modelos propios, ajustes): sus clases y sus
# serializadores, con nombres intactos.
-keep @kotlinx.serialization.Serializable class ia.configurador.** { *; }
-keep class ia.configurador.motor.modelo.** { *; }
-keepclassmembers class ia.configurador.** { *** Companion; }
-keepclasseswithmembers class ia.configurador.**$Companion { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class ia.configurador.**$$serializer { *; }
