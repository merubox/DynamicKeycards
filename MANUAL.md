# Dynamic Keycards — User Manual

[한국어 버전 (Korean version)](MANUAL_KO.md)

For version 0.2.1. Every interaction is a **right-click**; "sneak" means holding Shift.

---

## 1. Items

All item types appear in the **Dynamic Keycards** creative tab. In survival, keycards and member cards are obtained by registering/duplicating.

### Blank Cards → Keycards (16 colors)
- A **Blank Card** is the craftable base card (one per vanilla dye color) and carries
  no key.
- **Registering** a blank card on a card reader turns it into a **Keycard** of the same
  color, stamping its **own key** (tooltip: `Key: xxxxxxxx`). A keycard may also carry
  **inherited keys** picked up through duplication — readers accept any of them, but
  registration always stamps only the own key.
- **Duplicating** a keycard onto a blank card also produces a keycard. **Duplication is
  a fork**: the copy starts with everything the source could open at that moment, and
  from then on the two are completely separate cards — registering or unregistering one
  never affects the other.
- Recolor any card by crafting it with **any dye** (shapeless, any placement).
  ⚠️ Dyeing wipes every key — the card comes out as a **blank card** of the dye color.

### Manager & Member Access Cards (16 colors each)
- The **Manager Access Card** is crafted from a blank card; its first registration mints the
  card's shared key. From then on **its registrations also apply to every member
  card it issued**:
  wherever the manager is registered, every issued member card passes too — and
  unregistering the manager shuts all of its member cards out of that reader.
- **Member Access Cards** are issued by duplicating a manager onto blank cards
  (same color is kept). They are pure pass tokens: they can't be registered,
  duplicated, or managed per reader — all control goes through the manager card.
- Duplicating a manager onto a **blank (unregistered) manager card** creates a **co-manager** —
  an exact clone with equal rights over the same member cards.
- There is **no owner binding**: possession is authority. Hand the manager over to
  transfer control; guard it (an ender chest works) to keep it. Dyeing a member card
  recycles it into a blank card; managers can't be dyed.

### Golden Keycard (skeleton key)
- **Operates every card reader**, regardless of registration or ownership.
- Can toggle **register mode** even on readers you don't own (see the reader table).
- Never carries a key, can't be registered or duplicated. Creative-only for now.

### Estate Keycard (owner-scoped master key)
- Crafted, then **activated by right-clicking**: the first click asks to confirm (white),
  a second click within ~5s binds it to you (green, "Bound to …") and writes your id onto
  the card.
- Once bound, it works exactly like a **golden keycard, but only on readers you own**
  (readers you placed) — standing use passes them, sneaking arms/toggles register mode.
  It does nothing on other players' readers.
- The binding lives on the card, so it **keeps working after you hand it to someone
  else**. It can't be registered or duplicated.
- If one is lost or stolen, **reset** your cards at a card duplicator: every estate keycard
  and estate maintenance card of yours becomes void (see §3).

### Golden / Estate Maintenance Cards (maintenance tier)

Where keycards govern **passing and registering**, maintenance cards govern **configuring
and picking up devices**: open a device's config screen, and pick the device up into your
inventory.

- **Golden Maintenance Card**: passes the maintenance tier on **every device,
  unconditionally**, regardless of ownership. The maintenance-tier counterpart of the
  golden keycard.
- **Estate Maintenance Card**: activated **exactly like the estate keycard** (two-click
  confirm, binds to you). Once bound, it covers **the readers you placed and the
  peripherals linked to them**.

**Which devices are locked, and which are not** — this split is the whole point of the tier:

| Group | Devices | Who may use the maintenance tier |
|---|---|---|
| **Locked** | Card readers, plus peripherals **linked to** one (an advanced sensor, a receiver whose source is a reader) | That reader's **owner**, a **golden maintenance card**, or an **estate maintenance card bound to that same owner**. Someone else's estate card does not work. |
| **Lock-free** | Transmitters, receivers not tied to a reader, sensors that are unlinked or linked to another sensor, the card duplicator | **Anyone** — a wrench or *either* maintenance card opens them. These devices have no owner concept at all. |

So an estate maintenance card works on **every lock-free device regardless of who it's
bound to**, and only checks whose card it is on locked ones. Transmitters and receivers are
plain wireless-redstone gear with no lock of their own; they inherit a reader's lock only
for as long as they're linked to one.

