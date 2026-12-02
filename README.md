# LeafFix

A lightweight leaf-face culling mod for Minecraft 1.12.2.

## Target

- Minecraft 1.12.2
- Forge 14.23.5.2860
- Java 8
- Mixin Booter 12.4 or newer

## What it does

LeafFix skips the shared face between two adjacent blocks when both blocks identify themselves as leaves through Forge's `Block.isLeaves(IBlockState, IBlockAccess, BlockPos)` API.

It uses Mixin Booter's `MixinConfigs` manifest registration and has two renderer hooks:

- Vanilla `BlockModelRenderer`: redirects the side-visibility check in smooth and flat rendering.
- Forge `ForgeBlockModelRenderer`: redirects the side-visibility check in Forge's alternate lighting pipeline.

The original `IBlockState.shouldSideBeRendered` result is checked first. LeafFix only adds culling after the block's normal visibility rules allow the face, preserving normal block visibility, models, textures, tinting, and lighting.

## Build

Use JDK 8 and Gradle 7.5.1:

```sh
gradle build
```

The distributable jar is created in `build/libs/`.

## Current scope

This pass implements adjacent-leaf face culling. It does not yet remove a leaf block that is completely enclosed on all six sides.

Modded leaf support depends on the modded block correctly implementing Forge's `isLeaves` API. RLFoliage still needs an in-game compatibility check.

## Performance baseline

The current forest test averages approximately **36 FPS** before LeafFix. Compare the same location, view direction, render distance, graphics settings, and mod list after the implementation is verified. No performance gain has been claimed yet.

## Testing status

Mixin implementation committed; CI and in-game behavior still need verification.
