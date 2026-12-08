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
 *  SHOOTER TELEOP  —  STUDENT TEMPLATE
 * ============================================================================
 *  Your job: fill in every spot marked  // TODO
 *  Read the comment above each TODO. Most steps have an EXAMPLE you can copy
 *  and change. Build and test ONE step at a time — don't write it all at once!
 *
 *  CONTROLS
 *  --------
 *  Gamepad 1 (DRIVER)
 *     Left stick ............ drive forward/back + strafe left/right
 *     Right stick (X) ....... turn
 *     Left bumper (hold) .... slow mode
 *     Right trigger ......... intake IN
 *     Left trigger .......... intake OUT (spit out)
 *
 *  Gamepad 2 (OPERATOR)
 *     D-pad up (hold) ....... transfer UP toward flywheel
 *     D-pad down (hold) ..... transfer DOWN (unjam)
 *     Y (press) ............. flywheel ON / OFF (toggle)
 *     A (press) ............. FEED one ball  — only works when flywheel is up to speed
 *                             (no feeder built yet? A does nothing; use the transfer)
 *     X (press) ............. CLOSE shot speed preset (the starting preset)
 *     B (press) ............. FAR shot speed preset
 *
 *  ROBOT CONFIGURATION NAMES (must match the Driver Hub config exactly!)
 *     frontLeft, frontRight, backLeft, backRight   (drive motors)
 *     intake, transfer, flywheel                   (mechanism motors)
 *     feeder                                       (continuous rotation servo — OPTIONAL)
 * ============================================================================
 */

@TeleOp(name = "Shooter TeleOp", group = "TeleOp")
public class ShooterTeleOp extends LinearOpMode {

    // ------------------------------------------------------------------------
    //  STEP 0: SETTINGS (constants)
    //  "static final" means the value never changes while the program runs.
    //  Putting all our numbers up here makes them easy to find and tune.
    // ------------------------------------------------------------------------

    // Mechanism powers (range is -1.0 to 1.0)
    static final double INTAKE_POWER   = 1.0;
    static final double TRANSFER_POWER = 1.0;

    // Flywheel
    // TICKS_PER_REV: encoder ticks for ONE turn of the motor shaft.
    //   goBILDA 6000 RPM (1:1) = 28    REV HD Hex bare motor = 28
    static final double TICKS_PER_REV = 28;
    static final double RPM_TOLERANCE = 100;    // "close enough" to count as up to speed

    // The flywheel's two PRESET speeds and PIDF numbers are NOT here — they live
    // in RobotSettings.java. You tune them on the field with the
    // "Flywheel Calibrate" program, press X to save, and this TeleOp loads them.
    //   RobotSettings.closeRPM  RobotSettings.farRPM  RobotSettings.p  .i  .d  .f

    // Feeder servo (continuous rotation)
    // A CR servo can't go to an angle — it just spins. So to turn ~90 degrees we
    // spin it for a short TIME. Tune FEED_TIME_MS until one press = one quarter turn.
    static final double FEED_POWER   = 1.0;
    static final double FEED_TIME_MS = 250;

    // ------------------------------------------------------------------------
    //  HARDWARE VARIABLES
    //  DcMotorEx is a "fancier" DcMotor that can do velocity (speed) control.
    // ------------------------------------------------------------------------
    DcMotor frontLeft, frontRight, backLeft, backRight;
    DcMotor intake, transfer;
    DcMotorEx flywheel;
    CRServo feeder;
    ShooterLights lights;   // the two "ready to shoot" LEDs (see ShooterLights.java)

