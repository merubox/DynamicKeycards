# Changelog

[한국어 버전 (Korean version)](CHANGELOG_KO.md)

All notable changes to Dynamic Keycards are documented here.

## 0.2.1

### Added
- **Estate keycards and estate maintenance cards can be reset.** If you lose one, right-click a
  card duplicator twice with a card bound to you to void every estate keycard and estate
  maintenance card of yours. The one in your hand can be bound again.
  - A void card stops glowing, and its tooltip and card readers say that it is void.
- Estate keycard and estate maintenance card tooltips show the owner's name.

### Changed
- **Unlinking a reader with the linker cuts only that reader's own links.** Readers that were
  joined only through it are separated, the same as when it is broken.
- Readers that already share cards through another reader can be linked to each other too, so a
  group can be joined in a loop.
- When two readers are linked, a card removed at either one is refused at both. Linking them
  shows how many registrations and removals they now share.
- The linker has a new recipe: a DK chip with an iron ingot on each side and a lightning rod
  in the top right corner.

### Fixed
- Devices linked to a card reader lost their protection and settings lock while the reader was
  too far away to be loaded.
- A removed card could open the reader again after it was duplicated, or after a linked reader
  was broken.
  - A card that only opened a reader this way stops working after the update. Register it
    again if it should still open.
- A Create Deployer placed by somebody else could be used to make an estate keycard or estate
  maintenance card in their name.

## 0.2.0

### Added
- **Linker.** Links and unlinks devices that are already placed. Right-click two devices
  in either order to link them, or sneak-right-click a linked one twice to unlink it.
  - Start with a card reader, transmitter, or advanced sensor and it stays selected, so a
    whole room of devices can be linked to it in one go.
  - Its screen blinks green while a device is selected, and lights up green when a link is
    made or red when it is refused.
  - While you hold it, lines are drawn between linked devices nearby. Links that involve
    a reader are shown only to people who can maintain that reader.
  - Devices that have lost their link and need linking again get an amber outline.
- **Reader protection.** `/dynamickeycards protect` stops anyone but operators from
  removing the reader you're looking at, along with every device linked to it — by
  mining, explosions, wrench pickup, taking away the block behind it, a Create
  contraption, or a Schematicannon. `/dynamickeycards unprotect` lifts it. With
  Jade installed, protected devices say so.
- **A siren linked to a reader can sound on refusal.** Its settings screen now has
  **On Accept** and **On Refusal**.
- Create schematics now carry a device's registered cards and settings. An adjusted
  detection range turns and mirrors along with the schematic.
- **More config options:** how far you can go before register mode turns off, how far an
  advanced sensor's detection range can be extended, and whether keycards can be duplicated.

### Changed
- **Register mode stays on while you work.** Registering a card, linking a device, or
  resetting the reader no longer ends it. It ends when it is sneak-clicked off, or when
  whoever armed it goes more than 32 blocks away, changes dimension, or logs out.
- **Copies start out unlinked.** However a device is copied — a schematic, `/clone`, or
  Ctrl + pick block in creative — the copy keeps its cards and settings, and the
  original keeps all of its links. A copied sensor or siren that was linked to a reader
  holds on to the settings it had there, ready to be linked again.
- Pistons, flowing water, and Create drills no longer break readers, sensors,
  transmitters, receivers, or sirens.
- An advanced sensor's detection range can also be adjusted while standing inside it.

### Fixed
- A receiver that had been broken or moved could reappear where it used to stand, replacing
  whatever was built there since, the next time its source sent a signal. A receiver linked to
  a different source could still light up for the old one.
- Copying a reader with Ctrl + pick block took the original's linked sensors away from it.
- An advanced sensor linked to a reader didn't notice a card worn in the necklace slot.
- A siren linked to a reader stopped as soon as you left the range of the sensor that had
  opened it, while the reader's signal was still on.

## 0.1.9

