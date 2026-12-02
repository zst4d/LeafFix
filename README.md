# LeafFix

A lightweight leaf-face culling mod for Minecraft 1.12.2.

## Target

- Minecraft 1.12.2
- Forge 14.23.5.2860
- Java 8

LeafFix aims to skip faces hidden inside adjacent leaf blocks, including modded leaves that correctly identify themselves through Forge's leaf API. It should preserve vanilla leaf textures, tinting, and block behavior.

## Build

Use JDK 8 and Gradle 4.10.3:

```sh
gradle setupDecompWorkspace
gradle build
```

The distributable jar is created in `build/libs/`.

## Status

Project scaffold only. The culling hook and compatibility tests are not implemented yet.
