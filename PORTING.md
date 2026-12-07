# Porting Guide: MC Phones (Isaac Phone Forge 1.20.1 → Fabric & Paper 1.21.11+)

This document is a detailed technical write-up of how **MC Phones** (remade & ported by **RO4449** from **Isaac Phone 1.12.0** by RowletDev, `isaacphone-forge-1.20.1-1.12.0.jar`, 171 top-level classes, ~31,656 lines of Java) was reverse-engineered, remapped, audited, and ported from **Minecraft Forge 1.20.1** to **Fabric 1.21.11+** and **Paper 1.21.11+**.

---

## 1. Decompilation & SRG → Mojmap Recovery

The shipped Forge 1.20.1 JAR was compiled against Forge's **SRG** runtime names (`m_91087_`, `f_91069_`, etc.).

1. **Decompiler selection:**
   - Initial decompilation with CFR 0.152 produced ~40 syntax artifacts (`** GOTO lbl-1000` and raw `LambdaMetafactory.metafactory` calls).
   - Switching to **Vineflower 1.11.1** (`-dgs=1 -rsy=1 -rbr=1`) produced clean, modern Java 21 source across all 171 classes with zero control-flow artifacts (only two minor switch-expression `yield`/`break` quirks in `GamePage` and `GamesPage`, plus one lambda capture rename in `GroupPage`).
2. **Exact SRG → Official Mojang Mappings (Mojmap) Remapping:**
   - Downloaded Mojang's official 1.20.1 `client.txt` ProGuard mappings and Forge's `mcp_config-1.20.1` `joined.tsrg`.
   - Joined `(obf_class, obf_member, jvm_desc)` from `joined.tsrg` against `client.txt` to construct a 64,225-entry `SRG -> Mojmap` table.
   - Replaced all **3,056** SRG tokens across the decompiled source with **0 unmapped tokens**.
3. **Why Mojmap in Fabric Loom:**
   - Fabric Loom `1.15.5` supports `mappings loom.officialMojangMappings()` directly on Minecraft `1.21.11`.
   - Keeping the codebase in Mojmap avoided translating 31K lines to Yarn, allowing us to focus exclusively on **Forge → Fabric** and **1.20.1 → 1.21.11** API deltas.

---

## 2. Security & Network Audit

Before porting, every import and system call across all 171 classes was audited:
- **Zero** `java.net.*`, `HttpClient`, `Socket`, `ProcessBuilder`, `Runtime.exec`, or dynamic `ClassLoader` usages.
- **No** telemetry, update checks, webhooks, or remote endpoints.
- Benign system touches verified:
  - `ServerAppPage`: opens admin-configured `http://`/`https://` URLs exclusively through Minecraft's `ConfirmLinkScreen`.
  - `Photos`, `Gallery`, `SavedPins`: reads `.minecraft/screenshots/`, `.minecraft/isaacphone/`, and invokes `TinyFileDialogs.tinyfd_openFileDialog` on explicit user upload.
  - `CameraFx`: reflects on `net.irisshaders.iris.api.v0.IrisApi#isShaderPackInUse` to avoid conflicts with shader packs.

---

## 3. Build Toolchain & Project Setup

| Component | Version |
| :--- | :--- |
| Gradle | `9.9.0` |
| Java | `21` (`release = 21`) |
| Fabric Loom | `1.15.5` |
| Minecraft | `1.21.11` |
| Fabric Loader | `0.18.1` (`>=0.18.0` in `fabric.mod.json`) |
| Fabric API | `0.141.7+1.21.11` |
| Simple Voice Chat API | `2.6.27` (`compileOnly`) |
| Plasmo Voice API | `2.1.6` (`server` + `client`, `compileOnly`) |

`fabric.mod.json` declares `"minecraft": ">=1.21.11"`, three entrypoints (`main`: `IsaacPhone`, `client`: `ClientSetup`, `voicechat`: `SimpleVoice`), and the client mixin config `isaacphone.mixins.json`.

---

## 4. Forge → Fabric Loader Migrations

