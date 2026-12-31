# Dynamic Keycards

[한국어 버전 (Korean version)](README_KO.md)

Keycards and player-bound card readers for redstone access control.
A NeoForge mod for Minecraft **1.21.1**.

![The card family: blank cards, keycards, manager and member access cards, and the golden keycard](docs/cards.png)

## What it does

Place a **card reader** — it binds to you. Register a **blank card** on it and the card
becomes a keyed **keycard**; using a registered card on the reader emits a 3-second
redstone signal. That's the whole loop: doors, vaults, and machines that only open for
the right card.

On top of that:

- **Five reader variants** — Insert, Touch, Swipe, Advanced, Obsidian. Identical
  behavior, different looks, four visual states each (idle / accepted / denied /
  register mode). The Obsidian reader has a pricier recipe and mines as slowly as
  obsidian itself.
- **Fork duplication** — the Card Duplicator copies a card onto a blank one. The copy
  inherits everything the source could open *at that moment*; afterwards the two are
  completely independent cards. No remote kill-switches, no orphan-key bookkeeping.
- **Manager & Member access cards** — a manager card's registrations also apply to
  every member card it issued. Duplicate a manager onto a blank card to issue members,
  or onto a blank manager card for a co-manager. Possession is authority — no player
  binding.
- **Golden Keycard** — a skeleton key that operates any reader and can arm register
  mode on readers you don't own (creative-only for now).
- **Estate Keycard** — crafted, then right-click to bind it to you (two-step confirm).
  It then works like a golden keycard, but only on the readers you own — and it keeps
  working even after you hand it to someone else. If you lose one, void them all
  at a card duplicator.
- **Per-card control** — one press in register mode always toggles exactly the card
  you're holding: accepted cards get removed, rejected cards get registered. Related
  copies are never affected. (Member cards are exempt — they're managed only through
  their manager card.)
- **Audible feedback** — high bell = pass, bright pling = registered, low pling =
  removed/cancelled, low bass = denied. Vanilla note-block tones, no custom assets.
- **Dye recycling** — craft any card with a dye to reset it into that color's blank
  card.
- **Sensors** — wall- or ceiling-mounted, in a plain and an advanced tier.
  Hold a continuous redstone signal for as long as something's in range, with a
  configurable release delay. The advanced tier can link to a reader (hold it,
  right-click the reader) and trigger that reader remotely for anyone nearby
  carrying a registered card — its own signal still fires too. It can also link to
  another advanced sensor instead, each driving the other, and can be dyed to match
  your build, reset with a gold nugget.
- **Devices can link to each other** — hold an unplaced reader (or an advanced
  sensor) and right-click a reader in register mode to link them. A reader can be
  linked to more than one other, and the whole linked group accepts a card the
  moment it's registered anywhere in it; everything else about each device stays
  fully independent. Links are stored by device identity, not coordinates, so they
  survive being moved.
- **Linker** — links and unlinks devices that are already placed. Right-click two devices
  in either order, or start with a reader and link a whole room to it in one go. While
  you hold it, lines show what is linked to what.
- **Copies keep their setup** — a device copied with a Create schematic or creative pick
  block brings its registered cards and settings along, ready to be linked where it
  lands.
- **Protection** — `/dynamickeycards protect` keeps everyone but operators from removing a
  reader and the devices linked to it.
- **Transmitter & Receiver** — wireless redstone. A receiver links to a reader, an
  advanced sensor, or a transmitter and reproduces that source's signal at its own
  location, at any distance; it can mirror the source live (with an optional release
  delay) or latch on and off with each trigger. A transmitter feeds the other end,
  from wiring alone or from wiring *and* a direct click.
- **Siren** — a rotating warning light, wired to redstone or linked to a reader,
  transmitter, or advanced sensor. It turns while its input is live and keeps turning
  for a release delay after; the turn speed and that delay are both adjustable, and
  it lights the ground around it. Three modes: silent, a flat mechanical tone, or a
  wailing alarm that carries twice as far. Linked to a reader, it can go off on accepted
  cards or on refused ones.
