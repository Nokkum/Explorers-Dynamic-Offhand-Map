<h1 align="center"> Changelog </h1>

# v3.0.0
- Added `HookGuard`: runs mod hooks safely, logging the first 3 failures per site (with stack trace) and silently skipping the rest; provides `run`, `call` (with fallback), `test` (false on failure), and `failed` for hot loops
- `ExplorerMapClient`: `MapFog.tick()` now wrapped in `HookGuard.run("map fog requests", ...)`
- `ServerEventHandler`: added `SERVER_STOPPED` listener calling `MapTargetWaypoints.reset()`; `BannerMapActions.tick` and `MapTargetWaypoints.tick` wrapped in `HookGuard.run`
- `ExplorerMapApi.BiomeSampler`: biome color provider calls wrapped in try/catch; a failing/`null` provider result is skipped and logged via `HookGuard.failed`, falling through to the next provider
- `ExplorerMapInteractions`: `BannerMapActions.toggle` wrapped in `HookGuard.run("banner use", ...)`
- `AbstractContainerMenuMixin`: both `clicked` injections (before/after) wrapped in `HookGuard.test`/`HookGuard.run`
- `MapItemMixin`: both `onCraftedPostProcess` injections wrapped in `HookGuard.run`
- `MapRendererMixin`: `MapFog.textureFor` wrapped in `HookGuard.call(..., null)`
- `RequestMapFogPayload`: packet handler wrapped in `HookGuard.run`; rate-limit check now also guards against a tick counter that went backwards (`now >= last`)
- `MapTargetWaypoints`: new `reset()` clearing `HANDLED` and `counter`, so a new world's maps don't count as already handled
- `StructureWaypointDetector`: `StructureTags.of(...)` wrapped in `HookGuard.call(..., StructureOverrides.NONE)`
- `explorermap.mixins.json`: `compatibilityLevel` raised from `JAVA_21` to `JAVA_25`

# v2.9.0
- Added `MapFog`: client-side fog for vanilla-drawn maps (held, item frames, tooltips); swaps in the fogged texture when the option is on and the server has the mod
- Added `FogRequestQueue<K>`: tracks known maps, queues missing ones once, retries after a delay, drains in batches; clock injected for testability
- Added `MapRendererMixin`: injects into `MapRenderer.extractRenderState` (TAIL) to replace `renderState.texture` with the fogged texture
- Added `RequestMapFogPayload`: client→server packet listing up to 16 `MapIdentity` IDs; server rate-limits to one request per 4 ticks per player, verifies maps exist, and replies via `SyncDiscoveryPayload.sendTo`
- Added `FogRequestQueueTest`: tests one-shot requests, known maps never asked, cancel on learn, retry-after-delay, batch limit, and reset
- Added `WaypointVisibility`: `isShownOnMap(waypoint, mapLocked)` returns false for player/structure waypoints on locked maps, but keeps banner labels visible
- `CartographyTableScreen`: computes `locked` from the off-hand map; "Insert compass" and "Waypoint" buttons are disabled on locked maps.
- `CartographyTableScreen.signature()`: locked state folded in (`1 << 20`) so the buttons refresh when it changes.
- `ExplorerMapMod`: registers `RequestMapFogPayload`
- `ExplorerMapClient`: registers `MapFog.tick()` on client tick end; calls `MapFog.reset()` on disconnect
- `ExplorerMapConfig`: new `fogOnHeldAndFramedMaps` boolean (default `true`)
- `FullMapScreen`: added `isLockedMap()` helper using `MapLocks.isLocked(mapState)`
- `FullMapScreen`: "Add waypoint" tool is hidden when the map is locked
- `FullMapScreen`: waypoint count display hidden on locked maps
- `FullMapScreen`: waypoint rendering and hit-testing both skip waypoints that fail `WaypointVisibility.isShownOnMap(..., locked)`
- `FullMapScreen.signature()`: locked state folded into the signature (`1 << 20`) so the toolbar rebuilds when it changes
- `FullMapScreen`: "Share discovery" tool hidden on locked maps.
- `MapFog.tick()`: drains fog requests every 10 ticks (in `MAX_IDS` batches), retries silent requests after 30s, and sweeps idle textures every 200 ticks
- `MapFog.reset()`: clears the queue and tick counter, called on disconnect
- `MapFog.markKnown()`: marks a map as having received discovery data; called from `SyncDiscoveryPayload` client handler
- `MinimapHud`: computes `locked = MapLocks.isLocked(rootState)` and skips non-visible waypoints when rendering