### 4.1 Entrypoints & Items
- **`IsaacPhone`**: Replaced `@Mod`, `IEventBus`, `FMLCommonSetupEvent`, and `BuildCreativeModeTabContentsEvent` with Fabric `ModInitializer` and `ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)`.
- **`ModItems`**: Replaced `DeferredRegister<Item>` / `RegistryObject<Item>` with direct `Registry.register(BuiltInRegistries.ITEM, PHONE_KEY, ...)` using 1.21.2+'s mandatory `Item.Properties.setId(ResourceKey<Item>)`.
- **`PhoneItem`**:
  - Updated `use(...)` return type from `InteractionResultHolder<ItemStack>` to `InteractionResult`.
  - Updated `appendHoverText(...)` to the 1.21.5+ signature `(ItemStack, TooltipContext, TooltipDisplay, Consumer<Component>, TooltipFlag)`.
  - Replaced `DistExecutor.unsafeRunWhenOn(Dist.CLIENT, ...)` with `FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT` + isolated helper class so dedicated servers never load client classes.

### 4.2 Configuration (`SimpleConfig`)
- Replaced `ForgeConfigSpec` (`BooleanValue`, `IntValue`, `ConfigValue<T>`) with a lightweight, JSON-backed drop-in replacement (`com.isacc.phone.SimpleConfig`) storing configs in:
  - `config/isaacphone-server.json`
  - `config/isaacphone-client.json`
- Preserved `.get()`, `.getDefault()`, `.set(...)` (with range clamping on `IntValue`), and `.save()` so `PhoneConfig`, `ClientConfig`, `Admin`, `SettingsPage`, `DndPage`, and `Alarms` worked with minimal edits.

### 4.3 Networking (37 Packets → `CustomPacketPayload` + `StreamCodec`)
Forge 1.20.1 used `SimpleChannel` with integer discriminators and `NetworkEvent.Context`.
- Converted all **37 packet records** (7 C2S, 30 S2C) in `com.isacc.phone.net` to implement `CustomPacketPayload`, each defining:
  - `public static final CustomPacketPayload.Type<T> TYPE`
  - `public static final StreamCodec<FriendlyByteBuf, T> CODEC = StreamCodec.ofMember(T::encode, T::new)`
- Rewrote `Net.java` and added `ClientNet.java` (client-only receiver registration & sender) using:
  - `PayloadTypeRegistry.playC2S()` / `PayloadTypeRegistry.playS2C()`
  - **`registerLarge(..., 1024 * 1024)`** (new in Fabric API 1.21.11) for photo, avatar, video frame, sync, chat, and Pink Bird payloads so large uploads/downloads never hit vanilla packet size caps.
  - `ServerPlayNetworking.send` and `PlayerLookup.tracking(player)` for `Net.toPlayer` / `Net.toTrackers`.
- Replaced ambiguous `FriendlyByteBuf::readUUID` / `writeUUID` method references in `AdminPacket` with explicit lambdas.

### 4.4 Server Events & Voice Integrations
- **`ServerEvents`**: Ported all 10 Forge `@SubscribeEvent` handlers to Fabric API events:
  - `ServerPlayConnectionEvents.JOIN` / `DISCONNECT`
  - `EntityTrackingEvents.START_TRACKING`
  - `ServerPlayerEvents.AFTER_RESPAWN`
  - `ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD`
  - `ServerTickEvents.END_SERVER_TICK`
  - `CommandRegistrationCallback.EVENT`
  - `ServerLifecycleEvents.SERVER_STARTED` / `SERVER_STOPPING` / `SERVER_STOPPED`
- **`SimpleVoice`**: Removed `@ForgeVoicechatPlugin` (registered via `fabric.mod.json` `"voicechat"` entrypoint instead) and switched `FMLPaths.CONFIGDIR` → `FabricLoader.getInstance().getConfigDir()`.
- **`PlasmoHook` & `Voice`**: Switched `ModList` / `FMLEnvironment` → `FabricLoader.getInstance()`.

