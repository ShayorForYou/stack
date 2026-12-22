package com.shayor.stack.data

import java.io.InputStream
import java.util.zip.GZIPInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

/** Package managers whose packages survive inside an APK, and what to tell the reader when versions do not. */
enum class PackageKind(val framework: String, val label: String, val note: String) {
    Dart("flutter", "Dart packages", "Flutter only keeps package versions in debug builds. This is a release build, so names are all it reveals."),
    Npm("reactnative", "npm packages", "Found through native modules and bundled assets. Packages written only in JavaScript usually leave no trace."),
    Cordova("cordova", "Cordova plugins", "This app does not record its plugin versions."),
    Capacitor("capacitor", "Capacitor plugins", "Capacitor lists its plugins without versions."),
    NuGet("maui", ".NET assemblies", "Some assemblies do not carry a usable version."),
    Unity("unity", "Unity assemblies", "Unity lists its assemblies without versions."),
    /** Version markers of Java libraries. They come from the build itself, so no framework owns them. */
    Maven("", "Modules", "These modules do not record their versions."),
}

data class Package(val name: String, val version: String?)

data class PackageSet(val kind: PackageKind, val items: List<Package>) {
    val versioned get() = items.count { it.version != null }
}

/**
 * Reads the packages a cross-platform framework bundled. Only explicit records count: a version is shown when
 * the APK ties it to that package by name, never because a similar number appears somewhere.
 */
internal class PackageReader {
    /** Version of the framework or its runtime, by catalog id. */
    val runtimes = HashMap<String, String>()

    private val found = HashMap<PackageKind, MutableMap<String, String?>>()
    private val dartUris = HashSet<String>()
    private val dartNotices = HashSet<String>()
    private val scanned = HashSet<String>()

    private fun add(kind: PackageKind, name: String, version: String? = null) {
        val names = found.getOrPut(kind) { sortedMapOf(String.CASE_INSENSITIVE_ORDER) }
        if (names[name] == null) names[name] = version
    }

    fun visit(zip: ZipFile, entry: ZipEntry) {
        val path = entry.name
        when {
            path.startsWith("lib/") -> native(zip, entry, path.substringAfterLast('/'))
            path.startsWith("assemblies/") -> assembly(zip, entry)
            path.startsWith("assets/") -> asset(zip, entry, path.removePrefix("assets/"))
        }
    }

    /** npm packages recognised by the Java classes of their native half. */
    fun nativeModules(names: Collection<String>) = names.forEach { add(PackageKind.Npm, it) }

    fun result(framework: String): PackageSet? {
        val kind = PackageKind.entries.find { it.framework == framework } ?: return null
        if (kind == PackageKind.Dart && found[kind].isNullOrEmpty()) {
            // Obfuscated apps lose their package paths; the licence list still names everything they ship.
            dartUris.ifEmpty { dartNotices - ENGINE }.forEach { add(kind, it) }
        }
        return found[kind]?.takeIf { it.isNotEmpty() }?.let { names -> PackageSet(kind, names.map { Package(it.key, it.value) }) }
    }

    private fun native(zip: ZipFile, entry: ZipEntry, file: String) {
        when {
            // Every ABI carries the same Dart code, so one copy is enough.
            file == "libapp.so" && scanned.add(file) -> zip.open(entry) { input ->
                scan(input, listOf("package:")) { _, bytes, at ->
                    token(bytes, at, '/')?.takeIf(::isPubName)?.let(dartUris::add)
                }
            }
            file == "libflutter.so" && scanned.add(file) -> zip.open(entry) { input ->
                scan(input, listOf(" (stable) (", " (beta) (", " (dev) (", " (main) (")) { needle, bytes, at ->
                    var start = at - needle.length
                    val end = start
                    while (start > 0 && end - start < 40 && isVersionChar(bytes[start - 1])) start--
                    String(bytes, start, end - start, Charsets.ISO_8859_1).takeIf(VERSION::matches)
                        ?.let { runtimes.putIfAbsent("flutter", "Dart $it") }
                }
            }
            file.startsWith("libreact_codegen_") ->
                NPM_CODEGEN[file.removePrefix("libreact_codegen_").removeSuffix(".so")]?.let { add(PackageKind.Npm, it) }
            file.startsWith("libassemblies.") && entry.size < MAX_STORE && scanned.add("store") -> store(zip.bytes(entry))
        }
    }

