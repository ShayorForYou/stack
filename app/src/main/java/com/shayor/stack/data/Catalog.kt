package com.shayor.stack.data

import com.shayor.stack.data.Category.*

/**
 * Every technology Stack can recognise. Frameworks are listed in priority order: the first one found
 * is what the app is considered to be built with, so a Flutter app that also ships Compose is Flutter.
 */
object Catalog {
    /** Bump when fingerprints change so cached reports are rebuilt. */
    const val VERSION = 2

    const val COMPOSE = "compose"
    const val VIEWS = "views"
    const val TWA = "twa"

    val all: List<Tech> = listOf(
        // Frameworks
        Tech("flutter", "Flutter", Framework, "Google's cross-platform UI toolkit, drawn by its own engine", "flutter",
            so = listOf("flutter"), files = listOf("assets/flutter_assets/"), dex = listOf("io/flutter/embedding/")),
        Tech("unity", "Unity", Framework, "Real-time engine behind most mobile games", "unity",
            so = listOf("unity"), files = listOf("assets/bin/Data/"), dex = listOf("com/unity3d/player/")),
        Tech("unreal", "Unreal Engine", Framework, "Epic's high-fidelity game engine", "unrealengine",
            so = listOf("UE4", "Unreal"), dex = listOf("com/epicgames/ue4/", "com/epicgames/unreal/")),
        Tech("godot", "Godot", Framework, "Open source 2D and 3D game engine", "godotengine",
            so = listOf("godot_android"), dex = listOf("org/godotengine/godot/")),
        Tech("cocos", "Cocos", Framework, "Lightweight engine for 2D games", "cocos",
            so = listOf("cocos2d*", "cocos"), dex = listOf("org/cocos2dx/lib/", "com/cocos/lib/")),
        Tech("libgdx", "libGDX", Framework, "Java game development framework",
            so = listOf("gdx"), dex = listOf("com/badlogic/gdx/")),
        Tech("reactnative", "React Native", Framework, "Native interfaces driven by React and JavaScript", "react",
            so = listOf("reactnative", "reactnativejni", "react_nativemodule_core"),
            files = listOf("assets/index.android.bundle"), dex = listOf("com/facebook/react/bridge/")),
        Tech("maui", ".NET", Framework, "MAUI or Xamarin, written in C#", "dotnet",
            so = listOf("monodroid", "monosgen-2.0", "xamarin-app", "assembly-store"), files = listOf("assemblies/"),
            dex = listOf("mono/android/")),
        Tech("capacitor", "Capacitor", Framework, "Web app in a native shell, by Ionic", "capacitor",
            files = listOf("assets/capacitor.config.json"), dex = listOf("com/getcapacitor/")),
        Tech("cordova", "Cordova", Framework, "Web app in a native shell, by Apache", "apachecordova",
            files = listOf("assets/www/cordova.js"), dex = listOf("org/apache/cordova/")),
        Tech("nativescript", "NativeScript", Framework, "Native interfaces from TypeScript", "nativescript",
            so = listOf("NativeScript"), dex = listOf("com/tns/")),
        Tech("titanium", "Titanium", Framework, "JavaScript apps on native controls",
            so = listOf("kroll-v8"), dex = listOf("org/appcelerator/titanium/")),
        Tech("qt", "Qt", Framework, "C++ and QML application framework", "qt",
            so = listOf("Qt5Core*", "Qt6Core*"), dex = listOf("org/qtproject/qt/", "org/qtproject/qt5/")),
        Tech("kivy", "Kivy", Framework, "Python apps packaged for Android", "python",
            so = listOf("pybundle", "python3*"), dex = listOf("org/kivy/android/")),
        Tech(TWA, "Web app", Framework, "A progressive web app opened as a trusted activity", "pwa",
            dex = listOf("com/google/androidbrowserhelper/")),
        Tech("cmp", "Compose Multiplatform", Framework, "Shared Kotlin interface by JetBrains", "jetpackcompose",
            files = listOf("assets/composeResources/"), dex = listOf("org/jetbrains/compose/resources/")),
        Tech(COMPOSE, "Jetpack Compose", Framework, "Android's declarative Kotlin interface toolkit", "jetpackcompose",
            dex = listOf("androidx/compose/ui/", "androidx/compose/runtime/"),
            modules = listOf("androidx.compose.ui_ui", "androidx.compose.runtime_runtime")),
        Tech(VIEWS, "Android Views", Framework, "Classic native interface built from XML layouts", "android"),

        // Language
        Tech("kotlin", "Kotlin", Language, "Modern language for Android", "kotlin",
            dex = listOf("kotlin/jvm/internal/"), files = listOf("kotlin/kotlin.kotlin_builtins")),
        Tech("coroutines", "Coroutines", Language, "Structured concurrency for Kotlin", "kotlin",
            dex = listOf("kotlinx/coroutines/"), modules = listOf("kotlinx_coroutines_core", "kotlinx_coroutines_android")),
        Tech("kserialization", "Kotlin Serialization", Language, "Reflection-free Kotlin serialization", "kotlin",
            dex = listOf("kotlinx/serialization/")),
        Tech("rxjava", "RxJava", Language, "Reactive streams for the JVM", "reactivex",
            dex = listOf("io/reactivex/", "rx/internal/")),
        Tech("hermes", "Hermes", Language, "JavaScript engine tuned for React Native",
            so = listOf("hermes", "hermesvm", "hermes_executor")),
        Tech("jsc", "JavaScriptCore", Language, "WebKit's JavaScript engine", so = listOf("jsc")),
        Tech("il2cpp", "IL2CPP", Language, "Unity C# compiled to native code", "unity", so = listOf("il2cpp")),

        // Interface
        Tech("material", "Material Components", Interface, "Google's Material Design widgets", "google",
            dex = listOf("com/google/android/material/"), modules = listOf("com.google.android.material_material")),
        Tech("material3", "Compose Material 3", Interface, "Material You components for Compose", "jetpackcompose",
            dex = listOf("androidx/compose/material3/"), modules = listOf("androidx.compose.material3_material3")),
        Tech("lottie", "Lottie", Interface, "After Effects animations, played natively", "airbnb",
            dex = listOf("com/airbnb/lottie/")),
        Tech("rive", "Rive", Interface, "Interactive vector animation runtime",
            dex = listOf("app/rive/runtime/"), so = listOf("rive-android")),
        Tech("epoxy", "Epoxy", Interface, "Complex RecyclerView screens", "airbnb", dex = listOf("com/airbnb/epoxy/")),
        Tech("shimmer", "Shimmer", Interface, "Loading shimmer effect", "meta", dex = listOf("com/facebook/shimmer/")),
        Tech("mpchart", "MPAndroidChart", Interface, "Chart library for Views", dex = listOf("com/github/mikephil/charting/")),
        Tech("flexbox", "Flexbox Layout", Interface, "CSS-style flexible layouts", "google", dex = listOf("com/google/android/flexbox/")),
        Tech("yoga", "Yoga", Interface, "Cross-platform flexbox engine", "meta", dex = listOf("com/facebook/yoga/"), so = listOf("yoga")),
        Tech("reanimated", "Reanimated", Interface, "Fluid animation for React Native", "react",
            dex = listOf("com/swmansion/reanimated/"), so = listOf("reanimated")),
        Tech("rnscreens", "React Native Screens", Interface, "Native navigation containers", "react",
            dex = listOf("com/swmansion/rnscreens/"), so = listOf("rnscreens")),
        Tech("rngesture", "Gesture Handler", Interface, "Native gestures for React Native", "react",
            dex = listOf("com/swmansion/gesturehandler/"), so = listOf("gesturehandler")),
        Tech("skia", "Skia", Interface, "2D graphics engine", so = listOf("rnskia", "skiko*", "SkiaSharp")),

        // Jetpack
        Tech("appcompat", "AppCompat", Jetpack, "Modern look on older Android",
            dex = listOf("androidx/appcompat/"), modules = listOf("androidx.appcompat_appcompat")),
        Tech("navigation", "Navigation", Jetpack, "In-app navigation and deep links",
            dex = listOf("androidx/navigation/"), modules = listOf("androidx.navigation")),
        Tech("lifecycle", "Lifecycle", Jetpack, "ViewModel and lifecycle-aware state",
            dex = listOf("androidx/lifecycle/"), modules = listOf("androidx.lifecycle")),
        Tech("room", "Room", Jetpack, "Typed database over SQLite", "sqlite",
            dex = listOf("androidx/room/"), modules = listOf("androidx.room")),
        Tech("workmanager", "WorkManager", Jetpack, "Reliable background work",
            dex = listOf("androidx/work/impl/"), modules = listOf("androidx.work")),
        Tech("datastore", "DataStore", Jetpack, "Asynchronous key-value storage",
            dex = listOf("androidx/datastore/"), modules = listOf("androidx.datastore")),
        Tech("paging", "Paging", Jetpack, "Incremental list loading",
            dex = listOf("androidx/paging/"), modules = listOf("androidx.paging")),
        Tech("camerax", "CameraX", Jetpack, "Consistent camera access",
            dex = listOf("androidx/camera/"), modules = listOf("androidx.camera")),
        Tech("biometric", "Biometric", Jetpack, "Fingerprint and face unlock",
            dex = listOf("androidx/biometric/"), modules = listOf("androidx.biometric")),
        Tech("glance", "Glance", Jetpack, "Home screen widgets in Compose",
            dex = listOf("androidx/glance/"), modules = listOf("androidx.glance")),
        Tech("browser", "Custom Tabs", Jetpack, "Browser tabs inside the app",
            dex = listOf("androidx/browser/"), modules = listOf("androidx.browser_browser")),
        Tech("webkit", "WebKit", Jetpack, "Modern WebView features",
            dex = listOf("androidx/webkit/"), modules = listOf("androidx.webkit_webkit")),
        Tech("splash", "SplashScreen", Jetpack, "Unified launch screen",
            dex = listOf("androidx/core/splashscreen/"), modules = listOf("androidx.core_core-splashscreen")),
        Tech("profileinstaller", "Profile Installer", Jetpack, "Faster startup from baseline profiles",
            dex = listOf("androidx/profileinstaller/"), modules = listOf("androidx.profileinstaller")),
        Tech("hilt", "Hilt", Jetpack, "Dependency injection for Android", "google", dex = listOf("dagger/hilt/")),

        // Networking
        Tech("okhttp", "OkHttp", Network, "HTTP client for the JVM", "square",
            dex = listOf("okhttp3/"), files = listOf("okhttp3/internal/")),
        Tech("retrofit", "Retrofit", Network, "Type-safe HTTP client", "square", dex = listOf("retrofit2/")),
        Tech("ktor", "Ktor", Network, "Kotlin HTTP client", "ktor", dex = listOf("io/ktor/")),
        Tech("volley", "Volley", Network, "Google's request queue", "google", dex = listOf("com/android/volley/")),
        Tech("cronet", "Cronet", Network, "Chromium's network stack", "google",
            dex = listOf("org/chromium/net/"), so = listOf("cronet*")),
        Tech("apollo", "Apollo GraphQL", Network, "Typed GraphQL client", dex = listOf("com/apollographql/apollo")),
        Tech("grpc", "gRPC", Network, "Remote procedure calls over HTTP/2", dex = listOf("io/grpc/")),
        Tech("socketio", "Socket.IO", Network, "Realtime event transport", "socketdotio", dex = listOf("io/socket/client/")),
        Tech("webrtc", "WebRTC", Network, "Peer-to-peer audio and video", "webrtc",
            dex = listOf("org/webrtc/"), so = listOf("jingle_peerconnection_so")),
        Tech("conscrypt", "Conscrypt", Network, "TLS provider from BoringSSL", "google",
            dex = listOf("org/conscrypt/"), so = listOf("conscrypt_jni")),
        Tech("openssl", "OpenSSL", Network, "Native cryptography and TLS", "openssl", so = listOf("ssl", "crypto")),

        // Storage
        Tech("sqldelight", "SQLDelight", Storage, "Kotlin APIs from SQL", "square",
            dex = listOf("app/cash/sqldelight/", "com/squareup/sqldelight/")),
        Tech("realm", "Realm", Storage, "Object database", "realm", dex = listOf("io/realm/"), so = listOf("realm-jni", "realmc")),
        Tech("objectbox", "ObjectBox", Storage, "Fast object database", dex = listOf("io/objectbox/"), so = listOf("objectbox*")),
        Tech("sqlcipher", "SQLCipher", Storage, "Encrypted SQLite", "sqlite", dex = listOf("net/sqlcipher/", "net/zetetic/"), so = listOf("sqlcipher")),
        Tech("greendao", "greenDAO", Storage, "Lightweight ORM", dex = listOf("org/greenrobot/greendao/")),
        Tech("mmkv", "MMKV", Storage, "Memory-mapped key-value store", dex = listOf("com/tencent/mmkv/"), so = listOf("mmkv")),
        Tech("sqlite", "Bundled SQLite", Storage, "Ships its own SQLite build", "sqlite", so = listOf("sqlite3", "sqliteJni", "sqlite")),
        Tech("gson", "Gson", Storage, "JSON to objects", "google", dex = listOf("com/google/gson/")),
        Tech("moshi", "Moshi", Storage, "Modern JSON for Kotlin", "square", dex = listOf("com/squareup/moshi/")),
        Tech("jackson", "Jackson", Storage, "JSON processing suite", dex = listOf("com/fasterxml/jackson/")),
        Tech("protobuf", "Protocol Buffers", Storage, "Compact binary messages", "google", dex = listOf("com/google/protobuf/")),

        // Media
        Tech("glide", "Glide", Media, "Image loading and caching", dex = listOf("com/bumptech/glide/")),
        Tech("coil", "Coil", Media, "Image loading with coroutines", dex = listOf("coil/", "coil3/")),
        Tech("picasso", "Picasso", Media, "Simple image loading", "square", dex = listOf("com/squareup/picasso/")),
        Tech("fresco", "Fresco", Media, "Memory-savvy image pipeline", "meta",
            dex = listOf("com/facebook/drawee/", "com/facebook/imagepipeline/"), so = listOf("imagepipeline")),
        Tech("media3", "Media3 ExoPlayer", Media, "Media playback for Android", "android",
            dex = listOf("androidx/media3/exoplayer/"), modules = listOf("androidx.media3_media3-exoplayer")),
        Tech("exoplayer", "ExoPlayer 2", Media, "The earlier standalone player", "google", dex = listOf("com/google/android/exoplayer2/")),
        Tech("ffmpeg", "FFmpeg", Media, "Audio and video codecs", "ffmpeg", so = listOf("avcodec*", "ffmpeg*", "ffmpegkit*")),
        Tech("vlc", "libVLC", Media, "VLC's playback engine", "vlcmediaplayer", dex = listOf("org/videolan/libvlc/"), so = listOf("vlc")),
        Tech("opencv", "OpenCV", Media, "Computer vision", "opencv", dex = listOf("org/opencv/"), so = listOf("opencv_*")),
        Tech("agora", "Agora", Media, "Live audio and video", dex = listOf("io/agora/"), so = listOf("agora-rtc-sdk")),
        Tech("fmod", "FMOD", Media, "Interactive game audio", dex = listOf("org/fmod/"), so = listOf("fmod", "fmodL")),

        // Google
        Tech("firebase", "Firebase", Google, "Google's app platform", "firebase",
            dex = listOf("com/google/firebase/FirebaseApp", "com/google/firebase/components/"), modules = listOf("firebase-common")),
        Tech("fcm", "Cloud Messaging", Google, "Push notifications", "firebase",
            dex = listOf("com/google/firebase/messaging/"), modules = listOf("firebase-messaging")),
        Tech("firestore", "Firestore", Google, "Realtime document database", "firebase",
            dex = listOf("com/google/firebase/firestore/"), modules = listOf("firebase-firestore")),
        Tech("fauth", "Firebase Auth", Google, "Sign-in and accounts", "firebase",
            dex = listOf("com/google/firebase/auth/"), modules = listOf("firebase-auth")),
        Tech("remoteconfig", "Remote Config", Google, "Change behaviour without a release", "firebase",
            dex = listOf("com/google/firebase/remoteconfig/"), modules = listOf("firebase-config")),
        Tech("gms", "Play services", Google, "Google's shared device APIs", "googleplay",
            dex = listOf("com/google/android/gms/common/"), modules = listOf("play-services-basement", "play-services-base")),
        Tech("maps", "Google Maps", Google, "Embedded maps", "googlemaps",
            dex = listOf("com/google/android/gms/maps/"), modules = listOf("play-services-maps")),
        Tech("billing", "Play Billing", Google, "In-app purchases", "googleplay",
            dex = listOf("com/android/billingclient/"), modules = listOf("billing")),
        Tech("playcore", "Play Core", Google, "In-app updates and reviews", "googleplay", dex = listOf("com/google/android/play/core/")),
        Tech("mlkit", "ML Kit", Google, "On-device machine learning", "google",
            dex = listOf("com/google/mlkit/"), so = listOf("mlkit_google_ocr_pipeline", "barhopper_v3")),
        Tech("tflite", "TensorFlow Lite", Google, "On-device model runtime", "tensorflow",
            dex = listOf("org/tensorflow/lite/"), so = listOf("tensorflowlite*")),

        // Analytics
        Tech("fanalytics", "Google Analytics", Analytics, "Usage analytics through Firebase", "googleanalytics",
            dex = listOf("com/google/firebase/analytics/", "com/google/android/gms/measurement/"),
            modules = listOf("firebase-analytics", "play-services-measurement")),
        Tech("crashlytics", "Crashlytics", Analytics, "Crash reporting by Firebase", "firebase",
            dex = listOf("com/google/firebase/crashlytics/"), so = listOf("crashlytics*"), modules = listOf("firebase-crashlytics")),
        Tech("sentry", "Sentry", Analytics, "Errors and performance", "sentry", dex = listOf("io/sentry/"), so = listOf("sentry*")),
        Tech("bugsnag", "BugSnag", Analytics, "Error monitoring", "bugsnag", dex = listOf("com/bugsnag/android/"), so = listOf("bugsnag-ndk")),
        Tech("newrelic", "New Relic", Analytics, "Mobile monitoring", "newrelic", dex = listOf("com/newrelic/agent/")),
        Tech("datadog", "Datadog", Analytics, "Observability", "datadog", dex = listOf("com/datadog/android/")),
        Tech("mixpanel", "Mixpanel", Analytics, "Product analytics", "mixpanel", dex = listOf("com/mixpanel/android/")),
        Tech("amplitude", "Amplitude", Analytics, "Product analytics", dex = listOf("com/amplitude/")),
        Tech("segment", "Segment", Analytics, "Customer data pipeline", dex = listOf("com/segment/analytics/")),
        Tech("leakcanary", "LeakCanary", Analytics, "Memory leak detection", "square", dex = listOf("leakcanary/")),

        // Ads
        Tech("admob", "AdMob", Ads, "Google mobile ads", "googleadmob",
            dex = listOf("com/google/android/gms/ads/internal/", "com/google/android/gms/ads/MobileAds"),
            modules = listOf("play-services-ads", "play-services-ads-lite")),
        Tech("metaads", "Meta Audience Network", Ads, "Ads from Meta", "meta", dex = listOf("com/facebook/ads/")),
        Tech("applovin", "AppLovin", Ads, "Ad mediation", dex = listOf("com/applovin/")),
        Tech("unityads", "Unity Ads", Ads, "Ads for games", "unity", dex = listOf("com/unity3d/ads/", "com/unity3d/services/")),
        Tech("ironsource", "ironSource", Ads, "Ad mediation", dex = listOf("com/ironsource/")),
        Tech("vungle", "Liftoff", Ads, "Video ads, formerly Vungle", dex = listOf("com/vungle/")),
        Tech("pangle", "Pangle", Ads, "Ads from TikTok", "tiktok", dex = listOf("com/bytedance/sdk/openadsdk/")),
        Tech("inmobi", "InMobi", Ads, "Mobile ad exchange", dex = listOf("com/inmobi/")),
        Tech("appsflyer", "AppsFlyer", Ads, "Install attribution", dex = listOf("com/appsflyer/")),
        Tech("adjust", "Adjust", Ads, "Install attribution", dex = listOf("com/adjust/sdk/")),
        Tech("branch", "Branch", Ads, "Deep links and attribution", dex = listOf("io/branch/referral/")),

        // Services
        Tech("facebook", "Facebook SDK", Services, "Login, sharing and app events", "meta",
            dex = listOf("com/facebook/login/", "com/facebook/appevents/")),
        Tech("stripe", "Stripe", Services, "Card payments", "stripe", dex = listOf("com/stripe/android/")),
        Tech("paypal", "PayPal", Services, "Checkout", "paypal", dex = listOf("com/paypal/")),
        Tech("braintree", "Braintree", Services, "Payments by PayPal", "braintree", dex = listOf("com/braintreepayments/")),
        Tech("razorpay", "Razorpay", Services, "Payments", dex = listOf("com/razorpay/")),
        Tech("revenuecat", "RevenueCat", Services, "Subscriptions", "revenuecat", dex = listOf("com/revenuecat/purchases/")),
        Tech("onesignal", "OneSignal", Services, "Push and messaging", dex = listOf("com/onesignal/")),
        Tech("intercom", "Intercom", Services, "Customer messaging", "intercom", dex = listOf("io/intercom/android/")),
        Tech("zendesk", "Zendesk", Services, "Customer support", "zendesk", dex = listOf("zendesk/")),
        Tech("supabase", "Supabase", Services, "Open source backend", "supabase", dex = listOf("io/github/jan/supabase/")),
        Tech("mapbox", "Mapbox", Services, "Custom maps", "mapbox", dex = listOf("com/mapbox/"), so = listOf("mapbox*")),
        Tech("hms", "Huawei Mobile Services", Services, "Huawei device APIs", "huawei", dex = listOf("com/huawei/hms/")),
        Tech("expo", "Expo", Services, "React Native tooling and modules", "expo",
            dex = listOf("expo/modules/"), so = listOf("expo-modules-core")),

        // Utilities
        Tech("dagger", "Dagger", Utility, "Compile-time dependency injection", "google", dex = listOf("dagger/internal/")),
        Tech("koin", "Koin", Utility, "Kotlin dependency injection", dex = listOf("org/koin/")),
        Tech("okio", "Okio", Utility, "Buffers and file access", "square", dex = listOf("okio/")),
        Tech("eventbus", "EventBus", Utility, "Publish and subscribe", dex = listOf("org/greenrobot/eventbus/")),
        Tech("butterknife", "Butter Knife", Utility, "View binding by annotation", dex = listOf("butterknife/")),
        Tech("timber", "Timber", Utility, "Small logging API", dex = listOf("timber/log/")),
        Tech("guava", "Guava", Utility, "Google core libraries for Java", "google", dex = listOf("com/google/common/collect/")),
        Tech("jodatime", "Joda-Time", Utility, "Date and time", dex = listOf("org/joda/time/")),
        Tech("zxing", "ZXing", Utility, "Barcode scanning", dex = listOf("com/google/zxing/")),
        Tech("jna", "JNA", Utility, "Native calls from Java", dex = listOf("com/sun/jna/"), so = listOf("jnidispatch")),
        Tech("cxx", "C++ runtime", Utility, "Bundled LLVM standard library", so = listOf("c++_shared")),
    )

    private val byId = all.associateBy { it.id }

    operator fun get(id: String): Tech? = byId[id]

    /** Index doubles as framework priority. */
    val frameworks: List<Tech> = all.filter { it.category == Framework }

    /** Frameworks that render native Android UI, as opposed to bringing their own runtime. */
    fun isNative(framework: String) = framework == COMPOSE || framework == VIEWS
}