### Added
- **Siren.** A rotating warning light that turns for as long as a redstone signal
  reaches it, or for as long as a device it was bound to is running. Hold it and
  right-click a card reader, transmitter, or advanced sensor to bind it before
  placing; plain redstone works on its own.
  - Wrench or maintenance card to open its settings: **Mute**, **Caution**, or
    **Emergency**, plus a **Turn Speed** (0.2s to 3s per revolution) and a
    **Release Delay** that keeps it turning after its input drops.
  - Caution holds a flat mechanical tone for as long as the light turns.
    Emergency climbs and falls away once every two seconds, and carries twice as
    far.
  - It lights the ground around it while running.
- **Cards can be worn.** With Curios or Accessories installed, any keycard, blank
  card, manager card, or member card goes in the necklace slot — including the
  golden and estate keycards. A worn card is drawn on your chest, and walking up
  to a reader and right-clicking it empty-handed passes with the card you have on,
  so you never have to hold it.

### Changed
- With Create absent, a reader or sensor already in Reader-Only Mode now has that
  button locked too, matching the two Create-only modes beside it.
- Right-clicking a card duplicator while standing with a wrench or maintenance
  card is now refused, instead of being taken as a card operation.

### Fixed
- Resetting a reader that was linked to others only wiped its own registrations;
  cards registered on the rest of the group still passed.
- Cancelling a duplication left Jade reporting a copy as still pending.
- Dyed advanced sensors were drawn without face shading, so their sides, top and
  bottom were indistinguishable from the front.

## 0.1.8

### Added
- **Transmitter and Receiver.** A receiver binds to a card reader, an advanced
  sensor, or a transmitter, and reproduces that source's redstone signal at its own
  location, anywhere in the world. A transmitter is the other end: it turns a
  redstone signal (or a direct click) into something receivers can pick up.
  - Receivers have **Pulse Mode** (mirrors the source's signal strength live, with
    an optional release delay) and **Toggle Mode** (flips its own output every time
    the source switches on, so it stays on until the next trigger).
  - Transmitters have **Redstone-Only Mode** (wiring only) and **Mixed Mode**
    (wiring *or* a direct click, with a configurable trigger duration).
  - Both light up while they're active.
- **DK Chip.** A new crafting component. Every device recipe that used a redstone
  lamp now takes a DK chip instead.
- **Golden Maintenance Card and Estate Maintenance Card.** Maintenance-tier
  counterparts to the two master keycards: they open a device's settings screen and
  pick devices up. They grant no card
  registration or pass access — that stays with the keycards. Either maintenance
  card swaps 1:1 with its keycard at any time, and an estate card keeps its binding
  across the swap.
- **Connections now survive being moved or copied.** Every device carries a stable
  id rather than a raw coordinate, so links hold through Create schematics,
  contraption assembly, and rebuilding elsewhere. Printing a schematic containing
  linked devices wires the copies to each other, while a link that pointed outside
  the print still points at the original device.
- **An advanced sensor bound to a reader can now pick its mode.** Previously it was
  locked: **Sensor-Centric Simultaneous Mode** (the old behavior — the sensor's own
  release delay holds the reader's signal open), **Reader-Only Mode** (the sensor's
  local output stays off), or **Simultaneous Mode** (the reader is pulsed and
  releases on its own signal length).
- `/dk` and `/dks` as shorthands for `/dynamickeycards`.
- `/dynamickeycards release` clears a reader's owner, leaving it operable only by
  the golden cards.
- Reset buttons on the transmitter and receiver screens, and a confirm button that
  closes them.

### Changed
- **Mode names now follow one rule:** "~Only" when a signal goes to one place,
  "Simultaneous" when it goes to both equally, and "Mixed" only for "either input
  will do". So the reader's and sensor's **Mixed Mode is now Simultaneous Mode**,
  Normal Mode is **Reader-Only** (or **Sensor-Only** on an unbound sensor), and
  Link Mode is **Link-Only Mode**. Existing setups keep their selection.
- **Plain sensors are no longer part of the linking system.** An advanced sensor
  can't be bound to one any more — receivers cover that relaying job now. Links
  made before this update keep working.
