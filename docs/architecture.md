# Architecture

## Monorepo

- The root Gradle project has no sources and builds no jar; `settings.gradle` includes every part `mods/<name>/<part>`
  with a `build.gradle` as `:mods:<name>:<part>`. The root `build.gradle` holds the shared build (plugins,
  repositories, Minecraft/Fabric/AzureLib/Mod Menu, Java 21, jar, publishing, datagen), the root `gradle.properties`
  the shared versions, `mods/<name>/gradle.properties` the `mod_id` and `mod_version` shared by the mod's parts. Each mod's parts get the
  group `dev.artorias.obsidia.<name>`, because parts of different mods share their names; the published coordinates
  stay `dev.artorias.obsidia:<mod id>`.
- Every mod is split by loader (the MultiLoader layout), so other loaders (NeoForge) can be added later as new parts
  without moving code:
  - `common`: everything that does not need a loader (content, logic, rendering, mixins, assets, data, generated
    data). It compiles against vanilla Minecraft, Sponge Mixin, MixinExtras and `azurelib-common` only, so a reference
    to Fabric API or Fabric Loader does not compile. It builds no jar and has no runs.
  - `fabric`: Fabric entrypoints, the Fabric implementations of the core platform interfaces, the hooks of Fabric
    events that call common code, `fabric.mod.json`, datagen (Fabric's data generation API) and the integrations
    registered by `fabric.mod.json` entrypoints (EMI, JEI, Mod Menu, Jade). It compiles the common sources and
    resources together with its own (`compileJava`/`compileClientJava`/`processResources` take the common source
    sets; the common classes are also `compileOnly` so the IDE resolves them) and builds the mod jar; datagen writes
    into `common/src/main/generated`.
  - The common part of a mod depends on the common part of the core (`dependOnCommon`), a loader part on the same
    loader part of the core (`dependOnMod`).
- Common code reaches the loader only through the core platform interfaces (`ObsidiaPlatform`,
  `ObsidiaClientPlatform`, loaded with `ServiceLoader` from `META-INF/services` of the loader part of the core) or by
  exposing static hooks (`init()`, `tick(...)`, `onLoad(...)`, `onDisconnect()`, sinks like `EntityRendererSink`)
  that the loader part calls from the loader's events. A loader part holds no logic of its own beyond that wiring.
- Every mod has its own version (`mod_version`, semver: patch for fixes, minor for new content, major for breaking
  changes to saves, settings or the core API). It describes the mod's features, not the Minecraft version: the same
  `mod_version` on two version branches means the same features. The full version is
  `<mod_version>+<minecraft_version>` (`1.2.0+1.21.1`), the jar `<mod id>-<loader>-<version>.jar`
  (`obsidia_siege-fabric-1.2.0+1.21.1.jar`). A mod depends on at least the core version of its branch
  (`"obsidia_core": ">=${core_version}"`); releases (one for all mods): [build-and-run.md](build-and-run.md) (setting up a mod:
  [adding-content.md](adding-content.md)).

## Layout

```
build.gradle, settings.gradle, gradle.properties   shared build, mod discovery, shared versions
CHANGELOG.md                   release notes, one section per release
mods/core/                     obsidia_core: API shared by all mods; gradle.properties (mod_id, mod_version),
                               README.md (CurseForge and Modrinth description)
 common/                       code shared by all loaders
  src/main/java/dev/artorias/obsidia/core/
    ObsidiaCore.java           common initializer: creative tab, CoreItems, recipe serializers; MOD_ID, LOGGER,
                               REGISTRAR
    platform/                  ObsidiaPlatform (config dir, dev environment, mod files, creative tab builder,
                               particle types, serverbound payloads), Services (ServiceLoader)
    api/                       ModRegistrar, ObsidiaCreativeTab, ObsidiaNetworking, ModelUnits
    config/                    ConfigFile, ModConfig
    model/                     shaped entities: ModelResources, ModelSkeleton, ModelAnimation, ModelPose, ModelShape,
                               EntityShape, ShapePickBox, ShapeSupport, ShapedEntity, ShapedEntities, ShapedEntityLevel
    recipe/                    CountedShapedRecipe
    block/                     BlockDamage, BlockDamageHolder
    registry/                  CoreItems, CoreRecipeSerializers (crafting_shaped_counted)
    mixin/                     MobAccessor, DamageSourcesAccessor (private DamageSources factories), ServerEntityAccessor,
                               ServerLevelMixin, ResultSlotMixin, CrafterBlockMixin (1.21.1 only),
                               StackedContentsRecipePickerMixin, ServerPlaceRecipeMixin, LevelMixin,
                               LevelEntityGetterAdapterAccessor, EntityMixin, ProjectileUtilMixin (shaped entities)
  src/client/java/dev/artorias/obsidia/core/client/
    platform/                  ObsidiaClientPlatform (key mappings, bound keys, payloads to the server)
    animation/                 AnimationControllers (AzureLib controllers driven from synced state)
    tooltip/                   ItemDescriptions (gray `<item translation key>.desc` under the name, wrapped to 200 px,
                               then the lines of sources added with `addExtraLines`; cached per item, cleared on
                               resource reload and tag sync)
    api/                       ObsidiaKeyMappings, EntityRendererSink
    config/                    ConfigScreen (Mod Menu screen: section tabs, subsections, number and on/off rows)
    mixin/                     CreativeModeInventoryScreenMixin (tab emblem), KeyMappingMixin, GhostRecipeMixin,
                               ModelPartAccessor, AgeableListModelAccessor (cubes and children of vanilla model parts,
                               body parts and baby scaling, for finding and drawing on parts of any model),
                               EntityRenderDispatcherMixin (F3 + B draws the hitboxes of shaped entities),
                               LocalPlayerMixin (carries the player standing on a shaped entity)
    datagen/                   CountedShapedRecipeBuilder (used by the datagen of every mod)
  src/main/resources/          assets/obsidia_core/ (lang, item models/textures, textures/gui/sprites/creative_tab.png),
                               mixin configs
  src/main/generated/          datagen output (recipes), never edited by hand
 fabric/                       Fabric part, builds obsidia_core-<version>.jar
  src/main/java/dev/artorias/obsidia/core/fabric/
    ObsidiaCoreFabric.java     `main` entrypoint: ObsidiaCore.init(), BlockDamage tick, shaped entity load/unload
    FabricPlatform.java        ObsidiaPlatform with Fabric Loader and Fabric API
  src/client/java/dev/artorias/obsidia/core/fabric/client/
    ObsidiaCoreFabricClient.java  `client` entrypoint: ItemDescriptions tooltip callback and cache clearing (resource
                               reload after the languages, tag sync), client shaped entity load/unload
    FabricClientPlatform.java  ObsidiaClientPlatform with Fabric API
    compat/                    emi/ObsidiaEmiPlugin, jei/ObsidiaJeiPlugin (optional, counted recipes)
    datagen/                   data generator entrypoint, core item recipes
  src/*/resources/             fabric.mod.json, META-INF/services (platform implementations)
mods/siege/                    obsidia_siege: siege weapons, their ammo, the mantlet, the cloud ladder and the repair
                               hammer; gradle.properties (mod_id, mod_version), README.md (CurseForge and
                               Modrinth description)
 common/
  src/main/java/dev/artorias/obsidia/siege/
    ObsidiaSiege.java          common initializer: loads SiegeConfig, calls every registry init(); MOD_ID, REGISTRAR
    config/                    SiegeConfig (config/obsidia_siege.json), BallistaConfig, CannonConfig,
                               MultiBarrelCannonConfig, CatapultConfig, BatteringRamConfig, MantletConfig and CloudLadderConfig (SiegeWeaponConfig +
                               RollingConfig), RepairHammerConfig
    config/base/               SiegeWeaponConfig > ArmedWeaponConfig > RollingWeaponConfig (implements RollingConfig)
    registry/                  ModEntities, ModItems, ModMobEffects, ModParticles, ModPayloads, ModTags, ModDamageTypes
    effect/                    EntangledEffect (legs bound by a bola)
    entity/siege/              BallistaEntity, CannonEntity,
                               MultiBarrelCannonEntity, CatapultEntity, BatteringRamEntity, MantletEntity (unarmed wheeled shield), CloudLadderEntity
                               (unarmed cart with a sliding ladder)
    entity/siege/base/         SiegeWeaponEntity (base), SiegeWeaponProperties, AdjustableWeapon (part adjusted with the
                               increase/decrease keys)
    entity/projectile/         SiegeProjectileEntity (base) > BallistaBoltEntity > BallistaArrowEntity;
                               > BallistaBolaEntity; > ExplosiveProjectileEntity > CannonBallEntity,
                               CatapultBoulderEntity; > CannonSmokeShellEntity; > CannonGrapeshotEntity; > MultiBarrelCannonBallEntity;
                               > CatapultStoneFragmentEntity > CatapultStoneBundleEntity; > CatapultFirePotEntity;
                               > CatapultBeehiveEntity; > ThrownPassengerEntity (carrier of a player thrown by the
                               catapult)
    entity/projectile/base/    SiegeProjectileEntity, ExplosiveProjectileEntity
    entity/                    HiveBees (extra goals of bees released by the beehive), HiveBee (saved age of such a
                               bee), CannonSmokeCloudEntity (cloud
                               left by a smoke shell), EntangledEntity (synced entangled state of living entities)
    item/                      SiegeWeaponItem (places any weapon), RepairHammerItem
    particle/                  SmokeCloudParticleOptions (size and life of a smoke cloud puff)
    mixin/                     AbstractArrowAccessor, AbstractArrowMixin, BeeMixin, EntityMixin, ExplosionMixin,
                               LevelMixin, LivingEntityMixin, PlayerListMixin, PlayerMixin
    command/                   SiegeTestCommand (`/siegetest`, load test, dev environment only)
    network/c2s/               payloads with static handle(): adjust, break, fire, reload, select ammo cell, switch seat
                               (server-to-client payloads go to network/s2c/, none yet)
  src/client/java/dev/artorias/obsidia/siege/client/
    ObsidiaSiegeClient.java    common client initializer: key mappings, tooltip lines
    config/                    SiegeConfigScreen
    registry/                  ModEntityRenderers (into an EntityRendererSink), ModKeyMappings
    siege/                     SiegeWeaponControls (reload/fire/increase/decrease keys, ammo bar), SiegeWeaponBreaking
                               (hold-to-break)
    hud/                       SiegeWeaponHud (ammo bar, propellant slot, weapon hearts, reload crosshair)
    tooltip/                   SiegeWeaponTooltips (gap line of one space, which JEI keeps, then ammo tag items and
                               the ammo seat player in weapon tooltips, via `ItemDescriptions.addExtraLines`)
    render/entity/siege/       CloudLadderAnimator, MultiBarrelCannonAnimator (SiegeWeaponAnimator subclasses)
    render/entity/siege/base/  SiegeWeaponAnimator, SiegeWeaponRenderer, LoadedAmmoLayer, BreakingCracksLayer
    render/entity/projectile/  BallistaBoltRenderer, BallistaArrowRenderer (GeoProjectileRenderer subclass),
                               BallistaBolaAnimator
    render/entity/projectile/base/  GeoProjectileRenderer > ExplosiveProjectileRenderer
    render/entity/             EntangledLayer (ropes on the legs of entangled entities, on every living renderer),
                               EntityLegs (finds the legs of a humanoid model)
    render/particle/           SmokeCloudParticle (puff of a smoke cloud)
    mixin/                     CameraMixin, LivingEntityMixin, LivingEntityRendererMixin, ClientPacketListenerMixin,
                               HUD, hand and input mixins
  src/main/resources/assets/obsidia_siege/   geo/entity/, animations/entity/, hitboxes/entity/, textures/entity/,
                                             textures/item/, textures/mob_effect/, models/item/, particles/, lang/
  src/main/resources/data/obsidia_siege/     (1.20.1: tags/items/, tags/blocks/, tags/entity_types/)
                                             tags/item/<weapon>_ammo.json, tags/block/soft_landing.json,
                                             tags/entity_type/entangleable.json, damage_type/catapult_landing.json,
                                             battering_ram.json, siege_projectile.json (vanilla tags in data/minecraft/)
  src/main/generated/          datagen output (recipes), never edited by hand
 fabric/                       Fabric part, builds obsidia_siege-<version>.jar
  src/main/java/dev/artorias/obsidia/siege/fabric/
    ObsidiaSiegeFabric.java    `main` entrypoint: ObsidiaSiege.init(), HiveBees on entity load, SiegeTestCommand (dev
                               environment only)
  src/client/java/dev/artorias/obsidia/siege/fabric/client/
    ObsidiaSiegeFabricClient.java  `client` entrypoint: renderers, particle providers, ObsidiaSiegeClient.init(),
                               controls (client tick start), breaking (client tick end), disconnect cleanup,
                               EntangledLayer on every living renderer
    ModParticleProviders.java  particle providers
    compat/                    ModMenuIntegration (optional `modmenu` entrypoint), JadeIntegration (optional `jade`
                               entrypoint: weapon hearts)
    datagen/                   data generator entrypoint, recipes
  src/main/resources/          fabric.mod.json
docs/                          these rules
tools/                         converters (bb2geo.py, bb2azure.py, bbrig2hitboxes.py, retexture.py), siege_hitboxes.py,
                               model and animation scripts (*_model.py, *_models.py, battering_ram_animations.py,
                               spring_fire.py), textures/ (texture and icon generators), reel_cover.py (Instagram reel
                               covers from a model render)
```

## Core API

- `ModRegistrar`: one per mod (`REGISTRAR`), registers ids, items, entity types, mob effects (`mobEffect`, returns the
  holder) and item/block/entity type tags (`itemTag`, `blockTag`, `entityTypeTag`) in the mod's namespace.
- `ObsidiaCreativeTab`: the only creative tab of all Obsidia mods (`obsidia_core:obsidia`, title
  `itemGroup.obsidia_core`, emblem sprite instead of an icon item). `add(section, ...)` adds items; sections always
  appear in the order `MATERIALS`, `TOOLS`, `SPAWN_ITEMS`, `AMMO` whatever the load order, items in the order of the
  calls and arguments.
- `ConfigFile<T extends ModConfig>` + client `ConfigScreen<T>`: settings, see "Settings".
- `ObsidiaNetworking.registerServerbound(type, codec, handler)` (1.20.1: `(type, handler)`, see
  [versions.md](versions.md)): a client-to-server payload and its handler, given the
  payload and the sending `ServerPlayer`; client code sends with `ObsidiaClientPlatform.INSTANCE.sendToServer`.
- `ObsidiaPlatform.INSTANCE` / client `ObsidiaClientPlatform.INSTANCE`: the loader services common code may use (see
  "Monorepo"); a new loader service is a new method there, implemented in every loader part of the core.
- `DamageSourcesAccessor`: damage sources of a mod's own damage types (`obsidia$source`), since
  `DamageSources.source` is private in vanilla.
- `ModelUnits.PIXELS_PER_BLOCK`: model pixels per block, for every conversion of model sizes to blocks.
- `ObsidiaKeyMappings`: key mappings in the shared Obsidia category. They may share a key with a vanilla mapping,
  which keeps it (`KeyMappingMixin`); the Obsidia one is read with `isPhysicallyDown`.
- Shaped entities (`model/`): see "Shaped entities".
- Client `AnimationControllers`: `start` plays an AzureLib sequence from its first frame on the same frame (also when
  the controller already plays it; AzureLib would ignore it and otherwise spend a frame in its transition state);
  `seek`, called every frame before the controllers update, sets the playing animation to a moment of a clock counted
  from synced state (it stands still while the clock is paused and starts mid-way for a client that sees the action
  from its middle); `stop` lets the bones ease back to rest.
- `ServerEntityAccessor`: rebuilds the synced data the entity tracker caches for late clients. `MobAccessor`: a mob's
  goal and target selectors, to give vanilla mobs extra goals.
- `BlockDamage.of(level).hit(pos, state, hitsToBreak)`: counts hits on a block (server only, in memory until the
  server stops; one per level through `ServerLevelMixin` / `BlockDamageHolder`) and shows vanilla cracks
  (`destroyBlockProgress`, stage `hits * 10 / hitsToBreak`, a negative id per block derived from its position, so it
  never clashes with a player's cracks); returns true on the breaking hit, which clears the cracks and the entry, and
  the caller breaks the block. A block whose state changed since its last hit starts from zero. Every
  `RESEND_INTERVAL` (300) ticks the cracks of every damaged block in a loaded chunk are sent again to players within
  32 blocks (clients drop cracks not updated for 400 ticks; players who came close get them then), split by position
  into `RESEND_GROUPS` (15) groups, one handled every 20 ticks, so many damaged blocks never make one tick slow;
  checking whether a group is due costs one modulo per tick (`END_WORLD_TICK`). Changed blocks and blocks not hit for
  `FORGET_TICKS` (5 minutes) are forgotten and their cracks removed.
- `CoreItems`: crafting parts shared by several mods (`wooden_beam`, `iron_ring`, `wheel`, `rope` from three strings
  in a column like the beam; siege weapon recipes use ropes, never strings).
- `CountedShapedRecipe` (`obsidia_core:crafting_shaped_counted`, extends `ShapedRecipe`, so the recipe book and
  viewers show it): key entries `{"ingredient": ..., "count": n}`; a cell matches with at least `n` items and
  crafting takes `n` (remainders multiplied too). Vanilla takes one per slot, `ResultSlotMixin` (crafting table,
  inventory) and `CrafterBlockMixin` (1.21.1 only, 1.20.1 has no crafter) take the rest. The same item with different counts uses two symbols. Datagen:
  `CountedShapedRecipeBuilder.define(symbol, item, count)`.
  - Recipe book: the matcher (`StackedContents$RecipePicker`, both sides) sees each cell `n` times
    (`getExpandedIngredients`) and collapses the picks back (`collapsePicks`); `ServerPlaceRecipeMixin` moves `n`
    items per craft and limits crafts so each cell fits one stack; the ghost recipe draws `n`. With a tag ingredient
    the matcher may count different items for one cell; the craft still checks the slot.
  - Recipe viewers: EMI's entry is replaced by one with input amounts, JEI gets a crafting category extension; both
    show the counts and their fill/transfer buttons move `n` items.

## Shaped entities

A `ShapedEntity` (core `model/`) is met by the hitboxes of its model instead of its own box, for projectiles, the aim
and entity collisions. The same code poses them on the server and on every client from synced state only, so every
side agrees and no packet is sent. AzureLib's own bone hitboxes are not used: their poses are computed by clients and
reported to the server.

- Data: `ModelShape.load(modId, name)` reads `geo/entity/<name>.geo.json` (bones: `ModelSkeleton`),
  `animations/entity/<name>.animation.json` (`ModelAnimation`, linear keyframes, rotation and position) and
  `hitboxes/entity/<name>.json` (exported from the AzureLib rig, see [models-and-textures.md](models-and-textures.md))
  straight from the mod jar (`ModelResources`), on both sides. One shape per entity type, loaded at mod initialization
  (siege weapons: `ModEntities.init` calls `SiegeWeaponEntity.loadShapes` for every weapon type), never on the first
  entity during play. Everything is in Blockbench's own frame (the exporter's mirrored X and X/Y rotations are turned
  back like the renderer does). A hitbox belongs to a bone, is written in the bone's frame before rotation (like
  cubes) and moves with the bone; optional `rotation` (degrees, applied Z, Y, X) and `origin` turn it on its own like a
  cube (`ModelShape.placement`, applied before the bone's transform), so a slanted beam is one box. Hitboxes tagged
  `not_solid` are hit and aimed at but stop nothing.
- Pose: the entity writes the few numbers its pose depends on (`writePoseKey`) and poses a `ModelPose` from them
  (`poseModel`, rest pose plus rotations, offsets and animation frames; transforms like the renderer: offset, pivot,
  rotation Z, Y, X). `getShape()` poses again only when a number changed and places the hitboxes (`EntityShape.update`:
  the model turned by 180 minus the yaw like the renderer) only when the pose, the position or the yaw changed.
  Nothing is computed per tick, only when asked, so an entity standing still costs nothing.
- Projectiles and aim (`ProjectileUtilMixin`, both `getEntityHitResult`): near shaped entities the candidates are
  found in one walk over the entity sections (`ShapedEntities.findRayCandidates`, the sections read through
  `LevelMixin` and `LevelEntityGetterAdapterAccessor`, each looked up by its position): other entities like vanilla's
  lookup (own box in the area, ender dragon parts), shaped ones by the hitboxes that may touch the area; sections
  vanilla would not visit are walked only through their shaped entities. No second lookup; away from shaped entities
  vanilla's lookup runs unchanged. The box of a shaped candidate is replaced by `EntityShape.pickBox()`
  (`ShapePickBox`, an `AABB` spanning all hitboxes whose `inflate`, `clip` and `contains` use the oriented boxes), so
  vanilla's own loop tests the real shape and other mods' wrappers keep working.
- Collisions (`EntityMixin`, the entity lookup of `Entity.collide`): every solid hitbox overlapping the checked area
  is added as one `OrientedBoxShape`, a `VoxelShape` whose bounds are the axis-aligned box around the hitbox (what
  other code asking for boxes sees) but whose `collide` sweeps the moving box against the oriented box itself
  (`OrientedBoxes`, separating axis test over 15 axes, no allocation), so a turned beam is met along its real slanted
  faces. A box already deeper than `TOUCH` (1e-7 blocks) inside a hitbox is not stopped by it, like vanilla blocks, so
  a stuck entity walks out. Stepping: on 1.21.1 vanilla only tries the corner heights
  of the shapes (`collectCandidateStepUpHeights` in `Entity.collide`), so `EntityMixin` makes each oriented shape add
  the lowest lift that lets the box end the horizontal movement on it (lowered there from the highest step); on 1.20.1
  vanilla lifts the box by the whole step height, moves it and lowers it onto the shapes, so no hook is needed. Either
  way an entity walks up a slant up to its step height per tick like a staircase and is stopped by a steeper one. The shapes are made during the check only for hitboxes
  touching the checked area and not kept; vanilla's list is copied only when a hitbox is added to it. A shaped
  entity's own box collides with nothing (`canBeCollidedWith` false) but still drives its own movement. Riders of the same vehicle never collide. Other collision checks
  (`noCollision`, used e.g. for spawning and the sneak edge) see only vanilla boxes.
- Standing on a shaped entity (`ShapeSupport`): an entity standing on a solid hitbox is carried along when it moves
  or turns (turret yaw, body pitch, rolling), like on a platform: after its own movement `anchor` keeps the hitbox
  under its feet (`EntityShape.findSolid`, the oriented boxes it collides with) and the feet point in that hitbox's
  frame; before its next movement `carry` moves it to where the point went (colliding with blocks only, at most one
  block) and turns its view by the hitbox's turn. Only the side that moves the entity does it: the local player on its
  own client (client `LocalPlayerMixin`, `tick` head and tail), so the server does nothing for it. The turn is drawn
  spread over the tick like the model: at the tail the previous yaw, head and body rotations are moved back by it, and
  in a tick with a turn the view yaw is interpolated (`getViewYRot`) instead of vanilla's raw yaw on foot.
- Search: hitboxes may reach out of the own box, so shaped entities are looked up by class (the entity section index
  visits only sections holding them) in the area grown by the largest `ModelShape.reach()` of any loaded one (the
  farthest hitbox corner in the rest pose and at every animation tick, plus 0.5); a found entity whose own reach does
  not get to the area is skipped before its hitboxes are posed (`mayReach`). Every loaded shaped entity marks in its
  level the chunks its reach (a square of `reach()` around its position) touches (`LevelMixin`, `ShapedEntityLevel`, a
  `Long2IntOpenHashMap` of chunk to number of entities; the loader's entity load/unload events on both sides add and remove
  the marks, `ShapedEntity.setPos` moves them only when the reach crosses into other chunks). A collision, ray or
  standing search first checks the chunks of its area (`ShapedEntities.mayBeNear`, usually one map lookup; an area
  over more than 16 chunks, a long ray, is searched whenever the level has any shaped entity); in no marked chunk it
  stays vanilla, so entities away from shaped entities pay one lookup per movement whatever their number.
- Own ray tests against a hit entity (impact points of projectiles, the throw target) use `ShapedEntities.hitBox`:
  the pick box of a shaped entity, otherwise its own box. The ram's strike still tests its targets' own boxes.
- Debug: F3 + B draws every hitbox edge in white instead of the own box (client `EntityRenderDispatcherMixin`).
- Frustum culling: the model reaches out of the own box like the hitboxes, so `getBoundingBoxForCulling` is the cube
  of `ModelShape.reach()` around the position (every yaw and animation), rebuilt only when the own box is replaced.

## Siege weapon system

`SiegeWeaponEntity` (a `ShapedEntity`, see "Hitboxes of siege weapons") implements everything generic. Subclasses
provide `getItem()`, `getConfig()`, `createProjectile()`, `launch()` (spawns with `shootProjectile()`),
`getAimDistance()` and a `SiegeWeaponProperties` (including the ammo tag `isAmmo()` checks). `canRoll(motion)` lets a
subclass refuse a roll step (checked only on ticks the gunner rolls).

- A weapon without an ammo tag (`usesAmmo()` false, the ram) takes no ammo: `isAmmo` is always false, the ammo bar is
  not drawn (the hotbar stays hidden), and at `launchTicks` of `FIRING` the base calls `strike(gunner)` once instead
  of launching.
- An unarmed weapon (`unarmed()`, `armed()` false, the mantlet) never reloads or fires: `tryReload` and `tryFire`
  refuse, the autopilot never draws it, the gunner's client sends no reload or fire and keeps the vanilla crosshair
  (no reload ring), and its settings section has no reload settings (`MantletConfig` is no `ArmedWeaponConfig`).

State machine (`DATA_STATE`):

| State | Meaning | Animation |
|---|---|---|
| `UNLOADED` | string relaxed | none (controller stopped) |
| `RELOADING` | drawing after R, no ammo yet; paused while the gunner seat is empty | `reload` held on the last frame, its time set every frame to the drawing counted by the client (`getReloadAnimationTicks`) scaled to the configured reload, frozen while paused |
| `LOADED` | drawn; ammo from the selected cell placed when drawing ends | last frame of `reload` |
| `FIRING` | `fireTicks` long, then `UNLOADED` (`LOADED` while charges are left, see "Multi-barrel cannon"); projectile launched at `launchTicks` | `fire` from the entity event `FIRE_EVENT` the server sends on every shot (only weapons that `playsFireAnimation()`), held until each client sees `RELOADING` (`showsFireAnimation`, cleared in `tickClientState`) |

Rendering:

- Animations are played by the client only (see "Network" in [performance-multiplayer.md](performance-multiplayer.md)):
  `SiegeWeaponAnimator`, an AzureLib entity animator, one per weapon, picks the animation from synced state every
  frame before its controller updates and finds its aimed and wheel bones once per baked model, not by name every
  frame. No level of detail (AzureLib's `withLodConfig`): far weapons are animated every frame and keep every bone,
  so they look the same at any distance.
- Back faces: a weapon drawn with the culling render type (`SiegeWeaponRenderer` with `backFaceCulling`, every
  weapon) writes only the faces turned towards the camera (`ModelRenderer.createVerticesOfQuad`, the winding of the
  placed corners like the GPU; a face must look away by more than 0.25 blocks because view bobbing moves the eye): the
  GPU would discard the others anyway, so the picture is the same with about half the vertices. The test runs in the
  space of each cube (the camera is placed into the cube once, `placeCameraInCube`, and a face is judged from its own
  corners); a cube whose pose scales unequally (a scaling animation) is tested with its corners placed. The face
  planes are computed once and kept in a flat array in drawing order (`findCubePlanes`), each slot checked against
  its cube, so a reloaded model or a changed order only recomputes the slots that differ. Only in the world pass,
  recognised by a pose stack holding only a translation and a perspective projection; other passes (Iris shadows,
  GUI) and other render types (cracks, invisible, glowing) write every face.
- Moving ropes keep the density of their texture (`ModelRenderer.writeRopeQuad`): only texture coordinates of the
  corners of their side faces change, no face is added; the rope and drum bones are found once per baked model
  (`findRopeBones`) and recognised by identity in `boneRenderOverride` (AzureLib calls the base `renderCubesOfBone`
  directly, so it cannot be overridden). Rope cubes are not turned within their bone.
  - Scaled ropes (`SiegeWeaponRenderer.ScaledRope`), scaled on one axis by an animation: the texture stays fixed at
    a holding point and keeps its density, the side faces show the part of it as long as the rope is now. Held at
    the end away from the pivot (`heldAtPivot` false: the rope runs out over its pivot like over a pulley): the cloud
    ladder's `rope` (at the eye) and the ballista's `rope_center` (at the slider, wound on the winch). Held at the
    pivot: the catapult's `left_rope`/`right_rope` (at the arm, wound on the drum) and the ballista's
    `rope_left`/`rope_right` (at the arm tips). A rope scaled above 1 (the ballista string, up to 1.2036 on the side
    ropes and 1.0929 on the centre rope) reads the texture continued beyond the end of its side faces away from the
    holding point, so that texture must be painted there for the longest stretch.
  - Running ropes (`SiegeWeaponRenderer.RunningRope`, the cloud ladder's `drum_rope` on the `winch`, 1.75 px per
    radian, period 2 px): the texture of the side faces is shifted towards the drum by the length the drum has wound
    from its rest pose (its X turn, Blockbench sign), modulo the period of the texture. The texture of each side face
    repeats every period and continues for one period beyond the drum end of its UV.

Gameplay rules live in `SiegeWeaponEntity` and `SiegeWeaponRenderer`; every weapon gets them by extending these
classes and must not override or bypass them (own `hurt()`, removal without the death, a renderer without the red
overlay).

- Spawn: a client sets the previous rotation to the received one (`recreateFromPacket`), otherwise the base turns
  from south on the first tick. A placed weapon faces where the player looks (`SiegeWeaponItem` uses `moveTo`, which
  also syncs the turret aim, in world space, before adding it). The server keeps the base yaw in 0..360 (`setYRot`):
  vanilla rounds a negative yaw differently in the spawn and teleport packets (teleport sent on landing and every 400
  ticks), which turned the base by 1.4 degrees.
- Late clients: vanilla sends the tracker's cached synced data (`ServerEntity.trackedDataValues`, refreshed only when
  changed data goes out); when values refreshed in `getAddEntityPacket` (aim while a gunner rides, ticks drawn or
  fired (`DATA_DRAW_TICKS`, refreshed while reloading and firing), wheel angle) changed, that cache is rebuilt (`ServerEntityAccessor`), otherwise they would arrive a tick late.
- Seats: the gunner seat (`SEAT_GUNNER`; aims, reloads, fires, rolls, pauses the reload, gives the throw target) and,
  for weapons built with `ammoSeat()` and enabled in the config, the ammo seat (`SEAT_AMMO`) on `projectile_slot`.
  Passenger ids are synced (`DATA_GUNNER`, `DATA_AMMO_SEAT_PASSENGER`; `getGunner()`, `getAmmoSeatPassenger()`,
  `getSeat()`), the ammo seat switch too (`DATA_AMMO_SEAT`, `isAmmoSeatConfigured`, applied when the settings change;
  off makes its passenger get off). The seat passengers are looked up only when a seat id or the passengers change
  (`refreshSeatPassengers`); the getters return the cached entity only while it still rides the weapon.
  - The weapon always stays in the world: `hasExactlyOnePlayerPassenger` is false, so vanilla neither moves it into
    the data of a sole gunner who logs out (as with boats and horses) nor leaves it out of the chunk save while
    ridden. A passenger who logs out gets off first (`PlayerListMixin` at the head of `PlayerList.remove`,
    `stopRiding`, so the usual dismount spot behind the weapon); otherwise they were saved at the riding position,
    partly in the ground, and joined half inside blocks.
  - Mounting takes the gunner seat if free, else the ammo seat. `seat_left` (A) / `seat_right` (D) move to the free
    neighbouring seat (HUD order: gunner, ammo; `switchSeat`, at most once per tick). A switch plays one
    `CHISELED_BOOKSHELF_INSERT` (volume 1, pitch 0.8, the sound of swapping ammo) from the server, heard by everyone.
  - The ammo seat can be taken only while drawn (`isSeatFree`); otherwise a player who finds only it free is told so
    (`reportAmmoSeatNotReady`, `.ammo_seat_not_ready`; nothing with the seat off). Taking it returns the ammo lying
    there to the gunner (or to that player); while taken no ammo is loaded or swapped and a shot launches the
    passenger (`launchPassenger`; by default they only get off). Its passenger sits, looks from their own eyes, faces
    the aim and is not pitch-clamped.
  - HUD (only with the ammo seat on): seats left of the ammo bar with their number (1, 2) top left, the occupant's
    face bottom right, a frame on the local player's seat; the empty ammo seat of an undrawn weapon has the vanilla
    cooldown overlay shrinking with the reload.
- Gunner: mounts with right click, stands behind the turret shifted by the seat's `right` distance. The first-person
  camera is at the eyes or moved by `cameraOffset` (right, up, forward to the seat yaw; client `CameraMixin`); with
  `cameraFollowsPitch` it also turns around the pitch pivot like `projectile_slot`. Clients turn the body squarely to
  the seat yaw (`positionRider`), the head follows the view; a rolling weapon drives the walking animation by its
  movement (client `LivingEntityMixin`, legs by `LivingEntityRendererMixin`).
- While operating: the hotbar is a 4-cell ammo bar (first 4 accepted stacks, wheel / 1-4 select; a drawn weapon
  swaps its ammo with `CHISELED_BOOKSHELF_INSERT`, heard by everyone); the food bar shows
  the weapon's hearts (at most 2 rows of 10, above 40 health each half heart is an equal share); hands and held items
  hidden; FOV zoom like a drawn bow. First person: the vanilla cross inside a ring (radius 5 px) filling with the
  reload (`getReloadProgress`).
- Reload: R draws the empty weapon; when drawing ends one ammo from the selected cell lies on `projectile_slot`.
  With `autoReload` (per weapon, default off) an unloaded weapon with a player gunner starts drawing on the server as
  if R was pressed (`tryReload`): after every shot and when mounted unloaded. Changing the cell on a drawn weapon
  swaps the ammo instantly. A client seeing a reload from its middle starts from `DATA_DRAW_TICKS` (sent when drawing
  starts, refreshed in `getAddEntityPacket`), so ring, sounds and animation match everyone's. Until the client has
  ticked the weapon in the drawing state, ring and animation read `DATA_DRAW_TICKS` too (`getClientDrawTicks`): the
  state arrives between ticks and the client's own count still holds the end of the previous reload, which showed a
  full ring for a frame.
- Reload sounds (`getReloadSounds()`, a `ReloadSounds` record, played by each client from the synced state in
  `tickClientState`, nothing sent): a repeated sound every `interval` ticks while drawing, a finishing sound
  `DRAW_END_SOUND_TICKS` (10) before the end and a closing sound when drawn. `STRING` (ballista, catapult): crossbow
  loading start every 15 ticks, middle, end. `IRON` (cannon, multi-barrel cannon): `BRUSH_GENERIC` (pitch 0.5) every
  20 ticks, `NETHERITE_BLOCK_PLACE` (0.6), `IRON_TRAPDOOR_CLOSE` (0.6). `ROPE` (ram): deep crossbow loading start
  every 15 ticks, no finishing and no closing sound (both may be null). The mantlet and the cloud ladder have none
  (null).
- Fire (F): the projectile starts on `projectile_slot` and converges on the crosshair. The server traces once from the
  gunner's camera along the aim up to `getAimDistance()`: blocks, then pickable entities (`clipEntities`, entry point
  into the hitbox, the hitboxes of a shaped entity, 16-block pieces nearest first, `ENTITY_SEARCH_SEGMENT`, stopping
  after the piece with the nearest hit). It aims from the slot straight at that point or the line's end
  (`getLaunchDirection`) without allowing for the fall, like a vanilla arrow: the shot leaves on the crosshair, never
  rises above it and sinks below it with distance, so the gunner aims higher for far targets. The weak gravity keeps
  the drop small (ballista about 1 block at 64 blocks and 5 at 128, cannon about 2 and 9). The cannon's line follows
  its barrel until it catches up with the view. A point closer than `MIN_CONVERGENCE_AHEAD` (1) or no gunner fires
  along the aim. A throwing weapon (`lob`): see "Catapult". Spread is 0 by default (`boltInaccuracy` /
  `ballInaccuracy` / `boulderInaccuracy`). Firing a drawn weapon without ammo is a dry shot: when fired, the server
  plays `playDryShotSound()` (a high crossbow click by default) and at the launch tick calls `launchEmpty()` instead
  of a launch (nothing by default). The catapult plays no click and its throw sound (`CROSSBOW_SHOOT`, volume 2,
  pitch 0.5) at the launch tick, so a dry throw sounds like one with ammo.
