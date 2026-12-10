package nl.rijksoverheid.mgo.framework.test

/**
 * OkHttp 5's Android artifact always selects Android10Platform when SDK_INT >= 29.
 * Paparazzi sets a real SDK_INT on the JVM test classpath, so constructing OkHttpClient
 * then crashes on TrustManagerImpl (not available outside Robolectric).
 *
 * Force a plain JVM [okhttp3.internal.platform.Platform] for unit tests. Do not substitute
 * okhttp-jvm: Paparazzi resource loading expects okhttp-android's R class.
 */
object ForceOkHttpJvmPlatform {
  private val lock = Any()

  @Volatile
  private var installed = false

  fun install() {
    if (installed) return
    synchronized(lock) {
      if (installed) return
      val platformClass = Class.forName("okhttp3.internal.platform.Platform")
      val companion =
        platformClass.declaredFields
          .first { it.name == "Companion" }
          .apply { isAccessible = true }
          .get(null)
      val jvmPlatform =
        platformClass
          .getDeclaredConstructor()
          .apply { isAccessible = true }
          .newInstance()
      companion.javaClass.methods
        .first { it.name == "resetForTests" && it.parameterTypes.contentEquals(arrayOf(platformClass)) }
        .invoke(companion, jvmPlatform)
      installed = true
    }
  }
}