- `DeleteWaypointPayload` (server): rejects deletes on locked maps, resyncing waypoints to the player instead
- `InsertWaypointCapacityPayload` (server): ignores requests on locked maps so no compass is spent.
- `SaveWaypointPayload` (server): rejects adding waypoints on locked maps, resyncing waypoints to the player instead.
- `ShareDiscoveryPayload `(server): resolves map state once; rejects sharing on locked maps (nothing to hand on).

- `en_us.json`: added config label and tooltip for `fogOnHeldAndFramedMaps`
- ` explorermap.mixins.json`: added a client mixin list containing `MapRendererMixin`
- `RequestMapFogPayload.register()` / `forgetPlayer()`: payload registration and cleanup on player leave
- `ServerEventHandler`: calls `RequestMapFogPayload.forgetPlayer(playerId)` on disconnect
- `StructureWaypointDetector`: both detection entry points return early on locked maps, so no new waypoints or structure icons are added.
- `TileTextureCache`: entries now track `lastUsed` (nanos); added `sweep(maxIdleNanos)` to release textures idle for 60s

# v2.8.0
- Added `BiomeSampler`: caches biome→provider lookups per sampler pass (using `IdentityHashMap`), so each biome is resolved once, not per pixel; unknown biomes are remembered as `NONE`; built for one pass over a map
- Added `BiomeColorCache`: per-tile cache storing each pixel's biome-adjusted color alongside the map color it was derived from; `isCurrent(index, mapColor)` / `store(index, mapColor, result)`
- Added `BiomeColorCacheTest`: 6 unit tests covering: unknown pixels, reuse for same map color, re-resolve on changed map color, pixel independence, "no change" counting as resolved, and map color 0 not being mistaken for unknown
- Added `BiomeColors`: ready-made biome color providers: `fixed(rgb)`, `blend(rgb, amount)`, `grass()`, `foliage()`, `water()`, `own()` (grass+foliage+water), and `firstOf(...)` to chain providers
- Added `MapColorMath`: vanilla shade arithmetic: `shadeOf(argb, baseRgb)` detects which of the 4 shades (180/220/255/135) a pixel is, `applyShade(rgb, shade)` shades a color, `blend(from, to, amount)` mixes colors with clamping
- Added `MapColorMathTest`: tests shade recognition for grass/foliage/water, rejection of other colors, alpha independence, `applyShade` matching vanilla, biome color taking over the original shade, blend amount and clamping
- Added `PrioritizedRules<S, P>`: thread-safe (`CopyOnWriteArrayList`) registry of scoped rules sorted by priority, then specificity, then registration order; `matching(predicate)` returns applicable providers best-first
- Added `PrioritizedRulesTest`: tests empty state, priority ordering, specificity ordering, priority overriding scope, later registration winning ties, and scope filtering
- `ExplorerMapApi`: replaced `HashMap` with `ConcurrentHashMap` and a `long` with an `AtomicLong` (`GENERATION`).
- `ExplorerMapApi`: added `invalidateBiomeColors()` to bump the generation and force biome colors to be recomputed
- `ExplorerMapApi`: `colorFor` now delegates to a new `sampler(world)` instead of doing per-call registry lookups
- `ExplorerMapApi`: Biome color registration: replaced single `Map<Identifier, Provider>` with a `PrioritizedRules<Scope, Provider>` supporting exact biome, biome tag, and namespace scopes.
- `ExplorerMapApi`: New overloads: `registerBiomeColor(biomeId, priority, provider)`, `registerBiomeColor(tag, ...)`, `registerBiomeColorNamespace(namespace, ...)` (all with optional priority).
- `ExplorerMapApi`: Scope specificity: exact (2) beats tag (1) beats namespace (0) at equal priority; higher priority wins overall; later registration wins ties.
- `TileTextureCache`: added `BIOME_RETRY_NANOS` (3s) constant; `biomeColors` cache is cleared when the integration generation changes
- `TileTextureCache`: tiles rebuild when unresolved biome pixels exist and 3s have passed, to retry as chunks load
- `TileTextureCache`: rebuild now creates a `BiomeSampler` + `BiomeColorCache` per pass; cached pixels are reused, unchanged map colors skip the sampler
- `TileTextureCache`: biome lookup only happens when `world.hasChunk(...)`; otherwise the pixel keeps its map color and is counted as unresolved
- `TileTextureCache`: added fields `biomeColors`, `hasUnresolvedBiomes`, `lastBiomeAttempt`
- `BiomeColors.recolor`: keeps the map's shade while swapping in the biome's own color; returns empty if the pixel isn't that map color.
- `BiomeSampler`: now caches a list of applicable providers per biome kind (`chains`) instead of a single provider, and tries them in order until one returns a color.

