This file provides guidance to AI coding agents (Claude Code, Codex, Devin,
Deepseek Harness, e.t.c.) when working with code in this repository.

## Project Overview

GregTech Lite Core is a Minecraft 1.12.2 mod for the same name modpack GregTech Lite.
It is written in Kotlin (Kotlin 2.1.0), which is provided by the Forgelin Continuous
mod (a library that uses a shadow jar to provide Kotlin support for Minecraft 1.12.2).

### Build & Development

We use Kotlin DSL Gradle as buildscripts.

```shell
./gradlew build          # Full build (compiles, tests, produces JAR)
./gradlew test           # Run JUnit 5 tests
./gradlew runClient      # Launch Minecraft client with the mod
./gradlew runServer      # Launch Minecraft server with the mod
```

Use Retro Futura Gradle (RFG) as the basic processing handler for Minecraft (for MC
source code, use MCP mappings `stable_39`).

The Java Language Level is 21 (and will downgrade to 8 via MorphismMC's Jabel as annotation
processor), and Kotlin JVM Target Level is as same as Java Language Level (both on Azul
platform and force to use 21 for Java Home setting in Gradle).

For Mixins, support SpongePowered Mixins (`org.spongepowered.asm.mixin`) and a library
Mixin Extras (`com.llamalad7.mixinextras`) by MixinBooter mod.

We use [ktlint](https://github.com/ktlint/ktlint) for automatic formatting. This repository
consists of a custom ktlint ruleset by include building.

### External Sources

Browse raw source code instead of guessing APIs:

| Source                       | Path                                                           |
|------------------------------|----------------------------------------------------------------|
| Minecraft Source Code        | `build/rfg/minecraft-src`                                      |
| GregTech (GTCEu) Source Code | `GregTech/`, repo: `https://github.com/GregTechCEu/GregTech`   |
| Modular UI 2 Source Code     | `ModularUI/`, repo: `https://github.com/CleanroomMC/ModularUI` |

MorphismLib sources are not provided in this repository, find and add them yourself if needed.

> Note: `libs/*.jar` are build dependencies only — do not use them as reference source code.

### Lesser-Known Dependencies

Model knowledge about the following dependencies is unreliable — treat their sources (see External
Sources) as the reference instead of guessing their APIs:

- GTCEu (GregTech CE Unofficial): The maintained fork of GTCE / GregTech Community Edition.
- AE2UEL (Applied Energistics 2 Unofficial Extended Life): The 1.12.2 continuation of Applied Energistics 2.
- MUI2 (Modular UI 2): A community MC UI library (by CleanroomMC).
- Morphism Lib: A community MC library (by MorphismMC).

We named UI system in `gregtech.api.gui` with MUI1, it is different with MUI2 and usually deprecated it.
For UI part, should use MUI2 as default (do not use deprecated API and methods).

Forgelin Continuous consists of Kotlin stdlib, Kotlinx Coroutines and Serialization.

## API Usage Guide

First and most important: we use Kotlin language to write everything and only use Java language to
write mixins. And should keep files under the package matching their domain, such as `api`, `common`,
`core`, `client`, `integration`, `loader`, `mixins`.

### Code Conversions

#### Kotlin-first Syntax

Prefer Kotlin syntax over Java syntax in mod code, e.g.
- Java `Stream` -> Kotlin Sequence;
- Java `StringBuilder` -> Kotlin `buildString`;
- Java Reflection -> Kotlin `kotlin.reflect`; 
- Java `requireNotNull` or other nullability annotations -> Kotlin `?.let` or other nullability operator;
- Direct Java Collection constructor -> Kotlin `xxxOf()` method.

#### Kotlin Constructs over Library Constructs

Prefer Kotlin `List` / `Pair` over Guava `ImmutableList` or Apache Commons `Pair`,
library constructions are allowed only when hard required.

For FastUtil, allow to use constructor for high performance, please use Kotlin style
constructor in `gregtechlite.gtlitecore.api.collection.MoreCollections`.

In `gregtechlite.gtlitecore.api.collection.MoreCollections`, we also wrap some Java
collection and Guava collection, if force needed it, use them in this file.

#### Kotlin Extension Methods First

Prefer Kotlin extension methods over redundant helper methods, repo-wide extensions
live in `gregtechlite.gtlitecore.api.extension`, e.g. `ItemStackExt`, `RecipeBuilderExt`.

#### Kotlin-style Design Patterns

Prefer Kotlin-style design patterns over Java-style ones in mod code, e.g. Kotlin DSL
instead of the Java Builder Pattern a Java-style pattern is allowed only when it is
the required boundary (e.g. an external Java API).

#### Sealed Strategies as Contravariant Singletons

Use sealed class + contravariant singletons for strategy-like polymorphism (generic enums
are not allowed in Kotlin), e.g. `gregtechlite.gtlitecore.api.data.handler.CheckStrategy` for the full form.

#### Block Variant API

Use `BlockVariant` (`gregtechlite.gtlitecore.api.block.variant.BlockVariant`) and its related
system but not `MetaBlock` or `VariantBlock` by GregTech when should register new blocks.

Block and Item Block registers at `gregtechlite.gtlitecore.common.CommonProxy`, block and item block
model registers at `gregtechlite.gtlitecore.common.block`.

#### Block Attribute API

Use `BlockAttributeRegistry` (`gregtechlite.gtlitecore.api.block.attribute.BlockAttributeRegistry`)
and its related system (registered in `GTLiteAPI`) but not block tier registration in `GregTechAPI`
by GregTech.

#### Time or Duration Unit

Use extension methods `t` (tick) / `s` (second) / `min` (minute) / `hr` (hour) for time or duration
representation in progress or recipe map duration.

#### Sync Data via MTE Syncer

Use `gregtechlite.gtlitecore.api.metatileentity.sync.MetaTileEntitySyncer` and its related system;
do not hand-write `writeToNBT`, `readFromNBT` or custom packets for synced fields.

Syncer can be omitted only when there are high-frequency read-write or other performance issues.

#### Never hand-edit Docs and Manuscripts

For `docs/*` and `manuscripts/*`, it is Gradle output source (by `dokkaGfm` and `processManuscriptalResources`).
If you want to refresh docs, please regenerate it instead. Manuscripts will automatically regenerate.