HONOR POWER CONTROL - proyecto fuente de la APK

Panel:
- Cambia entre ahorro, balanceado, rendimiento y restauración.
- Muestra batería y temperatura de batería desde Android.
- Consulta CPU, GPU y sensores térmicos mediante KernelSU/root cada 3 segundos.

Requisitos:
- Instalar primero HONOR_POWER_CONTROL_KSU.zip desde KernelSU y reiniciar.
- Android Studio reciente, Android SDK 35 y JDK 17.

Compilación:
1. Abrir esta carpeta en Android Studio.
2. Esperar la sincronización de Gradle.
3. Build > Build APK(s).
4. APK debug: app/build/outputs/apk/debug/app-debug.apk

Nota: los sensores térmicos se muestran como valores crudos del kernel, ya que cada zona puede usar una escala distinta. La app no modifica protecciones térmicas.