# v2.7.0
- Added `ExplorerMapStructureApi`: public entry point for mods to register structure styles, prefix families, hidden structures, and map-decoration→structure mappings.
- Added Javadoc to `ExplorerMapStructureApi` that data-pack structure tags (`#explorermap:hidden`, etc.) override API registrations.7 u 
- Added `Look` record (`type`, `nameKey`, `icon`, `color`) and `look(...)` method: a `typeOverride` replaces the whole look.
- Added `STYLED_TYPES` list of 21 structure types that can be referenced via `explorermap:type/<type>` tags.
- Added `visibility(namespace, path, overrides)` where hidden wins, then show-underground, then the default.
- Added `StructureStyle`: immutable record (type, iconId, color, visibility) with a builder, validation, and helpers `of()`/`hidden()`.
- Added `StructureVisibility`: enum with `SURFACE`, `ANYWHERE`, `HIDDEN`.
- Added `StructureRef`: simple `(namespace, path)` record.
- Added `StructureStyles`: thread-safe registry holding exact styles, sorted prefixes, decoration mappings, and known types; includes `find`, `structureForDecoration`, `isKnownType`, and test-only `clear`.
- Added `StructureApiTest` covering unregistered fallbacks, exact registrations, type borrowing, prefix precedence, hiding, stored-name round-tripping, custom types, decoration mapping, and style validation.
- `StructureIds`: adds namespace-aware `normalize`, `nameKey`, `icon`, `color`, `visibility`, and `structureForMapDecoration`; `typeOfStoredName` now preserves registered custom types.
- `StructureWaypointDetector`: resolves structures via namespace+path, skips `HIDDEN`, applies `SURFACE` depth check only when relevant, and uses the new style-aware lookups.
- `MapTargetWaypoints`: resolves decoration namespace/path, maps decorations to structures via the API, and uses namespace-aware style lookups.
- Extracted `cap()` helper for truncating types to `MAX_TYPE_LENGTH`; `normalize()` now uses it.
- Created StructureOverrides.java
- Record with `hidden`, `showUnderground`, and `type` fields, plus a `NONE` constant.
- Created StructureTags.java
- Defines tags `explorermap:hidden`, `explorermap:show_underground`, and `explorermap:type/<type>` for all `STYLED_TYPES`.
- `of(...)` reads a structure's tags and returns a `StructureOverrides` (first matching type wins; hidden short-circuits).
- StructureWaypointDetector: Reads tag overrides per structure, uses them for visibility, and builds the waypoint from `StructureIds.look(...)` instead of separate name/type/icon/color lookups.
- Data-pack overrides take precedence over mod-registered styles.
- A tag type replaces the entire look (type, name key, icon, color); variants fold like vanilla ids.
- Every `STYLED_TYPES` entry is unique, normalizes to itself, and has its own icon and color.

