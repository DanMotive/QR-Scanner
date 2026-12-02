# Правила R8 для release-сборки.

# ML Kit (через firebase-components:16.1.0) находит свои ComponentRegistrar
# рефлексией и создаёт их через no-arg конструктор. Старое правило
# "-keep class * implements ...ComponentRegistrar" сохраняло только класс,
# поэтому R8 full mode (AGP 9) удалял конструктор, и BarcodeScanning.getClient()
# падал с NullPointerException. В debug R8 выключен, поэтому там всё работало.
# Это официальное правило из firebase-android-sdk#6044.
-keep class * implements com.google.firebase.components.ComponentRegistrar { void <init>(); }
-keep,allowshrinking interface com.google.firebase.components.ComponentRegistrar
