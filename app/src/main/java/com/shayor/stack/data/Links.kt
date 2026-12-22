package com.shayor.stack.data

/** Where a package lives on the web and how a project would ask for it. */
data class PackageLink(val url: String?, val snippet: String) {
    /** The address without its scheme, short enough to read at a glance. */
    val address get() = url?.substringAfter("://")?.removePrefix("www.")
}

/** Libraries that ship with the Flutter SDK and have no page on pub.dev. */
private val FLUTTER_SDK = setOf(
    "flutter", "flutter_test", "flutter_driver", "flutter_localizations", "flutter_web_plugins", "integration_test", "sky_engine",
)

fun linkTo(kind: PackageKind, item: Package): PackageLink {
    val name = item.name
    val version = item.version
    return when (kind) {
        PackageKind.Dart -> PackageLink("https://pub.dev/packages/$name".takeIf { name !in FLUTTER_SDK }, if (version == null) name else "$name: $version")
        PackageKind.Npm, PackageKind.Cordova, PackageKind.Capacitor ->
            PackageLink("https://www.npmjs.com/package/$name", if (version == null) name else "$name@$version")
        PackageKind.NuGet -> PackageLink(
            // An assembly is not always named after its package, so only a versioned one is trusted to have its own page.
            if (version == null) "https://www.nuget.org/packages?q=$name" else "https://www.nuget.org/packages/$name",
            if (version == null) name else "<PackageReference Include=\"$name\" Version=\"$version\" />",
        )
        PackageKind.Unity -> PackageLink(null, name)
        PackageKind.Maven -> {
            val group = name.substringBefore(':', "")
            val google = group.startsWith("androidx.") || group.startsWith("com.google.android.") || group == "com.google.firebase"
            PackageLink(
                when {
                    google -> "https://maven.google.com/web/index.html#" + listOfNotNull(name, version).joinToString(":")
                    group.isEmpty() -> "https://central.sonatype.com/search?q=$name"
                    else -> "https://central.sonatype.com/artifact/${name.replace(':', '/')}"
                },
                listOfNotNull(name, version).joinToString(":"),
            )
        }
    }
}

private val COORDINATE = Regex("([A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)+)_(.+)")

/** Turns the name of a version marker into Maven coordinates where the group is known. */
internal fun coordinates(module: String): String {
    COORDINATE.matchEntire(module)?.let { return "${it.groupValues[1]}:${it.groupValues[2]}" }
    return when {
        module.startsWith("kotlinx_") -> "org.jetbrains.kotlinx:${module.replace('_', '-')}"
        module.startsWith("firebase-") -> "com.google.firebase:$module"
        module.startsWith("play-services-") -> "com.google.android.gms:$module"
        module.startsWith("transport-") -> "com.google.android.datatransport:$module"
        else -> module
    }
}
