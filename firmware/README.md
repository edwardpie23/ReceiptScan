# Firmware — Phase 2 (Local Output Engine)

Local-only firmware for the Smart Pixel Controller. **No networking yet** — this
phase proves the pixel output engine on the bench. Phase 3 adds the data sources
(xLights E1.31/DDP + our own API) *on top of* this engine.

- **Target board:** ESP32-S3-DevKitC-1 (N16R8)
- **Toolchain:** PlatformIO (Arduino-ESP32)
- **LED library:** FastLED (RMT-driven; 6 ports in Phase 2)

## What it does

Drives up to **6 ports** of WS2812B (5V) or WS2815 (12V) pixels and cycles
through test effects (Breathe → Rainbow → Comet → Chase) so you can verify
wiring, color order, pixel count, and power one port at a time.

## Quick start

1. Install [PlatformIO](https://platformio.org/) (VS Code extension or CLI).
2. Edit `include/config.h` — for **first light**, set `NUM_PORTS 1` and
   `PIXELS_PER_PORT` to your strip's length.
3. Build & flash:
   ```bash
   pio run -t upload      # from the firmware/ directory
   pio device monitor     # watch serial @ 115200
   ```
4. Confirm the strip lights and animates, then raise `NUM_PORTS` to 6.

## Wiring (per port, breadboard)

```
ESP32-S3 GPIO ──[ 330Ω ]──┬── data shifted to 5V via 74AHCT125 ── strip DIN
                          │
ESP32-S3 GND ─────────────┴── common ground with the pixel PSU  ← REQUIRED
Pixel PSU (5V or 12V) ──── strip V+ / GND     (1000µF cap across V+/GND)
```

> **Two rules that prevent 90% of first-time failures:**
> 1. **Common ground** — the ESP32 GND and the pixel PSU GND *must* be tied
>    together, or data is unreliable.
> 2. **Don't power strips from USB** — use a dedicated 5V/12V supply. The low
>    default brightness in `config.h` is a safety net, not a substitute.

The `74AHCT125` level shifter (3.3V → 5V data) is recommended even for short
bench runs; WS281x data is marginal at 3.3V. See `config.h` for the pin map and
the ESP32-S3 reserved-pin notes.

## Default GPIO map (N16R8-safe)

| Port | GPIO |
|------|------|
| 1 | 4 |
| 2 | 5 |
| 3 | 6 |
| 4 | 7 |
| 5 | 15 |
| 6 | 16 |

Chosen to avoid the S3's strapping pins, native USB, SPI flash, and — critically
on the R8 variant — the **octal PSRAM pins (GPIO 33–37)**.

## Roadmap from here

- **Phase 3:** migrate to the I2S/LCD parallel driver (8→16 ports) and add the
  protocol layer — E1.31/DDP receiver + our REST/WebSocket API.
- The test effects here become the seed of the standalone effect engine.