- Neither maintenance card has a recipe from raw materials — each is **swapped 1:1 with its
  matching keycard** on a crafting table (golden keycard ↔ golden maintenance card, estate
  keycard ↔ estate maintenance card). **The binding survives the swap**, so an estate card
  already bound to you is still yours after switching tiers.

### Wearing a card
With **Curios** or **Accessories** installed, cards go in the **necklace** slot — every
keycard, blank card, manager card and member card, and the golden and estate keycards too.
A worn card is drawn on your chest in its own color.

Walking up to a reader and right-clicking it **standing and empty-handed** passes with the
card you have on, so you never have to hold it. Everything else — registering, removing,
resetting — still wants the card in your hand.

### DK Chip (crafting material)
A component used across the mod's devices. It has no behavior of its own; it goes into the
five card readers, the sensors, the transmitter, the receiver, the siren, the linker, and
the estate keycard (see §8).

---

## 2. Card Readers (5 variants)

**Insert · Touch · Swipe · Advanced · Obsidian** — all five behave identically; only
the looks, status lights, recipe cost, and (for Obsidian) mining time differ.
Placeable on floors, walls, and ceilings.

### Basics
- A reader **binds to the player who places it** (= the owner).
- Once the owner **registers** a card, that card operates the reader.
- Using a registered card (standing) emits a **brief redstone signal** (strength 15,
  strongly powering the mounting face). The default length is 3 seconds, configurable
  via `defaultPulseLengthTicks` (see §11).
- One card can be registered on many readers, and one reader can hold many cards.
- Forked cards are managed **individually**: removing one card's registration only
  stops that card — related copies keep working.
- Each reader holds at most a configurable number of registrations
  (`maxRegistrationsPerReader` in `config/dynamickeycards-common.toml`, default 128);
  past the limit, register mode reports "Registration limit reached".
- Breaking a reader erases its binding and registrations.
- The **Obsidian** reader has the same hardness and blast resistance as a vanilla
  obsidian block, and needs a diamond (or better) pickaxe.
- While an accept signal is running, whoever could otherwise arm register mode
  from idle (see the table below — the owner, a golden keycard holder, or a bound
  estate keycard holder) can sneak to cut the signal short and arm register mode
  immediately, instead of waiting for it to finish.

### Status lights
| Light | Meaning |
|---|---|
| Off | Idle |
| Solid green | Accepted (signal active) |
| Solid red | Denied (1s) |
| Blinking register display | Register mode armed (the Advanced type shows its blue screen with blinking LEDs) |

Results are audible too: **pass = high bell**, **registered = bright pling**,
**removed / cancelled / reset = low pling**, **denied = low bass**.

### Interaction table

**Normal state (register mode off)**

| Action | Owner | Non-owner |
|---|---|---|
| Standing + bare hand | Nothing | Nothing |
| Sneaking + bare hand | **Arm register mode** ("Register your keycard") | "Reader not bound to you" (red) |
| Standing + registered card | **Pass** (signal, no subtitle) | **Pass** |
| Standing + unregistered/blank card | "Unregistered card" (red) | Same |
| Sneaking + card | Nothing | Nothing |
| Standing + golden keycard | **Pass** | **Pass** |
| Sneaking + golden keycard | **Arm register mode** | **Arm register mode** |
| Any other item | Nothing | Nothing |

**Register mode armed** (same for owner and non-owner)

Register mode **stays on** while you work, so you can register as many cards and link as many
devices as you like. It ends when somebody sneak-clicks it off, or when whoever armed it goes
more than 32 blocks away (configurable, see §11), changes dimension, or logs out. While it is on, the reader lets nobody
through and anybody can register cards or link devices to it, so turn it off when you are done.

> **Gesture principle**: toggling register mode on and off is the **only** gesture that
> requires sneaking. Everything else — registering/unregistering cards, linking devices,
> resetting — works standing or sneaking alike. So inside register mode the split is
> "sneak = leave register mode", "standing = everything else".

