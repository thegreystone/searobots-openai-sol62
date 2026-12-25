package com.openai.sol62;

import se.hirt.searobots.api.SonarContact;
import se.hirt.searobots.api.Vec3;

import static java.lang.Math.*;

/** A constant velocity estimate in world coordinates, updated only by range fixes. */
final class Track {
    Vec3 position;
    Vec3 velocity = Vec3.ZERO;
    double time;
    int fixes;

    static Vec3 locate(Vec3 origin, SonarContact echo) {
        double dz = echo.estimatedDepth() - origin.z();
        double range = sqrt(max(0, echo.range() * echo.range() - dz * dz));
        return origin.add(new Vec3(range * sin(echo.bearing()), range * cos(echo.bearing()), dz));
    }

    static double bearing(Vec3 offset) {
        return atan2(offset.x(), offset.y());
    }

    static double wrap(double angle) {
        return atan2(sin(angle), cos(angle));
    }

    Vec3 predict(double now) {
        return position.add(velocity.scale(now - time));
    }

    void update(Vec3 fix, double now, double range) {
        if (fixes == 0 || now - time > 25) {
            position = fix;
            velocity = Vec3.ZERO;
            fixes = 1;
        } else {
            double dt = now - time;
            Vec3 error = fix.subtract(predict(now));
            double gain = Math.clamp(0.45 + 90 / (range + 100), 0.45, 0.9);
            position = predict(now).add(error.scale(gain));
            velocity = velocity.add(error.scale(gain * gain * 0.45 / dt));
            double speed = velocity.length();
            if (speed > 16) {
                velocity = velocity.scale(16 / speed);
            }
            fixes++;
        }
        time = now;
    }

    /** Pursuit time for a constant-speed weapon in the target's frame. */
    static double intercept(Vec3 offset, Vec3 velocity, double speed) {
        double a = speed * speed - velocity.lengthSquared();
        double b = offset.dot(velocity);
        return (b + sqrt(b * b + a * offset.lengthSquared())) / a;
    }
}
