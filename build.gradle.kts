allprojects {
    group = "io.github.nilsson03"
    version = "0.1.0-SNAPSHOT"

    repositories {
        mavenCentral()
    }
}

subprojects {
    pluginManager.withPlugin("java") {
        val lombok = "org.projectlombok:lombok:1.18.48"

        dependencies {
            add("compileOnly", lombok)
            add("annotationProcessor", lombok)
            add("testCompileOnly", lombok)
            add("testAnnotationProcessor", lombok)
        }
    }
}