- **Cards can be worn** — with Curios or Accessories installed, any card goes in the
  necklace slot and is drawn on your chest. Right-click a reader empty-handed and the
  card you have on passes for you.
- **Maintenance cards** — golden and estate maintenance cards open a device's
  settings and pick it up. They deliberately grant no registration or pass access;
  each swaps 1:1 with its keycard whenever you need the other half.

## Integrations (all optional)

| Mod | What you get |
|---|---|
| **EMI** | The machine processes as recipe categories: Card Registering (blank/keycard → keycard, per color) and Card Duplicating (fork / issue member / co-manager, per color), shown as a left-to-right process with the machine as a hoverable catalyst. |
| **Jade** | Readers show their owner and register-mode state; duplicators show whether a copy is pending; protected devices say so. |
| **Curios / Accessories** | Cards go in the necklace slot and are drawn on your chest; a card worn there passes a reader on an empty-handed right-click, so you never have to hold it. |
| **Create** | Standing + wrench right-click on a reader or sensor opens its link screen: two frequency slots let its accept signal transmit wirelessly over a Redstone Link network, **Simultaneous Mode** sends it both wirelessly and over physical redstone at once, and a number display lets you dial in the signal length (holding right-click on it opens a tick/second/minute adjustment scale). Sneak + wrench picks the device up straight into your inventory. Schematics carry a device's registered cards and settings. |

Localized in **7 languages**: English, 한국어, 日本語, Deutsch, Español, Nederlands, 中文(简体).

## Documentation

- [User manual](MANUAL.md) ([한국어](MANUAL_KO.md)) — every interaction, status light,
  and recipe in one place.
- [Changelog](CHANGELOG.md) — full version history.

## Progress

| Version | Highlights |
|---|---|
| 0.0.1 | Four reader variants, 16 colored keycards with unique keys, player binding, redstone pulse, golden keycard, 7-language localization |
| 0.0.2 | Card Duplicator, unregister, golden full reset, user manual |
| 0.0.3 | Snapshot-fork duplication, per-card register/remove toggling |
| 0.0.4 | Manager/member cards, co-managers, registration cap config |
| 0.0.5 | Blank cards split from keycards — unkeyed vs keyed at a glance |
| 0.0.6 | Card family rename; every item type in the creative tab |
| 0.0.7 | EMI recipe-viewer integration |
| 0.0.8 | Naming corrections; EMI recipes for every color |
| 0.0.9 | Feedback tones, Jade support, crown manager texture, plain-language descriptions |
| 0.1.0 | New blank card recipe |
| 0.1.1 | Estate Keycard (owner-scoped master key) |
| 0.1.2 | Configurable pulse length, reader ownership transfer command |
| 0.1.3 | Obsidian Card Reader, Create integration (Link Mode + wrench pickup), renewed card textures |
| 0.1.4 | Pulse length adjustment UI, Link Mode rename, wrench-pickup confirmation step |
| 0.1.5 | Sensors (wall/ceiling, plain & advanced), advanced-sensor↔reader linking + dyeing, reader-to-reader linking, Mixed Mode |
| 0.1.6 | Sensor-to-sensor linking, links survive Create schematics/contraptions, quieter link sounds |
| 0.1.7 | Readers can link to more than one other reader, linking requires register mode, link cleanup on break, interruptible register mode, customizable detection range for advanced sensors |
| 0.1.8 | Transmitter & Receiver, maintenance cards, DK chip, device links stored by identity so they survive schematics and moves, mode-name overhaul |
| 0.1.9 | Siren, wearable cards (Curios / Accessories necklace slot) |
| 0.2.0 | Linker with link lines, reader protection command, Create schematics carry cards and settings |
| 0.2.1 | Resetting lost estate keycards and estate maintenance cards at the Card Duplicator, new linker recipe, removed cards stay removed |

## Requirements

- Minecraft 1.21.1
- NeoForge 21.1.233+

## Community

- [Issue tracker](https://github.com/merubox/DynamicKeycards/issues) — bug reports and
  feature requests (templates provided).
- [Discord](https://discord.gg/KDejhW2JDA)

## License

MIT
