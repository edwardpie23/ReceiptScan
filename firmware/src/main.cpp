// ============================================================================
//  Smart Pixel Controller - Phase 2 Firmware  (LOCAL ONLY, no network)
//
//  Drives WS2812B (5V) / WS2815 (12V) pixels on up to 6 ports and cycles
//  through built-in test effects so you can verify wiring, color order, and
//  power one port at a time on the bench.
//
//  This is the "output engine" the later protocol layer (xLights E1.31/DDP +
//  our own API) will feed. Keeping it self-contained now means Phase 3 adds a
//  data SOURCE on top, not a rewrite.
//
//  How to read the light show:
//    - Effects cycle every EFFECT_DURATION_S seconds (see config.h).
//    - With PORT_LOCATOR_TINT on, each port shows a different base hue so you
//      can tell Port 1 from Port 6 while wiring.
//    - Serial @ 115200 prints which effect is running.
// ============================================================================
#include <Arduino.h>
#include <FastLED.h>
#include "config.h"

// ---------------------------------------------------------------------------
//  Pixel buffers - one row of CRGB per port.
// ---------------------------------------------------------------------------
CRGB leds[NUM_PORTS][PIXELS_PER_PORT];

// FastLED's addLeds<> needs the data pin as a COMPILE-TIME constant, so we
// can't register ports in a runtime loop. We register all 6 explicitly and
// guard each with NUM_PORTS so unused ports cost nothing.
static void registerStrips() {
#if NUM_PORTS >= 1
    FastLED.addLeds<WS2812B, 4,  LED_COLOR_ORDER>(leds[0], PIXELS_PER_PORT);
#endif
#if NUM_PORTS >= 2
    FastLED.addLeds<WS2812B, 5,  LED_COLOR_ORDER>(leds[1], PIXELS_PER_PORT);
#endif
#if NUM_PORTS >= 3
    FastLED.addLeds<WS2812B, 6,  LED_COLOR_ORDER>(leds[2], PIXELS_PER_PORT);
#endif
#if NUM_PORTS >= 4
    FastLED.addLeds<WS2812B, 7,  LED_COLOR_ORDER>(leds[3], PIXELS_PER_PORT);
#endif
#if NUM_PORTS >= 5
    FastLED.addLeds<WS2812B, 15, LED_COLOR_ORDER>(leds[4], PIXELS_PER_PORT);
#endif
#if NUM_PORTS >= 6
    FastLED.addLeds<WS2812B, 16, LED_COLOR_ORDER>(leds[5], PIXELS_PER_PORT);
#endif
    // NOTE: the pin literals above must match PORT_PINS[] in config.h. They are
    // duplicated here only because FastLED requires compile-time pins.
}

// Per-port hue offset so ports are visually distinguishable while wiring.
static inline uint8_t portTint(int port) {
    return PORT_LOCATOR_TINT ? (uint8_t)(port * (256 / NUM_PORTS)) : 0;
}

// ---------------------------------------------------------------------------
//  Test effects. Each takes the elapsed frame counter so animations move.
//  These are deliberately simple - they exist to validate hardware, and they
//  double as the seed of the standalone effect engine in the product roadmap.
// ---------------------------------------------------------------------------

// 1) Solid breathing color - quickest "is this port alive?" check.
static void fxBreathe(uint32_t f) {
    uint8_t b = beatsin8(20, 20, 255);  // smooth 0.33 Hz breathe
    for (int p = 0; p < NUM_PORTS; p++) {
        CHSV c(96 + portTint(p), 255, b);  // green-ish base + per-port tint
        fill_solid(leds[p], PIXELS_PER_PORT, c);
    }
}

// 2) Rainbow flow - confirms color order (looks wrong if GRB/RGB is off).
static void fxRainbow(uint32_t f) {
    for (int p = 0; p < NUM_PORTS; p++) {
        for (int i = 0; i < PIXELS_PER_PORT; i++) {
            uint8_t hue = (uint8_t)(f * 2 + i * 7 + portTint(p));
            leds[p][i] = CHSV(hue, 255, 255);
        }
    }
}

// 3) Color wipe / comet - confirms pixel ORDER and the full strip length.
static void fxComet(uint32_t f) {
    for (int p = 0; p < NUM_PORTS; p++) {
        fadeToBlackBy(leds[p], PIXELS_PER_PORT, 40);
        int head = (f / 1) % PIXELS_PER_PORT;
        leds[p][head] = CHSV(portTint(p), 200, 255);
    }
}

// 4) Theater chase - classic moving dots, easy to spot dead/missing pixels.
static void fxChase(uint32_t f) {
    for (int p = 0; p < NUM_PORTS; p++) {
        fill_solid(leds[p], PIXELS_PER_PORT, CRGB::Black);
        for (int i = (f / 3) % 3; i < PIXELS_PER_PORT; i += 3) {
            leds[p][i] = CHSV(portTint(p), 255, 255);
        }
    }
}

// Effect table + names for the serial log.
typedef void (*EffectFn)(uint32_t);
static EffectFn  effects[]     = { fxBreathe, fxRainbow, fxComet, fxChase };
static const char* effectNames[] = { "Breathe", "Rainbow", "Comet", "Chase" };
static const int NUM_EFFECTS   = sizeof(effects) / sizeof(effects[0]);

// ---------------------------------------------------------------------------
void setup() {
    Serial.begin(115200);
    delay(300);  // let native-USB CDC enumerate before first prints

    Serial.println();
    Serial.println(F("========================================"));
    Serial.println(F(" Smart Pixel Controller - Phase 2 (local)"));
    Serial.print  (F(" Ports: "));        Serial.println(NUM_PORTS);
    Serial.print  (F(" Pixels/port: "));  Serial.println(PIXELS_PER_PORT);
    Serial.print  (F(" Brightness cap: "));Serial.println(DEFAULT_BRIGHTNESS);
    Serial.print  (F(" Power budget: "));
    Serial.print(PSU_VOLTS); Serial.print(F("V / "));
    Serial.print(PSU_MILLIAMPS); Serial.println(F(" mA"));
    Serial.println(F("========================================"));

    registerStrips();
    FastLED.setBrightness(DEFAULT_BRIGHTNESS);
    FastLED.setMaxPowerInVoltsAndMilliamps(PSU_VOLTS, PSU_MILLIAMPS);

    // Brief all-ports flash so you can confirm every wired port is alive.
    for (int p = 0; p < NUM_PORTS; p++)
        fill_solid(leds[p], PIXELS_PER_PORT, CRGB(40, 40, 40));
    FastLED.show();
    delay(500);
}

void loop() {
    static uint32_t frame      = 0;
    static int      effectIdx  = 0;
    static uint32_t lastSwitch = 0;

    // Advance to the next effect every EFFECT_DURATION_S seconds.
    uint32_t now = millis();
    if (now - lastSwitch >= (uint32_t)EFFECT_DURATION_S * 1000UL) {
        lastSwitch = now;
        effectIdx  = (effectIdx + 1) % NUM_EFFECTS;
        Serial.print(F("[effect] "));
        Serial.println(effectNames[effectIdx]);
    }

    effects[effectIdx](frame);
    FastLED.show();

    frame++;
    FastLED.delay(16);  // ~60 FPS, and FastLED handles RMT timing safely
}
