# modules
modules is a simple api for fabric 1.21.1 which serves to attach abilities to the player

# installation

`build.gradle`
```gradle
repositories {
	maven {
		name = "Mountain Maven"
		url = uri("https://maven.eeverest.dev")
	}
}

dependencies {
	modImplementation "com.everest.modules:modules:${project.modules_version}"
}
```

`gradle.properties`
```gradle
modules_version=<version number>
```