- Messages: missing ammo or propellant goes only to the gunner, red in the action bar (never chat) with a failure
  click, rate-limited (`reportMissing`): shared `message.obsidia_siege.no_ammo` and `.ammo_not_selected` (they say
  ammo, never a kind of it such as balls or arrows), per weapon `message.obsidia_siege.<weapon>.no_propellant`,
  `.missing_both`, `.ammo_seat_not_ready`, `.not_loaded` (fire pressed while the weapon is undrawn or still drawing,
  `reportNotLoaded`; nothing while it is firing).
- Input: only the gunner's client sends reload, fire, cell selections (the selection again on taking the gunner
  seat) and the held adjust direction; the server checks the seat anyway.
- Health: projectiles, explosions, mobs and fire reduce it (also from creative players and from its own riders'
  projectiles and explosions); player melee does none. Damage flashes red like a mob except for its riders. At zero
  it dies like a mob without falling over (synced `DATA_DYING`, so late clients see it): gunner dismounted, red for
  20 ticks, a puff of smoke, only the loaded ammo and propellant drop.
- Breaking by hand drops the item and the loaded ammo, instantly. Creative: one hit, and it drops them too, on
  purpose, unlike vanilla boats and minecarts. Survival: hold attack (block-like speed, `breakHardness`, axe
  effective, vanilla cracks); each player has their own progress (cracks show the largest), the first to finish
  breaks it; adventure cannot. The client (`SiegeWeaponBreaking`) sends start/stop when the target changes and repeats
  start every 10 ticks (`START_RESEND_INTERVAL`), so the server restarts a breaking it dropped (player briefly out of
  reach). Every client plays the hit sound and wood particles every `BREAK_EFFECT_INTERVAL` ticks while the synced
  crack stage is set (`tickClientBreaking`); nothing is sent.
