# Phase 1 — Product Blueprint & Bill of Materials

**Project:** WS2812B/WS2815 Smart Pixel Controller
**Status:** Phase 1 LOCKED ✅
**Last updated:** 2026-06-24

---

## 1. Product definition

A WS2812B/WS2815 pixel controller for the light-show market that wins on
**ease-of-use and software**, priced below Falcon/Genius — and grows toward
feature parity over time.

> One-liner: *"The controller for people who find WLED too basic and Falcon too much."*

---

## 2. Positioning — the wedge against Falcon / Genius

| | Falcon F16 / Genius | **Our v1** |
|---|---|---|
| Ports | 16 (expandable to 48) | **8–12** |
| Price | ~$230 | **~$99–149** |
| Setup | Powerful but intimidating | **Dead-simple, modern UI** |
| Software | Functional (FPP / proprietary) | **Polished, our own — the moat** |
| Smart receivers | Mature | Designed-for, ships in v2 |
| Compatibility | E1.31 / DDP / ZCPP | **E1.31 / DDP + open custom API** |

**Strategy:** enter *underneath and beside* the incumbents — easier + cheaper in
a tier they half-ignore — then climb toward the 16-port serious buyer as we earn
reliability and trust. Do **not** start a head-to-head price war on identical
feature sets; the incumbents have volume, mature firmware, and a trusted name.

---

## 3. Locked technical decisions

- **Brain:** ESP32-S3 (with PSRAM) — cleanly covers 6 → 12 → 16 ports.
- **Pixels:** WS2812B (5V) **and** WS2815 (12V) — dual-voltage via split power
  rails + buck converter.
- **Outputs:** 6 fused, level-shifted ports in the first build; firmware built on
  the I2S/LCD parallel driver so 8 → 12 → 16 is a config change, not a redesign.
- **Control sources:** xLights (E1.31/DDP) **+** our own software (REST/WebSocket
  API) **+** an on-device standalone effect engine.
- **Scale to 24+:** network **two units** (scale-out), not one monolithic board.
- **Roadmap-reserved:** differential smart-receiver support — designed for now,
  built in v2.

---

## 4. v1 Bill of Materials (target ~$99–149 retail)

| Component | Spec | Role |
|---|---|---|
| ESP32-S3 (PSRAM) | WROOM-1 module | Brain, parallel pixel output |
| Level shifters | 2× 74AHCT125 | 3.3V → 5V, 6+ channels |
| Buck converter | LM2596 / MP1584 | Derives logic 5V/3.3V from 5V *or* 12V input |
| Pixel power input | Fused screw terminal | Accepts 5V or 12V PSU |
| Per-port protection | 6× data resistor (330–470Ω) + 6× fuse | Protection per output |
| Input cap | 1000µF electrolytic | Inrush protection |
| 100M Ethernet | LAN8720 PHY (RMII) | Reliable at high pixel counts (vs Wi-Fi flicker) |
| OLED | SSD1306 | IP / FPS / per-port status |
| Enclosure (Phase 5) | IP-rated + connectors | Outdoor-ready |

**Cost reality check:** BOM ~$40–55, but true per-unit cost at low volume (PCB
assembly, enclosure, fusing, test, RMA reserve) is realistically **$70–110**.
Margin is real but earned through volume + reputation, not the cheap BOM.

---

## 5. Architecture

```
  xLights ──┐        ┌── OUR software (REST + WebSocket API)  <- the moat
 (E1.31/DDP)▼        ▼
        ┌───────────────────────────────┐
        │   ESP32-S3                     │
        │   ┌─────────────────────────┐  │
        │   │ Protocol layer:         │  │
        │   │  • E1.31/DDP receiver   │  │ <- xLights compat
        │   │  • Custom API           │  │ <- our software
        │   │  • Standalone engine    │  │ <- no-PC fallback
        │   │  • [smart-rx hook] v2   │  │ <- designed-for
        │   └──────────┬──────────────┘  │
        │   I2S/LCD parallel x6->16       │
        └──────┬─────────────────────────┘
          2x 74AHCT125 -> 6 fused ports -> WS2812B/WS2815
                 ▲
        5V/12V PSU -> Buck -> logic   |   LAN8720 Ethernet
```

**Core idea:** a protocol layer sits in front of the pixel-driver layer. xLights,
our own software, the standalone engine, and (later) smart receivers are just
"sources" feeding the same multi-port output engine. Designing that seam now is
what makes the custom software a drop-in later instead of a rewrite — and the
custom software is the actual moat against Falcon/Genius.

---

## 6. Product roadmap

- **v1** — 6→12 port ESP32-S3 controller, ~$99–149, Ethernet, our software,
  rock-solid E1.31/DDP receiver. Win on ease + price.
- **v2** — differential smart-receiver ecosystem → compete for the 16-port buyer.
- **v3** — 16-port unit + scale-out (2 units = 24+) once field-proven.

---

## 7. Phase 2 entry criteria

- Toolchain: PlatformIO (Arduino-ESP32 framework).
- Minimum test rig (~$40): ESP32-S3 board, short WS2812B (5V) strip, short
  WS2815 (12V) strip, a 5V + a 12V supply, one 74AHCT125 level shifter, a buck
  converter, breadboard + jumpers.
- Phase 2 starts with a single port driving a small string locally (no network),
  then scales to all 6 ports before any networking is added.