| Action | Result |
|---|---|
| Sneaking + bare hand | Cancel register mode ("Registration cancelled") |
| Standing + bare hand (owner only) | **Reset** — same two-click confirm as the golden card rows below |
| A card (standing or sneaking) this reader accepts | **Unregister** ("Registration removed") — only this card; related copies keep working |
| A card (standing or sneaking) — a blank card | **Register** — the blank card becomes a same-color **keycard** with a fresh key ("Registration complete", green) |
| A card (standing or sneaking) — a keyed card this reader rejects | **Register** ("Registration complete", green) |
| A card (standing or sneaking) — a member card | "Member access cards can't be registered" (red) |
| Sneaking + golden keycard | Cancel register mode |
| Standing + golden keycard (1st) | **Confirm reset** — "Click again to wipe every registered card" (red) |
| Standing + golden keycard (2nd) | **Full reset** — wipes every registered card ("Card reader has been reset") |

An estate keycard behaves exactly like the golden keycard rows above, **but only if it is
bound to that reader's owner**.

### Linking to another reader
- The target reader must be in register mode first (see the interaction table
  above) - only its owner, or a golden/estate keycard holder acting on the
  owner's behalf, can arm that, so this is what stops anyone from linking a
  device to a reader they don't have that kind of access to.
- Hold an unplaced reader and right-click the register-mode reader to set it to
  link — the item gets an enchant-glint shimmer and a white message confirms
  it ("Tuned to that device"). Right-click empty air to cancel before placing
  it.
- Place it: the link completes ("Linked to the existing device", green),
  and a white outline highlights the linked reader for as long as you're
  holding a reader (or sensor) set to link to it. The same gesture (and the
  same register-mode requirement) links an advanced sensor to a reader too —
  see §4.
