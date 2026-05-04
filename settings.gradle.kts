rootProject.name = "zq-baoxiao"

include("common")
include("service")
include("web")

dependencyResolutionManagement {
    versionCatalogs {
        create("libs") {
            version("springBoot", "3.2.0")
            version("springCloud", "2023.0.0")
            version("java", "17")
            version("junit", "5.10.1")
            version("mockito", "5.8.0")
            version("lombok", "1.18.30")
            version("mapstruct", "1.5.5.Final")
            version("flyway", "10.0.0")
            version("postgresql", "42.7.1")
            version("h2", "2.2.224")
            version("jackson", "2.16.0")
            version("validation", "3.0.2")
            version("spotbugs", "4.8.1")
            version("checkstyle", "10.12.5")
            version("poi", "5.2.5")
            
            library("springbootStarterWeb", "org.springframework.boot:spring-boot-starter-web:${"$"}{version.springBoot}")
            library("springbootStarterDataJpa", "org.springframework.boot:spring-boot-starter-data-jpa:${"$"}{version.springBoot}")
            library("springbootStarterValidation", "org.springframework.boot:spring-boot-starter-validation:${"$"}{version.springBoot}")
            library("springbootStarterActuator", "org.springframework.boot:spring-boot-starter-actuator:${"$"}{version.springBoot}")
            library("springbootStarterTest", "org.springframework.boot:spring-boot-starter-test:${"$"}{version.springBoot}")
            
            library("lombok", "org.projectlombok:lombok:${"$"}{version.lombok}")
            library("mapstruct", "org.mapstruct:mapstruct:${"$"}{version.mapstruct}")
            library("mapstructProcessor", "org.mapstruct:mapstruct-processor:${"$"}{version.mapstruct}")
            
            library("postgresql", "org.postgresql:postgresql:${"$"}{version.postgresql}")
            library("h2", "com.h2database:h2:${"$"}{version.h2}")
            library("flyway", "org.flywaydb:flyway-core:${"$"}{version.flyway}")
            
            library("jacksonDatabind", "com.fasterxml.jackson.core:jackson-databind:${"$"}{version.jackson}")
            library("jacksonDatatypeJsr310", "com.fasterxml.jackson.datatype:jackson-datatype-jsr310:${"$"}{version.jackson}")
            
            library("poi", "org.apache.poi:poi:${"$"}{version.poi}")
            library("poiOoxml", "org.apache.poi:poi-ooxml:${"$"}{version.poi}")
            
            library("junitJupiter", "org.junit.jupiter:junit-jupiter:${"$"}{version.junit}")
            library("junitJupiterApi", "org.junit.jupiter:junit-jupiter-api:${"$"}{version.junit}")
            library("junitJupiterEngine", "org.junit.jupiter:junit-jupiter-engine:${"$"}{version.junit}")
            library("mockitoCore", "org.mockito:mockito-core:${"$"}{version.mockito}")
            library("mockitoJunitJupiter", "org.mockito:mockito-junit-jupiter:${"$"}{version.mockito}")
            
            plugin("springboot", "org.springframework.boot:${"$"}{version.springBoot}")
            plugin("spotbugs", "com.github.spotbugs:${"$"}{version.spotbugs}")
        }
    }
}