    private fun asset(zip: ZipFile, entry: ZipEntry, path: String) {
        when {
            path.startsWith("flutter_assets/") -> when (path.substringAfter('/')) {
                "kernel_blob.bin" -> zip.open(entry) { input ->
                    // Debug builds keep the source path of every library: .../hosted/pub.dev/dio-5.9.0/lib/dio.dart
                    scan(input, listOf("/hosted/", "/.pub-cache/git/")) { needle, bytes, at ->
                        if (needle == "/hosted/") {
                            val host = token(bytes, at, '/') ?: return@scan
                            val folder = token(bytes, at + host.length + 1, '/')?.replace("%2B", "+") ?: return@scan
                            val name = folder.substringBefore('-')
                            val version = folder.substringAfter('-', "")
                            if (isPubName(name) && VERSION.matches(version)) add(PackageKind.Dart, name, version)
                        } else {
                            val name = token(bytes, at, '/')?.substringBeforeLast('-') ?: return@scan
                            if (isPubName(name)) add(PackageKind.Dart, name)
                        }
                    }
                }
                "NOTICES.Z" -> zip.open(entry) { notices(GZIPInputStream(it)) }
                "NOTICES" -> zip.open(entry, ::notices)
            }
            path == "index.android.bundle" -> zip.open(entry) { input ->
                scan(input, listOf("node_modules/", "[Axios v")) { needle, bytes, at ->
                    if (needle == "node_modules/") {
                        var name = token(bytes, at, '/') ?: return@scan
                        if (name.startsWith("@")) name += "/" + (token(bytes, at + name.length + 1, '/') ?: return@scan)
                        if (NPM_NAME.matches(name)) add(PackageKind.Npm, name)
                    } else token(bytes, at, ']')?.takeIf(VERSION::matches)?.let { add(PackageKind.Npm, "axios", it) }
                }
            }
            path == "app.config" -> SDK.find(zip.text(entry))?.let {
                add(PackageKind.Npm, "expo", null)
                runtimes["reactnative"] = "Expo SDK ${it.groupValues[1]}"
            }
            path.endsWith("www/cordova_plugins.js") -> {
                val text = zip.text(entry)
                CORDOVA_ID.findAll(text).forEach { add(PackageKind.Cordova, it.groupValues[1]) }
                CORDOVA_VERSION.findAll(text.substringAfter("metadata", "")).forEach { add(PackageKind.Cordova, it.groupValues[1], it.groupValues[2]) }
            }
            path.endsWith("www/cordova.js") -> CORDOVA_PLATFORM.find(zip.text(entry))?.let { runtimes["cordova"] = it.groupValues[1] }
            path == "capacitor.plugins.json" ->
                CAPACITOR.findAll(zip.text(entry)).forEach { add(PackageKind.Capacitor, it.groupValues[1]) }
            path == "bin/Data/ScriptingAssemblies.json" ->
                UNITY_DLL.findAll(zip.text(entry)).map { it.groupValues[1] }
                    .filterNot { it.startsWith("UnityEngine") || isRuntime(it) }.forEach { add(PackageKind.Unity, it) }
            path == "bin/Data/data.unity3d" || path == "bin/Data/globalgamemanagers" -> zip.open(entry) { input ->
                UNITY.find(String(input.readUpTo(256), Charsets.ISO_8859_1))?.let { runtimes["unity"] = it.value }
            }
        }
    }

    /** Licences are separated by a rule; each starts with the packages it covers, then a blank line. */
    private fun notices(input: InputStream) {
        var heading = true
        input.bufferedReader().forEachLine { line ->
            when {
                line == RULE -> heading = true
                line.isBlank() -> heading = false
                heading && isPubName(line) -> dartNotices += line
            }
        }
    }

