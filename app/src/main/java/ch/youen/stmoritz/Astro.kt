package ch.youen.stmoritz

import kotlin.math.*

/** Low precision sun and moon positions (good to about a degree), after the formulas used by suncalc. */
object Astro {
    private const val RAD = PI / 180.0
    private const val E = 23.4397 * RAD

    data class Sky(val alt: Double, val az: Double)                 // degrees, az from north clockwise
    data class Moon(val alt: Double, val az: Double, val fraction: Double, val waxing: Boolean)

    private fun days(t: Long) = t / 86_400_000.0 - 10957.5           // days since J2000
    private fun sidereal(d: Double, lw: Double) = RAD * (280.16 + 360.9856235 * d) - lw

    private fun raDec(l: Double, b: Double): Pair<Double, Double> {
        val ra = atan2(sin(l) * cos(E) - tan(b) * sin(E), cos(l))
        val dec = asin(sin(b) * cos(E) + cos(b) * sin(E) * sin(l))
        return ra to dec
    }

    private fun sunCoords(d: Double): Pair<Double, Double> {
        val m = RAD * (357.5291 + 0.98560028 * d)
        val c = RAD * (1.9148 * sin(m) + 0.02 * sin(2 * m) + 0.0003 * sin(3 * m))
        val l = m + c + RAD * 102.9372 + PI
        return raDec(l, 0.0)
    }

    private fun altAz(h: Double, phi: Double, dec: Double): Sky {
        val alt = asin(sin(phi) * sin(dec) + cos(phi) * cos(dec) * cos(h))
        val azS = atan2(sin(h), cos(h) * sin(phi) - tan(dec) * cos(phi))   // from south
        return Sky(alt / RAD, ((azS / RAD) + 180.0 + 360.0) % 360.0)
    }

    fun sun(t: Long, lat: Double, lon: Double): Sky {
        val d = days(t); val (ra, dec) = sunCoords(d)
        return altAz(sidereal(d, -lon * RAD) - ra, lat * RAD, dec)
    }

    fun moon(t: Long, lat: Double, lon: Double): Moon {
        val d = days(t)
        val l = RAD * (218.316 + 13.176396 * d)
        val m = RAD * (134.963 + 13.064993 * d)
        val f = RAD * (93.272 + 13.229350 * d)
        val lng = l + RAD * 6.289 * sin(m)
        val b = RAD * 5.128 * sin(f)
        val dist = 385001 - 20905 * cos(m)
        val (ra, dec) = raDec(lng, b)
        val pos = altAz(sidereal(d, -lon * RAD) - ra, lat * RAD, dec)
        val (sra, sdec) = sunCoords(d)
        val sdist = 149598000.0
        val phi = acos(sin(sdec) * sin(dec) + cos(sdec) * cos(dec) * cos(sra - ra))
        val inc = atan2(sdist * sin(phi), dist - sdist * cos(phi))
        val angle = atan2(cos(sdec) * sin(sra - ra), sin(sdec) * cos(dec) - cos(sdec) * sin(dec) * cos(sra - ra))
        return Moon(pos.alt, pos.az, (1 + cos(inc)) / 2, angle < 0)
    }
}
