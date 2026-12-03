# ShizukuPermission chama Shizuku.newProcess (privado) por reflexão; o R8 não pode remover nem renomear.
-keepclassmembers class rikka.shizuku.Shizuku {
    private static rikka.shizuku.ShizukuRemoteProcess newProcess(java.lang.String[], java.lang.String[], java.lang.String);
}