- **A reader's settings screen is no longer open to anyone holding a wrench.** It
  now takes the reader's owner, a golden maintenance card, or an estate maintenance
  card bound to that owner — the same check that already guarded picking a reader
  up, now extended to the devices linked to it as well.
- **Sneaking is required for one thing only: arming register mode.** Registering
  and removing cards and tuning device connections work either way now, and a
  reader's full reset moved from a sneak-click to a standing one.
- The golden and estate cards now lead the card section of the creative tab.

### Fixed
- Sensors couldn't be picked up with a wrench.
- The highlight showing a bind target didn't appear until the target had been
  looked at once.
- Reader items showed the wrong face in the inventory.
- The card duplicator could be operated out of order to bypass its sneak
  requirement.

## 0.1.7

### Added
- A card reader can now be linked to more than one other reader at once. Cards
  registered anywhere in the whole connected group (chain, star, or otherwise)
  are accepted at every reader in it, not just direct neighbors.
- Sneaking while holding your own keycard (or the golden keycard, or your
  bound estate keycard) now interrupts an in-progress accept signal and enters
  register mode immediately, instead of having to wait for the signal to end.
- **Advanced sensors now have a customizable detection range.** Right-click a
  placed one with redstone dust to start adjusting it, Ctrl+scroll while
  looking at the highlighted box to resize it, then right-click again to
  confirm (or left-click to cancel). See the manual for the full range and
  controls.

### Fixed
- Linking a third reader to an already-linked pair used to silently break the
  existing link.
- Linking a reader or sensor to an existing reader now requires that reader to
  be in register mode.
- Breaking a linked reader now removes it from every reader it was linked to.
- Register mode used to stay armed indefinitely after tuning a device
  connection (binding a sensor, or linking two readers); it now exits the
  moment a connection is tuned, the same way card registration already did.
- A sensor bound to a reader could still trigger the reader's accept signal
  remotely while that reader was in register mode, showing an idle reader
  next to an active connection; the whole bound sensor now pauses while its
  target reader is in register mode.
- The reader-linking item was missing the "Device linked" tooltip line the
  sensor-binding item already had.
- Cancelling a pending reader/sensor connection by right-clicking with an
  empty hand now plays a sound, matching every other cancel action.

## 0.1.6

### Added
- **Advanced sensors can also bind to another sensor**, plain or advanced, the same
  way they bind to a reader: hold one and right-click an existing sensor. Binding to
  a plain sensor is one-directional (the newly placed one drives the target's signal
  remotely); binding to another advanced sensor is mutual, so each one drives the
  other. A sensor can only be bound to one thing at a time - trying to bind to a
  sensor that's already bound to something else is refused with a message instead of
  silently replacing its existing connection.

### Fixed
- With **Create** installed: a linked reader, or a sensor bound to a reader or
  another sensor, now keeps its connection when moved as a whole - printed
  elsewhere (or rotated/mirrored) via a schematic, or carried by an assembled
  contraption.

### Changed
- Removed the sound effect on dyeing an advanced sensor, on starting a device
  connection (the "tuned" step), and on cancelling one - only completing a
  connection still plays a sound.

## 0.1.5

