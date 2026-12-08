package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.util.ElapsedTime;

/*
 * ============================================================================
 *  FLYWHEEL CALIBRATE  —  tune the flywheel and drive speeds on the test field
 * ============================================================================
 *  Only Gamepad 1 is used.
 *
 *  CONTROLS (Gamepad 1)
 *     Left stick ............ drive forward/back + strafe
 *     Right stick (X) ....... turn
 *     Left trigger (hold) ... SLOW mode (in the TeleOp, slow mode is the
 *                             left bumper — here the bumpers change step size)
 *     D-pad LEFT / RIGHT .... choose which value to change
 *                             (Close RPM, Far RPM, P, I, D, F, Drive max, Slow mode)
 *                             Selecting Close RPM or Far RPM also makes the
 *                             flywheel spin at THAT preset, so you can test it.
 *     D-pad UP / DOWN ....... raise / lower the chosen value
 *     Right bumper .......... bigger steps (x10)
 *     Left bumper ........... smaller steps (/10)
 *     Y ..................... flywheel ON / OFF
 *     Right stick BUTTON .... (hold) top speed test: flywheel at FULL power,
 *                             screen shows top speed + suggested F, P, I
 *     Right trigger (hold) .. run intake + transfer to load balls
 *     A ..................... feed one ball (only when up to speed)
 *                             If there's no feeder servo yet, A does nothing —
 *                             hold the right trigger and the transfer pushes
 *                             balls straight into the flywheel instead.
 *     X ..................... SAVE values to the Control Hub
 *     B ..................... reload the last SAVED values (undo changes)
 *
 *  HOW TO TUNE (see the instructions doc for full detail)
 *     0. Hold the right stick button for ~3 seconds. Set F, P and I to the
 *        suggested starting numbers on screen. D stays 0.
 *     1. Select Close RPM, shoot from your CLOSE spot, adjust until shots land.
 *        Then select Far RPM and do the same from your FAR spot.
 *     2. Watch "Current RPM". F should get it CLOSE to the target on its own.
 *        Turn P and I to 0, then raise F until Current RPM is just under target.
 *     3. Raise P until the flywheel gets back up to speed quickly after a shot
 *        ("Recover time"). If the RPM bounces up and down, P is too high.
 *     4. Add a little I only if it settles a bit below target and stays there.
 *     5. D is usually left at 0 for flywheels.
 *     6. Drive around. Lower "Drive max" until the driver feels in control.
 *        Hold the left trigger and set "Slow mode" for careful lining up.
 *     7. Press X to SAVE. Shooter TeleOp will use the saved values.
 *
 *  Config names: frontLeft, frontRight, backLeft, backRight,
 *                intake, transfer, flywheel, feeder (feeder is optional)
 * ============================================================================
 */

@TeleOp(name = "Flywheel Calibrate", group = "Tuning")
public class FlywheelCalibrate extends LinearOpMode {

    // Same hardware numbers as the TeleOp — keep these matching!
    static final double TICKS_PER_REV  = 28;
    static final double RPM_TOLERANCE  = 100;
    static final double INTAKE_POWER   = 1.0;
    static final double TRANSFER_POWER = 1.0;
    static final double FEED_POWER     = 1.0;
    static final double FEED_TIME_MS   = 250;

    // The values we can tune, in the order the d-pad cycles through them
    static final String[] NAMES = {"Close RPM", "Far RPM", "P", "I", "D", "F", "Drive max", "Slow mode"};

    // Starting step size for each value (bumpers change it by x10 or /10)
    //   Close/Far RPM 100, P 1, I 0.1, D 0.01, F 1, Drive max 0.05, Slow mode 0.05
    double[] steps = {100, 100, 1, 0.1, 0.01, 1, 0.05, 0.05};

    int selected = 0;   // which value is chosen (0 = Close RPM)

    // Which preset the flywheel is aiming for. Selecting "Close RPM" or
    // "Far RPM" with the d-pad switches it, so you hear/test that speed.
    boolean shootingFar = false;

    DcMotor frontLeft, frontRight, backLeft, backRight;
    DcMotor intake, transfer;
    DcMotorEx flywheel;
    CRServo feeder;
    ShooterLights lights;