    private fun assembly(zip: ZipFile, entry: ZipEntry) {
        val file = entry.name.substringAfterLast('/')
        when {
            file.endsWith(".dll") && entry.size < MAX_STORE -> assembly(file.dropLast(4)) { zip.bytes(entry) }
            file == "assemblies.manifest" -> zip.text(entry).lineSequence().drop(1).forEach { line ->
                line.trim().split(WHITESPACE).last().removeSuffix(".dll").takeIf { it.isNotEmpty() && !isRuntime(it) }?.let { add(PackageKind.NuGet, it) }
            }
        }
    }

    /** The .NET assembly store, wrapped in an ELF file: header, hash index, descriptors, names, then data. */
    private fun store(file: ByteArray) {
        val base = file.indexOf("XABA".toByteArray(), 0)
        if (base < 0) return
        try {
            if (file.int(base + 4) and 0xFF < 2) return // the first layout keeps names in a separate manifest
            val count = file.int(base + 8)
            val descriptors = base + 20 + file.int(base + 16)
            var at = descriptors + count * 28
            for (i in 0 until count) {
                val length = file.int(at)
                val name = String(file, at + 4, length).substringAfterLast('/')
                at += 4 + length
                if (!name.endsWith(".dll")) continue
                val from = base + file.int(descriptors + i * 28 + 4)
                val size = file.int(descriptors + i * 28 + 8)
                assembly(name.dropLast(4)) { file.copyOfRange(from, from + size) }
            }
        } catch (_: IndexOutOfBoundsException) {
            return // an unfamiliar layout; whatever was read so far is still right
        } catch (_: IllegalArgumentException) {
            return
        }
    }

    private inline fun assembly(name: String, bytes: () -> ByteArray) {
        if (name == "System.Private.CoreLib") {
            productVersion(bytes())?.let { runtimes["maui"] = ".NET ${it.substringBefore('-')}" }
        } else if (!isRuntime(name)) {
            // The build stamps 1.0.0 on anything that sets no version, Java bindings included, so it says nothing.
            val version = productVersion(bytes())?.takeUnless { it == "1.0.0" || it == "1.0" }
            add(PackageKind.NuGet, name, version)
        }
    }

    private fun productVersion(raw: ByteArray): String? {
        val pe = if (raw.size > 12 && String(raw, 0, 4, Charsets.ISO_8859_1) == "XALZ") {
            val size = raw.int(8)
            if (size !in 1..MAX_ASSEMBLY) return null
            Lz4.decode(raw, 12, size) ?: return null
        } else raw
        val key = pe.indexOf(PRODUCT_VERSION, 0)
        if (key < 0) return null
        val text = String(pe, key + PRODUCT_VERSION.size, minOf(160, pe.size - key - PRODUCT_VERSION.size), Charsets.UTF_16LE)
        return text.trimStart('\u0000').substringBefore('\u0000').substringBefore('+').trim().takeIf(VERSION::matches)
    }

