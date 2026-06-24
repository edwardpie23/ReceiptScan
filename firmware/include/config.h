// ============================================================================
//  config.h  -  Phase 2 build-time configuration
//
//  Everything you tweak while bench-testing lives here. Start with ONE port
//  and a short strip, confirm it lights, then raise NUM_PORTS / PIXELS_PER_PORT.
// ============================================================================
#pragma once

// ---------------------------------------------------------------------------
//  Ports
// ---------------------------------------------------------------------------
//  How many output ports are active. Start at 1 for first light, then 6.
//  Range: 1..6 in Phase 2 (RMT-driven). The board design scales to 16 later
//  via the I2S/LCD parallel driver - that is a Phase 3+ firmware change.
#define NUM_PORTS          6

//  Pixels per port. Keep small (e.g. 30) on the bench - a 30-LED strip at full
//  white is already ~1.8 A on 5V. Raise only with adequate power + injection.
#define PIXELS_PER_PORT    30

// ---------------------------------------------------------------------------
//  GPIO pin map  (ESP32-S3-DevKitC-1, N16R8)
// ---------------------------------------------------------------------------
//  These pins are chosen to AVOID the S3's reserved lines:
//    - GPIO 0, 3, 45, 46 : strapping pins
//    - GPIO 19, 20       : native USB (D-/D+)
//    - GPIO 26..32       : SPI flash
//    - GPIO 33..37       : OCTAL PSRAM on the R8 variant  <-- important!
//    - GPIO 43, 44       : default UART0 TX/RX
//  The pins below are all safe, free GPIOs on the N16R8.
static const int PORT_PINS[NUM_PORTS] = {
    4,   // Port 1
    5,   // Port 2
    6,   // Port 3
    7,   // Port 4
    15,  // Port 5
    16,  // Port 6
};

// ---------------------------------------------------------------------------
//  Pixel type & color order
// ---------------------------------------------------------------------------
//  WS2812B (5V) and WS2815 (12V) share the same protocol and GRB color order,
//  so the SAME firmware drives both - only the power wiring differs. If reds
//  and greens look swapped on your strip, flip this to RGB.
#define LED_COLOR_ORDER    GRB

// ---------------------------------------------------------------------------
//  Power safety
// ---------------------------------------------------------------------------
//  Global brightness cap (0-255). Kept LOW by default so an under-powered
//  bench setup can't brown out the board. Raise once you have a proper PSU.
#define DEFAULT_BRIGHTNESS  64

//  Soft current limit. FastLED dims output to stay under this estimate, a
//  safety net against accidentally pulling more than your bench supply gives.
//  Set to your PSU's amps headroom (e.g. a 5V/3A supply -> ~2500 mA).
#define PSU_VOLTS           5
#define PSU_MILLIAMPS       2000

// ---------------------------------------------------------------------------
//  Test pattern
// ---------------------------------------------------------------------------
//  Seconds to spend on each built-in test effect before advancing.
#define EFFECT_DURATION_S   6

//  If true, each port gets a distinct base hue so you can tell ports apart
//  at a glance while wiring (Port 1 red-ish, Port 2 orange, ... rainbow).
#define PORT_LOCATOR_TINT   true
