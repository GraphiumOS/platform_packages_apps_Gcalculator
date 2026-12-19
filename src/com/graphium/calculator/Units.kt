package com.graphium.calculator

/** Units for the converter: each category has units with a factor to its base unit. */
object Units {
    class Unit(val name: String, val toBase: Double)

    class Category(val name: String, val units: List<Unit>, val isTemperature: Boolean = false)

    val categories: List<Category> = listOf(
        Category("Length", listOf(
            Unit("Millimeter", 0.001), Unit("Centimeter", 0.01), Unit("Meter", 1.0),
            Unit("Kilometer", 1000.0), Unit("Inch", 0.0254), Unit("Foot", 0.3048),
            Unit("Yard", 0.9144), Unit("Mile", 1609.344), Unit("Nautical mile", 1852.0),
        )),
        Category("Mass", listOf(
            Unit("Milligram", 1e-6), Unit("Gram", 0.001), Unit("Kilogram", 1.0),
            Unit("Tonne", 1000.0), Unit("Ounce", 0.028349523125), Unit("Pound", 0.45359237),
            Unit("Stone", 6.35029318),
        )),
        Category("Volume", listOf(
            Unit("Milliliter", 0.001), Unit("Liter", 1.0), Unit("Cubic meter", 1000.0),
            Unit("Teaspoon (US)", 0.00492892159375), Unit("Tablespoon (US)", 0.01478676478125),
            Unit("Cup (US)", 0.2365882365), Unit("Gallon (US)", 3.785411784),
            Unit("Gallon (UK)", 4.54609),
        )),
        Category("Speed", listOf(
            Unit("Meter/second", 1.0), Unit("Kilometer/hour", 1000.0 / 3600.0),
            Unit("Mile/hour", 0.44704), Unit("Knot", 1852.0 / 3600.0),
        )),
        Category("Area", listOf(
            Unit("Square meter", 1.0), Unit("Square kilometer", 1e6), Unit("Hectare", 1e4),
            Unit("Square foot", 0.09290304), Unit("Acre", 4046.8564224),
        )),
        Category("Data", listOf(
            Unit("Byte", 1.0), Unit("Kilobyte", 1024.0), Unit("Megabyte", 1024.0 * 1024),
            Unit("Gigabyte", 1024.0 * 1024 * 1024), Unit("Terabyte", 1024.0 * 1024 * 1024 * 1024),
        )),
        Category("Temperature", listOf(Unit("Celsius", 1.0), Unit("Fahrenheit", 1.0), Unit("Kelvin", 1.0)),
            isTemperature = true),
    )

    fun convert(category: Category, from: Unit, to: Unit, value: Double): Double {
        if (!category.isTemperature) return value * from.toBase / to.toBase
        val celsius = when (from.name) {
            "Fahrenheit" -> (value - 32) * 5 / 9
            "Kelvin" -> value - 273.15
            else -> value
        }
        return when (to.name) {
            "Fahrenheit" -> celsius * 9 / 5 + 32
            "Kelvin" -> celsius + 273.15
            else -> celsius
        }
    }
}