    companion object {
        private const val MAX_STORE = 64L * 1024 * 1024
        private const val MAX_ASSEMBLY = 32 * 1024 * 1024
        private val VERSION = Regex("\\d+\\.\\d+(\\.\\d+)*([-+][\\w.+-]+)?")
        private val NPM_NAME = Regex("(@[a-z0-9][\\w.-]*/)?[a-z0-9][\\w.-]*")
        private val SDK = Regex("\"sdkVersion\"\\s*:\\s*\"(\\d+)[\\d.]*\"")
        private val CORDOVA_ID = Regex("\"pluginId\"\\s*:\\s*\"([^\"]+)\"")
        private val CORDOVA_VERSION = Regex("\"([^\"]+)\"\\s*:\\s*\"(\\d[^\"]*)\"")
        private val CORDOVA_PLATFORM = Regex("PLATFORM_VERSION_BUILD_LABEL\\s*=\\s*['\"](\\d[^'\"]*)")
        private val CAPACITOR = Regex("\"pkg\"\\s*:\\s*\"([^\"]+)\"")
        private val UNITY_DLL = Regex("\"([^\"]+)\\.dll\"")
        private val UNITY = Regex("\\d{4}\\.\\d+\\.\\d+[abfp]\\d+")
        private val WHITESPACE = Regex("\\s+")
        private val PRODUCT_VERSION = "ProductVersion".toByteArray(Charsets.UTF_16LE)
        private val RULE = "-".repeat(80)

        /** Third-party code inside the Flutter engine. It shares the licence list but is not a Dart package. */
        private val ENGINE = ("accessibility ai angle benchmark boringssl brotli ceval cpu_features dart dawn devtools etc1 etc_decoder " +
            "expat ffx_spd fiat flatbuffers freetype2 fuchsia_sdk glfw glslang harfbuzz icu include inja io json khronos libcxx " +
            "libcxxabi libjxl libpng libtess2 libwebp llvm_libc node_preamble perfetto process_runner rapidjson re2 shaderc skia " +
            "spring_animation sqlite swiftshader test_shaders tonic volk vulkan vulkan_memory_allocator web_locale_keymap " +
            "web_test_fonts wuffs wycheproof_testvectors xxhash yapf yapf_diff zlib").split(' ').toSet()

        /** Java packages of common React Native libraries, by npm name. */
        val NPM_CLASSES: Map<String, List<String>> = mapOf(
            "react-native-reanimated" to listOf("com/swmansion/reanimated/"),
            "react-native-worklets" to listOf("com/swmansion/worklets/"),
            "react-native-screens" to listOf("com/swmansion/rnscreens/"),
            "react-native-gesture-handler" to listOf("com/swmansion/gesturehandler/"),
            "react-native-svg" to listOf("com/horcrux/svg/"),
            "react-native-safe-area-context" to listOf("com/th3rdwave/safeareacontext/"),
            "react-native-webview" to listOf("com/reactnativecommunity/webview/"),
            "@react-native-async-storage/async-storage" to listOf("com/reactnativecommunity/asyncstorage/"),
            "@react-native-community/netinfo" to listOf("com/reactnativecommunity/netinfo/"),
            "@react-native-community/datetimepicker" to listOf("com/reactcommunity/rndatetimepicker/"),
            "@react-native-community/slider" to listOf("com/reactnativecommunity/slider/"),
            "@react-native-clipboard/clipboard" to listOf("com/reactnativecommunity/clipboard/"),
            "@react-native-masked-view/masked-view" to listOf("org/reactnative/maskedview/"),
            "@react-native-picker/picker" to listOf("com/reactnativecommunity/picker/"),
            "react-native-pager-view" to listOf("com/reactnativepagerview/"),
            "react-native-device-info" to listOf("com/learnium/RNDeviceInfo/"),
            "react-native-fast-image" to listOf("com/dylanvann/fastimage/"),
            "react-native-linear-gradient" to listOf("com/BV/LinearGradient/"),
            "react-native-video" to listOf("com/brentvatne/"),
            "react-native-maps" to listOf("com/rnmaps/maps/", "com/airbnb/android/react/maps/"),
            "react-native-permissions" to listOf("com/zoontek/rnpermissions/"),
            "react-native-localize" to listOf("com/zoontek/rnlocalize/"),
            "react-native-bootsplash" to listOf("com/zoontek/rnbootsplash/"),
            "react-native-vision-camera" to listOf("com/mrousavy/camera/"),
            "react-native-mmkv" to listOf("com/mrousavy/mmkv/", "com/reactnativemmkv/", "com/margelo/nitro/mmkv/"),
            "react-native-nitro-modules" to listOf("com/margelo/nitro/core/"),
            "react-native-keychain" to listOf("com/oblador/keychain/"),
            "react-native-vector-icons" to listOf("com/oblador/vectoricons/"),
            "react-native-share" to listOf("cl/json/"),
            "react-native-fs" to listOf("com/rnfs/"),
            "react-native-config" to listOf("com/lugg/RNCConfig/", "com/lugg/ReactNativeConfig/"),
            "react-native-image-picker" to listOf("com/imagepicker/"),
            "react-native-splash-screen" to listOf("org/devio/rn/splashscreen/"),
            "react-native-code-push" to listOf("com/microsoft/codepush/react/"),
            "react-native-keyboard-controller" to listOf("com/reactnativekeyboardcontroller/"),
            "react-native-webrtc" to listOf("com/oney/WebRTCModule/"),
            "react-native-sound" to listOf("com/zmxv/RNSound/"),
            "react-native-haptic-feedback" to listOf("com/mkuczera/"),
            "react-native-iap" to listOf("com/dooboolab/rniap/"),
            "react-native-purchases" to listOf("com/revenuecat/purchases/react/"),
            "@shopify/flash-list" to listOf("com/shopify/reactnative/flash_list/"),
            "@shopify/react-native-skia" to listOf("com/shopify/reactnative/skia/"),
            "@react-native-firebase/app" to listOf("io/invertase/firebase/app/"),
            "@react-native-firebase/messaging" to listOf("io/invertase/firebase/messaging/"),
            "@react-native-google-signin/google-signin" to listOf("com/reactnativegooglesignin/"),
            "@notifee/react-native" to listOf("io/invertase/notifee/"),
            "@sentry/react-native" to listOf("io/sentry/react/"),
            "lottie-react-native" to listOf("com/airbnb/android/react/lottie/"),
            "expo-modules-core" to listOf("expo/modules/kotlin/"),
            "expo-image" to listOf("expo/modules/image/"),
            "expo-image-picker" to listOf("expo/modules/imagepicker/"),
            "expo-secure-store" to listOf("expo/modules/securestore/"),
            "expo-file-system" to listOf("expo/modules/filesystem/"),
            "expo-font" to listOf("expo/modules/font/"),
            "expo-constants" to listOf("expo/modules/constants/"),
            "expo-asset" to listOf("expo/modules/asset/"),
            "expo-camera" to listOf("expo/modules/camera/"),
            "expo-notifications" to listOf("expo/modules/notifications/"),
            "expo-splash-screen" to listOf("expo/modules/splashscreen/"),
            "expo-updates" to listOf("expo/modules/updates/"),
            "expo-localization" to listOf("expo/modules/localization/"),
            "expo-location" to listOf("expo/modules/location/"),
            "expo-haptics" to listOf("expo/modules/haptics/"),
            "expo-linking" to listOf("expo/modules/linking/"),
            "expo-web-browser" to listOf("expo/modules/webbrowser/"),
            "expo-clipboard" to listOf("expo/modules/clipboard/"),
            "expo-sqlite" to listOf("expo/modules/sqlite/"),
        )

        private val NPM_CODEGEN = mapOf(
            "rnscreens" to "react-native-screens",
            "rnsvg" to "react-native-svg",
            "safeareacontext" to "react-native-safe-area-context",
            "rngesturehandler_codegen" to "react-native-gesture-handler",
            "rnreanimated" to "react-native-reanimated",
            "rnworklets" to "react-native-worklets",
            "RNCWebViewSpec" to "react-native-webview",
            "rnasyncstorage" to "@react-native-async-storage/async-storage",
        )

        private fun isPubName(s: String) = s.isNotEmpty() && s.length < 64 && !s[0].isDigit() && s.all { it in 'a'..'z' || it in '0'..'9' || it == '_' }

        private fun isRuntime(name: String) = name == "mscorlib" || name == "netstandard" || name == "System" || name == "WindowsBase" ||
            name == "Java.Interop" || name.startsWith("System.") || name.startsWith("Mono.") || name.startsWith("Microsoft.Win32.") ||
            name == "Microsoft.CSharp" || name.startsWith("Microsoft.VisualBasic") || name.startsWith("_Microsoft.Android")

        private fun isVersionChar(b: Byte) = b.toInt().toChar().let { it.isLetterOrDigit() || it == '.' || it == '-' || it == '+' }
    }
}