- A reader can be linked to more than one other reader - each new link adds to
  the group rather than replacing an existing one. Every reader in the whole
  linked group (a simple pair, a longer chain, a star, however it's shaped)
  accepts a card the moment it's registered **anywhere** in that group, and
  honors a card blocked anywhere in it too - not just its own direct link.
- Everything else about each reader stays independent: owner, register mode,
  signal mode/frequency, signal length. You still register or remove a card at
  one specific reader — linking only changes which cards each reader *accepts*,
  not where you manage them.
- Readers that are already placed are linked and unlinked with a **linker** (see §7).
  Breaking a linked reader removes only its own links; readers that were joined only
  through it are separated.

---

## 3. Card Duplicator

Forks a keyed card onto blank keycards.

### Basics
- An 8×8 pad, placeable on floors, walls, and ceilings.
- **No ownership** — anyone can use it.
- **Emits no redstone.**
- Touch the source card, then a blank card. The copy opens **everything the source
  could open at that moment** (card colors don't matter), and from then on the two are
  **completely separate cards**: registering, unregistering, or blocking one never
  affects the other.
- Breaking the duplicator discards any pending source.

### Status lights
| Light | Meaning |
|---|---|
| Off | Idle |
| Blinking green | Copy pending (waiting for a blank card) |
| Solid green | Duplication complete (1.5s) |
| Solid red | Rejected (1s) |

The duplicator is audible too: **complete = high bell**, **source inserted = bright
pling**, **cancelled = low pling**, **rejected = low bass**.

### Interaction table

Cards and bare-hand clicks work the same **standing or sneaking**.

**Idle (no source inserted)** — same for everyone

| Action | Result |
|---|---|
| Bare hand | Prompt ("Touch the card to duplicate") |
| Keyed card | **Source touched** — green light starts blinking ("Now touch a blank card") |
| Keyed manager card | **Source touched** — the manager is never re-keyed |
| Blank card | Rejected ("A blank card has nothing to duplicate", red) |
| Member card | Rejected ("Member access cards can't be duplicated", red) |
| Golden keycard | Rejected ("Golden keycards can't be duplicated", red) |
| Estate keycard / estate maintenance card bound to you | **Reset** (see below) |
| Any other item | Nothing |

**Copy pending (source inserted, green blinking)**

| Action | Result |
|---|---|
| Bare hand | Cancel ("Duplication cancelled") |
| Blank card | **Duplication complete** — the blank card becomes a same-color **keycard** (fork copy), or a **member access card** when the source is a manager |
| Blank (unregistered) manager card | **Co-manager** issued (manager source only; otherwise "Only a manager access card can be copied onto a blank manager card", red) |
| Keyed card / member | Rejected ("That card isn't blank", red) — source kept |
| Golden keycard | Rejected ("Golden keycards can't be duplicated", red) — source kept |
| Any other item | Nothing |

A rejection keeps the pending source; after the red flash the light returns to
blinking green.

### Resetting estate keycards / estate maintenance cards
If you lose a card, this voids every one of yours that is already out there.

1. Right-click the duplicator with an estate keycard or estate maintenance card bound to you;
   it asks to confirm (red). Use a maintenance card **standing** — sneaking picks the
   duplicator up.
2. Right-click again within 5 seconds to reset. **This can't be undone**, so holding the
   button down doesn't confirm it.
3. The card in your hand is unbound again; right-click to bind it.

- **Every** estate keycard and estate maintenance card bound to you is affected, including
  ones you lent out or left in a chest.
- If you lost all of them, craft one, bind it, and reset with it.
- Only **the player a card is bound to** can reset it.
- A void card stops glowing, says so in red in its tooltip, and can't be bound again. Its owner
  can right-click a duplicator with it to unbind it.
- You can't reset while a copy is pending (blinking green).

> **What was done with a card stays after a reset.** Other cards registered with a stolen card,
> and devices linked with it, are still there. Hold a linker to find and cut link lines you
> don't recognize, then reset the reader and register your cards again.

---

## 4. Sensors

**Wall Sensor · Ceiling Sensor** (plain tier) and **Advanced Wall Sensor · Advanced
Ceiling Sensor** (advanced tier). A wall sensor mounts on a vertical wall face and
opens outward in the direction it was placed; a ceiling sensor mounts flush on a
ceiling block and is fully symmetric (no facing).

### Basics
- Detects living entities (mobs, players — spectators don't count) in its
  **detection range** — its own cell and the cell directly below, customizable
  on the advanced tier (see below).
- Outputs a **continuous** redstone signal (strength 15, strongly powering the
  mounting face) that tracks detection directly — it stays on for as long as
  something's there, rather than running for a fixed length once triggered like a
  reader's signal does.
- **Release delay**: configurable per sensor, how long the signal keeps going after
  the last detection (0 ticks cuts it the instant nothing's left). Same adjustment
  screen as a reader's signal length — see the Create notes in §9.
- **No ownership** — anyone can configure or pick one up.
- Breaking a sensor loses its configuration (range, release delay, and, for the
  advanced tier, its link and color too).

### Adjusting the detection range (advanced sensors only)
- Right-click a placed advanced sensor with redstone dust to arm range editing — free, no
  dust consumed. A red-edged box appears around its current detection range,
  visible only while you're holding that same redstone dust stack.
- **Ctrl+scroll** while looking at the box grows or shrinks it one cell at a time,
  toward whichever face of the box you're looking at. It works from inside the box too.
- **Right-click again** (same redstone, while looking at the box) confirms the new
  range — this consumes 1 redstone dust, but only if the range actually changed.
- **Left-click** while looking at the box cancels instead, no dust consumed.
- By default the maximum reach is a **3×3×3 volume** (configurable, see §11) — any smaller box inside it is fine too,
  it doesn't have to include the sensor's own cell:
  - **Ceiling sensor**: a 3×3×3 cube centered on the sensor horizontally, with the
    sensor's own cell as its top layer, reaching 2 cells straight down from there.
  - **Wall sensor**: the same 3×3×3 shape anchored to the wall instead — 2 cells
    outward from the mounted wall (never back through it), 2 cells straight down,
    and 1 cell to either side of the sensor.
- Picking up a redstone dust stack that's already armed for a different sensor and
  using it on a new one cancels the old edit and arms the new one automatically.
- Right-clicking a sensor whose range editing is already armed (with any redstone
  dust) shows a reminder instead of doing nothing — right-click it with an empty
  hand to reset.

### Advanced sensors: linking to a reader
- Hold an unplaced advanced sensor and right-click an existing card reader to link
  them — same gesture, message flow, and highlight as linking two readers together
  (see §2).
- Once linked, the sensor's own signal mode and frequency slots are locked — the
  reader owns those now. Its own signal length (the release delay above) stays
  independently adjustable, since a proximity sensor and a tap reader are used
  differently enough that they shouldn't share one timing knob.
- While linked, whenever a nearby player in the sensor's detection zone carries a
  card the reader would accept — anywhere in their inventory, or worn in the necklace slot —
  the sensor triggers the reader's own accept signal remotely: same sound, same light,
  same redstone, as if physically tapped. The sensor's own local signal fires too,
  on the same detection.

### Advanced sensors: linking to another sensor
- Hold an unplaced advanced sensor and right-click an existing advanced one to link
  them instead — same gesture, message flow, and highlight as linking to a reader
  above.
- The link is mutual: placing it points both sensors at each other, so each one's
  own detection also drives the other's signal.
- A sensor can only be linked to one thing at a time (a reader, or another sensor —
  never both), on either end of the relationship. Right-clicking a sensor that's
  already linked to something refuses with a message rather than replacing its
  existing link.
- Left unlinked, an advanced sensor works exactly like the plain one in every way -
  this applies regardless of which kind of link (reader or sensor) it's left
  without.

### Dyeing (advanced sensors only)
- Right-click a placed advanced sensor with any of the 16 vanilla dyes to recolor
  it (consumes one dye, unless you're in creative).
- Right-click it with a **gold nugget** to reset it back to its natural
  gold-accented look (consumes one nugget the same way; does nothing if it's
  already undyed).

### Recipes
- **Wall Sensor** (makes 2): (empty) – DK chip – (empty) / iron ingot – observer – iron
  ingot / black stained glass ×3.
- **Advanced Wall Sensor** (makes 2): the same layout with gold ingots instead of
  iron.
- **Ceiling Sensor** / **Advanced Ceiling Sensor**: no recipe of their own — put a
  wall sensor (or advanced wall sensor) on a crafting table by itself to swap it for
  the ceiling version, and vice versa.

---

## 5. Transmitter & Receiver (wireless)

The **Transmitter** and **Receiver** are a pair that carry a redstone signal wirelessly.
They can carry a reader's or sensor's accept signal just as well. Both mount on floors,
walls, and ceilings.

### Basics
- **They have no owner.** Unlike readers, they carry no lock or binding: anyone may open
  their config screen and pick them up. The one exception is a receiver whose source is a
  **reader** — it inherits that reader's lock (see the maintenance-tier table in §1).
- **Linking happens before placement**: hold an unplaced receiver and right-click whatever
  it should listen to; it is tuned to that device (white subtitle "Tuned to that device",
  and the item gains an enchant shimmer). Placing it then completes the link.
- A receiver may take as its source a **transmitter**, a **card reader**, or an **advanced
  sensor**. Linking to a reader requires that reader to be in **register mode** — the
  owner's consent step, the same rule as reader-to-reader linking in §2. Transmitters and
  sensors have no lock, so they need no such step.
- While holding a linked device, its target is shown with a **white outline highlight**.

### Transmitter (the sending end)
A transmitter **relays without interpreting** — all shaping of the signal (duration,
toggling) is the receiving end's job. It has no physical redstone output of its own.

| Mode | Behavior |
|---|---|
| **Redstone only** | Broadcasts the strength (0–15) of the physical redstone wire behind it |
| **Manual mixed** | The same, but a **standing + empty-hand** right-click also counts as a trigger — either source works |

- The **trigger duration** for manual mixed is adjustable from the config screen (default
  20 ticks = 1 second, matching a vanilla stone button). The reset button restores it.
- Vanilla redstone strength (0–15) is preserved end to end, so comparators and the like
  interoperate normally.

### Receiver (the listening end)
A receiver turns its source's value into **its own physical redstone output**.

| Mode | Behavior |
|---|---|
| **Pulse** | Mirrors the received value in real time, plus an optional **release delay** (how long to hold after it drops to 0; 0 means it turns off immediately) |
| **Toggle** | Flips its own output only when the value goes **0 → non-zero**. The falling direction is never treated as an edge |

- The **release delay** is set from the config screen (meaningful in pulse mode).
- An important rule: **duration and delay settings only ever apply to that device's own
  physical output.** A reader's signal-length setting affects the reader's own redstone and
  has nothing to do with the value a linked receiver sees — how long the signal lasts is
  always the receiver's decision.

### Opening the config screen / picking up
**Standing + wrench or maintenance card** opens the config screen; **sneaking + either**
picks the device up after a confirming second click. These are lock-free devices, so either
maintenance card works.

---

## 6. Siren

A **Siren** is a rotating warning light. It turns for as long as a redstone signal reaches
it, or for as long as a device it is linked to is running — either input is enough by
itself.

### Basics
- **It has no owner.** Like the transmitter and receiver it carries no lock of its own; a
  siren linked to a **reader** inherits that reader's lock (see the maintenance-tier table
  in §1).
- **Linking happens before placement**, exactly as with a receiver: hold an unplaced siren
  and right-click a card reader, a transmitter, or an advanced sensor. Linking to a reader
  requires that reader to be in **register mode**. Linking is optional — a siren wired to
  plain redstone needs none of it.
- It lights the ground around it while it turns.
- It mounts on floors, walls and ceilings.

### Modes
| Mode | Behavior |
|---|---|
| **Mute** | Light only — it turns in silence |
| **Caution** | A flat mechanical tone alongside the light, held unbroken for as long as it turns |
| **Emergency** | A wail alongside the light, climbing and falling away once every two seconds. Carries twice as far as caution |

The light itself is identical in all three, so a muted siren is still a working warning
light.

### Trigger (sirens linked to a reader)
| Setting | Behavior |
|---|---|
| **On Accept** | Runs for as long as the reader's accept signal does |
| **On Refusal** | Runs when the reader turns a card away. The refusal itself lasts one second, so the release delay decides how long the siren keeps going |

### Turn speed and release delay
| Setting | Range |
|---|---|
| **Turn Speed** | 4 to 60 ticks per revolution (0.2 to 3 seconds), in steps of 4 |
| **Release Delay** | How long it keeps turning after both its inputs drop; 0 stops it immediately |

Both sit on the number fields in the config screen. Holding right-click on one opens the
same adjustment scale a reader's signal length uses; the reset button restores both.

A siren that stops holds the position it stopped in, and picks up from there when it starts
again.

### Opening the config screen / picking up
**Standing + wrench or maintenance card** opens the config screen; **sneaking + either**
picks it up after a confirming second click.

---

## 7. Linker

Links and unlinks devices that are **already placed**. Devices you are about to place can
still be tuned in your hand first, as described in the sections above.

### Linking
- Right-click the two devices **one after the other, in either order**. The first one gets
  an outline, and the linker's screen shows how it is going:

  | Screen | Meaning |
  |---|---|
  | Off | Nothing is selected |
  | Blinking green | A device is selected, waiting for the one to link it with |
  | Green | Linked |
  | Red | Refused, or asking you to click again to unlink |

- Right-click empty air, or the selected device again, to let go of it.
- A card reader has to be in **register mode** when you click it, whoever you are.

| | Advanced sensor | Receiver | Siren | Card reader |
|---|---|---|---|---|
| **Card reader** | ✔ | ✔ | ✔ | ✔ (shared cards, see §2) |
| **Advanced sensor** | ✔ | ✔ | ✔ | ✔ |
| **Transmitter** | – | ✔ | ✔ | – |

- **Linking several devices**: start with the reader, transmitter, or advanced sensor they
  should all link to. It stays selected after each link, so just keep clicking. Your
  own reader stays usable even after its register mode ends; with somebody else's, it has to
  stay on until you are done.
- Linking two readers makes them share their registrations and removals, and tells you how
  many there are. A card registered on one side but **removed on the other is refused**;
  register it again to keep using it.
- Readers of the same group can be linked to each other as well. Joined in a loop, the group
  stays together when one of them is gone.
- A device other than a reader that is already linked to something has to be unlinked first. An advanced sensor
  linked to a reader can't be listened to by receivers and sirens — link those to the
  reader itself.

### Unlinking
- **Sneak-right-click** a device, then do it again within 3 seconds to confirm.
- If the device is linked to a reader, this takes that reader's **owner**, or somebody
  carrying a maintenance card that covers it. On a protected reader (see §11) only an
  operator can unlink devices.
- An advanced sensor taken off a reader keeps its settings and **detects nothing until it is
  linked again**. To use it on its own, pick it up and place it anew. A siren keeps its
  settings too, and still answers to plain redstone.
- Unlinking a reader cuts **every line it has**. Readers that were joined only through it
  are separated from each other too.
- Afterwards each reader accepts only the cards **registered at that reader or at one it is
  still linked to**. A card removed while they were linked stays refused on both sides.

### Link lines
While a linker is in either hand, a line is drawn between every two linked devices within
64 blocks. A link that involves a reader is shown only to those who could unlink it: the
reader's owner, or somebody carrying a maintenance card that covers it. Two linked readers
show their line only to somebody who can maintain both.

An **amber outline** marks a device that has lost its link and needs linking again: a copy of
a linked sensor or siren, one that was unlinked from its reader, or anything whose reader,
transmitter, or sensor has been removed. A copied receiver isn't marked, as it starts out like
a new one.

### Copied devices
Whether a device is copied with a Create schematic, `/clone`, or Ctrl + pick block in
creative, the copy keeps its **registered cards and settings** and starts out **unlinked and
unprotected**. The original is unaffected. Copies of sensors and sirens that had been linked to
a reader are left as if they had just been unlinked from it; link them with a linker and they
carry on with the settings they had.

---

## 8. Recipes

### DK Chip
(empty) – copper ingot – (empty) / gold ingot – redstone – quartz / iron nugget ×3

The shared component in most of the devices below.

### Card readers (shaped)
Middle and bottom rows are shared: **redstone – DK chip – redstone / iron ingot ×3**
(the Advanced reader uses gold ingots ×3 instead).

| Variant | Top row |
|---|---|
| Insert | (empty) hopper (empty) |
| Touch | black stained glass ×3 |
| Swipe | rail ×3 |
| Advanced | amethyst shard ×3 |

The **Obsidian** reader has its own recipe, independent of the shared pattern above:
gold ingot – hopper – gold ingot / redstone – DK chip – redstone / obsidian ×3.

### Siren
(empty) – red stained glass – (empty) / red stained glass – redstone lamp – red stained glass / iron ingot – DK chip – iron ingot

### Linker
(empty) – iron ingot – lightning rod / iron ingot – DK chip – iron ingot / (empty) – iron ingot – (empty)

### Transmitter / Receiver
- **Transmitter**: (empty) – lightning rod – (empty) / gold ingot – DK chip – gold ingot / (empty) – paper – (empty)
- **Receiver**: iron ingot – lightning rod – iron ingot / (empty) – DK chip – (empty) / iron ingot – (empty) – iron ingot

### Keycards
- **White Blank Card**: dried kelp ×3 / gold nugget – redstone – paper / iron nugget ×3
- **Dyeing**: any card + any dye (shapeless) → that color's **blank card** (key is wiped)

### Card Duplicator
(empty) any keycard (empty) / gold ingot – obsidian – gold ingot / obsidian ×3

### Manager Access Card (per color)
paper – gold ingot – paper / gold ingot – that color's blank card – gold ingot / paper – gold ingot – paper

### Golden Keycard
No recipe (creative-only).

### Estate Keycard
obsidian – DK chip – obsidian / DK chip – any blank card – DK chip / obsidian – DK chip – obsidian

### Maintenance Cards (golden / estate)
No recipe from raw materials — put the matching keycard on a crafting table by itself to
swap it for the maintenance card, and vice versa (1:1, both directions). **The binding is
preserved across the swap.**

- Golden Keycard ↔ Golden Maintenance Card
- Estate Keycard ↔ Estate Maintenance Card

---

## 9. Compatibility notes
- None of this mod's blocks can be picked up by sneak-click carrying mods
  (e.g. Carry On) — readers, duplicators, sensors, transmitters, receivers and sirens
  alike.
- Metal ingredients use common tags (`c:ingots/iron`, etc.), so equivalent materials
  from other mods work in the recipes.
- With **Jade** installed, looking at a reader shows its owner and whether register
  mode is armed, and looking at a duplicator shows whether a copy is pending.
  Protected devices (see §11) say so as well
  (optional — no effect when Jade is absent).
- Opening config screens and picking devices up can also be done with a maintenance card
  (see §1). The wrench notes below concern Create's **Redstone Link** wireless integration
  (the frequency slots).
- With **Create** installed, a reader (or a sensor — see §4) responds to its
  wrench:
  - **Standing + wrench** opens the link screen — two ghost frequency slots (like a
    Redstone Link transmitter) that let the device's accept signal transmit
    wirelessly over a Redstone Link network. A reader's signal mode picks how:
    **Reader-Only Mode** (physical redstone only — shown as **Sensor-Only Mode** on an
    unlinked sensor), **Link-Only Mode** (wireless only), or **Simultaneous Mode** (both
    physical and wireless at once).
  - The number display in that same screen shows the device's current **signal
    length**. Hold right-click on it for a moment to open an adjustment scale —
    three rows (ticks / seconds / minutes) with milestone marks every 10 units.
    Move the mouse (or scroll) to pick a value, then release right-click to confirm it.
  - The trash-icon button clears the frequency slots *and* resets the signal length
    back to the default in one click.
  - **Sneak + wrench** asks for confirmation first (red warning) — a second sneak +
    wrench click then picks the device straight into your inventory instead of
    breaking it normally, reusing the block's own break sound and particles for the
    pickup. For a reader, this is owner-only; a non-owner gets the usual "not bound
    to you" response. Sensors have no owner, so anyone can pick one up.
  - A linked advanced sensor has its signal mode/frequency slots locked (the reader
    it's linked to owns those) — only its own signal length stays adjustable there.
  - **Schematics** carry a device's registered cards and settings (see §7). An adjusted
    detection range turns and mirrors along with the schematic.
  - Optional — a device behaves as it always has when Create isn't installed.

---

## 10. Recipe viewer (EMI)
If [EMI](https://modrinth.com/mod/emi) is installed, the card **machines** show up in
its recipe browser — because registering and duplicating happen through block
interaction, not a crafting grid, they get their own categories:

- **Card Registering** — registering a blank card or a keycard on a reader (16
  entries). The input slot cycles between the blank card and the keycard, since an
  already keyed keycard can be registered on more readers too.
- **Card Duplicating** — the three duplicator outcomes:
  - **Fork**: a keycard + a blank card → a new keycard copy.
  - **Issue member**: a manager access card + a blank card → a member access card.
  - **Co-manager**: a manager access card + a blank manager card → a second manager.

Each entry reads left-to-right as a process: the input card(s), then the
machine block (shown in the middle — **hover it to see which machine it is**), an
arrow, and the result on the right. Any reader and the duplicator are registered as
**workstations**, so you can look at the block in EMI and jump straight to its
recipes (and back, via recipe-tree lookups on the cards).

> EMI is optional — this only appears when EMI is installed.

---

## 11. Config & commands

**Config** (`config/dynamickeycards-common.toml`):
- `maxRegistrationsPerReader` (default 128) — per-reader registration cap.
- `defaultPulseLengthTicks` (default 60 = 3 seconds) — the accept-signal length used by
  a reader that hasn't had its own set. Per-reader signal lengths can be set directly
  from a reader's link screen (see §9's Create notes).
- `registerModeRange` (default 32) — how many blocks away whoever turned on register mode can
  go before it turns off.
- `sensorMaxReach` (default 2) — how many blocks an advanced sensor's detection range can be
  extended downward, and outward from the wall for a wall sensor. Up to 16.
- `sensorMaxSideReach` (default 1) — how many blocks it can be extended to each side. Up to 16.
  Lowering either value shrinks larger ranges the next time their chunk loads.
- `allowKeycardDuplication` (default true) — when set to false, the card duplicator refuses to
  copy keycards. Issuing member and co-manager cards from a manager access card still works,
  and so does resetting estate keycards and estate maintenance cards.

**Command:**
- `/dynamickeycards transfer <player>` — while looking at one of your readers, hands
  its ownership to another player. Registrations are kept; only the owner changes.
  Operators (permission level 2) can transfer any reader.
- `/dynamickeycards release` — clears the owner of the reader you're looking at, leaving
  it neutral. Registrations are kept. On a neutral reader, arming register mode and
  managing cards takes a golden keycard, and changing settings or picking it up takes a
  golden maintenance card; passing works as before for anyone holding a registered card. Usable on your own readers, and on any reader as an
  operator. **Only an operator can undo it** — with no owner set, nobody counts as the
  owner, so reassigning one with `transfer` needs operator permission.
- `/dynamickeycards protect` — while looking at a reader, protects it and every device linked
  to it, now or later. Players who aren't operators can no longer remove them: not by mining,
  explosions, wrench pickup, a Create contraption, or a Schematicannon, and they stay in place
  even when the block behind them is gone. Operators can still mine a protected device by
  breaking it a second time within 3 seconds. Linked readers are protected one by one.
  Operators only.
- `/dynamickeycards unprotect` — lifts that protection. Operators only.
- `/dk`, `/dks` — short aliases for `/dynamickeycards`. All three behave identically; both
  short forms are provided so that a modpack where one is already taken by another mod can
  still use the other.
