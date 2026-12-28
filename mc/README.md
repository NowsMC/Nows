# Minecraft stable adapter layer

This directory owns the stable Nows-owned wrapper/adapter layer over Minecraft
APIs. Mods and generators should see Nows names, values and specs at this
boundary; each version directory owns the adapter code that attaches to that
Minecraft version's real API and maps stable Nows inputs onto it.

Use `mc/<minecraft-version>/` for API surfaces that depend on the exact Minecraft version, such as block registration, client UI/screen helpers, mod-menu hooks or future game integration points. Keep those direct `net.minecraft.*` references out of `core/`, `runtime/` and generic integrations.

Each version directory can contain:

- Java sources for the version-specific adapter artifact, for example `space.nows.modded.minecraft:adapter-26.2`.
- Public API classes with stable Nows names, such as registry/datapack helpers, backed by that version's `net.minecraft.*` classes.
- `nows-minecraft.properties`, packaged by the generic `minecraft` module into `META-INF/nows/mc/`, for small launch-policy facts.

Prefer stable Nows-owned inputs in `space.nows.mc.api` when Minecraft changes class names, enum names, packages or constructor/property requirements between versions. For example, `ItemSpec`, `BlockSpec` and `BlockMaterial` describe basic item/block registration once, while each `mc/<version>/internal` adapter maps those specs onto that version's item properties, block properties, material model and registry rules.

Do not use Java reflection to bridge normal Minecraft API drift in production adapter code. Reflection is too loose for this layer: it hides broken constructor, method and field contracts from `javac`, then lets failures escape into runtime. Prefer direct typed calls in each version adapter so compile and adapter tests catch breakage early. When Minecraft keeps the needed member private or package-private, use a version-local Mixin accessor, invoker, injection point or helper class instead of string-based lookup. Any unavoidable dynamic boundary must be small, reviewed, explicitly allowlisted and covered by a version-specific test.

Mixin is an acceptable adapter tool here. Nows is already running in a modded Minecraft environment, so version adapters may use Mixins where they make the stable Nows API easier for mod developers or generators to use, including client UI and other integration points. Keep the public contract Nows-owned; let each `mc/<version>/` artifact own the native hook needed to implement it.

Common mod-facing and generator-facing code should prefer Nows stable wrapper/spec types before reaching for raw Minecraft classes:

- Identity and geometry: `McId`, `McVec3`, `McBlockPos`, `McDirection`, `McWorldSnapshot` and `McEntitySnapshot`.
- Items and blocks: `McItemStack`, `ItemSpec`, `FoodSpec`, `ToolSpec`, `ArmorSpec`, `BlockSpec`, `BlockSound`, `MapColor`, `LightSpec`, `BlockRenderType` and `BlockShapeSpec`.
- Registry-backed content: entity types, mob effects, potions, attributes, enchantments, particle types, fluids, sounds, paintings, villager professions, banner patterns, creative tabs, menus, block entities and recipe serializers/types.
- Data, tags and recipes: `NbtCompound`, `NbtList`, `NbtValue`, `McDataComponent`, `McDataPatch`, `TagSpec`, `IngredientSpec`, `RecipeSpec` and `WorkstationRecipeSpec`.
- Containers and UI: `LayoutSpec`, `SlotSpec`, `DataSlotSpec`, `ScreenSpec` and `ScreenProgressSpec`.
- Commands and events: `CommandSpec`, `CommandArgumentSpec`, `CommandExecutionContext`, `ClientTickContext`, `ServerTickContext`, `LevelTickContext`, `PlayerEventContext`, `BlockEventContext` and `EntityEventContext`.

Stable wrapper/spec types should fail fast on invalid Nows-owned input. Identifiers accepted by these APIs follow Minecraft resource-location rules (`namespace:path`, or `path` with the implicit `minecraft` namespace): lowercase letters, numbers, `_`, `-`, `.`, and `/` in paths. Do this validation in shared Nows types before data reaches a version adapter, so every `mc/<version>/` artifact rejects bad generated/mod input the same way.

Use the `Mc` prefix for stable Nows-owned value or snapshot types that model Minecraft concepts directly and may otherwise collide with native or third-party names, such as `McText`, `McItemStack`, `McId` and `McVec3`. Do not use `Mc` just because a class lives in the Minecraft adapter area. Services, bridges, helpers and conversion utilities should use names that describe the role instead, such as `NativeTextBridge` or `NativeItemStackBridge`.

Raw Minecraft types can still appear in version adapter APIs for internal escape hatches, but generated code and examples should use the stable wrappers where an overload exists.

Only one `space.nows.modded.minecraft:adapter-<minecraft-version>` artifact should be installed for a launcher profile.

Runtime installs `space.nows.mc.internal.MinecraftIntegration` when it is present. Mods should normally reach the services through `MinecraftApi.registries(context)` and `MinecraftApi.dataPacks(context)` instead of depending on runtime reflection details.

## Loading screen flow

Keep Minecraft's loading/splash screen vanilla-owned. A version adapter may draw lightweight diagnostics on top of that splash, such as heap/offheap/CPU and the current Nows phase, but must not replace it with a Nows-owned panel or fake main progress screen. Keep the vanilla game loading bar visible, and render Nows progress as a secondary vanilla-style bar with useful loader facts such as the active phase, active mod entrypoint, Mixin config or resource pack. Put changing counters in fixed label/value positions so the whole line does not shift while `current/total` values update. If a version needs detailed loader progress, attach Nows work to the same reload/loading lifecycle that vanilla already uses so the native progress screen reports real work. This rule should hold for older adapters such as 1.12.2 too, even when the native screen is not called `LoadingOverlay`.

Minecraft versions that do not ship Mojang-named client jars, such as 1.20.1, need a remapped `.nows/minecraft/<version>/client-dev.jar` before their adapter module can compile.

Do not add `net.minecraft.` to parent-first classloading. Minecraft classes belong to the game classloader and should come from the selected vanilla client jar/inherited Launcher profile.