/** Allocates the known size once. Growing a buffer needs up to three times as much, which fails on large files. */
internal fun ZipFile.bytes(entry: ZipEntry): ByteArray = getInputStream(entry).use { it.readUpTo(entry.size.toInt()) }
private fun ZipFile.text(entry: ZipEntry) = if (entry.size > 1 shl 20) "" else bytes(entry).decodeToString()
private inline fun ZipFile.open(entry: ZipEntry, block: (InputStream) -> Unit) = getInputStream(entry).use(block)

private fun InputStream.readUpTo(limit: Int): ByteArray {
    val out = ByteArray(limit)
    var size = 0
    while (size < limit) {
        val n = read(out, size, limit - size)
        if (n < 0) break
        size += n
    }
    return if (size == limit) out else out.copyOf(size)
}

/** Printable ASCII from [at] up to [end]; null when it runs past the data or hits anything else first. */
private fun token(bytes: ByteArray, at: Int, end: Char): String? {
    var i = at
    while (i < bytes.size && i - at < 128) {
        val c = bytes[i].toInt()
        if (c == end.code) return if (i == at) null else String(bytes, at, i - at, Charsets.ISO_8859_1)
        if (c <= 32 || c > 126) return null
        i++
    }
    return null
}

/**
 * Streams [input] and reports where each needle ends. Files here reach 100 MB, so only a small window is held;
 * windows overlap, which means a match near an edge may be reported twice but is never missed.
 */
