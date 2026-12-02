# LeafFix

A lightweight leaf-face culling mod for Minecraft 1.12.2.

## Target

- Minecraft 1.12.2
- Forge 14.23.5.2860
- Java 8

## What it does

LeafFix skips the shared face between two adjacent blocks when both blocks identify themselves as leaves through Forge's `Block.isLeaves(IBlockState, IBlockAccess, BlockPos)` API.

The first implementation hooks both render paths used by Forge 1.12.2:

- Vanilla `BlockModelRenderer`
- Forge's `ForgeBlockModelRenderer` lighting pipeline

The original `IBlockState.shouldSideBeRendered` result is checked first. LeafFix only adds culling after the block's normal visibility rules allow the face, so it does not replace block models, textures, tinting, or lighting.

## Build

Use JDK 8 and Gradle 4.10.3:

```sh
gradle setupDecompWorkspace
gradle build
```

The distributable jar is created in `build/libs/`.

## Current scope

This pass implements adjacent-leaf face culling. It does not yet remove a leaf block that is completely enclosed on all six sides.

Modded leaf support depends on the modded block correctly implementing Forge's `isLeaves` API. RLFoliage still needs an in-game compatibility check.

## Testing status

Source implementation committed. A successful CI build and in-game verification have not yet been confirmed.