# v2.6.0
- Added `Items` import and `SPYGLASS_FOV_FACTOR = 0.1` constant.
- When scoping (first-person + using spyglass), vertical FOV is multiplied by 0.1, narrowing rays to the scope cone.
- Added `isScoping()` helper.
- Config: added `MAX_TILES_PER_EXTRA_ITEM = 64`, `tilesPerExtraLockPane` (default 2), `tilesPerExtraCloneMap` (default 4); 0 disables scaling.
- Config `load()` rewritten to read/clamp all three values and rewrite file when keys are missing; addes `readInt()`.
- New `AbstractContainerMenuMixin`: cancels refused cartography clicks before, runs payment cleanup after.
- New `TableCosts`: computes required item count (1 + 1 per N tiles, capped at stack size), refuses underpaid result clicks (pickup/quick-move/throw/swap) with a chat message, deducts extra payment after crafting, handles shift-click bulk crafts.
- Added lang key `explorermap.table.cost`; registers mixin.
- New `TableCostsTest`: vanilla cost, rounding-up scaling, zero disables, stack cap.
- Server tick now calls `MapTargetWaypoints.tick()`.
- `BannerMapActions` uses new shared `MapTiles.covering()` instead of private `tileCovering()`.
- New `MapTiles.covering()`: finds family tile covering a position (edge = 64 × scale).
- Registry: registers 7 new icons (monument, outpost, portal, ship, fortress, treasure, vault).
- New `MapTargetWaypoints`: every 40 ticks converts map decorations on held maps into structure waypoints at real locations, skipping locked maps, handled targets, and duplicates; broadcasts sync.
- `StructureIds.normalize()`: folds ruined_portal/shipwreck/ocean_ruin variants.
- `StructureIds.icon()`: expanded mapping, new icons for many structures.
- `StructureIds.color()`: adds colors for new structure types.
- `New StructureIds.fromMapDecoration()`: maps vanilla decoration ids to structure types.
- `StructureWaypointDetector`: `hasDuplicateWaypoint()` and `uniqueName()` now package-private.
- Lang: added `ocean_ruin` and `map_target names`.
- Added 7 waypoint PNG textures.
- `StructureIdsTest`: updated igloo/unknown expectations; new tests for variant folding, icons, stored names, decoration mapping.

# v2.5.0
- added `BannerLabels`: reserved banner icon IDs, per-position UUID, lodestone large-label tag, name/icon helpers, 128-per-map limit.
- added `BannerMapActions`: toggle banner name on/off a map; periodic tick refreshes labels (removes gone/unnamed, updates renamed/lodestone banners); skips locked maps and unloaded chunks.
- `ServerEventHandler`: registers the tick.
- `ExplorerMapInteractions`: intercepts map-on-banner use, claims click so vanilla doesn't add its own marker.
- `WaypointIconRenderer`: banner labels draw as centered text (2x on lodestone), no icon.
- Lang: 4 new keys. New block tag file with lodestone.
- `ExplorerMapSavedData.copyForRescale` now carries in-bounds waypoints, shares, and allowances to zoomed-out map; drops discovery/expansions.
-`MapEntryData.copyWaypointsOnly`: blank discovery, kept waypoints only.
-`MapLockHook` → `MapPostProcessHook`: now handles both `LOCK` and `SCALE`, split into `carryToLocked` / `carryToZoomedOut`.
- Updated `MapItemMixin` to renamed hook.

