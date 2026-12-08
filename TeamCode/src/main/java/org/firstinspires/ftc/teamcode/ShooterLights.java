package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.hardware.DigitalChannel;
import com.qualcomm.robotcore.hardware.HardwareMap;

/*
 * ============================================================================
 *  SHOOTER LIGHTS  —  two REV Digital LED Indicators, one on each side
 * ============================================================================
 *  The lights tell the drivers what the flywheel is doing:
 *     OFF   = flywheel is off
 *     RED   = flywheel is on but still speeding up — DON'T shoot yet
 *     GREEN = flywheel is up to speed — SHOOT!
 *
 *  WIRING: each LED Indicator plugs into one DIGITAL port on the Control Hub.
 *  One port has two channels (one for green, one for red).
 *     Left LED  -> digital port 0-1   (channel 0 = green, channel 1 = red)
 *     Right LED -> digital port 2-3   (channel 2 = green, channel 3 = red)
 *
 *  ROBOT CONFIGURATION (Digital Devices on the Control Hub):
 *     channel 0: leftGreen     channel 1: leftRed
 *     channel 2: rightGreen    channel 3: rightRed
 *
 *  The lights are OPTIONAL. If they aren't in the configuration, this class
 *  just does nothing — the program won't crash.
 *
 *  If the colours come out backwards (green when it should be red), swap the
 *  names in the configuration. If the lights are ON when they should be OFF,
 *  change LED_ON below from false to true.
 * ============================================================================
 */
public class ShooterLights {

    // The REV LED Indicator is "active low": sending false turns the light ON.
    static final boolean LED_ON  = false;
    static final boolean LED_OFF = !LED_ON;

    DigitalChannel leftGreen, leftRed, rightGreen, rightRed;

    /** Find the lights in the robot configuration (any that are missing are skipped). */
    public ShooterLights(HardwareMap hardwareMap) {
        leftGreen  = setUp(hardwareMap, "leftGreen");
        leftRed    = setUp(hardwareMap, "leftRed");
        rightGreen = setUp(hardwareMap, "rightGreen");
        rightRed   = setUp(hardwareMap, "rightRed");
        off();
    }

    /** True if at least one light was found in the configuration. */
    public boolean installed() {
        return leftGreen != null || leftRed != null || rightGreen != null || rightRed != null;
    }

    /** Flywheel off: all lights off. */
    public void off() {
        set(false, false);
    }

    /** Flywheel speeding up: red. */
    public void spinningUp() {
        set(false, true);
    }

    /** Flywheel up to speed: green. */
    public void ready() {
        set(true, false);
    }

    /** One call that picks the right colour for you. */
    public void show(boolean flywheelOn, boolean atSpeed) {
        if (!flywheelOn)  off();
        else if (atSpeed) ready();
        else              spinningUp();
    }

    // ---- helpers ----

    void set(boolean green, boolean red) {
        write(leftGreen,  green);
        write(rightGreen, green);
        write(leftRed,    red);
        write(rightRed,   red);
    }

    void write(DigitalChannel led, boolean on) {
        if (led != null) {
            led.setState(on ? LED_ON : LED_OFF);
        }
    }

    DigitalChannel setUp(HardwareMap hardwareMap, String name) {
        DigitalChannel led = hardwareMap.tryGet(DigitalChannel.class, name);
        if (led != null) {
            led.setMode(DigitalChannel.Mode.OUTPUT);
        }
        return led;
    }
}