### Added
- **Sensors** — wall-mounted and ceiling-mounted, in a plain and an advanced
  tier. Detect living entities in their own cell and the one below, and output a
  continuous redstone signal (not a pulse) for as long as something's detected, with
  a configurable release delay (0 ticks cuts the signal the instant nothing's left).
  Craft the plain tier (iron ×3 / redstone – observer – redstone / black stained
  glass ×3, makes 2) or the advanced tier (same layout with gold instead of iron,
  also makes 2); there's no separate ceiling recipe — put a wall sensor and a
  ceiling sensor together on a crafting table to swap one for the other. Both tiers
  can be picked back up with a Create wrench, the same as a reader.
- **Advanced sensors bind to a card reader.** Hold one and right-click an existing
  reader to link them (a white outline highlights the target reader while held),
  then place it — from then on, a registered card anywhere in a nearby player's
  inventory triggers that reader remotely, sound and light and all, as if physically
  tapped. Its own local signal still fires too, on the same detection. Left unbound,
  an advanced sensor behaves exactly like the plain one.
- **Advanced sensors can be dyed.** Right-click one with any of the 16 dyes to
  recolor it; a gold nugget resets it back to its natural look.
- **Card readers can link to each other**, the same way: hold an unplaced reader and
  right-click an existing one. Linked readers accept a card the moment it's
  registered on *either* one (and honor a block on either too), but stay fully
  independent otherwise — separate owner, mode, frequency, and signal length.
- **Mixed Mode** — a card reader's signal mode now has a third option alongside
  Normal and Link: send the accept signal over both the physical redstone wire and a
  Create Redstone Link network at once. Previously it was either/or.

### Changed
- Renamed "pulse" to "signal" throughout (redstone signal, signal length).
- The card duplicator's action-bar prompts described "inserting" a card; the
  duplicator is touch-based, so they now say "touch" instead.
- Assorted tooltip and message wording cleanup.

## 0.1.4

### Added
- **Pulse length adjustment** — the Link Mode screen's number display now shows
  the reader's current pulse length. Hold right-click on it to open an adjustment
  scale (ticks / seconds / minutes, milestone marks every 10 units); move the
  mouse or scroll to pick a value, release right-click to confirm. The trash-icon
  button now also resets the pulse length back to the config default alongside
  the frequency slots.

### Changed
- Renamed "Broadcast Mode" to **Link Mode**.
- Sneak + wrench pickup now asks for confirmation (red warning) before actually picking
  up the reader — the same two-step shape as the golden-keycard full reset, instead of
  picking it up on the very first click.

## 0.1.3

### Added
- **Obsidian Card Reader** — a fifth reader variant. Recipe: gold ingot – hopper –
  gold ingot / redstone – redstone lamp – redstone / obsidian ×3. Mines as slowly as
  a vanilla obsidian block (same hardness, blast resistance, and diamond-pickaxe
  requirement).
- **Create integration** (optional): a reader now responds to Create's wrench.
  Standing + wrench opens **Link Mode** — two ghost frequency slots that let
  the reader's accept pulse transmit wirelessly over a Redstone Link network.
  Sneak + wrench lets the reader's owner pick it up straight into their inventory
  instead of breaking it normally, on any reader — reusing the block's own break
  sound and particles for the pickup. Both are no-ops without Create installed.
- Renewed all card item textures (blank, keycard, manager, member, golden).

### Fixed
- Estate Keycard: removed the redundant "already registered to an owner" action-bar
  message on re-click — the foil effect already shows registration status.

## 0.1.2

### Added
- **Configurable default pulse length** (`defaultPulseLengthTicks` in
  `config/dynamickeycards-common.toml`, default 60 = 3 seconds): how long a reader's
  accept pulse runs. Readers can now also store their own per-reader pulse length —
  the storage groundwork for the planned golden/estate-keycard settings UI.
- **`/dynamickeycards transfer <player>`**: while looking at one of your readers,
  hands its ownership to another player (registrations are kept). Operators can
  transfer any reader.

### Fixed
- Golden Keycard tooltip: sneak-click arms register mode / resets, with clearer Korean
  reset-confirmation wording.
- Estate Keycard: the "Bound to %s" message now shows the player name; Korean name
  구역 키 카드, Chinese 领域钥匙卡.

## 0.1.1

### Changed
- **Manager Access Card recipe rebalanced**: paper – gold ingot – paper / gold ingot –
  that color's blank card – gold ingot / paper – gold ingot – paper (was diamonds
  around the card).

### Added
- **Estate Keycard** — a craftable, owner-scoped master key. Right-click to activate it:
  the first click asks to confirm (white), a second click within ~5s binds it to you
  (green) and writes your id onto the card. It then behaves like the Golden Keycard, but
  only on readers you own. The binding lives on the card, so it keeps working after being
  handed to another player. It can't be registered or duplicated. Recipe: obsidian –
  redstone – obsidian / diamond – any blank card – gold ingot / obsidian – redstone –
  obsidian.