### 4.5 Client Events & Mixins (`isaacphone.mixins.json`)
- **`ClientSetup` & `ClientEvents`**:
  - Registered `Keys.OPEN` via `KeyBindingHelper.registerKeyBinding` with 1.21.11's `KeyMapping.Category.register(IsaacPhone.id("isaacphone"))`.
  - Registered client resource reload listener via `ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloader(...)`.
  - Registered HUD overlays (`Hud`, `Waypoint`, `Camera`) via `HudElementRegistry.addLast(...)`.
  - Registered tick & disconnect hooks via `ClientTickEvents` and `ClientPlayConnectionEvents.DISCONNECT`.
- **Client Mixins** (replacing Forge-only client hooks):
  - `MouseHandlerMixin`: intercepts `onScroll` for camera zoom when `Camera.active()`.
  - `MinecraftMixin`: cancels `startAttack` / `startUseItem` and intercepts `setScreen(PauseScreen)` while the camera viewfinder is open.
  - `GameRendererMixin`: applies `Camera.fov(...)` in `getFov`, hides the held hand in `renderItemInHand` when `Camera.active()`, and invokes `Camera.afterLevel` + `Video.afterLevel` at the tail of `renderLevel`.
  - `CameraMixin`: applies `Camera.steer(yaw, pitch)` via `@ModifyVariable` on `Camera#setRotation`.

---

## 5. Minecraft 1.20.1 → 1.21.11 API Migrations

### 5.1 Core Renames & Data Layer
- `net.minecraft.resources.ResourceLocation` → `net.minecraft.resources.Identifier` (`Identifier.fromNamespaceAndPath` / `Identifier.parse`) across the entire codebase.
- `net.minecraft.Util` → `net.minecraft.util.Util`.
- `net.minecraft.world.level.GameRules` → `net.minecraft.world.level.gamerules.GameRules` (`level.getGameRules().get(GameRules.ADVANCE_WEATHER)`).
- `ResourceKey#location()` → `ResourceKey#identifier()`.
- `Level#isClientSide` field → `Level#isClientSide()`.
- `ServerPlayer#server` / `serverLevel()` → `player.level().getServer()` / `player.level()`.
- `GameProfile#getName()` / `getId()` → record accessors `.name()` / `.id()`.
- **`PhoneData` (`SavedData` + NBT)**:
  - Migrated to `SavedDataType<PhoneData>` with `CompoundTag.CODEC.xmap(...)`.
  - Updated all 1.21.5+ `Optional`-returning `CompoundTag` getters to `getStringOr`, `getIntOr`, `getLongOr`, `getByteOr`, `getBooleanOr`, `getListOrEmpty`, `getCompoundOrEmpty`, and `UUIDUtil.uuidToIntArray` / `uuidFromIntArray`.
- **`Lost.java` (`ItemStack` NBT → Data Components)**:
  - Migrated `stack.getTag()` / `getOrCreateTag()` to `DataComponents.CUSTOM_DATA` (`CustomData.update(...)`).
- **`PhoneCommand`, `Bird`, `Messaging`, `ServerApps`**:
  - Updated permission checks from integer `hasPermission(2/3)` to 1.21.11's `Commands.hasPermission(Commands.LEVEL_GAMEMASTERS / LEVEL_ADMINS)`, `Commands.LEVEL_GAMEMASTERS.check(player.permissions())`, and `LevelBasedPermissionSet.GAMEMASTER`.
  - Updated `GameProfileArgument.getGameProfiles(...)` to `Collection<NameAndId>`.
  - Updated `ClickEvent` / `HoverEvent` to `ClickEvent.SuggestCommand` / `HoverEvent.ShowText`.
- **`MapPins`, `Swaps`, `WeatherPage`, `MapTiles`, `Poses`**:
  - `ServerPlayer#getRespawnConfig().respawnData()` (replacing `getRespawnPosition` / `getRespawnDimension`).
  - `ClientLevel#getRespawnData().pos()` (replacing `getSharedSpawnPos`).
  - `ClientboundSoundPacket` for notify sounds; updated 12-arg `ServerLevel#sendParticles`.
  - `LevelHeightAccessor#getMinY()` / `getMaxY()` and `MapColor#calculateARGBColor`.
  - `ColorParticleOption.create(ParticleTypes.FLASH, 0xFFFFFFFF)` for camera flash particles.

