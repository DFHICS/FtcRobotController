package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.util.ReadWriteFile;

import org.firstinspires.ftc.robotcore.internal.system.AppUtil;

import java.io.File;

/*
 * ============================================================================
 *  ROBOT SETTINGS  —  shared by FlywheelCalibrate and ShooterTeleOp
 * ============================================================================
 *  This class holds the numbers we tune on the field:
 *     - the flywheel's target speed and PIDF numbers
 *     - the driver's top speed in NORMAL mode and in SLOW mode
 *
 *  "static" means there is only ONE copy of each value, shared by every
 *  program (OpMode) on the robot. On top of that, save() writes the values to
 *  a small text file on the Control Hub, so they survive turning the robot off.
 *
 *  Workflow:
 *     1. Run "Flywheel Calibrate" on the field, tune the numbers, press X to save.
 *     2. Run "Shooter TeleOp" — it calls load() and uses your tuned numbers.
 *
 *  The numbers below are only DEFAULTS, used if nothing has been saved yet.
 * ============================================================================
 */
public class RobotSettings {

    // ---- Flywheel defaults ----
    //   F (feedforward) does most of the work:  F = 32767 / (max ticks per second)
    //   P is about F / 10,  I is about P / 10,  D usually stays 0.
    //   Example for a 6000 RPM motor: max = 2800 ticks/sec -> F = 11.7, P = 1.17, I = 0.117
    // Two PRESET speeds — the operator picks one during the match:
    //   CLOSE = shooting from near the goal,  FAR = shooting from far away.
    // Placeholder numbers: tune both in Flywheel Calibrate!
    public static double closeRPM = 4000;
    public static double farRPM   = 4800;
    public static double p = 1.17;
    public static double i = 0.117;
    public static double d = 0.0;
    public static double f = 11.7;

    // ---- Drive defaults ----
    // Speeds go from 0.1 (very slow) to 1.0 (full speed).
    // Example: 0.7 means full stick only gives 70% power.
    public static double driveMaxSpeed = 0.8;   // NORMAL mode top speed
    public static double slowModeSpeed = 0.4;   // SLOW mode top speed (for lining up)

    // File on the Control Hub where the values are saved
    static final String FILE_NAME = "robot_settings.txt";

    /** Save the current values to the Control Hub. */
    public static void save() {
        File file = AppUtil.getInstance().getSettingsFile(FILE_NAME);
        String data = closeRPM + "," + farRPM + "," + p + "," + i + "," + d + "," + f + ","
                + driveMaxSpeed + "," + slowModeSpeed;
        ReadWriteFile.writeFile(file, data);
    }

    /**
     * Load saved values from the Control Hub.
     * Returns true if it worked, false if nothing was saved yet (defaults stay).
     */
    public static boolean load() {
        try {
            File file = AppUtil.getInstance().getSettingsFile(FILE_NAME);
            if (!file.exists()) {
                return false;
            }
            String[] parts = ReadWriteFile.readFile(file).trim().split(",");
            if (parts.length != 8) {
                return false;   // saved by an older version — keep the defaults, recalibrate
            }
            double[] v = new double[8];
            for (int n = 0; n < 8; n++) {
                v[n] = Double.parseDouble(parts[n]);   // read ALL first, so a bad file changes nothing
            }
            closeRPM      = v[0];
            farRPM        = v[1];
            p             = v[2];
            i             = v[3];
            d             = v[4];
            f             = v[5];
            driveMaxSpeed = v[6];
            slowModeSpeed = v[7];
            return true;
        } catch (Exception e) {
            return false;   // file was missing or damaged — keep the defaults
        }
    }
}