## 0.1.0

### Changed
- **New Blank Card recipe**: dried kelp ×3 on top, gold nugget – redstone – paper in
  the middle, iron nugget ×3 on the bottom (replaces the heavy-pressure-plate recipe).
  Metal ingredients are tag-based (`c:dusts/redstone`, `c:nuggets/gold`,
  `c:nuggets/iron`), so equivalents from other mods work.
- **Member access cards are now fully pass-only.** Register mode always rejects
  them — the per-reader block/unblock toggle for individual member cards is gone;
  all control goes through the manager card. (A member card blocked at a reader in
  an earlier dev build can only be cleared with the Golden Keycard full reset.)
- **The Golden Keycard full reset now asks for confirmation.** In register mode, the
  first golden sneak-click shows a red warning; a second sneak-click actually wipes
  every registered card. Any other action (or leaving register mode) cancels it.

### Added
- **GitHub README** (English/Korean) with a feature overview, progress table, and a
  card showcase image.

## 0.0.9

### Added
- **Distinct feedback tones** on both machines (vanilla note-block sounds, no custom
  assets): high bell = pass / duplication complete, bright pling = registered, low
  pling = removed / cancelled / reset, low bass = denied. The result is audible
  without watching the status lights.
- **Jade (WAILA) support**: looking at a reader shows its owner (resolved server-side,
  so offline owners display too) and whether register mode is armed; looking at a
  duplicator shows whether a copy is pending. Optional dependency — loaded only when
  Jade is installed.

### Changed
- **Manager Access Card texture**: the lettering was replaced with a crown.
- **"Crew" terminology removed** from every tooltip, action-bar message, and the
  manuals, in all 7 languages. Relationships are described plainly instead: a manager
  card's registrations also apply to the member cards it issued.
- **Hold-Shift tooltip translations refined** per language
  (Korean: "설명 보기", Japanese: "説明を表示…", etc.; English stays
  "Hold [Shift] for Summary").
- **EMI: the registering category's input now cycles blank card ↔ keycard**, since an
  already keyed keycard can be registered on more readers too.

## 0.0.8

### Changed
- **Corrected the 0.0.6 rename — only the crew cards use the "Access Card" name.**
  The keyed card is the **Keycard** again (`<color>_keycard`) and the golden card is
  the **Golden Keycard** (`golden_keycard`); their ids, models, textures, tags, and
  all 7 languages were reverted. The **Blank Card** and the crew **Manager / Member
  Access Cards** keep their 0.0.6 names. (Breaking for worlds that used 0.0.6/0.0.7
  keycards — re-obtain them.)

### Fixed
- **EMI: recipes now show for every color, not just white.** The duplicating category
  is generated per color (16 fork + 16 member + 16 co-manager entries instead of one
  white-only entry each), so looking up any colored keycard / member / manager card
  finds its recipe.

## 0.0.7

