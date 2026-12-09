# Worker-Manager
Cuba, UHO Oscar Lucero Moya, Software Engineering, Programming II final project: A desktop app that manages workers for a state enterprise.

## Requirements

- JDK 25 (it includes `jpackage`) and Maven.
- `jpackage` only builds for the operating system where it runs build on Windows for Windows and on Linux for Linux. Do not copy the `target` folder from one OS to the other.
- Windows installers (`msi`): [WiX Toolset 3.x](https://github.com/wixtoolset/wix3/releases) installed on the build machine. Not needed for the app-image.
- Linux installers (`deb`): `fakeroot` and `dpkg-deb` (on Debian/Ubuntu: `sudo apt install fakeroot`). Not needed for the app-image.

## Run from source

```
mvn javafx:run
```

## Build instructions

### 1. Build the app and collect its modules

```
mvn clean package
```

This compiles the app and leaves its JAR, together with the JavaFX modules for your OS, in `target/modules`. Run this step again every time the code changes. Do not copy `target/modules` between operative systems: the JavaFX JARs are specific to the system that built them.

### 2. Package with `jpackage`

The options shared by all the commands are in `packaging/common.txt`. `jpackage` builds the runtime image by itself (it runs `jlink` with the modules in `target/modules`). The result is created in `target/dist`.

#### Installers
On Windows (`msi`):

```
jpackage @packaging/common.txt --type msi --icon packaging/worker.ico --win-menu --win-shortcut --win-dir-chooser --win-upgrade-uuid b411b4ab-d298-49c3-b2e7-469fa0c5a44d
```

On Linux (`deb`):

```
jpackage @packaging/common.txt --type deb --icon packaging/worker-512.png --linux-shortcut --linux-package-name worker-manager --linux-app-category Utility
```

#### Executables only (no installer, no admin rights)

On Windows:

```
jpackage @packaging/common.txt --type app-image --icon packaging/worker.ico
```

On Linux:

```
jpackage @packaging/common.txt --type app-image --icon packaging/worker-512.png
```

### 3. Run the result
- Windows installer: double click the `.msi`. App-image: `target\dist\Worker Manager\Worker Manager.exe`
- Linux installer: `sudo apt install ./target/dist/*.deb`. App-image: `"target/dist/Worker Manager/bin/Worker Manager"`

## Notes

- The installers and executables are not signed. On Windows, SmartScreen may warn about an unknown publisher: choose "More info" and then "Run anyway".
- The app creates a hidden file `.workers-favorites.txt` in the user's home folder with the favorite folders of the file dialog.