- Placing: only where the box hits no block and no entity that blocks building (mobs, players, boats, weapons);
  items, orbs, arrows and spectators do not stop it.
- Saving keeps health, drawn or not, a reload in progress with its ticks drawn (`DrawTicks`), ammo, propellant, aim,
  wheel angle (`WheelAngle`) and a death in progress (`DeathTicks`, it goes on dying after loading), so the weapon
  looks and behaves as before; `FIRING` before `launchTicks`, or with charges left, is saved as drawn.

### Hitboxes of siege weapons

Every siege weapon is a `ShapedEntity`: arrows, cannon balls and the aim meet the parts of its model, and players
walk around, under and onto them (the catapult frame, the ram's shed and roof), instead of one square box.

- Hitboxes: `hitboxes/entity/<name>.json`, written by `tools/siege_hitboxes.py` by the rules in "Hitboxes" of
  [models-and-textures.md](models-and-textures.md): rails, posts, beams, trough, the whole barrel in one box, one box
  per wheel, the ballista post up to the trough, the ram floor beams and the ram attic each one box along the whole
  length; turned boxes for the catapult braces, arm and cup, the two ram roof slopes and each bent ballista arm.
  Ballista 8, cannon 6, catapult 17, ram 18, mantlet 5, cloud ladder 14, multi-barrel cannon 9.
- Pose (`poseModel`, key: synced turret yaw, body pitch (0 for a throwing weapon or one without a pitch bone, so
  looking up and down never poses again), `getDrawProgress()`): the yaw bone (`properties.yawBone()`)
  turns by the turret yaw, the pitch bone (`pitchBone()`, none for throwing weapons) tilts by the body pitch, and the
  reload animation stands at the drawing progress (a drawn catapult arm or ram beam is met where it is drawn),
  counted by the server from its state ticks, by clients from theirs. The fire animation is left out (a fraction of a
  second, ends at rest); wheels and winches keep their rest pose (their boxes are round enough; the catapult winch's
  box is on the frame bone).
- The weapon's own box stays as it was for its own rolling and pushing against blocks.
- Autopilot (`DATA_AUTOPILOT`, saved as `Autopilot`, only set by the dev load test, see
  [build-and-run.md](build-and-run.md)): without a gunner the weapon aims, draws (never paused) and fires by itself
  through the normal state machine, dry shots (`AUTOPILOT_DRY`) or random ammo of its tag (`AUTOPILOT_LIVE`).

## Repair hammer

`RepairHammerItem` (`obsidia_siege:repair_hammer`) repairs every siege weapon; the rules live in the item and
`SiegeWeaponEntity.interact`.

- Right click with the hammer in that hand (also sneaking) restores up to `healthPerUse` (section `repairHammer`,
  1..5000, default 15), never more than missing, and costs one durability whatever was restored (`hurtAndBreak`;
  creative spends none). Then a vanilla item cooldown of `cooldownSeconds` (section `repairHammer`, 0.05..10, default 1, one use per
  second; `getCooldownTicks`, read once per use, so the setting costs nothing; vanilla sends the cooldown to the
  player's client), kept by the server; holding right
  click repeats. A click during the cooldown does nothing and does not mount.
- Full health, dying, or ridden by the player: no repair, the click acts as without the hammer (mounts). The client
  decides only the arm swing from synced state; the server decides the rest.
- Durability = uses: fixed at `USES` (25), registered with the item like vanilla tools; not a setting (see "Minimal
  server work" in [performance-multiplayer.md](performance-multiplayer.md)).
- Effects: one entity event (`REPAIR_EVENT`); each client plays the smithing table sound and `REPAIR_PARTICLES` happy
  villager particles (`playRepairEffects`, `makeRepairEffects`).
- Recipe: three iron ingots on top, an iron ring and a stick below in the middle column.

## Weapons

Each weapon differs only through hooks and builder values.

| | Ballista | Cannon | Multi-barrel cannon | Catapult | Battering ram | Mantlet | Cloud ladder |
|---|---|---|---|---|---|---|---|
| Yaw bone, pivot | `turret` | `cannon`, 3.275 px behind the origin | `turret` (whole cannon), origin | `catapult`, 4.52 px in front of the origin | `battering_ram` (whole battering ram), origin | `mantlet` (whole mantlet), origin | `cloud_ladder` (whole ladder), origin |
| Pitch bone | `trough` | `barrel` | `multi_barrel_cannon` (all but the wheels, on the wheel axis), -5..5 | none (`lob`) | none, pitch fixed at 0 | none, pitch fixed at 0 | none, the gunner looks -90..90 |
| `turnSpeed` (yaw, pitch °/s) | | 90, 45 | 90, 45 | 30, 0 | 30, 0 | 45, 0 | 30, 0 |
| Default roll speed (blocks/s) | | 1.5 | 1.5 | 1 | 1 | 1.5 | 1 |
| Recoil | | `recoil(0.5, 0.25)` | `recoil(0, 0.25)` (none by default) | none | none | none | none |
| Reload / fire | 3 s / 0.6 s | 5 s / 0.05 s (no fire animation) | 12 s / 0.55 s per shot (no fire animation) | 5 s / 0.55 s | 3 s / 0.875 s | never (`unarmed()`) | never (`unarmed()`) |
| Own box (blocks) | | | 1.25 x 1.15 (wheels' width, barrels' height) | 3.4 x 3.2 (the frame's width) | 3.15 x 3.35 (wheels' width, roof's height) | 2.5 x 2.25 (the wall's width and height) | 3.15 x 5 (wheels' width, folded ladder's height) |
| Tracking range | 10 chunks | 10 chunks | 10 chunks | 10 chunks | 10 chunks | 10 chunks | 10 chunks |
| Health (default) | 120 | 200 | 160 | 240 | 300 | 200 | 160 |

The own box serves only the weapon's own movement (see "Hitboxes of siege weapons"). Rolling weapons roll with W/S.

Balance of the defaults (health, damage, repair), so weapons survive several hits and players take damage by weapon:

- Weapons take every hit in full (no hurt cooldown). A cannon ball or boulder hitting a weapon deals its direct
  damage plus its TNT explosion (about 45 near the hit), about 75 in all: a ballista falls to 2, a cannon, multi-barrel
  cannon, mantlet or cloud ladder to 3, a catapult or ram to 4. A ballista arrow (24) needs 5 hits on a ballista and
  9 on a cannon; a full volley of the multi-barrel cannon (16 x 12) nearly breaks a cannon.
- Players (20 health): the cannon ball and boulder kill with the explosion whatever the armor; a ballista arrow kills
  an unarmored or iron-clad player at once and a diamond one in 2 hits; a ram strike (20) kills an unarmored player,
  a diamond one in 3; small cannon balls (12) take 2 hits unarmored, about 6 in diamond.
- Repair (15 per use, one use per second): about 15 health per second, as much as one cannon firing at the weapon,
  so a weapon under the fire of two holds only for a while; one hammer (25 uses) restores 375.

### Cannon

- Bones `cannon` and `barrel`: carriage tilted -15 degrees, barrel +15 back, the aim is added to the bones' rotation.
  No animations (empty animation file).
- Follows the view: the server and every client run the same `followYaw`/`followPitch` from the gunner's rotation, no
  packets; the model interpolates between ticks. The gunner stands behind the cannon, not behind their own view.
- Rolls along the barrel only (`rolling(1.5, 8.5)`: default blocks per second of the `rollSpeed` setting, wheel radius
  px; steps up to one block, `ROLL_STEP_HEIGHT`); A/D do nothing. The server reads the riding input
  (`ServerboundPlayerInputPacket`, `player.zza`) and moves it; clients interpolate the position (`lerpTo`).
- Recoil: every shot pushes it back along the aim by `recoilDistance` (config 0..2, default 0.5,
  `getConfiguredRecoilDistance`; other weapons return the builder value) over 5 ticks, speed falling linearly
  (`startRecoil` / `getRecoilMotion`); it replaces rolling while it lasts.
- `wheels` (pivot on the axle) turns by the distance rolled, counted by each client from positions (`getWheelAngle`);
  the server counts it too (`tickWheels`, only on ticks it moved) and hands it to a new tracker (`DATA_WHEEL_ANGLE`,
  set only in `getAddEntityPacket`). While the weapon moves on the ground each client plays wood scraping over the ground,
  `BOAT_PADDLE_LAND` at volume 0.2 and pitch 0.5, every 12 ticks, the first as soon as it starts moving
  (`tickWheelSound`); the same volume, pitch and rhythm for every weapon on wheels, at any speed and on any ground. It
  sounds from the gunner seat (`getSeatOffset`), so the gunner hears it equally loud on every weapon.
- Ammo (`obsidia_siege:cannon_ammo`): cannon balls, smoke shells and grapeshot; `createProjectile` picks the entity by
  item, all fall alike, so the shot is aimed the same way. Spread `ballInaccuracy` for the ball and the shell,
  `grapeshotInaccuracy` (default 6) for every pellet; damage `ballDamage`, `smokeShellDamage` or `grapeshotDamage` per
  pellet (`CannonEntity.baseDamageFor(config, projectile)`). Grapeshot launches `GRAPESHOT_PELLETS` (12, fixed)
  pellets from the muzzle in one `launch`, with one boom and one puff of smoke.
- Propellant: a gunpowder slot right of the ammo bar with the total count. The reload end takes one ball
  (`getLoadedAmmo`, hidden: `showsLoadedAmmo()` false) and one gunpowder (server-only `propellantLoaded`, saved as
  `Propellant`) each on its own (`loadMissing`; creative: must be there, not spent); missing ones are retried, the
  ball swapped on a cell change, both dropped on destruction. F fires from the muzzle only with both; otherwise the
  gunner gets the message and the cannon stays loaded.

### Multi-barrel cannon

`MultiBarrelCannonEntity`: a disc of 16 barrels (`BARREL_COUNT`) on a two-wheeled cart that fires them one after
another.

- Bones: `turret` (root, yaw, no cubes), `multi_barrel_cannon` (pitch: the whole cannon but the wheels, tilting
  around the wheel axis, 6.67 px high, 3.21 px behind the origin), `barrels` (child of `multi_barrel_cannon`, pivot in
  the middle of the disc's bottom: the disc with its barrels), `projectile_slot` (child of `multi_barrel_cannon`, so
  it stays at the front muzzle while the disc turns), `wheels` (child of `turret`, radius 6.64 px). No animations
  (empty animation file). The pitch only tilts it a little (-5..5); the trail is raised so its end touches the ground
  at the highest tilt (5 degrees up) and floats 2.3 px above it at rest.
- Charges: the reload (12 s by default) loads every barrel at its end (`loadMissing`): one ball from the selected
  ammo cell and one gunpowder each, as many barrels as both last for, at most 16 (creative: all 16, both must be
  there, nothing spent); nothing is loaded while charges are left. The loaded ammo stack counts the charges
  (`getChargeCapacity()` 16; synced with `DATA_AMMO`), the gunpowder is the propellant flag (`getLoadedPropellantCount`
  drops one per charge). Changing the cell never swaps loaded charges (only weapons with one charge swap).
- Shots: one press of F fires one small ball from the front muzzle (`spendLoadedShot` takes one charge; entering
  `FIRING` allows exactly one launch, `launchPending`, so charges left never launch again during the turn); the weapon stays `FIRING`
  for `LAUNCH_SECONDS` + `TURN_SECONDS` (0.05 + 0.5 s) and then goes back to `LOADED` while charges are left, so the
  next shot can follow, or `UNLOADED` after the last one (then R, or auto reload). Without a charge F loads what it
  can, otherwise the gunner gets the missing ammo or gunpowder message (`message.obsidia_siege.multi_barrel_cannon.*`).
- Disc: every switch to `FIRING` (server `setState`) turns the next barrel to the front (`DATA_DRUM`, 0..15, saved as
  `Drum`, a shot not yet launched saved without its turn). Each client turns `barrels` around the disc axis
  (`MultiBarrelCannonAnimator`, `getDrumAngle`): 22.5 degrees per barrel, while firing from the previous barrel to the
  current one between the launch and the end of firing, counted from its own firing ticks, starting from
  `DATA_DRAW_TICKS` (refreshed for a late client while firing) whenever it sees firing start or the front barrel
  change (fast shots may leave no tick of `LOADED` between them on a client), so every player sees the same turn and
  no turn is skipped. The server never
  poses the turn: the disc hitboxes are on `multi_barrel_cannon` and fit the barrels after every whole turn.
- HUD: left of the ammo bar a slot with the vanilla offhand frame holding the loaded ball and the charges left as a
  number (also 1; an empty slot with a red 0 when none is left), for every weapon with `getChargeCapacity()` above 1
  (`SiegeWeaponHud.renderCharges`); the seats of a weapon with the ammo seat move left of it.
- Follows the view and rolls along its facing like the cannon; no recoil by default (`recoilDistance`, default 0,
  up to 2 like the cannon's). The gunner stands on the ground behind the disc on its left, 19.21 px behind the
  origin and 10 px left of the middle (`seat(19.21 px, 0.6, -10 px)`); the first-person camera is moved to the
  middle, 22.4 px behind the origin (behind the disc) and 2 px lower than the eyes (`cameraOffset(10 px, -2 px,
  -3.19 px)`).
- Ammo (`obsidia_siege:multi_barrel_cannon_ammo`): `multi_barrel_cannon_ball`, a `MultiBarrelCannonBallEntity` (see
  "Projectiles"): it never explodes and never breaks blocks, an entity takes `ballDamage` (default 12), a block only
  stops it, like a grapeshot pellet; speed `MultiBarrelCannonEntity.BALL_SPEED` (3, below the cannon's 3.5: about 125
  blocks on flat ground at its highest tilt of 5 degrees), aim distance `CannonEntity.AIM_DISTANCE`;
  spread `ballInaccuracy`.
- Recipe (counted): 3 x 4 iron ingots; iron ring, flint and steel, iron ring; wheel, 4 beams, wheel. Small cannon
  balls: four iron nuggets make two.

### Catapult

- Bones: `catapult`, `arm` with `projectile_slot` at the bottom of the cup (59.97 px high, 1.34 px behind the yaw
  pivot with the arm up; turned -9 degrees around X like the cup, so the loaded ammo lies on the cup axis), `winch`,
  `left_rope`/`right_rope` (0.5x0.5 px cords ending in the arm's iron rope collar), `wheels_front`/`wheels_back`
  (radius 6 px).
- Animations: `reload` (5 s, arm wound down, winch turns, held) and `fire` (arm swings up, bounces three times off the
  buffer, the winch unwinds and spins on in one sweep, slowing down to a stop, 0.54 s); the boulder lies in the cup
  from the reload end (`loadsAmmoWhenDrawn`, `showsLoadedAmmo`) and leaves on the first tick of `fire`.
- Throwing (`lob(45)`, `isThrowing`): the boulder leaves at 45 degrees and lands under the crosshair when speeds
  allow. The slot does not tilt (`getAmmoSlotPosition`). The server traces once from the camera along the view
  (catapult yaw, body pitch -30..15) up to `AIM_DISTANCE` like the convergence (`getThrowTarget`, ending before the
  first unloaded chunk, `clipToLoadedChunks`), turns the throw from the cup to that point and finds the speed between
  `MIN_THROW_SPEED` and `MAX_THROW_SPEED` (about 18 to 192 blocks on flat ground) by halving, simulating arrow physics
  (`throwSpeedFor`: position, drag 0.99, gravity). Out of reach (also the sky): strongest throw; too close: weakest;
  such throws are turned to the point of the horizontal view line at the distance they fly (`rangeAt`,
  `pointAtDistance`), so they land on that line. No gunner: along the yaw at the strongest speed. The body pitch
  follows the view instantly, no packets.
- No propellant. The gunner stands 3.0 blocks behind the yaw pivot and 1.8 left of the cup, clear of the wound-down
  cup; `cameraOffset(0, 0, -0.4)`.
- Ammo (`obsidia_siege:catapult_ammo`): `catapult_boulder`, `catapult_stone_bundle`, `catapult_fire_pot` and
  `catapult_beehive` (`createProjectile` picks the entity by item; all fall like the boulder,
  `CatapultBoulderEntity.GRAVITY`, so the throw is aimed alike). Spread `boulderInaccuracy` for all; base damage
  `baseDamageFor(config, projectile)`: `boulderDamage`, `fragmentDamage` (default 10, per fragment), `firePotDamage`
  (default 10), `beehiveDamage` (default 10). `fragmentRadius` (default 4, 1..8): the radius the bundle's fragments
  land in; `fireRadius` (whole blocks, default 3, 1..8): the radius the fire pot sets on fire; `beeCount` (default 3,
  1..6): bees a beehive releases; `beeLifetimeSeconds` (default 60, 1..180): how long they live.
- Cup seat (`ammoSeat()`, config `cupSeat`, default on): the passenger sits on `projectile_slot` turned with the arm
  (`getAmmoSeatOffset`: back by 70 degrees around the `arm` pivot, 53.85 px below and 7.90 px in front of the slot,
  times `getDrawProgress` from synced state, no packets). A shot throws them like a boulder (`aimThrow`, same speed
  and spread) on a `ThrownPassengerEntity`: a `SiegeProjectileEntity` with the boulder's gravity, invisible
  (`NoopRenderer`), never saved (`noSave`), no item, never hits its rider.
  - The rider cannot get off in the air (`PlayerMixin` makes `wantsToStopRiding` false; client
    `ClientPacketListenerMixin` hides the dismount hint) and lies face down along the flight (`PlayerMixin` swimming
    pose on every side, client `LivingEntityMixin` `getSwimAmount` 1, `LivingEntityRendererMixin` straight legs, the
    carrier turns the body along its velocity).
  - The flight ends on the first touch of anything not air. A solid block or entity is hit like by an arrow, the
    rider gets off just before it; a fluid or a block without collision is entered and the rider gets off where the
    carrier enters it (`landInPassable`, both sides); a waterlogged block counts as its fluid. Both are found by one
    trace per move: `AbstractArrowMixin` replaces the arrow's collider-only trace by `clipFlightPath` (collision
    shapes, outlines of blocks without collision, fluids). The carrier is removed on its next tick once nobody rides
    it (also after teleport, disconnect, death).
  - A rider who logs out in the air lands first (`PlayerListMixin` at the head of `PlayerList.remove`, on the server
    thread, unlike Fabric's disconnect event): the carrier drops straight down to the first block or fluid below in
    the same, loaded column and lands there with the usual damage (`landOnLogout`).
  - Landing does no damage to what is touched; the rider keeps `landingHealthKept` percent (0..100, default 50) of
    current health (`hurtOnLanding`: the rest plus all absorption), whatever armor and effects; at 0 it kills unless a
    totem saves them. Damage type `obsidia_siege:catapult_landing` (`ModDamageTypes`, death message
    `death.attack.obsidia_siege.catapult_landing`) is in the vanilla tags `bypasses_armor`, `bypasses_shield`,
    `bypasses_cooldown`, `bypasses_effects`, `bypasses_enchantments`, `no_knockback` (not on 1.20.1, see
    [versions.md](versions.md)). A soft landing does no damage:
    carrier or rider in water or lava, or the hit block or the block at the carrier in `obsidia_siege:soft_landing`
    (`#minecraft:fall_damage_resetting`, slime block, powder snow); fluids are checked at the touched block too,
    because the carrier's fluid state updates only on its next tick.

### Battering ram

- Bones: `battering_ram`, `beam` with `projectile_slot` at the front of its head (18 px high, 43 px in front),
  `rope_front`/`rope_back`, `wheels_front`/`wheels_back` (radius 6 px).
- Animations: `reload` (3 s, beam pulled back, held) and `fire` (0.875 s, the beam swings out, farthest at 0.25 s by
  4.56 px, `STRIKE_REACH`, bounces back to rest). `launchSeconds(0.25)` is the strike, `fireSeconds(0.875)`.
- No ammo (no ammo tag), no ammo seat, no propellant, `ReloadSounds.ROPE` reload sounds, `prepareShot` always true (no dry shot
  message). The gunner (and the first-person camera at the eyes) stands 3 blocks behind the origin and 9.5 px left,
  between the left side beam (inside at 15 px) and the beam of the ram (4 px), looking past the beam through the open
  back of the frame.
- Rolling forward stops when `projectile_slot` would enter a block's collision box (`canRoll`, one block read per
  tick only while rolling forward), so the head stops at the wall.
- Strike (`strike`, server, once per shot): nothing without a gunner in the level.
- Mobs and players (`strikeEntities`, also for an adventure gunner): every alive, non-spectator `LivingEntity` except
  the ram's passengers whose hitbox meets the head's path: a box turned with the ram from the back of the head at rest
  (`projectile_slot` - `HEAD_LENGTH` 8 px) to the swung out front, `HEAD_HALF_SIZE` (4 px) to each side and up and
  down. One `getEntitiesOfClass` per strike in the world-aligned box around it, then each candidate is checked exactly
  (`headPathHits`: heights compared, then a separating axis test across the ground on x, z, the facing and its side).
  Each takes `strikeDamage` (config, default 20) as `obsidia_siege:battering_ram` (`ModDamageTypes.BATTERING_RAM`, direct entity the ram,
  causing entity the gunner, so armor, shields, PvP rules and hurt cooldown apply; exhaustion 0.1, scaling like a
  melee hit; death messages `death.attack.obsidia_siege.battering_ram` and `.item`) and, when hurt, knockback
  `STRIKE_KNOCKBACK` (1) along the facing.
- Blocks (`findStruckBlocks`; damaged only for a gunner who may build, not in adventure). The area is a face across
  the facing, turned with the ram exactly (no snapping to a horizontal direction): a 4x4 square of points
  (`STRIKE_SIZE`) one block apart with a column of 2 (`STRIKE_SIDE_HEIGHT`) centred on each side, rows 4, 6, 6, 4
  from the bottom; its bottom row at the wheels' height (`floor(y)`), its middle on the beam, so the hole lies evenly
  around the ram. From each point a line runs along the facing from the front of the hitbox (half its width from the
  origin) to `STRIKE_DEPTH` (2) blocks beyond the swung out head (`projectile_slot` + `STRIKE_REACH`) and finds the
  first block on it with a collision shape (`findFirstSolid`, grid traversal: every block the line touches, none
  skipped, at most 7 reads per line). Blocks without a collision shape (plants, torches, fluids) are passed; a block
  two lines meet counts once. Starting at the hitbox, blocks left under the beam between the hitbox and the head are
  found instead of being skipped or climbed by the wheels (which shifted the area a row up).
- The found blocks the head reaches are struck, and the hole spreads from them (`spreadFromImpact`): every found
  block touching a struck one by a face, edge or corner is struck too, repeated until nothing is added (positions
  only, no block reads). So a ram against a wall at an angle hits its whole stepped face, a corner wall joined to the
  struck one is hit too, while a block standing apart behind the wall, found by a line passing beside it, is left
  alone. Nothing happens unless some line finds a block the head reaches (a ram short of a wall swings in the air;
  a strike that hits neither an entity nor a block plays one deep `PLAYER_ATTACK_SWEEP`, pitch 0.5).
- Struck blocks take one `BlockDamage` hit and on the `hitsToBreak`-th (config, 1..10, default 3) break with
  `destroyBlock(pos, false, gunner)` (no drops, vanilla break particles and sound); unbreakable blocks (hardness < 0)
  stop their line and pass the hole on but take nothing; blocks where `mayInteract` is false (spawn protection, world
  border) are skipped. A strike that hits an entity or touches a block plays `ZOMBIE_ATTACK_WOODEN_DOOR`; one that
  touches a block also sends one `sendParticles` of it. The area lies in the ram's chunk or its neighbours, which are
  always loaded.
- Recipe (counted): 2 beams, iron block, 2 beams; iron ring, 2 ropes, iron ring; 2 wheels, 4 beams, 2 wheels.

### Mantlet

`MantletEntity` is an unarmed `SiegeWeaponEntity`: a wheeled wooden shield two players hide behind.

- Bones: `mantlet`, `wheels` (pivot on the wheel pins, 3.5 px high, radius 3.5 px). No animations (empty animation
  file).
- No ammo, no ammo seat, no propellant. 200 health, break hardness 3.
- The gunner stands on the ground (`seat(9 px, 0.6, -6 px)`: feet on the ground, eyes 25.9 px high, at the slit
  25..27 px) behind the wall, 6 px left of the middle, clear of the pole, so a second player fits on the right on
  foot; the first-person camera is moved 6 px right and 5 px forward (`cameraOffset`), into the middle of the slit,
  4 px behind the origin.
- Hitboxes: the wall (with the slit frame, cleats and the upright pole) and the two wheels solid, the slanted pole
  and the handle `not_solid`, so the players behind walk over them; arrows hit the wall, also in the slit.
- Explosions: like a held shield the mantlet stops explosions, but only for what it covers. An entity takes no damage
  from an explosion when the segment from the explosion centre to the middle of its box passes through a solid hitbox
  (wall or wheel) of a mantlet other than itself (`MantletEntity.shieldsFrom`, core `EntityShape.crossesSolid`);
  beside the wall, in front of it or behind it with the explosion behind too, nothing is stopped. The knockback stays,
  as with a shield. Server only (`ExplosionMixin` wraps `shouldDamageEntity` in `Explosion.explode()`, on 1.20.1 the
  `Entity.hurt` call there, one check per
  entity). Away from shaped entities the check is one chunk lookup per hit entity. The mantlet itself takes explosion
  damage as before.
- Recipe (counted): planks (2 per cell), iron ring, planks; 3 planks (2 per cell); wheel, wooden beam, wheel.

### Cloud ladder

`CloudLadderEntity` is an unarmed `SiegeWeaponEntity` and an `AdjustableWeapon`: a wheeled cart carrying a two-part
ladder whose upper part slides out along the lower one.

- Bones: `cloud_ladder`, `wheels_front`/`wheels_back` (radius 6 px, like the ram), `ladder`, `ladder_top`, `winch`,
  `pulley`, `rope`. Animation `animation.cloud_ladder.extend` (5 s, held): `ladder_top` slides out by
  `EXTENSION_PIXELS` (54) along the ladder, the winch and the pulley turn, the rope shortens.
- No ammo, no ammo seat, no propellant. 160 health, break hardness 4. The gunner stands on the ground behind the cart
  on its left, 44 px behind (clear of the push bar) and 23 px left of the origin (`seat(44 px, 0.6, -23 px)`), and looks up and down freely (`pitch(-90, 90)`; no pitch bone, so the pitch changes nothing on the
  model).
- Length: the extension, 0 (folded) to 1 (slid out by 54 px). The gunner holds `increase` (E) to slide the upper part
  out and `decrease` (Q) to slide it in (`ModKeyMappings.INCREASE`/`DECREASE`, key names generic for any adjustable
  part). The client (`SiegeWeaponControls.tickAdjusting`) sends the held direction (1, -1, 0; 0 also while a screen is
  open) only when it changes (`AdjustSiegeWeaponPayload`), so nothing is sent while a key stays held; while it rides
  an `AdjustableWeapon` in the gunner seat, presses of vanilla mappings bound to the same keys (inventory, drop) are
  dropped. The server (`adjust`, gunner only) changes the extension every tick by `lengthChangeSpeed` (settings,
  blocks per second along the ladder) and stops at 0 or 1, when the direction becomes 0, when the gunner who started
  it no longer rides in the gunner seat and when the ladder dies. On autopilot (load test) without a gunner it slides
  out and in by itself, resting `AUTOPILOT_HOLD_TICKS` (20) at each end.
- Sync: `DATA_EXTENSION` (the extension where a change started or stopped), `DATA_LENGTH_CHANGE` (direction) and
  `DATA_LENGTH_CHANGE_STEP` (extension per tick from the settings, set on change); each client changes its own copy
  by them every tick and takes the synced extension whenever it or the direction arrives, so every player sees the
  ladder move alike with only the vanilla network delay. While it moves, `getAddEntityPacket` refreshes
  `DATA_EXTENSION` for a new tracker. Saved as `Extension`; after loading it is not moving.
- Sounds (`playSlideSounds`, clients only, from their own extension, nothing sent): on the first tick of sliding
  (so the sound starts with the movement) and each time the change of a tick passes a rung (`RUNG_SPACING_PIXELS`,
  8 px) a `CROSSBOW_LOADING_MIDDLE` ratchet (pitch 0.9 out, 0.7 in); reaching either end a
  `SCAFFOLDING_PLACE` thud. A synced extension taken between ticks is never heard.
- Model: `CloudLadderAnimator` (subclass of `SiegeWeaponAnimator`, a renderer constructor takes the animator) starts
  the extend animation once and seeks it every frame to the extension interpolated between client ticks
  (`getExtension(partialTick)`).
- Hitboxes: the pose key adds the extension; `poseModel` stands the extend animation at it, so the rails of the upper
  part are met where they are (server from its own extension, clients from theirs). Each part is one solid box from
  the outer face of one rail to the other with the rungs between them, so players walk on the ladder.
- Recipe (counted): 2 beams, 4 ladders, 2 beams; iron ring, 2 ropes, iron ring; wheel, 4 beams, wheel.

## Projectiles

- `SiegeProjectileEntity` (`AbstractArrow`) is the base of every siege projectile: exact velocity sync, client
  position handling, saved velocity, hits its own weapon and its riders once it has left them (vanilla `leftOwner`),
  `getTailOffset()` (origin to tail, puts the tail on `projectile_slot` while loaded and at launch). Projectile entity types use `updateInterval(20)`.
- Hitboxes (`ModEntities` sizes, `getHitboxDrop()` lowers the box below the position, `makeBoundingBox`): every model
  projectile's box covers its whole model at rest and goes no farther than its outermost faces (width the larger of
  its length and breadth, height its height; centred on the model's centre, which the renderer puts on the
  position), except the ballista arrow (only the arrowhead, 4 px centred on the position, which the tip leads by
  2 px) and the bola (4 px around the knot in its middle). Vanilla arrows fired from the ballista keep the vanilla
  0.5 box. The render distance does not follow the box: every siege projectile is drawn as far as a vanilla arrow
  (`shouldRenderAtSqrDistance` with `RENDER_SIZE` 0.5).

| Entity | Gravity (blocks/tick², arrow 0.05) | Tail offset | Hitbox | Tracking |
|---|---|---|---|---|
| `BallistaBoltEntity`, `BallistaArrowEntity`, `BallistaBolaEntity` | 0.0125 (`GRAVITY`, 4x slower than an arrow) | bola 4.75 px | bola 4 px | 8 chunks |
| `CannonBallEntity`, `CannonSmokeShellEntity`, `CannonGrapeshotEntity`, `MultiBarrelCannonBallEntity` | 0.01 | 2, 2, 1, 1 px | shell 4 x 5.25 px, pellet and small ball 2 px | 8 chunks |
| `CatapultBoulderEntity` and everything else the catapult throws (`CatapultBoulderEntity.GRAVITY`) | 0.0335 | boulder 5, fragment 2.25, bundle 5, fire pot 3.5, beehive 5 px | fragment 5.25 x 4.25, bundle 10.25 x 9.5, fire pot 7 x 10, beehive 10 px | 10 chunks |

- Launch speeds and aim distances are constants of the weapon classes, not settings (`getAimDistance()`):
  `BallistaEntity.BOLT_SPEED` 5, `CannonEntity.BALL_SPEED` 3.5, `MultiBarrelCannonEntity.BALL_SPEED` 3, `CatapultEntity.MIN_THROW_SPEED`/`MAX_THROW_SPEED`
  0.85 and 3.72 blocks/tick; `AIM_DISTANCE` 128 for the ballista and cannon, 192 for the catapult. Speed and gravity
  together set the maximum range on flat ground at the highest elevation (ballista about 415, cannon about 283,
  catapult 192 blocks) and how far below the crosshair a ballista or cannon shot sinks: the weaker the gravity, the
  smaller the drop and the longer the range.
- Damage in health points (config): vanilla arrows 14, ballista arrow 24, bola 4 (`BallistaEntity.baseDamageFor`),
  cannon ball 30 on a direct hit, smoke shell 10, each grapeshot pellet 4 (`CannonEntity.baseDamageFor`), small
  cannon ball 12 (`MultiBarrelCannonConfig.ballDamage`, no explosion), catapult
  boulder 35 (`CatapultEntity.baseDamageFor`), each stone bundle fragment 10, fire pot 10, beehive 10. Every siege
  projectile, vanilla arrows fired from the ballista included, deals exactly its base damage, the configured value,
  whatever its speed and without the critical bonus (`AbstractArrowMixin` wraps `Entity.hurt` in
  `AbstractArrow.onHitEntity`).
- A direct hit of any siege projectile made from the mod's own ammo (`SiegeProjectileEntity.isModAmmo()`, false only
  for vanilla arrows fired from the ballista, `BallistaBoltEntity`, which shields block as before) deals the arrow
  damage as `obsidia_siege:siege_projectile` (`ModDamageTypes.SIEGE_PROJECTILE`, swapped in for
  `DamageSources.arrow` by `AbstractArrowMixin`): the vanilla arrow type (death message `death.attack.arrow`,
  exhaustion 0.1, same scaling, in `is_projectile`, `panic_causes`, `always_kills_armor_stands`, the last two not on
  1.20.1) that is also in
  `bypasses_shield`, so shields never block or deflect it. Explosions and other effects after the hit keep their own
  damage types, so shields still block them.
- Breaking ammo: the fragment, bundle, fire pot, beehive, smoke shell, grapeshot and small cannon ball act on their first hit on the
  server and vanish, never picked up; a hit entity first takes the arrow damage.
- Stuck arrows and pickup: vanilla counts the stuck arrows of every living entity an arrow hits up;
  `SiegeProjectileEntity.onHitEntity` sets the count back unless the projectile `leavesStuckArrow()` (only the bolt).
  Only projectiles that `canBePickedUp()` (the bolt and the bola) keep the pickup state vanilla gives an arrow shot by
  a player; every other one is `Pickup.DISALLOWED` (`setOwner`), so a projectile a target refuses and that stops dead
  is never dropped as its ammo item besides exploding, shattering or breaking apart.
- Velocity: vanilla motion packets clamp each component to 3.9 blocks/tick and loading zeroes saved components above
  10, so the exact velocity is synced through synced data (clamped motion packets ignored) and saved as
  `BoltVelocity`.
- Client positions: server positions arrive older than the client simulation, so `lerpTo` skips a position behind
  the client on its trajectory (no snap back), also for 10 ticks after sticking (a fast bolt sticks before the launch
  position arrives), and the velocity sent after a skipped position is skipped too. Received rotations are never
  applied (rounded down by up to 1.4 degrees); rotation is derived from velocity like on the server, also for a stuck
  arrow, which keeps the leftover of its last move as velocity.
- On a client a block hit stops an explosive projectile and the `ThrownPassengerEntity` like a vanilla arrow
  (`super.onHitBlock` client only), so nothing flies into the block before the server removes it.

### Ballista projectiles

- `BallistaBoltEntity`: vanilla arrows fired by the ballista; keeps the arrow item (tipped and spectral effects,
  returned on pickup); clients build the potion particle once when the synced ammo arrives (`updatePotionParticle`).
  Lying in a block it disappears after `GROUND_LIFETIME_TICKS` (600, 30 s, half of a vanilla arrow's minute; vanilla's
  own saved counter read through `AbstractArrowAccessor`), so a bombardment does not fill the entity sections every
  search walks. `BallistaArrowEntity` extends it with an AzureLib model.
- `BallistaBolaEntity` (ballista ammo `ballista_bola`, AzureLib, falls like a bolt so the ballista aims it alike;
  drawn by `GeoProjectileRenderer` lowered by 0.5 px). Lying on the ballista it is folded (the rest pose, never wider
  than the trough); its animator (`BallistaBolaAnimator`, client only) plays `animation.ballista_bola.fire` once (the
  ropes unfold while it starts spinning) and then loops `animation.ballista_bola.spin`, from its first tick on, so a
  never-ticked loaded dummy stays folded.
  - Only a direct hit on a rider throws them off; a hit on what they ride (a mount, a boat, a siege weapon) is a hit
    on that entity, not on the rider.
  - It only hurts what it can tie: humanoids of the `obsidia_siege:entangleable` entity type tag
    (`ModTags.ENTANGLEABLE`: player, zombies, skeletons, piglins, illagers, villagers, witch, enderman; data packs add
    more), a rider of the tag (`canWrap`, a rider is never on the ground) or anything else of the tag standing on the
    ground (`canEntangle`). That entity takes `bolaDamage` (default 4; stuck arrow count set back, hit sound
    `CHAIN_HIT`), a rider is thrown off (`stopRiding`), and it gets `ModMobEffects.ENTANGLED` for `entangleSeconds`
    (default 30, 1..60, no particles, icon shown); the bola is used up. One bola never ties more than one entity.
  - Anything it cannot tie (also a vehicle without living riders or any other non-living entity) and any block take
    no damage: the server plays the hit sound, drops the bola as an item and removes it (a client stops it at a block
    and plays `CHAIN_HIT` itself). The item drops for every pickup state but `Pickup.DISALLOWED`, so also for a bola
    fired from creative mode (`CREATIVE_ONLY`).
- `EntangledEffect` (`obsidia_siege:entangled`, harmful): never vanilla slowness; it adds one permanent
  `MOVEMENT_SPEED` modifier (`ADD_MULTIPLIED_TOTAL`, minus `entangleSlowdown` percent, default 70, 0..100, read when
  the effect starts) that vanilla removes when it ends; flying speed and everything else stay untouched, so mods with
  their own movement are not affected. The amplifier is ignored. An entangled entity cannot jump (`LivingEntityMixin`
  and, before the player override counts the jump, `PlayerMixin` cancel `jumpFromGround`) and cannot get on anything
  (`EntityMixin` refuses `canRide`, so mounts, boats, minecarts and siege weapons; forced riding skips it like every
  vanilla check); both run on every side from the synced state, so the local player is stopped too.
- Entangled state for rendering: vanilla sends effects only to the entity itself and its riders, so
  `LivingEntityMixin` adds one synced boolean to every living entity (defined in `LivingEntity`'s static initializer,
  so subclass ids stay unique), set by the server in `onEffectAdded` / `onEffectRemoved` and after loading
  (`readAdditionalSaveData`, effects are loaded without `onEffectAdded`); read through `EntangledEntity`. Sent only
  when it changes and, as a non-default value, to new trackers. Not entangled: one synced value read per frame.
- `EntangledLayer` (`EntangledLayer.forRenderer`, added to every `LivingEntityRenderer` by the loader part; on
  Fabric by `LivingEntityFeatureRendererRegistrationCallback`) draws, in model space (pixels, y down, ground at 24), two rope
  loops at 2.5 and 5 px above the ground (0.5 px rope like the bola's, right on the legs, 1 px off them with boots
  and 0.5 px with leggings only, so armor does not cover them; front and back ropes reach the corners, the sides end
  at their inner faces) and three weights like the bola's (1 px core, 0.5 px nubs 1.5 long) right against the outside
  of the lower loop at its height (front, side, back), boxes built in code, `textures/entity/entangled.png`
  (`RenderType.entityCutoutNoCull`).
  - The loops tie two legs, found by their shape in any humanoid model (`HumanoidModel`, `IllagerModel`,
    `VillagerModel`; `EntityLegs`, worked out once per model from the rest pose and kept): parts from
    `HierarchicalModel.root()` or the body parts of an `AgeableListModel` (core `AgeableListModelAccessor`,
    `ModelPartAccessor`), not turned in the rest pose nor under a turned part, reaching the lowest point of the model
    (0.5 px), at least 2 px tall and at least 0.8 times as tall as wide (a player's trouser layers count too). Loops
    are measured from the cubes of the visible leg parts where they are now (a crouching player's shifted legs);
    babies of an `AgeableListModel` are scaled like its body.
  - `LivingEntityRendererMixin` cuts the step right after `setupAnim`: every leg keeps `EntityLegs.STEP_SHARE` (0.3)
    of its turn away from the rest pose (position kept), so the legs still move a little; the pace needs no change,
    vanilla drives the walk by the distance moved, so it slows with the `entangleSlowdown` and stops at 100.
  - No ropes for a model whose legs cannot be found, riding and invisible entities, and non-`LivingEntityRenderer`
    renderers (AzureLib or GeckoLib mobs of other mods).

### Cannon projectiles

- `ExplosiveProjectileEntity`: base of projectiles exploding on hit, `CannonBallEntity` and `CatapultBoulderEntity`;
  model centre on the entity position (`ExplosiveProjectileRenderer` gets its height). On its first hit it explodes
  on the server with TNT power 4 and vanishes, never picked up. The centre is the impact point (block: where the path
  meets it, pulled back by the tail offset; entity: where the path enters the hitbox grown by 0.3), since arrows
  handle a hit before moving. `ExplosionMixin` (tail of `Explosion.explode()`, `limitBlocksToBlow`) drops the air
  vanilla lists along the rays, then keeps the `craterBlocks` of TNT's blocks closest to the centre
  (`getCraterBlocks`, 1..50, default 12; never more than TNT at that spot); entities get TNT's damage and knockback;
  clients get the reduced list. The destroyed blocks drop with decay, as TNT under the `tntExplosionDropDecay` game
  rule, whatever the rule says (`LevelMixin` in the siege mod, `getDestroyType` in `Level.explode`, only for an
  `ExplosiveProjectileEntity` source), so a bombardment does not cover the ground with items.
- `CannonSmokeShellEntity` (AzureLib): each client adds one vanilla `SMOKE` particle at its tail every tick in
  flight. On its hit (`smokeShellDamage`, default 10, for an entity) it bursts and leaves a `CannonSmokeCloudEntity`
  with radius `smokeRadius` and duration `smokeSeconds`, centred where the path enters the hit entity's hitbox or
  0.01 in front of the hit block face. No entity event: the cloud plays the burst.
- `CannonGrapeshotEntity` (AzureLib): a hit entity's `invulnerableTime` is cleared first, since the pellets of one
  shot arrive together and otherwise only the first would count (vanilla arrow hit sound). A block only stops it: no
  block is broken, the server sends nothing, each client stops it and plays `CHAIN_HIT` itself. The server removes a
  pellet after `MAX_AGE` (40) ticks of flight, so stray pellets never pile up.
- `MultiBarrelCannonBallEntity` (AzureLib, `GeoProjectileRenderer`): no explosion, no broken blocks. An entity takes
  the arrow damage (stuck arrow count set back), a block only stops it (each client stops it and plays `CHAIN_HIT`
  itself, the server sends nothing); it vanishes on its first hit and is never picked up.
- `CannonSmokeCloudEntity` (no model, `NoopRenderer`, tracking 10 chunks, `updateInterval(Integer.MAX_VALUE)` like a
  vanilla area effect cloud: it never moves): a ball of smoke of radius `smokeRadius` around its position that lasts
  `smokeSeconds` (default 30, 1..60).
  - Synced data, set once: `DATA_RADIUS`, `DATA_DURATION` (ticks, for the fresh check) and `DATA_END_TIME` (game time
    it ends), so a late client knows them; saved as `Radius`, `Duration` (missing: `DEFAULT_DURATION_TICKS`, 600) and
    `TicksLeft`. Its `tick` skips the vanilla entity tick.
  - Server: removed at the end time; every `BLIND_INTERVAL` (10) ticks one `getEntitiesOfClass(LivingEntity)` over the
    box around it gives every alive non-spectator whose eyes are within the radius blindness for `BLIND_TICKS` (30, no
    particles, icon shown; at least the 20 ticks vanilla needs for the full fog until the next check), so it lasts
    while they stay and up to 1.5 s after they leave.
  - Client: smoke only from the synced values, no packets. A cloud at most `FRESH_TICKS` (10) old on its first client
    tick plays the pop (`FIREWORK_ROCKET_BLAST`) and hiss (`FIRE_EXTINGUISH`) and bursts out of its centre; an older
    one fills in place without sounds. Puffs alive at a time: the sphere volume times `PUFF_DENSITY` (0.175), at least
    `MIN_PUFFS` (8): about 90 at radius 5, 375 at 8; the first ones are added over `START_TICKS` (5) ticks, never all
    in one frame; they live `PUFF_MIN_LIFE`..`PUFF_MAX_LIFE` (120..200 ticks) and are kept by adding as many per tick
    as die on average; every life is cut to the ticks the cloud has left and none are added in the last
    `PUFF_LAST_LIFE` (40), so the smoke stays dense to the end and vanishes with it. A puff goes to a random point in
    the sphere that is not inside a block with a full collision shape (up to 4 tries, one block read each).
  - Puffs are the `obsidia_siege:smoke_cloud` particle (`ModParticles.SMOKE_CLOUD`, `ObsidiaPlatform.particleType(true,
    ...)`, on Fabric `FabricParticleTypes.complex` with `SmokeCloudParticleOptions(size, lifetime)`: always spawned, whatever the camera distance and the
    particle setting, so every player sees the same cloud; `SmokeCloudParticle`): vanilla campfire smoke sprites
    (`particles/smoke_cloud.json`), `PUFF_MIN_SIZE`..`PUFF_MAX_SIZE` (3.0..4.8 blocks) wide, dark grey (tint
    0.35..0.45), opaque (`PARTICLE_SHEET_OPAQUE`: the sprites have only fully transparent and fully opaque pixels,
    which are cut out; shader packs draw translucent particles in their own pass where the smoke turns see-through, so
    never draw it translucent and never fade it by alpha), appearing by growing from 30%
    over 10 ticks and vanishing by shrinking over the last 20, no gravity. A burst puff flies from the centre to its
    point, slowed by `PUFF_FRICTION` (0.8) per tick, and stops at blocks; a still puff no longer moves or checks
    collisions.

### Catapult projectiles

- `CatapultStoneFragmentEntity` (AzureLib): an entity takes the arrow damage (hit sound `STONE_HIT`); a block: 1 to
  `MAX_BROKEN_BLOCKS` (3) blocks at random are destroyed without drops (`destroyBlock(pos, false, owner)`): the hit
  block, then the blocks the flight line enters behind it up to `BREAK_DEPTH` (3) blocks
  (`BlockGetter.traverseBlocks`), air skipped; the first block it may not break stops it. It breaks only what TNT can
  (`canBreak`): within the build height and max(block, fluid) blast resistance below `MAX_BLAST_RESISTANCE` (TNT's
  strongest first step: 4 * 1.3 / 0.3 - 0.3, about 17; obsidian, water, waterlogged blocks no). No protection checks,
  like TNT.
- `CatapultStoneBundleEntity` (extends the fragment): flies and hits like a fragment until the first server tick it
  no longer rises (`split`): then `FRAGMENTS` (8) `CatapultStoneFragmentEntity` appear at its position with its
  velocity, owner and base damage plus a horizontal push evenly spread over a disc of radius `fragmentRadius` / ticks
  flown, so they land about that far around its landing point whatever the throw; it is removed. One entity event
  (`SPLIT_EVENT`): each client plays the leash break sound and stone particles.
- `CatapultFirePotEntity` (AzureLib): does not burn in flight. On its hit it shatters; the splash starts in the block
  the path enters the hitbox in (entity) or in the block in front of the hit face (block). The start (or the block
  above it if not open) drops to the ground.
  - `splash` spreads like a liquid by breadth-first search over open blocks (`isOpen`: replaceable, no fluid: air,
    grass, flowers, fire) within a horizontal disc of radius `fireRadius` around the start: to each of four
    neighbours, an open one drops down to the ground (lower ground, steps, cliffs, at most `FLOW_DEPTH` 8 below the
    start, deeper is skipped), a blocked one is climbed by one block if the block above is open and at most
    `CLIMB_HEIGHT` 1 above the start; walls and higher ground stop it. Work once per throw: at most the open blocks of
    the disc plus 8 reads to fall each.
  - The start always catches fire, every other splashed block with `FIRE_CHANCE` 0.6 (`BaseFireBlock.getState`, only
    where it `canSurvive`, flags `UPDATE_ALL_IMMEDIATE` like a fire charge); every entity whose feet are in a splashed
    block or in the block under one burns `ENTITY_BURN_SECONDS` 8 at once (one entity query over the box of the
    splash). Every kind of entity burns, on purpose without a class filter: mobs and players, and also dropped items,
    experience orbs, armor stands, vehicles and siege weapons lying or standing there; vanilla fire immunity
    (netherite items, fire-immune mobs) keeps working.
  - One entity event (`SHATTER_EVENT` 64): clients play the pot shatter and fire charge sounds, terracotta and flame
    particles; fire blocks arrive as block changes.
- `CatapultBeehiveEntity` (AzureLib): on its hit it breaks and releases `beeCount` vanilla bees (`releaseBees`) with
  their hitboxes centred up to `BEE_SPREAD` (0.3) sideways from where the path enters the hit entity's hitbox, or in
  front of the hit block face, touching it (half a bee's width or height plus 0.01 out along the face). One entity
  event (`BREAK_EVENT` 64): clients play the grass break and beehive exit sounds and hay block particles.
  - Every bee is angry (`startPersistentAngerTimer`) at the nearest player within `ANGER_RANGE` (16) who is alive and
    neither creative nor spectator (one `getNearestPlayer` for all bees; persistent anger target and target set), or
    at no one yet if there is none, and tagged `HiveBees.TAG` (`obsidia_siege.hive_bee`, saved with the bee).
  - `HiveBees` (`ServerEntityEvents.ENTITY_LOAD`, so also after loading from disk; goals are not saved) gives every
    tagged bee two goals through the core `MobAccessor`: `StayAngryGoal` (priority 0, no flags) restarts the anger
    time whenever less than 40 ticks are left, until the bee stings, so it stays angry until then; a
    `NearestAttackableTargetGoal<Player>` (target priority 2, must see, every 10 ticks on average, only while angry)
    makes it attack any player it sees, not only its anger target (vanilla then makes that player the anger target).
    Otherwise they are vanilla bees: one sting, then calm as in vanilla, no attacks after it, death some time later
    (on average 50 s, at most 60 s after the sting).
  - `StayAngryGoal` also kills (`kill`, the vanilla death every client sees) a tagged bee whose age reaches
    `beeLifetimeSeconds` (cached in the goal and read again only when the settings version changes), so bees that
    never sting do not pile up. The age (`HiveBee`, implemented by `BeeMixin`) is the age saved with the bee
    (`HiveBees.AGE_TAG`, `obsidia_siege.hive_bee_age`, written only for tagged bees) plus its ticks since loading, so
    unloading its chunk does not give it a new lifetime.

## Settings

- Each mod has `config/<mod id>.json` (siege: `SiegeConfig`), a core `ConfigFile` read with Gson. The root class and
  each section (`BallistaConfig`) implement `ModConfig`: field initializers are the defaults, `MIN_*`/`MAX_*` the
  ranges used by `validate()` (`ModConfig.clamp`) and the screen. Integers are `int` fields
  (`ConfigScreen.addInteger`), booleans on/off buttons.
- Weapon sections: every one extends `SiegeWeaponConfig` (`maxHealth`, `breakHardness`, defaults from
  `SiegeWeaponProperties`; shared ranges for inaccuracy, damage, crater blocks; `validateCommon`; screen rows
  `addWeaponSection`). Armed weapons extend `ArmedWeaponConfig` (`reloadSeconds`, `autoReload`; screen rows
  `addReload` after the common ones). Weapons on wheels implement `RollingConfig` (a `rollSpeed` field in blocks per
  second, 0..5, default from the builder's `rolling`, read through `getRollSpeed`/`setRollSpeed`; screen row
  `<weapon>.roll_speed` after the reload rows, `addRollSpeed`): the armed ones (cannon, multi-barrel cannon, catapult, ram) by extending
  `RollingWeaponConfig`, the mantlet and the cloud ladder in `MantletConfig` and `CloudLadderConfig` themselves.
- `SiegeWeaponEntity` reads them through `getConfig()` (`getConfiguredMaxHealth`, `getConfiguredReloadTicks`,
  `getConfiguredAutoReload`, `breakHardness`, the roll speed per tick `getConfiguredRollSpeed`; reload and auto reload
  only from an `ArmedWeaponConfig`, the speed only from a `RollingConfig`), one weapon's own settings through
  overridable getters (`getConfiguredRecoilDistance`, `isAmmoSeatConfigured`).
- An unreadable file is logged and left untouched while the defaults apply; a missing or empty one is created.
- The current settings are an immutable snapshot behind a volatile reference (`SiegeConfig.get()`); the screen edits
  `copy()` and swaps it in with `apply()` (validates and saves). Every change raises `ConfigFile.getVersion()`.
- Settings are read by the logical server only (see `performance-multiplayer.md`). Values clients need are synced
  per entity and set only on change: `DATA_MAX_HEALTH` (`updateMaxHealth`), `DATA_RELOAD_TICKS` (`updateReloadTicks`,
  used by the state machine, ring, sounds and animation speed `properties.reloadTicks()` / configured ticks),
  `DATA_AMMO_SEAT`. A weapon applies them and caches the settings its ticks read (`autoReload`, `breakHardness`, the
  roll speed) in its constructor and again only when the settings version changed (`applyChangedSettings`), so a
  server tick compares one number instead of reading them.
- Reload and fire defaults are in the table of "Weapons"; the builder's `reloadSeconds` must match the `reload`
  animation length. `fireSeconds` covers the whole `fire` animation with its spring (whole ticks at or after its end),
  so the weapon stays `FIRING` and a reload (R or `autoReload`) starts only after it; R pressed while firing is
  remembered on the server (`queuedReloader`, no packet) and starts drawing when firing ends, if that player is still
  the gunner. `launchSeconds` stays the release (0.05 s; the ram's strike 0.25 s).
- Screen layout: every section (`addSection`) is a separate tab, listed in a sidebar on the left (white when selected
  or hovered, gray otherwise, red while it holds an invalid field; a name too long for the sidebar is cut and ends
  with `...`); the list on the right shows only the selected tab's rows, the first of them the tab's name again
  (bold, white, centred), built once per rebuild and kept while other tabs are shown; the selected tab survives resize and reset.
  Sections are split into subsections (`addSubsection`: left, underlined, warm colour). On/off buttons show their
  value green (on) or red (off).
- Sections: one per weapon and one for the repair hammer (only `general`). Every weapon starts with `general` (shared
  key, added by `addWeaponSection`): the common rows, the roll speed, then the weapon's own general settings (cannon
  recoil, spread); then one subsection per projectile or kind of action, holding only its settings: ballista `arrow`
  (regular arrow damage), `ballista_arrow` (ballista arrow damage), `bola` (damage, slowdown, entangle duration),
  cannon `ball` (damage, crater), `smoke_shell` (damage, smoke radius, smoke duration), `grapeshot` (pellet damage,
  spread), multi-barrel cannon (general: recoil, spread) `ball` (damage), catapult `passenger` (cup seat, landing health), `boulder` (damage, crater), `stone_bundle` (fragment damage
  and radius), `fire_pot` (damage, fire radius), `beehive` (damage, bee count), ram `strike` (hits to break, damage). The cloud
  ladder has only `general`, with `lengthChangeSpeed` (0.1..5, default 0.75 blocks per second, how fast the ladder
  slides out and in) after the roll speed. A new setting goes into the subsection it belongs to.
- The screen subclasses the core `ConfigScreen` and lists rows in `addSettings()` (`SiegeConfigScreen`); opened from
  Mod Menu (optional: `modCompileOnly` + `modLocalRuntime`, `suggests`), otherwise the file is edited by hand. On a
  remote server it edits the local file and says the server uses its own.
- Every setting has a label and `.tooltip` in all three lang files of its mod; the title is `config.<mod id>.title`,
  shared texts (reset, range, remote server) are core keys.

## Lang files

- `assets/<mod id>/lang/` with `en_us.json`, `ru_ru.json`, `uk_ua.json`: same keys in the same order, grouped without
  empty lines: item group (core only), items, tooltip lines (`tooltip.<mod id>.<what>`), entities, key mappings,
  messages, death messages, config (general, one block per weapon in the order ballista, cannon, multi-barrel cannon,
  catapult, ram, mantlet, cloud ladder, then the repair hammer), Jade settings (`config.jade.plugin_<mod id>.*`).
- Every item has `item.<mod id>.<name>.desc`: one or two very short sentences saying what the item is and does
  ("Siege weapon. Throws projectiles and players.", "Cannon ammo. Explodes on hit.", "Repairs siege weapons.", "Crafting
  material."); no controls, settings caveats, tacked-on clauses or mechanics; similar items follow the same pattern.
  Every siege weapon, the mantlet and the cloud ladder included, starts with "Siege weapon." ("Осадное орудие.",
  "Облогове знаряддя."), then says what it does and with what; ammo only in general ("Fires projectiles.", "Throws
  projectiles and players."), since the tooltip lists the ammo below; "Breaks walls with a log.", "Lifts onto walls
  with a sliding ladder.").
- Core keys: `itemGroup.obsidia_core`, core items, `key.categories.obsidia_core`, `config.obsidia_core.reset`,
  `.range`, `.remote_server`.
- Messages `message.obsidia_siege.<what>` when shared by all weapons (`no_ammo`, `ammo_not_selected`), otherwise
  `message.obsidia_siege.<weapon>.<what>`; config `config.obsidia_siege.<weapon>.<setting>` plus `.tooltip`.