# v2.4.0
- Integrated vanilla map locking
- Locking follows vanilla: your off-hand map becomes a locked copy under a new map ID, and one glass pane is consumed. If you hold a stack of the same map, only one is locked.
- Everything the mod stores for the map is copied to the locked one: discovery, waypoints and their shares, and waypoint capacity. Every expansion tile is copied too, so the locked map is a full snapshot. The copies stay out of the shared tile index, so other maps never expand into them.

# v2.3.0
### Security
- Capacity packet checks distance before reading the block.
- Expansion needs a nearby cartography table, has a 1 s cooldown, and the map family is capped.
- Discovery uploads only count pixels near the player.
- System waypoints are only sent for pixels the player has discovered.
- Rejected-packet logs are throttled and sanitized.
- Waypoint bounds match the tile size (64 x scale blocks).
- Rejected waypoint edits, deletes and shares resync the client, so no ghost waypoints.
- Server reads `config/explorermap-server.json` (paper cost), not the client Cloth config.
- Cloth Config is no longer required on dedicated servers.
- Server accepts any well-formed waypoint icon id.

### Waypoints
- Slots and share charges are per player and per map; old shared pools move to current waypoint owners.
- Slots count your waypoints across all expansion tiles.
- Re-sharing a waypoint no longer costs a charge.
- Ops can edit and delete system waypoints.
- The Waypoints x/y counter shows your own waypoints, matching the server.
- Edit screen keeps custom colors; name limit is now 64.
- Sync keeps your own waypoints first when over the limit.
- Waypoints without an id get a stable id across loads.
- Unknown icons are no longer dropped on load.

### Structures
- Fixed structure ids (`village_*`, `mineshaft_mesa`, `mansion`); removed `dungeon` and `jungle_temple`.
- Large structures seen from the side are detected.
- Underground structures no longer get waypoints from the ground above.
- Duplicate check only compares automatic waypoints of the same type.
- Pending-chunk list is saved on change and raised to 16,384.
- Automatic waypoint names are translated per player.

### Maps and expansion
- Expansion tiles now render: the server paints and syncs their colors.
- Cartography table opens with either hand when a map is in the off-hand.
- Framed maps sync discovery and waypoints.
- HD toggle keeps the viewed framed map; framed maps are view-only.
- Shared discovery now reaches the recipient even if others found it first.

### UI
- Toolbar wraps at high GUI scales; cartography panel fits the window.
- Minimap arrows and dimension label stay on screen with small padding.
- Cartography table shows failure messages and refreshes its buttons.
- Expand buttons need a table in reach.
- Removed minimap click-to-open (the cursor is grabbed in-game).
- Translated hard-coded labels.

### Discovery and performance
- Upload interval is real time (3 s) instead of discovery ticks.
- Rays use the vertical FOV and window aspect, with jitter to fill gaps and fewer rays per tick.
- Hit points use the block center; world-to-pixel uses floor.
- Tile grid, canvas and tile lookup are cached.
- Recency fade repaints every 4th tick.
- Biome color lookup is skipped when no provider is registered.
- With fog off, only pixels in range are marked.

### Data and config
- Discovery bitmasks are saved as byte arrays (old saves still load).
- Skipped invalid entries are logged as warnings.
- Config values are clamped on load; added tooltips; removed unused lang keys.
- `expansionPaperCost` moved to the server config.

### Build and cleanup
- Loom pinned to 1.18.4.
- Added unit tests (limiter, tracker, structure ids) and a GitHub Actions build.
- Removed dead code, unused imports, redundant `server.execute()` hops and the redundant use-key loop.

# v2.2.1
1. `hasSynced()`, a flaw introduced by the previous update.
  - `broadcastTo` sent to any player whose synced set contained the map, even if their held map no longer reached it.
  - The exposure is small. `visibleWaypoints` still filters per waypoint, so only system waypoints, the player's own and ones shared with them could go out. System waypoints come from everyone's combined discovery, though, so it was still a real leak and the wrong principle.
  - Fix: broadcasts now require current access through `isAccessibleFrom` on the player's held map, and `hasSynced()` is removed.
  - When a player has no current access, their cached copy of that map is marked stale. The next family sync resends it, so their client doesn't keep an out-of-date copy.

