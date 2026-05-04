plugins {
    java
    checkstyle
    id("com.github.spotbugs") version "4.8.1" apply false
}

allprojects {
    group = "com.zq.baoxiao"
    version = "1.0.0-SNAPSHOT"
    
    repositories {
        mavenCentral()
    }
}

subprojects {
    apply(plugin = "java")
    apply(plugin = "checkstyle")
    apply(plugin = "com.github.spotbugs")
    
    java {
        toolchain {
            languageVersion.set(JavaLanguageVersion.of(17))
        }
    }
    
    configurations {
        compileOnly {
            extendsFrom(configurations.annotationProcessor.get())
        }
    }
    
    dependencies {
        implementation(libs.lombok)
        annotationProcessor(libs.lombok)
        
        testImplementation(libs.junitJupiterApi)
        testRuntimeOnly(libs.junitJupiterEngine)
        testImplementation(libs.mockitoCore)
        testImplementation(libs.mockitoJunitJupiter)
    }
    
    tasks.withType<Test> {
        useJUnitPlatform()
        testLogging {
            events("PASSED", "FAILED", "SKIPPED")
        }
    }
    
    checkstyle {
        toolVersion = "10.12.5"
        configFile = file("${"$"}{rootProject.projectDir}/config/checkstyle/checkstyle.xml")
        isIgnoreFailures = false
    }
    
    spotbugs {
        toolVersion.set("4.8.1")
        ignoreFailures.set(false)
        effort.set(com.github.spotbugs.snom.Effort.MAX)
        reportLevel.set(com.github.spotbugs.snom.Confidence.MEDIUM)
    }
    
    tasks.withType<com.github.spotbugs.snom.SpotBugsTask> {
        reports {
            create("html") {
                required.set(true)
            }
        }
    }
}