### 5.2 Rendering, GUI & Input (`1.21.11` Blaze3D / `GuiGraphics`)
- **`GuiGraphics.pose()` (`Matrix3x2fStack`)**:
  - Migrated `pushPose()`/`popPose()` → `pushMatrix()`/`popMatrix()`, 3-arg `translate`/`scale` → 2-arg, and `mulPose(Axis.ZP.rotationDegrees(deg))` → `rotate((float) Math.toRadians(deg))`.
  - Removed obsolete `g.drawManaged(...)` wrappers (`GuiGraphics` batches fills internally in 1.21.11).
- **Textured Quads & `BufferUploader` Removal (`Ui`, `Ink`, `Backdrop`)**:
  - Replaced raw `Tesselator` / `BufferUploader` / `RenderSystem.setShader` calls with `GuiGraphics#blit(RenderPipelines.GUI_TEXTURED, ...)` and `GuiGraphics#blit(Identifier, x0, y0, x1, y1, u0, u1, v0, v1)`.
  - Updated `DynamicTexture` constructors to accept a debug name `Supplier<String>`, removed obsolete `setFilter(...)`, and switched `NativeImage#setPixelRGBA` → `setPixelABGR` / `getPixel`.
- **`PhoneScreen` & `BirdEditor` & `PhoneToast`**:
  - Ported `Screen` input overrides to 1.21.11 event records (`MouseButtonEvent`, `KeyEvent`, `CharacterEvent`, 4-arg `mouseScrolled`).
  - Removed `this.font = ...` assignments (`Screen.font` is `final`) and removed `EditBox#tick()` / `MultiLineEditBox#tick()`.
  - Ported `BirdEditor` to `MultiLineEditBox.builder().setShowBackground(false).setShowDecorations(false)...`.
  - Ported `PhoneToast` from `ToastComponent` to `ToastManager` (`getWantedVisibility`, `update`, `render(GuiGraphics, Font, long)`).
- **Camera, Video & Skins (`Camera`, `Video`, `Faces`, `Ui`)**:
  - Ported `Screenshot.takeScreenshot(...)` to 1.21.11's async `Consumer<NativeImage>` callback.
  - Replaced raw OpenGL framebuffer blitting (`GlStateManager._glBlitFrameBuffer` + `TextureTarget`) in `Video.java` with async `Screenshot.takeScreenshot` + CPU 16:9 downsampling + `DynamicTexture` self-preview.
  - Ported `Video#puppet` to `InventoryScreen.renderEntityInInventoryFollowsMouse(...)`.
  - Ported player skin lookups to `PlayerSkin#body().texturePath()` and `DefaultPlayerSkin.get(id).body().texturePath()`.
  - Ported `Faces.java` away from `GL11` / `NativeImage#downloadTexture` to safe `DynamicTexture` / `ResourceManager` pixel reads + `ImageIO` PNG encoding.

### 5.3 Resource & Data Pack Format (`1.21.11`)
- Moved `data/isaacphone/recipes/phone.json` → `data/isaacphone/recipe/phone.json` and updated to 1.21.2+ recipe schema (plain item string keys, `"result": { "id": "isaacphone:phone", "count": 1 }`, removed Forge `conditions`).
- Moved `data/isaacphone/tags/items/phones.json` → `data/isaacphone/tags/item/phones.json`.
- Added 1.21.4+ client item definition `assets/isaacphone/items/phone.json` and cleaned legacy `overrides` from `assets/isaacphone/models/item/phone.json`.
- Removed legacy 1.20.1 OpenGL shader JSONs under `assets/isaacphone/shaders/`.

### 5.4 Known Graceful Fallbacks
- **`CameraFx` (Post-Processing Filters):** Minecraft 1.21.11 replaced legacy `PostChain`/`EffectInstance` shaders with a new Blaze3D `post_effect` pipeline. `CameraFx.usable()` cleanly returns `false`, which activates the mod's built-in CPU flash fallback without errors.
- **`PhoneFont` (Custom TTF Override):** Minecraft 1.21.11 redesigned `Font`/`FontSet`/`GlyphSource` internals. `PhoneFont` delegates to `Minecraft.getInstance().font`, which natively renders English, Thai, and Unicode cleanly.

---

<sub>(Ported and documented using Antigravity)</sub>
