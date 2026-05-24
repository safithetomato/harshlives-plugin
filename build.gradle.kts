plugins {
    id("org.jetbrains.kotlin.jvm") version "2.3.+"
    id("com.gradleup.shadow") version "8.3.+"
    id("xyz.jpenilla.run-paper") version "3.0.+"
}

group = "com.safi"
version = "2.4-season2-test"

repositories {
    mavenCentral()

    maven {
        name = "UCE"
        url = uri("https://repo.papermc.io/repository/maven-public/")
    }
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.1.1.build.+")
    implementation("com.google.code.gson:gson:2.13.2")
    implementation("org.jetbrains.kotlin:kotlin-stdlib:1.9.23")
    implementation("dev.jorel:commandapi-paper-shade:11.2.0")
    implementation("net.megavex:scoreboard-library-api:2.7.4")
    runtimeOnly("net.megavex:scoreboard-library-implementation:2.7.4")

}

val targetJavaVersion = 25

kotlin {
    jvmToolchain(targetJavaVersion)
}

tasks {
    runServer {
        minecraftVersion("26.1.1")
    }

    build {
        dependsOn(shadowJar)
    }

    processResources {
        val props = mapOf("version" to version)
        inputs.properties(props)
        filteringCharset = "UTF-8"
        filesMatching("plugin.yml") {
            expand(props)
        }
    }
}