# SOLARBOT

**A native Android command centre for a solar-powered autonomous utility robot.**

SOLARBOT is my B.Tech robotics project, built with **Kotlin, Jetpack Compose, and Material 3**. The Android app demonstrates how an operator can monitor the robot, issue movement commands, and switch between manual and autonomous operation.

**Current status:** The Android demo has been built as a standalone APK and tested on a OnePlus Nord2 5G. The controls and telemetry run in **Demo Mode**. Live ESP32 communication is in development.

## What the app does

| Screen | Features |
| --- | --- |
| **Dashboard** | Robot connection and mode summary, an animated scanner over a render based on the physical prototype, and a shortcut to manual controls. |
| **Manual** | Four hold-to-move controls with animated press feedback. The robot reticle shows the requested direction. Releasing a key returns the simulation to stopped, and conflicting inputs stop simulated movement. |
| **Autonomous** | Start and end the autonomous demo. A radar sweep runs while the demo is active and disappears when it stops. |
| **Sensors** | Two ultrasonic distance gauges, a proximity buzzer indicator, and a dial showing the commanded servo angle. All values are labeled as simulated. |
| **Connectivity** | Shows the connection state and data source. This is where the live ESP32 connection will be configured. |

The **Stop Demo** control latches the simulated stop and disables movement until the operator resets it. The radar sweep and direction beam visualize app state.

## How it fits the robot

The **Android app** is the operator interface. The **ESP32** handles sensor readings, motor control, and onboard obstacle avoidance. The seller-supplied sketch uses a RemoteXY Wi-Fi access point and includes directional inputs, an autonomous mode, two ultrasonic sensors, a servo, and a proximity buzzer.

The custom app will communicate with the ESP32 over local Wi-Fi after the firmware and app agree on a message format. The first integration milestone is a read-only status response, followed by verified sensor telemetry. Live motor commands come after firmware-side stop and disconnect behavior can be tested on the physical robot.

## Run the Android demo

1. Clone or download this repository and open it in **Android Studio**.
2. Wait for **Gradle Sync** to finish.
3. Select an Android phone or emulator and click **Run**. The app supports **Android 8.0 (API 26)** and later.
4. Open **Manual**, hold a direction, and release it to see the simulation respond. Open **Autonomous** to try the radar and demo stop.

The demo works without the physical robot. To create an installable debug APK, use **Build → Generate Bundle(s) / APK(s) → Generate APK(s)**. The APK is saved under `app/build/outputs/apk/debug/`.

## Project goals

This project explores how a solar-powered utility robot can combine local autonomous behavior with a phone-based operator interface. The prototype connects to **SDG 7 — Affordable and Clean Energy** through its solar-powered design and **SDG 9 — Industry, Innovation and Infrastructure** through its robotics and embedded systems work.
