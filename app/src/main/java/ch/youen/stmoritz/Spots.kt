package ch.youen.stmoritz

private const val NO = Double.NaN

/**
 * A place painted in coarse dots. Its number is Place.PREIKESTOLEN plus its position here, so new places go to the end.
 * cold: snow by the calendar while its real depth is not known yet. never: snow never lies there.
 */
class Spot(val name: String, val group: String, val lat: Double, val lon: Double, val cold: Boolean = false, val never: Boolean = false, val make: (Grid) -> Poster)

object Spots {
    val list: List<Spot> = listOf(
        Spot("Preikestolen, Norwegen", "Europa", 58.986, 6.190) { Preikestolen(it) },
        Spot("Schären bei Tregde, Norwegen", "Europa", 58.010, 7.560) { Tregde(it) },
        Spot("Landwasserviadukt", "Schweiz", 46.681, 9.676, cold = true) { Landwasser(it) },
        Spot("Lofoten, Norwegen", "Europa", 67.933, 13.088, cold = true) { Lofoten(it) },
        Spot("Raketenstartplatz", "Erfunden", NO, NO) { Startplatz(it) },
        Spot("Zermatt, Matterhorn", "Schweiz", 46.020, 7.749, cold = true) { Zermatt(it) },
        Spot("Luzern, Kapellbrücke", "Schweiz", 47.052, 8.307) { Luzern(it) },
        Spot("Bern, Aareschlaufe", "Schweiz", 46.948, 7.459) { Bern(it) },
        Spot("Zürich, Limmat", "Schweiz", 47.370, 8.543) { Zuerich(it) },
        Spot("Lauterbrunnen", "Schweiz", 46.593, 7.908) { Lauterbrunnen(it) },
        Spot("Schwarzsee, Fribourg", "Schweiz", 46.667, 7.283, cold = true) { Schwarzsee(it) },
        Spot("Murten", "Schweiz", 46.928, 7.117) { Murten(it) },
        Spot("Gruyères", "Schweiz", 46.584, 7.082) { Gruyeres(it) },
        Spot("Lavaux, Genfersee", "Schweiz", 46.492, 6.734) { Lavaux(it) },
        Spot("Schloss Chillon", "Schweiz", 46.414, 6.927) { Chillon(it) },
        Spot("Creux du Van", "Schweiz", 46.933, 6.724) { CreuxDuVan(it) },
        Spot("Aletschgletscher", "Schweiz", 46.440, 8.060, cold = true) { Aletsch(it) },
        Spot("Rheinfall", "Schweiz", 47.678, 8.615) { Rheinfall(it) },
        Spot("Hallstatt", "Europa", 47.562, 13.649) { Hallstatt(it) },
        Spot("Santorini", "Europa", 36.461, 25.376) { Santorini(it) },
        Spot("Venedig", "Europa", 45.434, 12.339) { Venedig(it) },
        Spot("Paris", "Europa", 48.858, 2.294) { Paris(it) },
        Spot("London", "Europa", 51.501, -0.124) { London(it) },
        Spot("Amsterdam", "Europa", 52.370, 4.890) { Amsterdam(it) },
        Spot("Prag, Karlsbrücke", "Europa", 50.086, 14.411) { Prag(it) },
        Spot("Lissabon", "Europa", 38.712, -9.130) { Lissabon(it) },
        Spot("Glenfinnan, Schottland", "Europa", 56.876, -5.431) { Glenfinnan(it) },
        Spot("Island", "Europa", 63.532, -19.511) { Island(it) },
        Spot("Monaco", "Europa", 43.735, 7.421) { Monaco(it) },
        Spot("Fuji, Japan", "Welt", 35.501, 138.801) { Fuji(it) },
        Spot("Tokio", "Welt", 35.660, 139.700) { Tokio(it) },
        Spot("New York", "Welt", 40.703, -73.993) { NewYork(it) },
        Spot("San Francisco", "Welt", 37.820, -122.478) { SanFrancisco(it) },
        Spot("Hongkong", "Welt", 22.293, 114.172) { Hongkong(it) },
        Spot("Monument Valley", "Welt", 36.983, -110.112) { MonumentValley(it) },
        Spot("Sahara", "Welt", 31.150, -3.970) { Sahara(it) },
        Spot("Patagonien, Fitz Roy", "Welt", -49.271, -73.043) { Patagonien(it) },
        Spot("Mondbasis", "Erfunden", NO, NO) { Mondbasis(it) },
        Spot("Marskolonie", "Erfunden", NO, NO) { Marskolonie(it) },
        Spot("Raumstation", "Erfunden", NO, NO) { Raumstation(it) },
        Spot("Retro Zukunftsstadt", "Erfunden", NO, NO) { RetroStadt(it) },
        Spot("Uhrwerk", "Erfunden", NO, NO) { Uhrwerk(it) },
        Spot("Unterwasserstadt", "Erfunden", NO, NO) { Unterwasser(it) },
        Spot("Leuchtturm im Sturm", "Erfunden", NO, NO) { Leuchtturm(it) },
        Spot("Fliegende Inseln", "Erfunden", NO, NO) { Inseln(it) },
    )
    fun of(place: Int): Spot? = list.getOrNull(place - Place.PREIKESTOLEN)
}