internal fun scan(input: InputStream, needles: List<String>, window: Int = 1 shl 18, hit: (needle: String, bytes: ByteArray, at: Int) -> Unit) {
    val patterns = needles.map { it to it.toByteArray(Charsets.ISO_8859_1) }
    val first = BooleanArray(256).also { flags -> patterns.forEach { flags[it.second[0].toInt() and 0xFF] = true } }
    val buffer = ByteArray(window + OVERLAP)
    var kept = 0
    while (true) {
        var size = kept
        while (size < buffer.size) {
            val n = input.read(buffer, size, buffer.size - size)
            if (n < 0) break
            size += n
        }
        if (size < buffer.size) buffer.fill(0, size) // clear the previous window's leftovers
        for (i in 0 until size) {
            if (!first[buffer[i].toInt() and 0xFF]) continue
            for ((needle, pattern) in patterns) if (buffer.startsWith(pattern, i, size)) hit(needle, buffer, i + pattern.size)
        }
        if (size < buffer.size) return
        buffer.copyInto(buffer, 0, size - OVERLAP, size)
        kept = OVERLAP
    }
}

private const val OVERLAP = 512

private fun ByteArray.startsWith(pattern: ByteArray, at: Int, size: Int): Boolean {
    if (at + pattern.size > size) return false
    for (i in pattern.indices) if (this[at + i] != pattern[i]) return false
    return true
}

private fun ByteArray.indexOf(pattern: ByteArray, from: Int): Int {
    for (i in from..size - pattern.size) if (this[i] == pattern[0] && startsWith(pattern, i, size)) return i
    return -1
}

/** Decoder for a single LZ4 block, the format .NET for Android compresses assemblies with. */
internal object Lz4 {
    fun decode(source: ByteArray, start: Int, size: Int): ByteArray? {
        val out = ByteArray(size)
        var s = start
        var o = 0
        try {
            while (s < source.size) {
                val token = source[s++].toInt() and 0xFF
                var literals = token shr 4
                if (literals == 15) do { val more = source[s++].toInt() and 0xFF; literals += more } while (more == 255)
                source.copyInto(out, o, s, s + literals)
                s += literals
                o += literals
                if (s >= source.size) break
                val back = (source[s].toInt() and 0xFF) or ((source[s + 1].toInt() and 0xFF) shl 8)
                s += 2
                var length = (token and 15) + 4
                if (length == 19) do { val more = source[s++].toInt() and 0xFF; length += more } while (more == 255)
                if (back == 0) return null
                repeat(length) { out[o] = out[o - back]; o++ } // copies may overlap themselves on purpose
            }
        } catch (_: IndexOutOfBoundsException) {
            return null
        }
        return if (o == size) out else null
    }
}