    @Override
    public void runOpMode() {

        // ====================================================================
        //  STEP 1: CONNECT TO THE HARDWARE  (hardwareMap)
        //  The name in quotes must match the Driver Hub configuration.
        //  EXAMPLE:
        //      frontLeft = hardwareMap.get(DcMotor.class, "frontLeft");
        // ====================================================================
        frontLeft  = hardwareMap.get(DcMotor.class, "frontLeft");
        backLeft  = hardwareMap.get(DcMotor.class, "backLeft");
        frontRight  = hardwareMap.get(DcMotor.class, "frontRight");
        backRight  = hardwareMap.get(DcMotor.class, "backRight");

        intake = hardwareMap.get(DcMotor.class, "intake");
        transfer = hardwareMap.get(DcMotor.class, "transfer");
  

        // The flywheel is a DcMotorEx — notice the different class:
        flywheel = hardwareMap.get(DcMotorEx.class, "flywheel");

        // The feeder might not be built yet! hardwareMap.get() CRASHES if a name
        // isn't in the config, but tryGet() just gives back null (= "nothing").
        // Then everywhere we use the feeder, we check  if (feeder != null)  first.
        feeder = hardwareMap.tryGet(CRServo.class, "feeder");

        // The lights are in their own class, ShooterLights. "new" builds one,
        // and it finds the LEDs in the configuration by itself (it also
        // skips them if they aren't plugged in yet).
        lights = new ShooterLights(hardwareMap);


        // ====================================================================
        //  STEP 2: MOTOR DIRECTIONS
        //  Motors on the left side are mounted "backwards" compared to the
        //  right side, so we reverse one side. If the robot spins when you push
        //  forward, you reversed the wrong side — swap them!
        //  EXAMPLE:
        //      frontLeft.setDirection(DcMotorSimple.Direction.REVERSE);
        // ====================================================================
        frontLeft.setDirection(DcMotorSimple.Direction.REVERSE);
        backLeft.setDirection(DcMotorSImple.Direction.REVERSE);
        frontRight.setDirection(DcMotorSimple.Direction.FORWARD);
        backRight.setDirection(DcMotorSImple.Direction.FORWARD);


        // TODO (test it!): if the intake, transfer or flywheel spin the wrong
        //      way, reverse that motor here too.


        // ====================================================================
        //  STEP 3: MOTOR SETTINGS
        // ====================================================================
        // Drive motors: BRAKE makes the robot stop quickly when you let go.
        frontLeft.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        backLeft.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        frontRight.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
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

        // Flywheel: FLOAT lets it coast down (slamming a flywheel to a stop is
        // hard on the motor). RUN_USING_ENCODER turns on speed control.
        flywheel.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        flywheel.setMode(DcMotor.RunMode.RUN_USING_ENCODER);

        // Load the tuned numbers saved by Flywheel Calibrate (load() returns
        // false if nothing has been saved yet, and the defaults are used).
        boolean loaded = RobotSettings.load();

        // Give the flywheel its PIDF numbers — the motor controller uses these
        // to HOLD the speed.
        flywheel.setVelocityPIDFCoefficients(
                RobotSettings.p, RobotSettings.i, RobotSettings.d, RobotSettings.f);

        // Make sure the feeder isn't moving at the start (only if it exists!).
        // EXAMPLE of the null check:
        if (feeder != null) {
            feeder.setPower(0);
        }


        // ====================================================================
        //  STEP 4: VARIABLES THAT REMEMBER THINGS BETWEEN LOOPS
        // ====================================================================
        boolean flywheelOn = false;   // is the flywheel turned on?
        boolean feeding    = false;   // is the feeder servo spinning right now?
        ElapsedTime feedTimer = new ElapsedTime();   // a stopwatch for the feeder

        // "Edge detection": a button stays true the WHOLE time you hold it.
        // The loop runs ~50 times a second, so one press would toggle 10+ times!
        // We remember last loop's button so we can catch the moment it goes
        // from NOT pressed -> pressed.
        boolean prevY = false;
        boolean prevA = false;

        boolean shootingFar = true;   // which speed preset: false = CLOSE (start), true = FAR

        telemetry.addLine(loaded ? "Using saved flywheel tuning." : "No saved tuning — using defaults.");
        telemetry.addLine("Ready! Press PLAY.");
        telemetry.update();

        waitForStart();   // everything above runs at INIT, everything below after PLAY

        // ====================================================================
        //  MAIN LOOP — runs over and over until STOP is pressed
        // ====================================================================
        while (opModeIsActive()) {

            // ================================================================
            //  STEP 5: MECANUM DRIVE  (Gamepad 1)
            //  Pushing the stick UP gives a NEGATIVE number, so we flip y.
            //  x is multiplied by 1.1 because strafing is a bit weaker.
            // ================================================================
            double y  = -gamepad1.left_stick_y;       // forward / back
            double x  =  gamepad1.left_stick_x * 1.1; // strafe
            double rx =  gamepad1.right_stick_x;      // turn

            // The denominator keeps every power between -1 and 1.
            double denominator = Math.max(Math.abs(y) + Math.abs(x) + Math.abs(rx), 1);

            // Each wheel's formula. Two are done for you:
            double frontLeftPower  = (y + x + rx) / denominator;
            double backLeftPower   = (y - x + rx) / denominator;
            double frontRightPower = (y - x - rx) / denominator;
            double backRightPower  = (y + x - rx) / denominator;

            // SPEED LIMIT: two driving modes, both tuned in Flywheel Calibrate.
            //   NORMAL mode -> RobotSettings.driveMaxSpeed
            //   SLOW mode   -> RobotSettings.slowModeSpeed  (hold LEFT BUMPER, for lining up)
            // EXAMPLE of an if statement using a button:
            double speed;
            if (gamepad1.left_bumper) {
                speed = RobotSettings.slowModeSpeed;
            } else {
                speed = RobotSettings.driveMaxSpeed;
            }

            // Multiply every wheel's power by speed. One is done for you:
            frontLeftPower *= speed;
            frontRightPower *= speed;
            backLeftPower *= speed;
            backRightPower *= speed;

            frontLeft.setPower(frontLeftPower);
            frontRight.setPower(frontRightPower);
            backLeft.setPower(backLeftPower);
            backRight.setPower(backRightPower);
            


            // ================================================================
            //  STEP 6: INTAKE  (Gamepad 1 triggers)
            //  Triggers give a number from 0.0 (not pressed) to 1.0 (all the way).
            //  This step is a WORKED EXAMPLE — read it, you'll copy it in STEP 7.
            // ================================================================
            if (gamepad1.right_trigger > 0.1) {
                intake.setPower(INTAKE_POWER);      // pull balls in
            } else if (gamepad1.left_trigger > 0.1) {
                intake.setPower(-INTAKE_POWER);     // spit balls out
            } else {
                intake.setPower(0);                 // nothing pressed = stop
            }


            // ================================================================
            //  STEP 7: TRANSFER  (Gamepad 2 d-pad)
            //  Same idea as the intake! D-pad buttons are true/false, not numbers.
            //     gamepad2.dpad_up   -> transfer UP   ( TRANSFER_POWER)
            //     gamepad2.dpad_down -> transfer DOWN (-TRANSFER_POWER)
            //     neither            -> stop
            // ================================================================
            if (gamepad2.dpad_up > 0.1) {
                transfer.setPower(TRANSFER_POWER);      // pull balls in
            } else if (gamepad2.dpad_down > 0.1) {
                trasfer.setPower(-TRANSFER_POWER);     // spit balls out
            } else {
                transfer.setPower(0);                 // nothing pressed = stop
            }


            // ================================================================
            //  STEP 8: FLYWHEEL ON/OFF TOGGLE  (Gamepad 2 Y)
            //  Uses edge detection: only flip when Y is pressed NOW but wasn't
            //  pressed LAST loop.
            // ================================================================
            if (gamepad2.y && !prevY) {
                flywheelOn = !flywheelOn;
            }
            prevY = gamepad2.y;   // remember for next loop

            // SPEED PRESETS: two flywheel speeds, both tuned in Flywheel Calibrate.
            //   X -> CLOSE shot  (RobotSettings.closeRPM)
            //   B -> FAR shot    (RobotSettings.farRPM)
            // shootingFar remembers which one the operator picked last.
            // One is done for you:
            if (gamepad2.x) {
                shootingFar = false;
            }
            if (gamepad2.b) {
                shootingFar = true;
            }
            // Pick the target speed from the preset.
            // "a ? b : c" means: if a is true use b, otherwise use c.
            double targetRPM = shootingFar ? RobotSettings.farRPM : RobotSettings.closeRPM;

            // Convert our target RPM into ticks per second (what setVelocity wants).
            //   RPM / 60 = revolutions per second;  x TICKS_PER_REV = ticks per second
            double targetTicksPerSec = targetRPM / 60.0 * TICKS_PER_REV;

            if (flywheelOn) {
                // setVelocity uses the PIDF controller to HOLD this speed, even
                // when a ball slows it down or the battery gets low.
                flywheel.setVelocity(targetTicksPerSec);
            } else {
                flywheel.setVelocity(0);
            }

            // Read the ACTUAL speed back and convert it to RPM.
            double currentRPM = flywheel.getVelocity() / TICKS_PER_REV * 60.0;

            // Up to speed = flywheel is on AND close to the target.
            // TODO: replace false with:  flywheelOn && Math.abs(currentRPM - targetRPM) < RPM_TOLERANCE
            boolean atSpeed = flywheelOn && Math.abs(currentRPM - targetRPM) < RPM_TOLERANCE;

            // LIGHTS: tell the drivers when to shoot.
            //    flywheel off            -> lights.off();
            //    on, not up to speed yet -> lights.spinningUp();   (RED)
            //    on AND up to speed      -> lights.ready();        (GREEN)
            // TODO: write an if / else if / else using flywheelOn and atSpeed
            //       to call the right one.
            // (Shortcut once yours works: lights.show(flywheelOn, atSpeed); does all three.)
            if(!flywheelOn){
                lights.off();
            }else if(flywheelOn && !atSpeed){
                lights.spinningUp();
            }else if(flyWheelOn && atSpeed){
                lights.ready();
            }

            // ================================================================
            //  STEP 9: FEEDER SERVO  (Gamepad 2 A)
            //  One press = spin the servo for FEED_TIME_MS (about 90 degrees).
            //  We do NOT use sleep() here — sleep would freeze the whole robot,
            //  including driving! Instead we start a stopwatch and check it
            //  every loop.
            //
            //  Part A — START feeding when ALL of these are true:
            //     * A was just pressed (edge detection)
            //     * the flywheel is up to speed
            //     * we're not already feeding
            //
            //  NO FEEDER YET? That's fine — this whole step is inside
            //  if (feeder != null), so it's skipped. The operator just uses the
            //  transfer (d-pad up) to push balls into the flywheel instead.
            // ================================================================
            boolean aPressed = gamepad2.a && !prevA;
            prevA = gamepad2.a;

            if (feeder != null) {

                if (aPressed && atSpeed && !feeding) {
                    // TODO: feeding = true;
                    // TODO: feedTimer.reset();          (start the stopwatch at 0)
                    // TODO: feeder.setPower(FEED_POWER);
                } else if (aPressed && !atSpeed) {
                    // Operator pressed A too early — buzz their controller so they know.
                    gamepad2.rumble(200);
                }

                // Part B — STOP feeding when the time is up.
                // TODO: if feeding is true AND feedTimer.milliseconds() >= FEED_TIME_MS,
                //       set the feeder power to 0 and set feeding back to false.

            }


            // ================================================================
            //  STEP 10: TELEMETRY  (shows info on the Driver Hub screen)
            //  This is how you debug! Add anything you want to see.
            // ================================================================
            // Stick check: these should all read 0.00 when nobody is touching
            // the sticks. If one doesn't, the controller is the problem.
            telemetry.addData("Sticks (y, x, turn)", "%.2f  %.2f  %.2f",
                    gamepad1.left_stick_y, gamepad1.left_stick_x, gamepad1.right_stick_x);
            telemetry.addData("Flywheel", flywheelOn ? "ON" : "OFF");
            telemetry.addData("Preset", shootingFar ? "FAR" : "CLOSE");
            telemetry.addData("Target RPM", "%.0f", targetRPM);
            telemetry.addData("Current RPM", "%.0f", currentRPM);
            telemetry.addData("Ready to shoot", atSpeed ? "YES" : "no");
            // TODO: add a line showing whether the feeder is feeding
            telemetry.update();
        }
    }
}