### Added
- **EMI recipe-viewer integration.** When [EMI](https://modrinth.com/mod/emi) is
  installed, the machine "recipes" now show up in its recipe browser as two
  categories:
  - **Card Registering** — each blank card becomes the same-color access card on a
    reader (16 entries).
  - **Card Duplicating** — fork (access + blank → access copy), issue member
    (manager + blank → member), and co-manager (manager + blank manager → manager).

  Each entry is laid out as a process: the input card(s) on the left, the machine
  block shown as a hoverable catalyst in the middle (hover it for the machine's
  name), an arrow, and the produced card on the right. Any reader / the duplicator
  is registered as a workstation, so you can jump straight from the block to its
  recipes. EMI is an optional dependency — the plugin is only loaded when EMI is
  present.

## 0.0.6

### Changed
- **Renamed the card family.** The craftable base is now the **Blank Card** (name
  kept generic for future card types); the keyed result is the **Access Card**; the
  crew cards dropped "keycard" and became **Manager Access Card** / **Member Access
  Card**; the golden card is the **Golden Access Card**. Item ids, textures, recipes,
  tags, and text were renamed to match (breaking for existing worlds — re-obtain the
  cards).
- **All item types now appear in the creative tab** (blank / access / manager /
  member / golden, per color), not just the craftable ones.

## 0.0.5

### Changed
- **Split the plain card into a Blank Keycard and a Keycard.** Blank Keycards
  (16 colors) are now the craftable base and carry no key; registering a blank
  card on a reader turns it into a same-color **Keycard** with a fresh key, and
  duplicating a card onto a blank turns it into a keycard (fork copy) or a crew
  member. This makes "unkeyed vs keyed" visible at a glance instead of relying on
  the tooltip.
- Recipes moved onto the blank card: the shaped White recipe now yields a **White
  Blank Keycard**, the Crew Manager recipe surrounds a **blank card** with
  diamonds, and dyeing any card yields the target color's **blank card**.
- Keycards and crew members are no longer in the creative tab (they are gameplay
  results); the tab holds blank cards, crew managers, and the golden keycard.

## 0.0.4

### Added
- **Crew Manager Keycards** (16 colors): crafted blank (diamonds around a keycard);
  the first registration mints the crew's group key. Their registrations apply to the
  whole crew, and they are never re-keyed by the duplicator. No owner binding —
  possession is authority.
- **Crew Member Keycards** (16 colors): issued by duplicating a manager onto blank
  keycards (color kept). Pass-only — can't be registered or duplicated, but can be
  shut out per reader. Dyeing recycles them into blank keycards.
- **Co-managers**: duplicating a manager onto a blank manager keycard clones the
  group key with equal rights.
- **Registration cap per reader**: `maxRegistrationsPerReader` in
  `config/dynamickeycards-common.toml` (default 128).

## 0.0.3

### Changed
- **Duplication is now a true fork.** The copy inherits everything the source could
  open at the moment of copying, and both cards receive a fresh own key — from then on
  registering, unregistering, or blocking one card never affects the other.
  (Previously a copy shared the source's key forever.)
- Registration always stamps a card's **own key**; inherited keys open readers but are
  never written by registration.
- The Golden Keycard is now described as a **skeleton key** (the group-managing
  "Crew Manager" card planned for a later version takes over the master role).

### Added
- **Per-card registration toggling.** In register mode, one press always toggles the
  presented card: accepted cards get unregistered (only that card — related copies
  keep working), rejected cards get registered. Internally this uses a block list
  that always beats the allow list, but players only ever see register/remove.
- Keycard tooltips now show the number of inherited keys.
- This changelog.

## 0.0.2

### Added
- **Card Duplicator** (8×8 pad, floor/wall/ceiling): copies a card's key onto blank
  keycards. Green blink while waiting for the blank card, solid green on completion,
  red flash on rejected inputs. No redstone output, no ownership.
- **Unregister**: in register mode, presenting an already-registered card removes it.
- **Golden full reset**: with register mode armed, sneak-clicking with the Golden
  Keycard wipes every registered card.
- User manual (`MANUAL.md` English, `MANUAL_KO.md` Korean).

### Changed
- Cancelling a duplication works with a bare hand standing or sneaking, matching the
  card reader's register-mode convention.

## 0.0.1

Initial release.

- **Four card reader variants** — Insert, Touch, Swipe, Advanced — identical behavior,
  distinct looks; four visual states (idle / accepted / denied / blinking register).
- **Player binding**: readers bind to their placer; the owner registers keycards by
  sneak-clicking; registered cards trigger a 3-second redstone pulse.
- **16 colored keycards** with unique keys, dye recoloring, and shaped/shapeless
  recipes; **Golden Keycard** master card (creative-only).
- Hold-Shift summary tooltips, action-bar feedback, 7-language localization.
- Compatibility with sneak-click pickup mods (e.g. Carry On).
