# MC Phones — Fabric & Paper 1.21.11+

**MC Phones** is a **Fabric 1.21.11+** mod and **Paper 1.21.11+** server plugin remade and ported by **RO4449**, based on [Isaac Phone (v1.12.0)](https://www.curseforge.com/minecraft/mc-mods/isaac-phone) by **RowletDev** (MIT License).

A full in-game smartphone for Minecraft multiplayer servers: call friends, text, group chat, send photos, jump on video calls, share waypoints/live locations, play mini-games, or post on **Pink Bird** (an in-game social feed for your server). When paired with **Simple Voice Chat** or **Plasmo Voice**, you hear each other's real voices on calls, voicemails, and voice notes.

> For a full technical breakdown of how the Forge 1.20.1 mod was decompiled, remapped, security-audited, and ported to Fabric 1.21.11+, see **[PORTING.md](PORTING.md)**.

---

## Requirements

| Requirement | Version |
| :--- | :--- |
| **Minecraft** | `1.21.11` or newer (`>=1.21.11`) |
| **Mod Loader** | Fabric Loader `>=0.18.0` |
| **Fabric API** | Latest for `1.21.11+` |
| **Java** | Java 21+ |
| **Voice Chat *(Optional)*** | [Simple Voice Chat](https://modrinth.com/plugin/simple-voice-chat) `>=2.5.0` **or** [Plasmo Voice](https://modrinth.com/plugin/plasmo-voice) `>=2.1.0` |

> **Important:** The mod must be installed on **both the server and every player's client**.

---

## Installation & Server Setup

### 1. Server Setup

#### Option A: Fabric Server (`1.21.11+`)
1. Download `mc-phones-fabric-1.21.11-1.12.0+1.21.11.jar` from the **[Releases](../../releases)** page.
2. Put the JAR into your Fabric server's `mods/` folder along with **Fabric API**.
3. *(Optional, recommended for real voice calls)* Install **Simple Voice Chat** or **Plasmo Voice** on the server and make sure its UDP voice port is open/forwarded.
4. Start the server once — this generates `config/mcphones-server.json`.
5. *(Optional)* Grant yourself access to the in-game **Admin App** from the server console or as a level 3+ operator:
   ```mcfunction
   /phone admin add <YourPlayerName>
   ```
   Or edit `config/mcphones-server.json` and add your username or UUID to `"admins"`.

#### Option B: Paper Server (`1.21.11+`)
1. Download `mc-phones-paper-1.21.11-1.12.0+1.21.11.jar` from the **[Releases](../../releases)** page.
2. Put the JAR into your Paper server's `plugins/` folder.
3. *(Optional, recommended for real voice calls)* Install the **Simple Voice Chat** Paper plugin (`>=2.5.0`) and make sure its UDP voice port is open.
4. Start the server once — this generates `plugins/MCPhones/config.yml`.
5. Choose whether players must carry a Phone item in `plugins/MCPhones/config.yml`:
   ```yaml
   # true = players must craft or receive a Phone item (/phone give <player>)
   # false = anyone can press Up Arrow to open the phone without an item
   requirePhoneItem: true
   ```
   Run `/phone reload` after changing the config, or toggle `requirePhoneItem` live inside the in-game Admin App.
6. *(Note)* Players still need the **Fabric client mod** (`mc-phones-fabric-1.21.11-1.12.0+1.21.11.jar`) installed to render the phone UI. The Paper Phone item automatically displays the custom MC Phones texture on the Fabric client.

### 2. Client Setup
1. Install **Fabric Loader** and **Fabric API** for Minecraft `1.21.11+`.
2. Put `mc-phones-fabric-1.21.11-1.12.0+1.21.11.jar` into your `.minecraft/mods/` folder.
3. *(Optional)* Install the matching client version of **Simple Voice Chat** or **Plasmo Voice** if the server uses one.

---

## How to Use

### Crafting the Phone
Craft a **Phone** (`mcphones:phone`) on a Crafting Table:

| | | |
| :---: | :---: | :---: |
| Copper Ingot | Glass Pane | Copper Ingot |
| Copper Ingot | Redstone | Copper Ingot |
| Copper Ingot | Iron Ingot | Copper Ingot |

*(Or find it in the **Tools & Utilities** creative tab.)*

### Opening & Basic Controls
- **Open the phone:** Right-click while holding the Phone item, **or** press the **Up Arrow (`↑`)** key (rebindable under *Controls → MC Phones*) while a phone is anywhere in your inventory.
- **Swap numbers quickly:** Right-click another player while holding your Phone to bump/exchange contact numbers.
- **Check your number:** Open the phone (your number is shown in Contacts/Settings) or run `/phone number`.

### The new look
- **Dynamic Island:** the camera cut-out turns into a live-call indicator (tap it to return to the call), and notices drop out of it.
- **Home screen widgets:** a World widget (in-game day, time, sky and biome) and a Notifications widget that switches to favourite contacts when you're caught up.
- **Search:** tap the *Search* pill above the dock, or just start typing on the home screen, to filter the App Library.
- **Control Center:** tap the top-right of the status bar or drag down from it. Quick toggles for Silent, Focus, message Banners and Hide ID, a ringtone switcher, and shortcuts to Camera, Clock, Photos, Maps, Wallpaper and Settings.
- **Liquid Glass styling:** glass dock and widgets, iOS-style toggles, coloured Settings icons, blue message bubbles and two new wallpapers (*Bloom*, the new default, and *Liquid*).
- **Battery = health:** the status-bar battery shows your health and turns red when you're low.

### Upgrading from the old `isaacphone` names
The mod ID is now `mcphones`. On first launch it moves `config/isaacphone-*.json`, `.minecraft/isaacphone/` and the world's `isaacphone*` data to the new names, and old `isaacphone:phone` items turn into MC Phones automatically (Fabric and Paper). You'll need to rebind the open key once if you had changed it.

### Built-in Apps
- **Phone / Calls:** Dial player numbers or service numbers (like `911` / `112`), group calls (up to `maxCallSize`), speakerphone / room mic, mute, and voicemail.
- **Video Calls:** Toggle front (avatar + backdrop) or back (live world view) camera during a call, plus floating reactions.
- **Messages:** 1-on-1 DMs, group chats, message reactions, typing indicators, photo sharing, voice notes, and live location / waypoint sharing.
- **Contacts:** Save friends' numbers, mark favorites (who can bypass Do Not Disturb), or block numbers.
- **Pink Bird:** Server-wide public social feed with posts, replies, likes, profiles, and photo attachments.
- **Camera & Photos:** In-game viewfinder with zoom (scroll wheel), selfie toggle, grid (`G`), HUD hide (`H`), and gallery saved locally under `.minecraft/mcphones/photos/`.
- **Map:** Live terrain map with saved pins, shared locations, and waypoint HUD.
- **Weather & Clock:** In-game biome weather/moon info and customizable in-game alarms.
- **Games:** Challenge other players to in-phone mini-games + Ore Merge.
- **News & Server Apps:** Server announcements and custom admin-defined apps/buttons (commands or web links).
- **Settings:** Ringtone, silent mode, Do Not Disturb schedule, wallpapers, language (`en_us` / `th_th` / `auto`), Celsius/Fahrenheit.
- **Admin App:** Configure server settings live, manage service numbers, view/clear player reports, edit player numbers, and create custom Server Apps.

---

## Commands

| Command | Permission | Description |
| :--- | :--- | :--- |
| `/phone number` | Everyone | Displays your own phone number |
| `/phone lookup <player>` | OP Level 2 | Look up a player's phone number |
| `/phone setnumber <player> <number>` | OP Level 2 | Assign a custom phone number |
| `/phone reports [clear]` | OP Level 2 | View or clear player reports |
| `/phone mute <player> <minutes>` | OP Level 2 | Mute a player from phone messaging/posting (`1–10080` min) |
| `/phone unmute <player>` | OP Level 2 | Unmute a player |
| `/phone post delete <id>` | OP Level 2 | Delete a Pink Bird post by ID |
| `/phone photo reset <player>` | OP Level 2 | Reset a player's profile/face photo |
| `/phone announce <message>` | OP Level 2 | Broadcast a News announcement to all phones |
| `/phone admin list` | OP Level 3 | List players with Admin App access |
| `/phone admin add <player>` | OP Level 3 | Grant Admin App access |
| `/phone admin remove <name>` | OP Level 3 | Revoke Admin App access |

---

## Configuration

### Server Config (`config/mcphones-server.json`)
Key options (all editable in JSON or live via the in-game Admin App):
- `requirePhoneItem` (`true`): Require a Phone item in inventory to use/receive notifications.
- `onlinePlayerList` (`false`): Auto-list all online players in Contacts without trading numbers first.
- `services`: Emergency/service numbers formatted as `number|duty|name` (e.g., `"911|police|Police"`, `"112|medic|Medic"`). Calling one rings online players whose scoreboard tag or team matches `duty`.
- `maxCallSize` (`8`), `roomMicRange` (`6`), `ringSeconds` (`30`), `voicemailSeconds` (`30`), `voicemailsPerPlayer` (`10`).
- `allowVideo` (`true`), `videoFps` (`6`), `videoFrameKB` (`12`).
- `pinkBird` (`true`), `allowImages` (`true`), `maxImageKB` (`96`), `postsKept` (`300`), `uploadsPerHour` (`20`).
- `blockLinks` (`false`), `bannedWords` (`[]`), `logMessages` (`false`).
- `admins` (`[]`): List of usernames or UUIDs allowed to open the Admin App.

### Client Config (`config/mcphones-client.json`)
Stores your ringtone, silent mode, Do Not Disturb window, wallpaper, language, alarms, Celsius/Fahrenheit toggle, and Ore Merge high score.

---

## Privacy & Security
A full source audit confirmed **zero background internet connections, telemetry, update checkers, or external servers**:
- All communication stays strictly between the Minecraft client and the Minecraft server over custom packets.
- The only browser link action is when a player clicks an admin-created URL button in a Server App, which always opens Minecraft's built-in `ConfirmLinkScreen` prompt first.
- Local disk access is limited to `.minecraft/mcphones/` (photos & pins), `.minecraft/screenshots/`, and the OS file picker (`TinyFileDialogs`) only when you choose to upload an image.
- Server data is stored inside `<world>/data/` (`mcphones.dat` SavedData plus `mcphones_images/`, `mcphones_notes/`, and `mcphones_voicemail/`).

---

## Building from Source

```bash
./gradlew build   # or: gradle build (requires Java 21)
```
The compiled & remapped mod JAR will be output to `build/libs/mc-phones-fabric-1.21.11-1.12.0+1.21.11.jar` (and `paper/build/libs/mc-phones-paper-1.21.11-1.12.0+1.21.11.jar` for Paper).

---

## Credits & License
- **MC Phones** remake & 1.21.11+ Fabric/Paper port by **RO4449**.
- Based on **Isaac Phone** by **RowletDev** ([CurseForge](https://www.curseforge.com/minecraft/mc-mods/isaac-phone)).
- Bundled assets licenses in `META-INF/licenses/`: IBM Plex Sans Thai & Space Grotesk (SIL OFL 1.1), Lucide Icons (ISC).
- Licensed under the **[MIT License](LICENSE)**.

---

<sub>(Ported and documented using Antigravity)</sub>