    @Override
    public void runOpMode() {

        frontLeft  = hardwareMap.get(DcMotor.class, "frontLeft");
        frontRight = hardwareMap.get(DcMotor.class, "frontRight");
        backLeft   = hardwareMap.get(DcMotor.class, "backLeft");
        backRight  = hardwareMap.get(DcMotor.class, "backRight");

        // Same directions and BRAKE as the TeleOp — keep these matching!
        frontLeft.setDirection(DcMotorSimple.Direction.REVERSE);
        backLeft.setDirection(DcMotorSimple.Direction.REVERSE);
        frontRight.setDirection(DcMotorSimple.Direction.FORWARD);
        backRight.setDirection(DcMotorSimple.Direction.FORWARD);
        frontLeft.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        frontRight.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        backLeft.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        backRight.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

        // RESET THE DRIVE MOTOR MODE (done for you — don't remove!)
        // A motor REMEMBERS its mode from the last program that ran. If an
        // autonomous left the motors in RUN_TO_POSITION, they will try to
        // drive back to the auto's old target as soon as they get power,
        // so the robot moves on its own. Setting the mode here fixes that.
        for (DcMotor m : new DcMotor[]{frontLeft, frontRight, backLeft, backRight}) {
            m.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
            m.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        }

        intake   = hardwareMap.get(DcMotor.class, "intake");
        transfer = hardwareMap.get(DcMotor.class, "transfer");
        flywheel = hardwareMap.get(DcMotorEx.class, "flywheel");
        // tryGet returns null instead of crashing if "feeder" isn't in the
        // configuration — so this program works before the feeder is built.
        feeder   = hardwareMap.tryGet(CRServo.class, "feeder");
        lights   = new ShooterLights(hardwareMap);   // optional, like the feeder

        // If the TeleOp reverses any of these motors, reverse them here too!

        flywheel.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        flywheel.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        if (feeder != null) feeder.setPower(0);

        // Start from the last saved values (or the defaults if none saved yet)
        boolean loaded = RobotSettings.load();
        applyPIDF();

        boolean flywheelOn = false;
        boolean feeding = false;
        ElapsedTime feedTimer = new ElapsedTime();

        // For measuring how well the flywheel recovers after a shot
        double lowestRPMAfterShot = 0;
        double recoverTimeMs = 0;
        boolean waitingToRecover = false;
        boolean prevAtSpeed = false;

        // Fastest speed seen during the top speed test (ticks per second)
        double topTicksPerSec = 0;
        ElapsedTime recoverTimer = new ElapsedTime();

        // Last loop's buttons, for edge detection
        boolean prevUp = false, prevDown = false, prevLeft = false, prevRight = false;
        boolean prevLB = false, prevRB = false, prevY = false, prevA = false;
        boolean prevX = false, prevB = false;

        String message = loaded ? "Loaded saved values." : "No saved values yet — using defaults.";

        telemetry.addLine("Flywheel Calibrate ready. Press PLAY.");
        telemetry.addLine(message);
        telemetry.update();

        waitForStart();

        while (opModeIsActive()) {

            // ---------- Read button presses (true only on the loop it's pressed) ----------
            boolean upPressed    = gamepad1.dpad_up    && !prevUp;
            boolean downPressed  = gamepad1.dpad_down  && !prevDown;
            boolean leftPressed  = gamepad1.dpad_left  && !prevLeft;
            boolean rightPressed = gamepad1.dpad_right && !prevRight;
            boolean lbPressed    = gamepad1.left_bumper  && !prevLB;
            boolean rbPressed    = gamepad1.right_bumper && !prevRB;
            boolean yPressed     = gamepad1.y && !prevY;
            boolean aPressed     = gamepad1.a && !prevA;
            boolean xPressed     = gamepad1.x && !prevX;
            boolean bPressed     = gamepad1.b && !prevB;

            prevUp = gamepad1.dpad_up;       prevDown = gamepad1.dpad_down;
            prevLeft = gamepad1.dpad_left;   prevRight = gamepad1.dpad_right;
            prevLB = gamepad1.left_bumper;   prevRB = gamepad1.right_bumper;
            prevY = gamepad1.y;              prevA = gamepad1.a;
            prevX = gamepad1.x;              prevB = gamepad1.b;

            // ---------- Choose which value to change ----------
            if (rightPressed) selected = (selected + 1) % NAMES.length;
            if (leftPressed)  selected = (selected - 1 + NAMES.length) % NAMES.length;
            if (selected == 0) shootingFar = false;   // tuning Close -> shoot at Close speed
            if (selected == 1) shootingFar = true;    // tuning Far   -> shoot at Far speed

            // ---------- Change step size ----------
            if (rbPressed) steps[selected] *= 10;
            if (lbPressed) steps[selected] /= 10;

            // ---------- Raise / lower the chosen value ----------
            if (upPressed)   changeValue(selected, steps[selected]);
            if (downPressed) changeValue(selected, -steps[selected]);
            if (upPressed || downPressed) applyPIDF();

            // ---------- Save / reload ----------
            if (xPressed) {
                RobotSettings.save();
                message = "SAVED!";
                gamepad1.rumble(300);
            }
            if (bPressed) {
                message = RobotSettings.load() ? "Reloaded saved values." : "Nothing saved yet.";
                applyPIDF();
            }

            // ---------- Mecanum drive (same math as the TeleOp) ----------
            double y  = -gamepad1.left_stick_y;
            double x  =  gamepad1.left_stick_x * 1.1;
            double rx =  gamepad1.right_stick_x;
            double denominator = Math.max(Math.abs(y) + Math.abs(x) + Math.abs(rx), 1);

            boolean slowMode = gamepad1.left_trigger > 0.1;
            double speed = slowMode ? RobotSettings.slowModeSpeed : RobotSettings.driveMaxSpeed;

            frontLeft.setPower((y + x + rx) / denominator * speed);
            backLeft.setPower((y - x + rx) / denominator * speed);
            frontRight.setPower((y - x - rx) / denominator * speed);
            backRight.setPower((y + x - rx) / denominator * speed);

            // ---------- Flywheel ----------
            if (yPressed) flywheelOn = !flywheelOn;

            // TOP SPEED TEST: hold the right stick button to run the flywheel at
            // FULL power (no PID). We record the fastest speed it reaches, and
            // suggest a starting F = 32767 / top speed.
            boolean topSpeedTest = gamepad1.right_stick_button;

            double targetRPM = shootingFar ? RobotSettings.farRPM : RobotSettings.closeRPM;
            double targetTicksPerSec = targetRPM / 60.0 * TICKS_PER_REV;
            if (topSpeedTest) {
                flywheel.setPower(1.0);
                topTicksPerSec = Math.max(topTicksPerSec, flywheel.getVelocity());
            } else if (flywheelOn) {
                flywheel.setVelocity(targetTicksPerSec);
            } else {
                flywheel.setPower(0);
            }

            double currentRPM = flywheel.getVelocity() / TICKS_PER_REV * 60.0;
            double error = targetRPM - currentRPM;
            boolean atSpeed = flywheelOn && Math.abs(error) < RPM_TOLERANCE;
            lights.show(flywheelOn, atSpeed);

            // ---------- Intake + transfer to load balls ----------
            if (gamepad1.right_trigger > 0.1) {
                intake.setPower(INTAKE_POWER);
                transfer.setPower(TRANSFER_POWER);
            } else {
                intake.setPower(0);
                transfer.setPower(0);
            }

            // ---------- Feeder: one quarter turn per press (skipped if no feeder) ----------
            if (feeder != null) {
                if (aPressed && atSpeed && !feeding) {
                    feeding = true;
                    feedTimer.reset();
                    feeder.setPower(FEED_POWER);
                } else if (aPressed && !atSpeed) {
                    gamepad1.rumble(200);
                }

                if (feeding && feedTimer.milliseconds() >= FEED_TIME_MS) {
                    feeder.setPower(0);
                    feeding = false;
                }
            }

            // ---------- Shot recovery measurement ----------
            // After a shot the ball slows the flywheel down. We spot a shot when
            // the flywheel was up to speed and suddenly drops below it. This works
            // with or without the feeder (balls pushed in by the transfer count too).
            if (!waitingToRecover && prevAtSpeed && flywheelOn
                    && currentRPM < targetRPM - RPM_TOLERANCE) {
                waitingToRecover = true;
                lowestRPMAfterShot = currentRPM;
                recoverTimer.reset();
            }
            prevAtSpeed = atSpeed;

            if (waitingToRecover) {
                lowestRPMAfterShot = Math.min(lowestRPMAfterShot, currentRPM);
                if (atSpeed) {
                    recoverTimeMs = recoverTimer.milliseconds();
                    waitingToRecover = false;
                }
            }

            // ---------- Screen ----------
            telemetry.addLine("=== FLYWHEEL CALIBRATE ===");
            for (int n = 0; n < NAMES.length; n++) {
                String arrow = (n == selected) ? ">> " : "   ";
                telemetry.addData(arrow + NAMES[n], "%.3f", getValue(n));
            }
            telemetry.addData("Step size", "%.3f", steps[selected]);
            telemetry.addLine();
            // Stick check: these should all read 0.00 when nobody is touching
            // the sticks. If one doesn't, the controller is the problem.
            telemetry.addData("Sticks (y, x, turn)", "%.2f  %.2f  %.2f",
                    gamepad1.left_stick_y, gamepad1.left_stick_x, gamepad1.right_stick_x);
            telemetry.addData("Flywheel", flywheelOn ? "ON" : "OFF");
            telemetry.addData("Shooting at", shootingFar ? "FAR preset" : "CLOSE preset");
            telemetry.addData("Target RPM", "%.0f", targetRPM);
            telemetry.addData("Current RPM", "%.0f", currentRPM);
            telemetry.addData("Error (target - current)", "%.0f", error);
            telemetry.addData("Ready to shoot", atSpeed ? "YES" : "no");
            telemetry.addLine();
            telemetry.addData("Last shot: lowest RPM", "%.0f", lowestRPMAfterShot);
            telemetry.addData("Last shot: recover time (ms)", "%.0f", recoverTimeMs);
            telemetry.addLine();
            if (topTicksPerSec > 0) {
                telemetry.addData("Top speed (ticks/sec)", "%.0f", topTicksPerSec);
                telemetry.addData("Suggested start: F", "%.2f", 32767 / topTicksPerSec);
                telemetry.addData("Suggested start: P", "%.2f", 32767 / topTicksPerSec / 10);
                telemetry.addData("Suggested start: I", "%.3f", 32767 / topTicksPerSec / 100);
            } else {
                telemetry.addLine("Hold RIGHT STICK BUTTON to measure top speed");
            }
            telemetry.addLine();
            telemetry.addData("Drive mode", slowMode ? "SLOW" : "normal");
            telemetry.addData("Feeder", feeder == null ? "not installed (transfer feeds flywheel)" : "ready");
            telemetry.addLine(message);
            telemetry.addLine("X = save   B = reload saved");
            telemetry.update();
        }

        flywheel.setPower(0);
        if (feeder != null) feeder.setPower(0);
        frontLeft.setPower(0);
        frontRight.setPower(0);
        backLeft.setPower(0);
        backRight.setPower(0);
    }

