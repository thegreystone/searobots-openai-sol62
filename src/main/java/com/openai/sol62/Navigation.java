package com.openai.sol62;

import se.hirt.searobots.api.*;

import static java.lang.Math.*;
import static com.openai.sol62.Track.wrap;

/** Compare achievable turns, including the distance covered while yaw builds up. */
final class Navigation {
    private final TerrainMap terrain;
    private final BattleArea area;
    private double course;
    private double safeDepth;
    private double throttle;
    private double slowTime;
    private double backingUntil;
    private double reverseHelm;

    Navigation(MatchContext world) {
        terrain = world.terrain();
        area = world.config().battleArea();
    }

    void steer(SubmarineInput input, SubmarineOutput output, double desiredCourse, double desiredDepth) {
        SubmarineState state = input.self();
        Pose pose = state.pose();
        if (input.tick() % 25 == 0) {
            plan(state, desiredCourse, desiredDepth);
            double now = input.tick() * input.deltaTimeSeconds();
            if (state.surgeSpeed() > 5 || now < backingUntil) {
                slowTime = now;
            } else if (now - slowTime > 45 && throttle < 0) {
                // A short reversal can keep cycling between the same two
                // blocked routes. Back out far enough to turn in open water.
                backingUntil = now + 32;
                reverseHelm = -copySign(0.56, wrap(desiredCourse - pose.heading()));
            }
        }
        Vec3 angular = state.velocity().angular();
        double error = wrap(course - pose.heading());
        boolean backing = input.tick() * input.deltaTimeSeconds() < backingUntil;
        if (backing) {
            Vec3 p = pose.position();
            double x = p.x() - 70 * sin(pose.heading());
            double y = p.y() - 70 * cos(pose.heading());
            if (area.distanceToBoundary(x, y) < 120 || terrain.elevationAt(x, y) > -35) {
                backingUntil = 0;
                backing = false;
            }
        }
        output.setThrottle(backing ? -1 : throttle);
        output.setRudder(backing ? reverseHelm : rudder(error, angular.z()));

        double depth = backing ? -12 : max(desiredDepth, safeDepth);
        double climb = state.velocity().linear().z();
        double delta = depth - pose.position().z();
        double pitch = Math.clamp((delta - climb * 9) / 170, -0.3, 0.4);
        output.setSternPlanes(Math.clamp(3 * (pitch - pose.pitch() - 9 * angular.y()), -0.56, 0.56));
        output.setBallast(Math.clamp(0.5 + (delta - climb * 12) / 45, 0, 1));
    }

    private static double rudder(double error, double yaw) {
        return Math.clamp(1.6 * (error - 21 * yaw), -0.56, 0.56);
    }

    private void plan(SubmarineState state, double desired, double desiredDepth) {
        Pose pose = state.pose();
        Vec3 position = pose.position();
        double speed = max(6, state.surgeSpeed());
        double best = Double.POSITIVE_INFINITY;
        // The boat takes about 30 s to reach 63% of its steady yaw rate at flank speed.
        double gain = 0.087 * speed * speed / (speed * speed + 20);
        for (int i = -6; i <= 6; i++) {
            double candidate = desired + i * PI / 6;
            double x = position.x();
            double y = position.y();
            double heading = pose.heading();
            double yaw = state.velocity().angular().z();
            double risk = 0;
            double depth = -400;
            double clearance = 300;
            boolean blocked = false;
            double firstBlock = 80;
            double shoal = -400;
            double edgeMargin = Double.POSITIVE_INFINITY;
            for (int t = 1; t <= 80; t++) {
                double helm = rudder(wrap(candidate - heading), yaw);
                yaw += (gain * helm / 0.56 - yaw) / 30;
                heading += yaw;
                x += speed * sin(heading);
                y += speed * cos(heading);
                double floor = terrain.elevationAt(x, y);
                double edge = area.distanceToBoundary(x, y);
                // Leave time for a climb and allow for the length of the bow.
                double limit = floor + 32 - 1.5 * max(0, t - 12);
                // The bow can meet the slope ahead of the centerline,
                // especially while the hull is pitched down.
                if (t <= 25) {
                    double bowFloor = terrain.elevationAt(x + 35 * sin(heading), y + 35 * cos(heading));
                    if (bowFloor > -100 && bowFloor + 45 > position.z()) {
                        limit = max(limit, bowFloor + 42 - 1.5 * max(0, t - 12));
                    }
                }
                edgeMargin = min(edgeMargin, edge);
                if (t <= 55) {
                    shoal = max(shoal, floor);
                }
                if (t <= 35 && floor > -55) {
                    blocked = true;
                    firstBlock = min(firstBlock, t);
                }
                depth = max(depth, limit);
                clearance = min(clearance, max(-9, position.z()) - limit);
                double hazard = max(0, floor + 105) / 80 + max(0, 350 - edge) / 250;
                if (floor > -55) {
                    hazard += (floor + 55) / 25;
                }
                risk += hazard * hazard * (1.2 - t * 0.01);
            }
            double cost = abs(i) * 0.52 + 0.15 * abs(wrap(candidate - course)) + risk * 0.2;
            // Losing forward speed also costs turning authority. Prefer a clear
            // turn now over backing up after reaching a shallow patch.
            if (blocked) {
                cost += 4 + (35 - firstBlock) * 0.1;
            }
            // A course that requires stopping is costly when running from
            // a weapon. Prefer a detour that keeps steerage and speed.
            if (desiredDepth < -65 && shoal > -70) {
                cost += (shoal + 70) / 10;
            }
            if (edgeMargin < 150) {
                cost += (150 - edgeMargin) / 15;
            }
            if (cost < best) {
                best = cost;
                course = candidate;
                safeDepth = min(-4, depth);
                // A steep rise needs astern thrust. On ordinary slopes retain steerage.
                throttle = blocked || edgeMargin < 100 ? -1 : clearance < -45 ? 0 : 1;
            }
        }
    }
}