2. non-monotonic acks:
  - The strict out-of-order case can't happen, because acks arrive in the order the server processes uploads.
  - It can happen through a retry: the server acks both copies of a retried upload, a server broadcast then bumps the client's generation, and the second, older ack arrives afterwards and moves the stored value backwards.
  - That caused a redundant upload.
  - Fix: the stored acknowledged generation now only moves forward.

3. the 256-map limit: 
  - The server logs a warning once per player and map when a family is cut off. The old check could also warn when nothing was actually cut off; fixed that.
  - The `maxExpansionTiles` tooltip now says the server synchronizes at most 256 maps per family.
  - I kept the limit at 256.

# v2.2.0
1. A new `SyncExpansionsPayload`, plus `ExpansionFamilySync` on the server. When a player's held map changes or they join, the server walks the expansion family (visited set, 256-map cap, same traversal as the client grid) and sends the expansion links. It sends each map's waypoints and non-empty discovery once per session. Expanding also triggers this for the requester and for anyone whose held map reaches the expanded map.
2. `broadcastTo` now also sends to players whose held map reaches the changed map via `isAccessibleFrom`, and to players who already have that map synced. I added that second condition because each map is sent once per session, so a client that already holds a map must keep getting its updates.
3. One shared `CodecUtil.boundedString`. It rejects oversized values on load and never on save, so a save can't fail on data already in memory. Bounded the two dimension-string fields and the direction name in persistent data, which were the same pattern.

# v2.1.1
1. `ExpansionFailedPayload.Reason`: it now travels as a varint ordinal, the same way`Direction` was changed, so an unbounded string can no longer be read. Out-of-range values are rejected with a `DecoderException`.
2. `Direction.CODEC` (saved data): an unknown direction in a save now returns a decode error instead of throwing. The affected expansion record is skipped, as the other malformed-data checks already do, and the rest of the save loads.
3. Cross-dimension warning in `TileGrid.build`: each expansion that can't be shown in the current dimension is now logged once per session instead of on every grid build. Renamed `resetTruncationReports()` to `resetReportedWarnings()` because it now clears both sets of already-reported warnings, and the disconnect handler in `ExplorerMapClient` calls the new name.


# v2.1.0
1. The waypoint collection codec is now capped at 512 during decode. The server also truncates its list to 512 (with a warning) before sending, because the capped codec would otherwise throw on larger lists. Removed the client-side size check, which could no longer trigger.
2. `Direction` is sent as a single varint ordinal instead of a string, and out-of-range values are rejected.
3. The persistent discovery bitmask now uses existing `CodecUtil.boundedList`, capped at 256 longs.
4. New `DiscoveryUploadLimiter` on the server, per player, using wall-clock time. It enforces an upload-count budget, a byte budget, and a 30 s cooldown after repeated invalid packets (wrong size, no map in hand, inaccessible map). It also has a global cap of 400 uploads per second, and it runs before any map resolution. A client sending at its maximum pace was never throttled in my checks.
5. Persistent waypoint id, name and icon have length bounds, and the owner must be empty or a canonical UUID. Anything else makes that waypoint fail to load and it is skipped. The bounds apply on load only, so a save can never fail on data already in memory. Name, icon and owner lengths are now shared with the network codec, and the network owner limit is 36 instead of 64.
6. The tile limit is a new config option (16–512, default 256) with a tooltip, and a warning is logged once per root map when the grid is cut off. The old code could miss truncation when it stopped exactly at the cap; that case is now detected.
7. Uploads carry a generation number and the server replies with a new `Ack` packet, including when the upload changed nothing. The client retries up to 4 times with backoff (5, 10, 20, then 40 s), then stops until that map's discovery changes again.