    /** Send the current PIDF numbers to the flywheel motor. */
    void applyPIDF() {
        flywheel.setVelocityPIDFCoefficients(
                RobotSettings.p, RobotSettings.i, RobotSettings.d, RobotSettings.f);
    }

    /** Get value number n (0 = Close RPM, 1 = Far RPM, 2 = P, 3 = I, 4 = D, 5 = F, 6 = Drive max, 7 = Slow mode). */
    double getValue(int n) {
        switch (n) {
            case 0:  return RobotSettings.closeRPM;
            case 1:  return RobotSettings.farRPM;
            case 2:  return RobotSettings.p;
            case 3:  return RobotSettings.i;
            case 4:  return RobotSettings.d;
            case 5:  return RobotSettings.f;
            case 6:  return RobotSettings.driveMaxSpeed;
            default: return RobotSettings.slowModeSpeed;
        }
    }

    /** Add amount to value number n. Values can't go below 0; speeds stay between 0.1 and 1.0. */
    void changeValue(int n, double amount) {
        double newValue = Math.max(0, getValue(n) + amount);
        switch (n) {
            case 0:  RobotSettings.closeRPM = newValue; break;
            case 1:  RobotSettings.farRPM = newValue; break;
            case 2:  RobotSettings.p = newValue; break;
            case 3:  RobotSettings.i = newValue; break;
            case 4:  RobotSettings.d = newValue; break;
            case 5:  RobotSettings.f = newValue; break;
            case 6:  RobotSettings.driveMaxSpeed = Math.min(1.0, Math.max(0.1, newValue)); break;
            default: RobotSettings.slowModeSpeed = Math.min(1.0, Math.max(0.1, newValue)); break;
        }
    }
}
