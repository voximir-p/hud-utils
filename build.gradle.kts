plugins {
    id("net.fabricmc.fabric-loom")
    id("me.fallenbreath.yamlang") version "1.5.0"
    // `maven-publish`
}

fun getProperty(name: String) = providers.gradleProperty(name).get()

val minecraftVersion = getProperty("minecraft.version")
val loaderVersion = getProperty("loader.version")
val javaVersion = getProperty("java.version").toInt()

val modVersion = getProperty("mod.version")
val modGroup = getProperty("mod.group")
val modId = getProperty("mod.id")

val fabricApiVersion = getProperty("fabric-api.version")
val modmenuVersion = getProperty("modmenu.version")
val yaclVersion = getProperty("yacl.version")

version = modVersion
group = modGroup

repositories {
    maven("https://maven.terraformersmc.com/releases")
    exclusiveContent {
        forRepository { maven("https://api.modrinth.com/maven") }
        filter { includeGroup("maven.modrinth") }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")

    implementation("net.fabricmc:fabric-loader:$loaderVersion")
    implementation("net.fabricmc.fabric-api:fabric-api:$fabricApiVersion")

    implementation("com.terraformersmc:modmenu:$modmenuVersion")
    implementation("maven.modrinth:yacl:$yaclVersion")
}

tasks.named<Copy>("processResources") {
    val stringProperties = providers.gradlePropertiesPrefixedBy("").get()
        .filterKeys { !it.startsWith("org.gradle.") }

    // Groovy template expansion treats dots as property traversal and hyphens
    // as subtraction, so expose underscore aliases for both.
    val templateProperties = buildMap {
        putAll(stringProperties)
        stringProperties.forEach { (key, value) ->
            val alias = key.replace('.', '_').replace('-', '_')
            if (alias != key) put(alias, value)
        }
        put("version", modVersion)
    }

    inputs.properties(templateProperties)

    filesMatching(listOf("*.mixins.json", "*.mod.json")) {
        expand(templateProperties)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(javaVersion)
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(javaVersion))
    }

    // Loom will automatically attach sourcesJar to a RemapSourcesJar task and to the "build" task
    // if it is present.
    // If you remove this line, sources will not be generated.
    // withSourcesJar()

    sourceCompatibility = JavaVersion.toVersion(javaVersion)
    targetCompatibility = JavaVersion.toVersion(javaVersion)
}

yamlang {
    targetSourceSets = listOf(sourceSets.main.get())
    inputDir = "assets/$modId/lang"
}

/*
// configure the maven publication
publishing {
    publications {
        register<MavenPublication>("mavenJava") {
            from(components["java"])
        }
    }

    // See https://docs.gradle.org/current/userguide/publishing_maven.html for information on how to set up publishing.
    repositories {
        // Add repositories to publish to here.
        // Notice: This block does NOT have the same function as the block in the top level.
        // The repositories here will be used for publishing your artifact, not for
        // retrieving dependencies.
    }
}
*/
