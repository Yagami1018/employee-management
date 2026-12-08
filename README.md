# Worker-Management
Cuba, UHO Oscar Lucero Moya, Software Engineering, Programming II final project: A desktop app that manages workers for a state enterprise.

## Build instructions

### First create the runtime image for your SO (Windows or Linux currently supported)

```
mvn clean package javafx:jlink
```

### Put javafx jmods into target/modules

```
mvn dependency:copy-dependencies -DoutputDirectory=target/modules
```

### Copy the .jar containing the app and resources to modules, this directory has to contain the javafx jmods and the application jar

```
cp target/employee-management-1.0.jar target/modules
```

### Then execute the jpackage tool installed with the JDK to create an installer or an App-Image (Executable without installer)

### Installers
#### On Windows

```
jpackage --name "Worker Manager" --dest target/dist --type msi --app-version 1.0 --runtime-image target/worker-manager --vendor XNAK3 --module-path target/classes --module cu.uho.workers/cu.uho.workers.App --icon packaging/worker.ico --win-menu --win-shortcut --win-dir-chooser
```

#### On Linux

```
jpackage --name "Worker Manager" --dest target/dist --type deb --app-version 1.0 --runtime-image target/worker-manager --vendor XNAK3 --module-path target/classes --module cu.uho.workers/cu.uho.workers.App --icon packaging/worker-512.png --linux-shortcut --linux-package-name worker-manager --linux-app-category Utility
```

### Executables only

#### On Windows 

```
jpackage --name "Worker Manager" --dest target/dist --type app-image --app-version 1.0 --runtime-image target/worker-manager --vendor XNAK3 --module-path target/classes --module cu.uho.workers/cu.uho.workers.App --icon packaging/worker.ico
```

#### On Linux

```
jpackage --name "Worker Manager" --dest target/dist --type app-image --app-version 1.0 --runtime-image target/worker-manager --vendor XNAK3 --module-path target/classes --module cu.uho.workers/cu.uho.workers.App --icon packaging/worker-512.png 
```