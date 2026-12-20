plugins { java }
group = "net.hooncraft"
version = "2.0.1-26.4.1-alpha1"
repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://jitpack.io") { content { includeGroup("com.github.MilkBowl") } }
}
dependencies {
    compileOnly("io.papermc.paper:paper-api:26.4.1.build.79-alpha")
    compileOnly("com.github.MilkBowl:VaultAPI:1.7") {
        // VaultAPI 1.7 pulls legacy Bukkit; Paper already provides the Bukkit API.
        exclude(group = "org.bukkit", module = "bukkit")
    }
}
java { toolchain.languageVersion.set(JavaLanguageVersion.of(25)) }
tasks.withType<JavaCompile>().configureEach { options.encoding = "UTF-8" }
tasks.processResources {
    inputs.property("version", project.version)
    filesMatching("plugin.yml") { expand("version" to project.version) }
}
